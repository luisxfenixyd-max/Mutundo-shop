package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AngolaLocations
import com.example.model.Favorite
import com.example.model.Product
import com.example.model.Store
import com.example.model.UserProfile
import com.example.model.VisitedStore
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MarketplaceRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("É necessário iniciar sessão com Google primeiro.")
  }

  private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, uid: String): Flow<T> =
    catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val exceptionToLog = firestoreError ?: (error as? Exception)
      if (exceptionToLog != null && auth.currentUser?.uid == uid) {
        handleFirestoreError(exceptionToLog, op, path)
      }
      throw error
    }

  // --- USER PROFILE ---

  fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
    val path = "users/$uid"
    emitAll(
      db.collection("users").document(uid)
        .snapshots()
        .map { snap ->
          snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .logFirestoreErrors(OperationType.GET, path, uid)
    )
  }

  suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
    val path = "users/${user.uid}"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid)
      val snap = docRef.get().await()
      if (!snap.exists()) {
        val displayName = (user.displayName?.trim().takeIf { !it.isNullOrBlank() } ?: "Utilizador Mutundo").take(80)
        val email = (user.email?.trim().takeIf { !it.isNullOrBlank() } ?: "$uid@mutundoshop.ao").take(120)
        val photo = user.photoUrl?.toString()?.takeIf { it.length <= 200000 }
        val payload = mapOf(
          "uid" to uid,
          "name" to displayName,
          "email" to email,
          "photoURL" to photo,
          "accountType" to "buyer",
          "status" to "active",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null } as Map<String, Any>
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateUserProfile(
    name: String,
    phone: String,
    whatsapp: String,
    photoURL: String?,
    accountType: String,
  ): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      path = "users/$uid"
      val trimmedName = name.trim()
      require(trimmedName.length in 2..80) { "O nome deve ter entre 2 e 80 caracteres." }
      require(accountType == "buyer" || accountType == "seller") { "Tipo de conta inválido." }

      val updates = mutableMapOf<String, Any>(
        "name" to trimmedName,
        "accountType" to accountType,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      phone.trim().take(30).let { updates["phone"] = it }
      whatsapp.trim().take(30).let { updates["whatsapp"] = it }
      if (!photoURL.isNullOrBlank() && photoURL.length <= 200000) {
        updates["photoURL"] = photoURL
      }
      db.collection("users").document(uid).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // --- STORES ---

  fun observeActiveStores(): Flow<List<Store>> = flow {
    val uid = requireUserId()
    val path = "stores"
    emitAll(
      db.collection("stores")
        .whereEqualTo("status", "active")
        .snapshots()
        .map { snap ->
          snap.toObjects(Store::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logFirestoreErrors(OperationType.LIST, path, uid)
    )
  }

  fun observeMyStore(uid: String): Flow<Store?> = flow {
    val path = "stores"
    emitAll(
      db.collection("stores")
        .whereEqualTo("ownerId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(Store::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .firstOrNull()
        }
        .logFirestoreErrors(OperationType.LIST, path, uid)
    )
  }

  suspend fun saveStore(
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
  ): Result<String> {
    var path = "stores"
    return try {
      val uid = requireUserId()
      val cleanName = storeName.trim()
      val cleanDesc = description.trim()
      val cleanPhone = phone.trim()
      val cleanWa = whatsapp.trim()
      require(cleanName.length in 2..80) { "O nome da loja deve ter entre 2 e 80 caracteres." }
      require(cleanDesc.length in 5..600) { "A descrição da loja deve ter entre 5 e 600 caracteres." }
      require(cleanPhone.length in 6..30) { "Indica um número de telefone válido." }
      require(cleanWa.length in 6..30) { "Indica um número de WhatsApp válido." }

      val docRef = if (existingStoreId.isNullOrBlank()) {
        db.collection("stores").document()
      } else {
        db.collection("stores").document(existingStoreId)
      }
      path = docRef.path

      if (existingStoreId.isNullOrBlank()) {
        val payload = mapOf(
          "ownerId" to uid,
          "storeName" to cleanName,
          "description" to cleanDesc,
          "logoURL" to logoURL?.takeIf { it.isNotBlank() && it.length <= 200000 },
          "phone" to cleanPhone,
          "whatsapp" to cleanWa,
          "province" to province.trim().ifBlank { AngolaLocations.DEFAULT_PROVINCE }.take(60),
          "municipality" to municipality.trim().ifBlank { AngolaLocations.DEFAULT_MUNICIPALITY }.take(60),
          "neighborhood" to neighborhood.trim().ifBlank { AngolaLocations.DEFAULT_NEIGHBORHOOD }.take(80),
          "market" to market.trim().ifBlank { AngolaLocations.DEFAULT_MARKET }.take(80),
          "stallReference" to stallReference.trim().takeIf { it.isNotBlank() }?.take(80),
          "status" to "active",
          "demoSample" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null } as Map<String, Any>
        docRef.set(payload).await()

        // Activate seller mode on user profile
        db.collection("users").document(uid).update(
          mapOf("accountType" to "seller", "updatedAt" to FieldValue.serverTimestamp())
        ).await()
      } else {
        val updates = mutableMapOf<String, Any>(
          "storeName" to cleanName,
          "description" to cleanDesc,
          "phone" to cleanPhone,
          "whatsapp" to cleanWa,
          "province" to province.trim().ifBlank { AngolaLocations.DEFAULT_PROVINCE }.take(60),
          "municipality" to municipality.trim().ifBlank { AngolaLocations.DEFAULT_MUNICIPALITY }.take(60),
          "neighborhood" to neighborhood.trim().ifBlank { AngolaLocations.DEFAULT_NEIGHBORHOOD }.take(80),
          "market" to market.trim().ifBlank { AngolaLocations.DEFAULT_MARKET }.take(80),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!logoURL.isNullOrBlank() && logoURL.length <= 200000) {
          updates["logoURL"] = logoURL
        }
        stallReference.trim().take(80).let { if (it.isNotBlank()) updates["stallReference"] = it }
        docRef.update(updates).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  // --- PRODUCTS ---

  fun observePublicProducts(): Flow<List<Product>> = flow {
    val uid = requireUserId()
    val path = "products"
    emitAll(
      db.collection("products")
        .whereIn("status", listOf("available", "sold_out"))
        .snapshots()
        .map { snap ->
          snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logFirestoreErrors(OperationType.LIST, path, uid)
    )
  }

  fun observeMyProducts(uid: String): Flow<List<Product>> = flow {
    val path = "products"
    emitAll(
      db.collection("products")
        .whereEqualTo("sellerId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logFirestoreErrors(OperationType.LIST, path, uid)
    )
  }

  suspend fun saveProduct(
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
  ): Result<String> {
    var path = "products"
    return try {
      val uid = requireUserId()
      val cleanName = name.trim()
      val cleanDesc = description.trim()
      val cleanImages = images.filter { it.isNotBlank() && it.length <= 220000 }.take(4)
      require(cleanName.length in 2..100) { "O nome do produto deve ter entre 2 e 100 caracteres." }
      require(cleanDesc.length in 5..1200) { "A descrição deve ter entre 5 e 1200 caracteres." }
      require(price in 0..500_000_000L) { "Indica um preço válido em Kz." }
      require(quantity in 0..100_000L) { "Quantidade inválida." }
      require(cleanImages.isNotEmpty()) { "Adiciona pelo menos 1 fotografia do produto." }
      val cleanWa = whatsapp.trim().ifBlank { store.whatsapp }
      require(cleanWa.length in 6..30) { "Indica um número de WhatsApp válido." }

      val cleanProv = province.trim().ifBlank { store.province }.take(60)
      val cleanMun = municipality.trim().ifBlank { store.municipality }.take(60)
      val cleanNeigh = neighborhood.trim().ifBlank { store.neighborhood }.take(80)
      val cleanMarket = market.trim().ifBlank { store.market }.take(80)
      val cleanStall = stallReference.trim().ifBlank { store.stallReference }.take(80)
      val formattedLocation = listOf(cleanMarket, cleanMun, cleanProv).filter { it.isNotBlank() }.joinToString(", ").take(200)
      val normalizedStatus = if (quantity <= 0L) "sold_out" else if (status == "sold_out") "sold_out" else "available"

      val docRef = if (existingProductId.isNullOrBlank()) {
        db.collection("products").document()
      } else {
        db.collection("products").document(existingProductId)
      }
      path = docRef.path

      if (existingProductId.isNullOrBlank()) {
        val payload = mapOf(
          "sellerId" to uid,
          "storeId" to store.id,
          "storeName" to store.storeName.take(80),
          "sellerPhotoURL" to sellerPhotoURL?.takeIf { it.isNotBlank() && it.length <= 200000 },
          "name" to cleanName,
          "description" to cleanDesc,
          "category" to category,
          "price" to price,
          "condition" to if (condition == "used") "used" else "new",
          "quantity" to quantity,
          "images" to cleanImages,
          "province" to cleanProv,
          "municipality" to cleanMun,
          "neighborhood" to cleanNeigh.takeIf { it.isNotBlank() },
          "market" to cleanMarket,
          "stallReference" to cleanStall.takeIf { it.isNotBlank() },
          "location" to formattedLocation,
          "whatsapp" to cleanWa.take(30),
          "status" to normalizedStatus,
          "demoSample" to false,
          "views" to 0L,
          "favoritesCount" to 0L,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null } as Map<String, Any>
        docRef.set(payload).await()
      } else {
        val updates = mutableMapOf<String, Any>(
          "storeName" to store.storeName.take(80),
          "name" to cleanName,
          "description" to cleanDesc,
          "category" to category,
          "price" to price,
          "condition" to if (condition == "used") "used" else "new",
          "quantity" to quantity,
          "images" to cleanImages,
          "province" to cleanProv,
          "municipality" to cleanMun,
          "market" to cleanMarket,
          "location" to formattedLocation,
          "whatsapp" to cleanWa.take(30),
          "status" to normalizedStatus,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!sellerPhotoURL.isNullOrBlank() && sellerPhotoURL.length <= 200000) {
          updates["sellerPhotoURL"] = sellerPhotoURL
        }
        if (cleanNeigh.isNotBlank()) updates["neighborhood"] = cleanNeigh
        if (cleanStall.isNotBlank()) updates["stallReference"] = cleanStall
        docRef.update(updates).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun toggleProductAvailability(product: Product): Result<Unit> {
    val path = "products/${product.id}"
    return try {
      requireUserId()
      val nextStatus = if (product.status == "available") "sold_out" else "available"
      db.collection("products").document(product.id).update(
        mapOf(
          "status" to nextStatus,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteProduct(productId: String): Result<Unit> {
    val path = "products/$productId"
    return try {
      requireUserId()
      require(productId.isNotBlank())
      db.collection("products").document(productId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun incrementProductView(productId: String) {
    val path = "products/$productId"
    try {
      requireUserId()
      db.collection("products").document(productId)
        .update("views", FieldValue.increment(1L))
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
    }
  }

  // --- FAVORITES & VISITED STORES ---

  fun observeFavorites(uid: String): Flow<List<Favorite>> = flow {
    val path = "favorites"
    emitAll(
      db.collection("favorites")
        .whereEqualTo("userId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(Favorite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .logFirestoreErrors(OperationType.LIST, path, uid)
    )
  }

  suspend fun toggleFavorite(product: Product, currentlyFavorite: Boolean): Result<Unit> {
    var path = "favorites"
    return try {
      val uid = requireUserId()
      val favId = "${uid}_${product.id}"
      val favRef = db.collection("favorites").document(favId)
      val prodRef = db.collection("products").document(product.id)
      path = favRef.path
      if (currentlyFavorite) {
        favRef.delete().await()
        if (product.favoritesCount > 0L) {
          try {
            prodRef.update("favoritesCount", FieldValue.increment(-1L)).await()
          } catch (_: Exception) { /* Non-fatal counter sync */ }
        }
      } else {
        val payload = mapOf(
          "userId" to uid,
          "productId" to product.id,
          "createdAt" to FieldValue.serverTimestamp(),
        )
        favRef.set(payload).await()
        try {
          prodRef.update("favoritesCount", FieldValue.increment(1L)).await()
        } catch (_: Exception) { /* Non-fatal counter sync */ }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  fun observeVisitedStores(uid: String): Flow<List<VisitedStore>> = flow {
    val path = "users/$uid/visitedStores"
    emitAll(
      db.collection("users").document(uid).collection("visitedStores")
        .snapshots()
        .map { snap ->
          snap.toObjects(VisitedStore::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.visitedAt?.seconds ?: 0L }
        }
        .logFirestoreErrors(OperationType.LIST, path, uid)
    )
  }

  suspend fun recordVisitedStore(store: Store) {
    val uid = auth.currentUser?.uid ?: return
    if (store.id.isBlank()) return
    val path = "users/$uid/visitedStores/${store.id}"
    try {
      val payload = mapOf(
        "storeId" to store.id,
        "storeName" to store.storeName.take(80),
        "logoURL" to store.logoURL.takeIf { it.isNotBlank() && it.length <= 200000 },
        "location" to store.formattedLocation().ifBlank { "Praça do Mutundo, Lubango, Huíla" }.take(200),
        "visitedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null } as Map<String, Any>
      db.collection("users").document(uid).collection("visitedStores").document(store.id)
        .set(payload).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
    }
  }

  // --- ADMIN OPERATIONS (Guarded by Firestore rules isAdmin()) ---

  fun observeAllUsersAdmin(uid: String): Flow<List<UserProfile>> = flow {
    val path = "users"
    emitAll(
      db.collection("users")
        .snapshots()
        .map { snap ->
          snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .logFirestoreErrors(OperationType.LIST, path, uid)
    )
  }

  fun observeAllStoresAdmin(uid: String): Flow<List<Store>> = flow {
    val path = "stores"
    emitAll(
      db.collection("stores")
        .snapshots()
        .map { snap ->
          snap.toObjects(Store::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .logFirestoreErrors(OperationType.LIST, path, uid)
    )
  }

  fun observeAllProductsAdmin(uid: String): Flow<List<Product>> = flow {
    val path = "products"
    emitAll(
      db.collection("products")
        .snapshots()
        .map { snap ->
          snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .logFirestoreErrors(OperationType.LIST, path, uid)
    )
  }

  suspend fun updateProductStatusAdmin(productId: String, newStatus: String): Result<Unit> {
    val path = "products/$productId"
    return try {
      requireUserId()
      db.collection("products").document(productId).update(
        mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateStoreStatusAdmin(storeId: String, newStatus: String): Result<Unit> {
    val path = "stores/$storeId"
    return try {
      requireUserId()
      db.collection("stores").document(storeId).update(
        mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateUserStatusAdmin(targetUserId: String, newStatus: String): Result<Unit> {
    val path = "users/$targetUserId"
    return try {
      requireUserId()
      db.collection("users").document(targetUserId).update(
        mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun seedDemoExamplesAdmin(): Result<Unit> {
    return try {
      val uid = requireUserId()
      val demoStoreId = "demo_store_mutundo_1"
      val demoStore = mapOf(
        "ownerId" to uid,
        "storeName" to "Banca Mutundo Exemplo",
        "description" to "Loja de demonstração da Praça do Mutundo para ilustrar calçados, telemóveis e acessórios.",
        "logoURL" to "drawable:img_mutundo_hero",
        "phone" to "923000111",
        "whatsapp" to "923000111",
        "province" to "Huíla",
        "municipality" to "Lubango",
        "neighborhood" to "Mutundo",
        "market" to "Praça do Mutundo",
        "stallReference" to "Banca Demo 01",
        "status" to "active",
        "demoSample" to true,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      db.collection("stores").document(demoStoreId).set(demoStore).await()

      val samples = listOf(
        "demo_prod_shoes" to mapOf(
          "sellerId" to uid,
          "storeId" to demoStoreId,
          "storeName" to "Banca Mutundo Exemplo",
          "name" to "Ténis Desportivos Verdes (Exemplo)",
          "description" to "Exemplo de demonstração: Ténis leves e resistentes disponíveis em vários números na Praça do Mutundo.",
          "category" to "Calçados",
          "price" to 19500L,
          "condition" to "new",
          "quantity" to 8L,
          "images" to listOf("drawable:img_demo_shoes"),
          "province" to "Huíla",
          "municipality" to "Lubango",
          "neighborhood" to "Mutundo",
          "market" to "Praça do Mutundo",
          "stallReference" to "Banca Demo 01",
          "location" to "Praça do Mutundo, Lubango, Huíla",
          "whatsapp" to "923000111",
          "status" to "available",
          "demoSample" to true,
          "views" to 0L,
          "favoritesCount" to 0L,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
        "demo_prod_phone" to mapOf(
          "sellerId" to uid,
          "storeId" to demoStoreId,
          "storeName" to "Banca Mutundo Exemplo",
          "name" to "Smartphone 128GB (Exemplo)",
          "description" to "Exemplo de demonstração: Telemóvel em excelente estado, desbloqueado para todas as redes angolanas.",
          "category" to "Telefones e eletrónicos",
          "price" to 145000L,
          "condition" to "new",
          "quantity" to 3L,
          "images" to listOf("drawable:img_demo_phone"),
          "province" to "Huíla",
          "municipality" to "Lubango",
          "neighborhood" to "Mutundo",
          "market" to "Praça do Mutundo",
          "stallReference" to "Banca Demo 01",
          "location" to "Praça do Mutundo, Lubango, Huíla",
          "whatsapp" to "923000111",
          "status" to "available",
          "demoSample" to true,
          "views" to 0L,
          "favoritesCount" to 0L,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      for ((docId, data) in samples) {
        db.collection("products").document(docId).set(data).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "products/demo")
      Result.failure(e)
    }
  }

  suspend fun clearDemoExamplesAdmin(): Result<Int> {
    return try {
      requireUserId()
      var deleted = 0
      val prodSnap = db.collection("products").whereEqualTo("demoSample", true).get().await()
      for (doc in prodSnap.documents) {
        doc.reference.delete().await()
        deleted++
      }
      val storeSnap = db.collection("stores").whereEqualTo("demoSample", true).get().await()
      for (doc in storeSnap.documents) {
        doc.reference.delete().await()
        deleted++
      }
      Result.success(deleted)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "products/demo")
      Result.failure(e)
    }
  }
}
