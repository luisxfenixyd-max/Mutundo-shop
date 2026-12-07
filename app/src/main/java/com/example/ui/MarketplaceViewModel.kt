package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MarketplaceRepository
import com.example.data.friendlyFirestoreMessage
import com.example.model.Favorite
import com.example.model.Product
import com.example.model.SortOption
import com.example.model.Store
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VisitedStore
import com.example.util.AngolaUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CatalogFilterState(
  val searchQuery: String = "",
  val selectedCategory: String? = null,
  val minPrice: Long? = null,
  val maxPrice: Long? = null,
  val selectedProvince: String? = null,
  val selectedMarket: String? = null,
  val sortOption: SortOption = SortOption.RECENT,
)

data class FeedbackBanner(
  val message: String,
  val isError: Boolean = false,
)

class MarketplaceViewModel(
  private val repository: MarketplaceRepository,
  val currentUserId: String,
  val currentUserEmail: String,
  val isEmailVerified: Boolean,
) : ViewModel() {

  val isAdmin: Boolean =
    isEmailVerified && currentUserEmail.equals(AngolaUtils.ADMIN_EMAIL, ignoreCase = true)

  private val _filterState = MutableStateFlow(CatalogFilterState())
  val filterState: StateFlow<CatalogFilterState> = _filterState.asStateFlow()

  private val _feedback = MutableSharedFlow<FeedbackBanner>()
  val feedback = _feedback.asSharedFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  init {
    Firebase.auth.currentUser?.let { user ->
      viewModelScope.launch {
        repository.ensureUserProfile(user)
      }
    }
  }

  private fun <T> Flow<T>.toUiState(tag: String): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(tag, "Stream error", rootError)
        emit(UiState.Error(friendlyFirestoreMessage(rootError)))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )

  val userProfileState: StateFlow<UiState<UserProfile?>> =
    repository.observeUserProfile(currentUserId).toUiState("UserProfileVM")

  val activeStoresState: StateFlow<UiState<List<Store>>> =
    repository.observeActiveStores().toUiState("ActiveStoresVM")

  val myStoreState: StateFlow<UiState<Store?>> =
    repository.observeMyStore(currentUserId).toUiState("MyStoreVM")

  val publicProductsState: StateFlow<UiState<List<Product>>> =
    repository.observePublicProducts().toUiState("PublicProductsVM")

  val myProductsState: StateFlow<UiState<List<Product>>> =
    repository.observeMyProducts(currentUserId).toUiState("MyProductsVM")

  val favoritesState: StateFlow<UiState<List<Favorite>>> =
    repository.observeFavorites(currentUserId).toUiState("FavoritesVM")

  val visitedStoresState: StateFlow<UiState<List<VisitedStore>>> =
    repository.observeVisitedStores(currentUserId).toUiState("VisitedStoresVM")

  val filteredProductsState: StateFlow<UiState<List<Product>>> = combine(
    publicProductsState,
    filterState,
  ) { prodState, filters ->
    when (prodState) {
      is UiState.Loading -> UiState.Loading
      is UiState.Error -> prodState
      is UiState.Success -> {
        val query = filters.searchQuery.trim().lowercase()
        val filtered = prodState.data.filter { p ->
          val matchesQuery = query.isBlank() ||
            p.name.lowercase().contains(query) ||
            p.description.lowercase().contains(query) ||
            p.storeName.lowercase().contains(query) ||
            p.category.lowercase().contains(query)
          val matchesCategory = filters.selectedCategory.isNullOrBlank() ||
            p.category == filters.selectedCategory
          val matchesMin = filters.minPrice == null || p.price >= filters.minPrice
          val matchesMax = filters.maxPrice == null || p.price <= filters.maxPrice
          val matchesProvince = filters.selectedProvince.isNullOrBlank() ||
            p.province.equals(filters.selectedProvince, ignoreCase = true)
          val matchesMarket = filters.selectedMarket.isNullOrBlank() ||
            p.market.equals(filters.selectedMarket, ignoreCase = true)
          matchesQuery && matchesCategory && matchesMin && matchesMax && matchesProvince && matchesMarket
        }
        val sorted = when (filters.sortOption) {
          SortOption.RECENT -> filtered.sortedByDescending { it.createdAt?.seconds ?: 0L }
          SortOption.PRICE_ASC -> filtered.sortedBy { it.price }
          SortOption.PRICE_DESC -> filtered.sortedByDescending { it.price }
        }
        UiState.Success(sorted)
      }
    }
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = UiState.Loading,
  )

  // Admin streams (active only if isAdmin)
  val adminUsersState: StateFlow<UiState<List<UserProfile>>> =
    (if (isAdmin) repository.observeAllUsersAdmin(currentUserId) else flowOf(emptyList()))
      .toUiState("AdminUsersVM")

  val adminStoresState: StateFlow<UiState<List<Store>>> =
    (if (isAdmin) repository.observeAllStoresAdmin(currentUserId) else flowOf(emptyList()))
      .toUiState("AdminStoresVM")

  val adminProductsState: StateFlow<UiState<List<Product>>> =
    (if (isAdmin) repository.observeAllProductsAdmin(currentUserId) else flowOf(emptyList()))
      .toUiState("AdminProductsVM")

  // --- Filter Updates ---
  fun updateSearchQuery(query: String) {
    _filterState.value = _filterState.value.copy(searchQuery = query)
  }

  fun selectCategory(category: String?) {
    _filterState.value = _filterState.value.copy(selectedCategory = category)
  }

  fun updatePriceRange(min: Long?, max: Long?) {
    _filterState.value = _filterState.value.copy(minPrice = min, maxPrice = max)
  }

  fun updateLocationFilter(province: String?, market: String?) {
    _filterState.value = _filterState.value.copy(selectedProvince = province, selectedMarket = market)
  }

  fun updateSortOption(option: SortOption) {
    _filterState.value = _filterState.value.copy(sortOption = option)
  }

  fun clearFilters() {
    _filterState.value = CatalogFilterState()
  }

  // --- Mutations ---
  private fun emitSuccess(msg: String) {
    viewModelScope.launch { _feedback.emit(FeedbackBanner(msg, isError = false)) }
  }

  private fun emitError(err: Throwable) {
    val msg = (err as? IllegalArgumentException)?.message ?: friendlyFirestoreMessage(err)
    viewModelScope.launch { _feedback.emit(FeedbackBanner(msg, isError = true)) }
  }

  fun saveUserProfile(
    name: String,
    phone: String,
    whatsapp: String,
    photoURL: String?,
    accountType: String,
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.updateUserProfile(name, phone, whatsapp, photoURL, accountType)
      _isBusy.value = false
      res.onSuccess {
        emitSuccess("Perfil atualizado com sucesso.")
        onDone()
      }.onFailure { emitError(it) }
    }
  }

  fun saveStore(
    existingStoreId: String?,
    storeName: String,
    description: String,
    logoURL: String?,
    phone: String,
    whatsapp: String,
    province: String,
    municipality: String,
    neighborhood: String,
    market: String,
    stallReference: String,
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.saveStore(
        existingStoreId, storeName, description, logoURL, phone, whatsapp,
        province, municipality, neighborhood, market, stallReference,
      )
      _isBusy.value = false
      res.onSuccess {
        emitSuccess(if (existingStoreId == null) "Loja criada com sucesso!" else "Loja atualizada!")
        onDone()
      }.onFailure { emitError(it) }
    }
  }

  fun saveProduct(
    existingProductId: String?,
    store: Store,
    sellerPhotoURL: String?,
    name: String,
    description: String,
    category: String,
    price: Long,
    condition: String,
    quantity: Long,
    images: List<String>,
    province: String,
    municipality: String,
    neighborhood: String,
    market: String,
    stallReference: String,
    whatsapp: String,
    status: String = "available",
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.saveProduct(
        existingProductId, store, sellerPhotoURL, name, description, category,
        price, condition, quantity, images, province, municipality, neighborhood,
        market, stallReference, whatsapp, status,
      )
      _isBusy.value = false
      res.onSuccess {
        emitSuccess(if (existingProductId == null) "Produto publicado no Mutundo Shop!" else "Produto atualizado!")
        onDone()
      }.onFailure { emitError(it) }
    }
  }

  fun toggleProductAvailability(product: Product) {
    viewModelScope.launch {
      val res = repository.toggleProductAvailability(product)
      res.onSuccess {
        val label = if (product.status == "available") "esgotado" else "disponível"
        emitSuccess("Produto marcado como $label.")
      }.onFailure { emitError(it) }
    }
  }

  fun deleteProduct(productId: String) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.deleteProduct(productId)
      _isBusy.value = false
      res.onSuccess { emitSuccess("Anúncio eliminado.") }.onFailure { emitError(it) }
    }
  }

  fun toggleFavorite(product: Product, currentlyFavorite: Boolean) {
    viewModelScope.launch {
      val res = repository.toggleFavorite(product, currentlyFavorite)
      res.onSuccess {
        emitSuccess(if (currentlyFavorite) "Removido dos favoritos." else "Guardado nos favoritos!")
      }.onFailure { emitError(it) }
    }
  }

  fun recordProductViewed(product: Product) {
    if (product.sellerId == currentUserId) return
    viewModelScope.launch {
      repository.incrementProductView(product.id)
    }
  }

  fun recordStoreVisited(store: Store) {
    viewModelScope.launch {
      repository.recordVisitedStore(store)
    }
  }

  // --- Admin actions ---
  fun setProductStatusAdmin(productId: String, newStatus: String) {
    if (!isAdmin) return
    viewModelScope.launch {
      val res = repository.updateProductStatusAdmin(productId, newStatus)
      res.onSuccess { emitSuccess("Estado do anúncio atualizado.") }.onFailure { emitError(it) }
    }
  }

  fun setStoreStatusAdmin(storeId: String, newStatus: String) {
    if (!isAdmin) return
    viewModelScope.launch {
      val res = repository.updateStoreStatusAdmin(storeId, newStatus)
      res.onSuccess { emitSuccess("Estado da loja atualizado.") }.onFailure { emitError(it) }
    }
  }

  fun setUserStatusAdmin(userId: String, newStatus: String) {
    if (!isAdmin) return
    viewModelScope.launch {
      val res = repository.updateUserStatusAdmin(userId, newStatus)
      res.onSuccess { emitSuccess("Estado da conta atualizado.") }.onFailure { emitError(it) }
    }
  }

  fun seedDemoExamplesAdmin() {
    if (!isAdmin) return
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.seedDemoExamplesAdmin()
      _isBusy.value = false
      res.onSuccess { emitSuccess("Exemplos de demonstração adicionados!") }.onFailure { emitError(it) }
    }
  }

  fun clearDemoExamplesAdmin() {
    if (!isAdmin) return
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.clearDemoExamplesAdmin()
      _isBusy.value = false
      res.onSuccess { count -> emitSuccess("$count exemplo(s) eliminados.") }.onFailure { emitError(it) }
    }
  }
}
