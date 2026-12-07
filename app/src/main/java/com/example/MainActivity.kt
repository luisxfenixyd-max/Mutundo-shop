package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.MarketplaceRepository
import com.example.data.attemptAutoSignIn
import com.example.data.signOut
import com.example.model.UiState
import com.example.ui.MarketplaceViewModel
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BuyerProfileScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InfoPageScreen
import com.example.ui.screens.NotFoundScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.SellerDashboardScreen
import com.example.ui.screens.StoreProfileScreen
import com.example.ui.theme.MutundoShopTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object Routes {
  const val HOME = "home"
  const val CATALOG = "catalog"
  const val FAVORITES = "favorites"
  const val SELLER = "seller"
  const val PROFILE = "profile"
  const val PRODUCT_DETAIL = "product/{productId}"
  const val STORE_PROFILE = "store/{storeId}"
  const val ADMIN = "admin"
  const val INFO = "info/{pageType}"
  const val NOT_FOUND = "not_found"

  fun productDetail(productId: String) = "product/$productId"
  fun storeProfile(storeId: String) = "store/$storeId"
  fun info(pageType: String) = "info/$pageType"
}

private data class BottomNavTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MutundoShopTheme {
        MutundoAppRoot()
      }
    }
  }
}

@Composable
fun MutundoAppRoot() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUser = auth.currentUser
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose {
      Firebase.auth.removeAuthStateListener(listener)
    }
  }

  LaunchedEffect(Unit) {
    if (Firebase.auth.currentUser == null) {
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        onUnauthenticated = {},
        scope = scope,
      )
    }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(
      onAuthSuccess = { currentUser = Firebase.auth.currentUser },
    )
  } else {
    val uid = user.uid
    val email = user.email.orEmpty()
    val verified = user.isEmailVerified
    key(uid) {
      val viewModel: MarketplaceViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY])
            val dbId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            MarketplaceViewModel(
              repository = MarketplaceRepository(db),
              currentUserId = uid,
              currentUserEmail = email,
              isEmailVerified = verified,
            )
          }
        },
      )
      MutundoAuthenticatedShell(
        viewModel = viewModel,
        onSignOut = {
          signOut(credentialManager, scope) {
            currentUser = null
          }
        },
      )
    }
  }
}

@Composable
private fun MutundoAuthenticatedShell(
  viewModel: MarketplaceViewModel,
  onSignOut: () -> Unit,
) {
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route

  val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
  val activeStoresState by viewModel.activeStoresState.collectAsStateWithLifecycle()
  val myStoreState by viewModel.myStoreState.collectAsStateWithLifecycle()
  val publicProductsState by viewModel.publicProductsState.collectAsStateWithLifecycle()
  val myProductsState by viewModel.myProductsState.collectAsStateWithLifecycle()
  val filteredProductsState by viewModel.filteredProductsState.collectAsStateWithLifecycle()
  val favoritesState by viewModel.favoritesState.collectAsStateWithLifecycle()
  val visitedStoresState by viewModel.visitedStoresState.collectAsStateWithLifecycle()
  val filterState by viewModel.filterState.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

  val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
  val adminStoresState by viewModel.adminStoresState.collectAsStateWithLifecycle()
  val adminProductsState by viewModel.adminProductsState.collectAsStateWithLifecycle()

  LaunchedEffect(Unit) {
    viewModel.feedback.collect { banner ->
      snackbarHostState.showSnackbar(
        message = banner.message,
        duration = SnackbarDuration.Short,
      )
    }
  }

  val favoriteIds = remember(favoritesState) {
    (favoritesState as? UiState.Success)?.data?.map { it.productId }?.toSet() ?: emptySet()
  }

  val tabs = remember {
    listOf(
      BottomNavTab(Routes.HOME, "Início", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
      BottomNavTab(Routes.CATALOG, "Catálogo", Icons.Filled.Search, Icons.Outlined.Search, "nav_catalog"),
      BottomNavTab(Routes.FAVORITES, "Favoritos", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "nav_favorites"),
      BottomNavTab(Routes.SELLER, "Vender", Icons.Filled.Storefront, Icons.Outlined.Storefront, "nav_seller"),
      BottomNavTab(Routes.PROFILE, "Conta", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile"),
    )
  }

  val showBottomBar = currentRoute in tabs.map { it.route }

  fun navigateTab(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 700.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = {
        SnackbarHost(hostState = snackbarHostState) { data ->
          Snackbar(
            snackbarData = data,
            containerColor = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
          )
        }
      },
      bottomBar = {
        if (showBottomBar && !useRail) {
          NavigationBar {
            tabs.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationBarItem(
                selected = selected,
                onClick = { navigateTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label, maxLines = 1) },
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (showBottomBar && useRail) {
          NavigationRail {
            tabs.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = Routes.HOME,
          modifier = Modifier.weight(1f),
        ) {
          composable(Routes.HOME) {
            HomeScreen(
              productsState = publicProductsState,
              storesState = activeStoresState,
              favoriteIds = favoriteIds,
              isAdmin = viewModel.isAdmin,
              onSearchSubmit = { query ->
                viewModel.updateSearchQuery(query)
                navigateTab(Routes.CATALOG)
              },
              onExploreCatalog = { navigateTab(Routes.CATALOG) },
              onSellClick = { navigateTab(Routes.SELLER) },
              onCategoryClick = { cat ->
                viewModel.selectCategory(cat)
                navigateTab(Routes.CATALOG)
              },
              onProductClick = { prod ->
                navController.navigate(Routes.productDetail(prod.id))
              },
              onToggleFavorite = { prod ->
                viewModel.toggleFavorite(prod, prod.id in favoriteIds)
              },
              onStoreClick = { store ->
                navController.navigate(Routes.storeProfile(store.id))
              },
              onOpenAdmin = {
                navController.navigate(Routes.ADMIN)
              },
              onOpenInfoPage = { page ->
                navController.navigate(Routes.info(page))
              },
            )
          }

          composable(Routes.CATALOG) {
            CatalogScreen(
              filteredState = filteredProductsState,
              filters = filterState,
              favoriteIds = favoriteIds,
              onQueryChange = viewModel::updateSearchQuery,
              onCategorySelect = viewModel::selectCategory,
              onPriceRangeApply = viewModel::updatePriceRange,
              onLocationApply = viewModel::updateLocationFilter,
              onSortSelect = viewModel::updateSortOption,
              onClearFilters = viewModel::clearFilters,
              onProductClick = { prod ->
                navController.navigate(Routes.productDetail(prod.id))
              },
              onToggleFavorite = { prod ->
                viewModel.toggleFavorite(prod, prod.id in favoriteIds)
              },
            )
          }

          composable(Routes.FAVORITES) {
            FavoritesScreen(
              favoritesState = favoritesState,
              productsState = publicProductsState,
              visitedStoresState = visitedStoresState,
              onProductClick = { prod ->
                navController.navigate(Routes.productDetail(prod.id))
              },
              onRemoveFavorite = { prod ->
                viewModel.toggleFavorite(prod, currentlyFavorite = true)
              },
              onOpenStore = { storeId ->
                navController.navigate(Routes.storeProfile(storeId))
              },
              onExploreCatalog = { navigateTab(Routes.CATALOG) },
            )
          }

          composable(Routes.SELLER) {
            val userProfile = (userProfileState as? UiState.Success)?.data
            SellerDashboardScreen(
              myStoreState = myStoreState,
              myProductsState = myProductsState,
              userProfile = userProfile,
              isBusy = isBusy,
              onSaveStore = viewModel::saveStore,
              onSaveProduct = viewModel::saveProduct,
              onToggleAvailability = viewModel::toggleProductAvailability,
              onDeleteProduct = viewModel::deleteProduct,
              onOpenStorePublic = { store ->
                navController.navigate(Routes.storeProfile(store.id))
              },
            )
          }

          composable(Routes.PROFILE) {
            BuyerProfileScreen(
              profileState = userProfileState,
              isBusy = isBusy,
              isAdmin = viewModel.isAdmin,
              onSaveProfile = { name, phone, wa, photo, type ->
                viewModel.saveUserProfile(name, phone, wa, photo, type)
              },
              onOpenAdmin = { navController.navigate(Routes.ADMIN) },
              onOpenSellerPanel = { navigateTab(Routes.SELLER) },
              onOpenInfoPage = { page -> navController.navigate(Routes.info(page)) },
              onSignOut = onSignOut,
            )
          }

          composable(
            route = Routes.PRODUCT_DETAIL,
            arguments = listOf(navArgument("productId") { type = NavType.StringType }),
          ) { entry ->
            val productId = entry.arguments?.getString("productId").orEmpty()
            val allProducts = (publicProductsState as? UiState.Success)?.data ?: emptyList()
            val myProducts = (myProductsState as? UiState.Success)?.data ?: emptyList()
            val product = (allProducts + myProducts).firstOrNull { it.id == productId }
            val stores = (activeStoresState as? UiState.Success)?.data ?: emptyList()
            val store = product?.let { p -> stores.firstOrNull { it.id == p.storeId } }
            val similar = if (product != null) {
              allProducts.filter { it.category == product.category && it.id != product.id }.take(6)
            } else emptyList()

            ProductDetailScreen(
              product = product,
              store = store,
              similarProducts = similar,
              isFavorite = productId in favoriteIds,
              favoriteIds = favoriteIds,
              onBack = { navController.popBackStack() },
              onViewed = viewModel::recordProductViewed,
              onToggleFavorite = { prod ->
                viewModel.toggleFavorite(prod, prod.id in favoriteIds)
              },
              onOpenStore = { storeId ->
                navController.navigate(Routes.storeProfile(storeId))
              },
              onProductClick = { prod ->
                navController.navigate(Routes.productDetail(prod.id))
              },
            )
          }

          composable(
            route = Routes.STORE_PROFILE,
            arguments = listOf(navArgument("storeId") { type = NavType.StringType }),
          ) { entry ->
            val storeId = entry.arguments?.getString("storeId").orEmpty()
            val stores = (activeStoresState as? UiState.Success)?.data ?: emptyList()
            val myStore = (myStoreState as? UiState.Success)?.data
            val store = (stores + listOfNotNull(myStore)).firstOrNull { it.id == storeId }
            val allProducts = (publicProductsState as? UiState.Success)?.data ?: emptyList()
            val storeProducts = allProducts.filter { it.storeId == storeId }

            StoreProfileScreen(
              store = store,
              storeProducts = storeProducts,
              favoriteIds = favoriteIds,
              onBack = { navController.popBackStack() },
              onRecordVisit = viewModel::recordStoreVisited,
              onProductClick = { prod ->
                navController.navigate(Routes.productDetail(prod.id))
              },
              onToggleFavorite = { prod ->
                viewModel.toggleFavorite(prod, prod.id in favoriteIds)
              },
            )
          }

          composable(Routes.ADMIN) {
            AdminDashboardScreen(
              isAdmin = viewModel.isAdmin,
              usersState = adminUsersState,
              storesState = adminStoresState,
              productsState = adminProductsState,
              isBusy = isBusy,
              onBack = { navController.popBackStack() },
              onSetProductStatus = viewModel::setProductStatusAdmin,
              onDeleteProduct = viewModel::deleteProduct,
              onSetStoreStatus = viewModel::setStoreStatusAdmin,
              onSetUserStatus = viewModel::setUserStatusAdmin,
              onSeedDemo = viewModel::seedDemoExamplesAdmin,
              onClearDemo = viewModel::clearDemoExamplesAdmin,
            )
          }

          composable(
            route = Routes.INFO,
            arguments = listOf(navArgument("pageType") { type = NavType.StringType }),
          ) { entry ->
            val pageType = entry.arguments?.getString("pageType").orEmpty()
            if (pageType !in listOf("about", "contact", "terms", "privacy")) {
              BackHandler { navigateTab(Routes.HOME) }
              NotFoundScreen(onGoHome = { navigateTab(Routes.HOME) })
            } else {
              InfoPageScreen(
                pageType = pageType,
                onBack = { navController.popBackStack() },
              )
            }
          }

          composable(Routes.NOT_FOUND) {
            NotFoundScreen(onGoHome = { navigateTab(Routes.HOME) })
          }
        }
      }
    }
  }
}
