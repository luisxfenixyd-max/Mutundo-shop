package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Favorite
import com.example.model.Product
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VisitedStore
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.MutundoImage
import com.example.util.AngolaUtils
import kotlinx.coroutines.launch

@Composable
fun FavoritesScreen(
  favoritesState: UiState<List<Favorite>>,
  productsState: UiState<List<Product>>,
  visitedStoresState: UiState<List<VisitedStore>>,
  onProductClick: (Product) -> Unit,
  onRemoveFavorite: (Product) -> Unit,
  onOpenStore: (String) -> Unit,
  onExploreCatalog: () -> Unit,
) {
  val context = LocalContext.current
  var selectedTab by remember { mutableIntStateOf(0) }

  Column(modifier = Modifier.fillMaxSize()) {
    TabRow(selectedTabIndex = selectedTab) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = { Text("Produtos guardados") },
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = { Text("Lojas visitadas") },
      )
    }

    if (selectedTab == 0) {
      when (favoritesState) {
        is UiState.Loading -> LoadingStateView()
        is UiState.Error -> EmptyStateView("Erro", favoritesState.message)
        is UiState.Success -> {
          val favIds = favoritesState.data.map { it.productId }.toSet()
          val allProducts = (productsState as? UiState.Success)?.data ?: emptyList()
          val favProducts = allProducts.filter { it.id in favIds }
          if (favProducts.isEmpty()) {
            EmptyStateView(
              title = "Sem favoritos guardados",
              subtitle = "Toca no coração dos produtos que gostares para os encontrares rapidamente aqui.",
              actionLabel = "Explorar catálogo",
              onAction = onExploreCatalog,
            )
          } else {
            LazyColumn(
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(favProducts, key = { it.id }) { product ->
                Card(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onProductClick(product) }
                    .testTag("fav_item_${product.id}"),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    MutundoImage(
                      source = product.images.firstOrNull(),
                      contentDescription = product.name,
                      modifier = Modifier
                        .size(72.dp)
                        .clip(MaterialTheme.shapes.small),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(product.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                      Text(
                        AngolaUtils.formatKz(product.price),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                      )
                      Text(
                        product.storeName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    IconButton(
                      onClick = { AngolaUtils.openWhatsApp(context, product.whatsapp, product.name) },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(
                        Icons.Filled.Chat,
                        contentDescription = "WhatsApp",
                        tint = MaterialTheme.colorScheme.primary,
                      )
                    }
                    IconButton(
                      onClick = { onRemoveFavorite(product) },
                      modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("remove_fav_${product.id}"),
                    ) {
                      Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Remover dos favoritos",
                        tint = MaterialTheme.colorScheme.error,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    } else {
      when (visitedStoresState) {
        is UiState.Loading -> LoadingStateView()
        is UiState.Error -> EmptyStateView("Erro", visitedStoresState.message)
        is UiState.Success -> {
          if (visitedStoresState.data.isEmpty()) {
            EmptyStateView(
              title = "Nenhuma loja visitada",
              subtitle = "Quando visitares lojas do Mutundo Shop, elas aparecem aqui.",
              actionLabel = "Explorar catálogo",
              onAction = onExploreCatalog,
            )
          } else {
            LazyColumn(
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(visitedStoresState.data, key = { it.storeId }) { store ->
                Card(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenStore(store.storeId) },
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Box(
                      modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                      contentAlignment = Alignment.Center,
                    ) {
                      if (store.logoURL.isNotBlank()) {
                        MutundoImage(
                          source = store.logoURL,
                          contentDescription = store.storeName,
                          modifier = Modifier.fillMaxSize(),
                        )
                      } else {
                        Icon(Icons.Filled.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                      }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(store.storeName, style = MaterialTheme.typography.titleSmall)
                      Text(
                        store.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun BuyerProfileScreen(
  profileState: UiState<UserProfile?>,
  isBusy: Boolean,
  isAdmin: Boolean,
  onSaveProfile: (name: String, phone: String, whatsapp: String, photoUrl: String?, accountType: String) -> Unit,
  onOpenAdmin: () -> Unit,
  onOpenSellerPanel: () -> Unit,
  onOpenInfoPage: (String) -> Unit,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val profile = (profileState as? UiState.Success)?.data

  var name by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var whatsapp by remember { mutableStateOf("") }
  var photoURL by remember { mutableStateOf<String?>(null) }
  var accountType by remember { mutableStateOf("buyer") }

  LaunchedEffect(profile?.uid, profile?.updatedAt) {
    if (profile != null) {
      name = profile.name
      phone = profile.phone
      whatsapp = profile.whatsapp
      photoURL = profile.photoURL.takeIf { it.isNotBlank() }
      accountType = profile.accountType
    }
  }

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val compressed = AngolaUtils.compressUriToDataUri(context, uri, maxDimension = 320, jpegQuality = 60)
        if (compressed != null) photoURL = compressed
      }
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text("Minha Conta", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    }

    if (profile?.status == "suspended") {
      item {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
          Text(
            text = "A tua conta está suspensa pela administração. Contacta o suporte do Mutundo Shop.",
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(14.dp),
          )
        }
      }
    }

    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .clickable {
                  photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
              contentAlignment = Alignment.Center,
            ) {
              if (!photoURL.isNullOrBlank()) {
                MutundoImage(
                  source = photoURL,
                  contentDescription = "Foto de perfil",
                  modifier = Modifier.fillMaxSize(),
                )
              } else {
                Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(34.dp))
              }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(profile?.email ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              TextButton(
                onClick = {
                  photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.testTag("profile_pick_photo"),
              ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Alterar fotografia")
              }
            }
          }

          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nome completo") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
          )

          OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Telefone (ex: 923 000 000)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("profile_phone_input"),
          )

          OutlinedTextField(
            value = whatsapp,
            onValueChange = { whatsapp = it },
            label = { Text("WhatsApp (+244)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("profile_whatsapp_input"),
          )

          Text("Tipo de conta", style = MaterialTheme.typography.titleSmall)
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
              selected = accountType == "buyer",
              onClick = { accountType = "buyer" },
              label = { Text("Comprador") },
            )
            FilterChip(
              selected = accountType == "seller",
              onClick = { accountType = "seller" },
              label = { Text("Vendedor") },
            )
          }

          Button(
            onClick = { onSaveProfile(name, phone, whatsapp, photoURL, accountType) },
            enabled = !isBusy && name.trim().length >= 2,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("profile_save_button"),
          ) {
            Text(if (isBusy) "A guardar…" else "Guardar alterações")
          }
        }
      }
    }

    item {
      OutlinedButton(
        onClick = onOpenSellerPanel,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("profile_open_seller_button"),
      ) {
        Icon(Icons.Filled.Storefront, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Ir para Painel do Vendedor")
      }
    }

    if (isAdmin) {
      item {
        Button(
          onClick = onOpenAdmin,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("profile_open_admin_button"),
        ) {
          Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Painel de Administração")
        }
      }
    }

    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
          TextButton(onClick = { onOpenInfoPage("about") }, modifier = Modifier.fillMaxWidth()) {
            Text("Sobre Nós", modifier = Modifier.fillMaxWidth())
          }
          TextButton(onClick = { onOpenInfoPage("contact") }, modifier = Modifier.fillMaxWidth()) {
            Text("Contacto e Suporte", modifier = Modifier.fillMaxWidth())
          }
          TextButton(onClick = { onOpenInfoPage("terms") }, modifier = Modifier.fillMaxWidth()) {
            Text("Termos e Condições", modifier = Modifier.fillMaxWidth())
          }
          TextButton(onClick = { onOpenInfoPage("privacy") }, modifier = Modifier.fillMaxWidth()) {
            Text("Política de Privacidade", modifier = Modifier.fillMaxWidth())
          }
        }
      }
    }

    item {
      OutlinedButton(
        onClick = onSignOut,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("profile_sign_out_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Terminar sessão")
      }
    }
  }
}
