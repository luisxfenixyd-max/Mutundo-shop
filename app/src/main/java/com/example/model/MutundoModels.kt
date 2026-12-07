package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object MutundoCategories {
  val all = listOf(
    "Calçados",
    "Roupas",
    "Telefones e eletrónicos",
    "Acessórios",
    "Beleza",
    "Casa e decoração",
    "Alimentação",
    "Serviços",
    "Outros",
  )
}

object AngolaLocations {
  val provinces = listOf(
    "Huíla",
    "Luanda",
    "Benguela",
    "Huambo",
    "Namibe",
    "Cunene",
    "Bié",
    "Malanje",
    "Cabinda",
    "Cuanza Sul",
  )

  val markets = listOf(
    "Praça do Mutundo",
    "Mercado da João de Almeida",
    "Mercado da Tundavala",
    "Mercado do Lubango Centro",
    "Mercado dos Congolenses",
    "Mercado do Kinaxixi",
    "Outro",
  )

  const val DEFAULT_PROVINCE = "Huíla"
  const val DEFAULT_MUNICIPALITY = "Lubango"
  const val DEFAULT_NEIGHBORHOOD = "Mutundo"
  const val DEFAULT_MARKET = "Praça do Mutundo"
}

enum class SortOption(val label: String) {
  RECENT("Mais recentes"),
  PRICE_ASC("Menor preço"),
  PRICE_DESC("Maior preço"),
}

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val uid: String = "",
  val name: String = "",
  val email: String = "",
  val phone: String = "",
  val whatsapp: String = "",
  val photoURL: String = "",
  val accountType: String = "buyer",
  val status: String = "active",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Store(
  @DocumentId val id: String = "",
  val ownerId: String = "",
  val storeName: String = "",
  val description: String = "",
  val logoURL: String = "",
  val phone: String = "",
  val whatsapp: String = "",
  val province: String = AngolaLocations.DEFAULT_PROVINCE,
  val municipality: String = AngolaLocations.DEFAULT_MUNICIPALITY,
  val neighborhood: String = AngolaLocations.DEFAULT_NEIGHBORHOOD,
  val market: String = AngolaLocations.DEFAULT_MARKET,
  val stallReference: String = "",
  val status: String = "active",
  val demoSample: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun formattedLocation(): String {
    val parts = listOf(market, municipality, province).filter { it.isNotBlank() }
    return parts.joinToString(", ")
  }
}

@Keep
@IgnoreExtraProperties
data class Product(
  @DocumentId val id: String = "",
  val sellerId: String = "",
  val storeId: String = "",
  val storeName: String = "",
  val sellerPhotoURL: String = "",
  val name: String = "",
  val description: String = "",
  val category: String = MutundoCategories.all.first(),
  val price: Long = 0L,
  val condition: String = "new",
  val quantity: Long = 1L,
  val images: List<String> = emptyList(),
  val province: String = AngolaLocations.DEFAULT_PROVINCE,
  val municipality: String = AngolaLocations.DEFAULT_MUNICIPALITY,
  val neighborhood: String = AngolaLocations.DEFAULT_NEIGHBORHOOD,
  val market: String = AngolaLocations.DEFAULT_MARKET,
  val stallReference: String = "",
  val location: String = "Praça do Mutundo, Lubango, Huíla",
  val whatsapp: String = "",
  val status: String = "available",
  val demoSample: Boolean = false,
  val views: Long = 0L,
  val favoritesCount: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val conditionLabel: String
    get() = if (condition == "used") "Usado" else "Novo"

  val isAvailable: Boolean
    get() = status == "available" && quantity > 0
}

@Keep
@IgnoreExtraProperties
data class Favorite(
  @DocumentId val id: String = "",
  val userId: String = "",
  val productId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VisitedStore(
  @DocumentId val id: String = "",
  val storeId: String = "",
  val storeName: String = "",
  val logoURL: String = "",
  val location: String = "",
  @ServerTimestamp val visitedAt: Timestamp? = null,
)
