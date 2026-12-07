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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.AngolaLocations
import com.example.model.MutundoCategories
import com.example.model.Product
import com.example.model.Store
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.MutundoImage
import com.example.util.AngolaUtils
import kotlinx.coroutines.launch

@Composable
fun SellerDashboardScreen(
  myStoreState: UiState<Store?>,
  myProductsState: UiState<List<Product>>,
  userProfile: UserProfile?,
  isBusy: Boolean,
  onSaveStore: (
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
    onDone: () -> Unit,
  ) -> Unit,
  onSaveProduct: (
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
    status: String,
    onDone: () -> Unit,
  ) -> Unit,
  onToggleAvailability: (Product) -> Unit,
  onDeleteProduct: (String) -> Unit,
  onOpenStorePublic: (Store) -> Unit,
) {
  var showStoreForm by remember { mutableStateOf(false) }
  var editingProduct by remember { mutableStateOf<Product?>(null) }
  var showProductForm by remember { mutableStateOf(false) }
  var deleteTarget by remember { mutableStateOf<Product?>(null) }

  when (myStoreState) {
    is UiState.Loading -> LoadingStateView("A carregar painel do vendedor…")
    is UiState.Error -> ErrorStateView(myStoreState.message)
    is UiState.Success -> {
      val store = myStoreState.data
      if (store == null || showStoreForm) {
        StoreFormView(
          existingStore = store,
          defaultPhone = userProfile?.phone.orEmpty(),
          defaultWhatsapp = userProfile?.whatsapp.orEmpty(),
          isBusy = isBusy,
          onCancel = if (store != null) { { showStoreForm = false } } else null,
          onSave = { name, desc, logo, phone, wa, prov, mun, neigh, market, stall ->
            onSaveStore(
              store?.id, name, desc, logo, phone, wa, prov, mun, neigh, market, stall
            ) { showStoreForm = false }
          },
        )
        return
      }

      if (showProductForm) {
        ProductFormView(
          existingProduct = editingProduct,
          store = store,
          sellerPhotoURL = userProfile?.photoURL,
          isBusy = isBusy,
          onCancel = {
            showProductForm = false
            editingProduct = null
          },
          onSave = { name, desc, cat, price, cond, qty, imgs, prov, mun, neigh, market, stall, wa, status ->
            onSaveProduct(
              editingProduct?.id, store, userProfile?.photoURL,
              name, desc, cat, price, cond, qty, imgs, prov, mun, neigh, market, stall, wa, status,
            ) {
              showProductForm = false
              editingProduct = null
            }
          },
        )
        return
      }

      val myProducts = (myProductsState as? UiState.Success)?.data ?: emptyList()
      val totalViews = myProducts.sumOf { it.views }
      val totalFavs = myProducts.sumOf { it.favoritesCount }
      val availableCount = myProducts.count { it.status == "available" }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Store header
        item {
          Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  if (store.logoURL.isNotBlank()) {
                    MutundoImage(source = store.logoURL, contentDescription = store.storeName, modifier = Modifier.fillMaxSize())
                  } else {
                    Icon(Icons.Filled.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(store.storeName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                  Text(store.formattedLocation(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                  onClick = { showStoreForm = true },
                  modifier = Modifier.weight(1f).testTag("seller_edit_store_button"),
                ) {
                  Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Editar loja")
                }
                OutlinedButton(
                  onClick = { onOpenStorePublic(store) },
                  modifier = Modifier.weight(1f).testTag("seller_view_store_button"),
                ) {
                  Text("Ver página pública")
                }
              }
            }
          }
        }

        // Summary Stats
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SellerStatCard("Anúncios", "${myProducts.size}", Modifier.weight(1f))
            SellerStatCard("Disponíveis", "$availableCount", Modifier.weight(1f))
            SellerStatCard("Visitas", "$totalViews", Modifier.weight(1f))
            SellerStatCard("Favoritos", "$totalFavs", Modifier.weight(1f))
          }
        }

        // Publish CTA
        item {
          Button(
            onClick = {
              editingProduct = null
              showProductForm = true
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("seller_new_product_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Publicar novo produto", style = MaterialTheme.typography.titleMedium)
          }
        }

        item {
          Text("Os meus produtos", style = MaterialTheme.typography.titleLarge)
        }

        if (myProducts.isEmpty()) {
          item {
            EmptyStateView(
              title = "Ainda não publicaste produtos",
              subtitle = "Adiciona fotos reais, preço em Kz e o teu WhatsApp para começar a vender.",
            )
          }
        } else {
          items(myProducts, key = { it.id }) { prod ->
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  MutundoImage(
                    source = prod.images.firstOrNull(),
                    contentDescription = prod.name,
                    modifier = Modifier
                      .size(72.dp)
                      .clip(MaterialTheme.shapes.small),
                  )
                  Spacer(Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(prod.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text(
                      AngolaUtils.formatKz(prod.price),
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      Surface(
                        color = when (prod.status) {
                          "available" -> MaterialTheme.colorScheme.primaryContainer
                          "suspended" -> MaterialTheme.colorScheme.errorContainer
                          else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(6.dp),
                      ) {
                        Text(
                          text = when (prod.status) {
                            "available" -> "Disponível"
                            "suspended" -> "Suspenso"
                            else -> "Esgotado"
                          },
                          style = MaterialTheme.typography.labelSmall,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                      }
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("${prod.views}", style = MaterialTheme.typography.labelSmall)
                      }
                    }
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  if (prod.status != "suspended") {
                    OutlinedButton(
                      onClick = { onToggleAvailability(prod) },
                      modifier = Modifier.weight(1f).testTag("seller_toggle_${prod.id}"),
                    ) {
                      Text(if (prod.status == "available") "Marcar esgotado" else "Marcar disponível")
                    }
                  }
                  OutlinedButton(
                    onClick = {
                      editingProduct = prod
                      showProductForm = true
                    },
                    modifier = Modifier.testTag("seller_edit_${prod.id}"),
                  ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar", modifier = Modifier.size(16.dp))
                  }
                  IconButton(
                    onClick = { deleteTarget = prod },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("seller_delete_${prod.id}"),
                  ) {
                    Icon(Icons.Filled.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  deleteTarget?.let { target ->
    ConfirmActionDialog(
      title = "Eliminar produto?",
      message = "Tens a certeza que queres eliminar \"${target.name}\"? Esta ação não pode ser anulada.",
      confirmLabel = "Eliminar",
      onConfirm = {
        onDeleteProduct(target.id)
        deleteTarget = null
      },
      onDismiss = { deleteTarget = null },
    )
  }
}

@Composable
private fun SellerStatCard(label: String, value: String, modifier: Modifier = Modifier) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 10.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StoreFormView(
  existingStore: Store?,
  defaultPhone: String,
  defaultWhatsapp: String,
  isBusy: Boolean,
  onCancel: (() -> Unit)?,
  onSave: (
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
  ) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var storeName by remember { mutableStateOf(existingStore?.storeName ?: "") }
  var description by remember { mutableStateOf(existingStore?.description ?: "") }
  var logoURL by remember { mutableStateOf(existingStore?.logoURL?.takeIf { it.isNotBlank() }) }
  var phone by remember { mutableStateOf(existingStore?.phone ?: defaultPhone) }
  var whatsapp by remember { mutableStateOf(existingStore?.whatsapp ?: defaultWhatsapp) }
  var province by remember { mutableStateOf(existingStore?.province ?: AngolaLocations.DEFAULT_PROVINCE) }
  var municipality by remember { mutableStateOf(existingStore?.municipality ?: AngolaLocations.DEFAULT_MUNICIPALITY) }
  var neighborhood by remember { mutableStateOf(existingStore?.neighborhood ?: AngolaLocations.DEFAULT_NEIGHBORHOOD) }
  var market by remember { mutableStateOf(existingStore?.market ?: AngolaLocations.DEFAULT_MARKET) }
  var stallReference by remember { mutableStateOf(existingStore?.stallReference ?: "") }
  var provExpanded by remember { mutableStateOf(false) }

  val logoPicker = rememberLauncherForActivityResult(
    ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      scope.launch {
        AngolaUtils.compressUriToDataUri(context, uri, maxDimension = 360, jpegQuality = 60)?.let {
          logoURL = it
        }
      }
    }
  }

  val isValid = storeName.trim().length >= 2 && description.trim().length >= 5 && phone.trim().length >= 6 && whatsapp.trim().length >= 6

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (existingStore == null) "Criar a minha loja" else "Editar loja",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
        if (onCancel != null) {
          TextButton(onClick = onCancel) { Text("Cancelar") }
        }
      }
    }

    item {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
          contentAlignment = Alignment.Center,
        ) {
          if (!logoURL.isNullOrBlank()) {
            MutundoImage(source = logoURL, contentDescription = "Logótipo da loja", modifier = Modifier.fillMaxSize())
          } else {
            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          }
        }
        Spacer(Modifier.width(12.dp))
        OutlinedButton(
          onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
          modifier = Modifier.testTag("store_pick_logo_button"),
        ) {
          Text("Escolher logótipo ou foto")
        }
      }
    }

    item {
      OutlinedTextField(
        value = storeName,
        onValueChange = { storeName = it },
        label = { Text("Nome da loja *") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("store_name_input"),
      )
    }
    item {
      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text("Descrição da loja *") },
        minLines = 3,
        modifier = Modifier.fillMaxWidth().testTag("store_desc_input"),
      )
    }
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("Telefone *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("store_phone_input"),
        )
        OutlinedTextField(
          value = whatsapp,
          onValueChange = { whatsapp = it },
          label = { Text("WhatsApp *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("store_whatsapp_input"),
        )
      }
    }
    item {
      ExposedDropdownMenuBox(expanded = provExpanded, onExpandedChange = { provExpanded = it }) {
        OutlinedTextField(
          value = province,
          onValueChange = {},
          readOnly = true,
          label = { Text("Província") },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = provExpanded) },
          modifier = Modifier.fillMaxWidth().menuAnchor(),
        )
        ExposedDropdownMenu(expanded = provExpanded, onDismissRequest = { provExpanded = false }) {
          AngolaLocations.provinces.forEach { prov ->
            DropdownMenuItem(
              text = { Text(prov) },
              onClick = { province = prov; provExpanded = false },
            )
          }
        }
      }
    }
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = municipality,
          onValueChange = { municipality = it },
          label = { Text("Município") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = neighborhood,
          onValueChange = { neighborhood = it },
          label = { Text("Bairro") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }
    }
    item {
      OutlinedTextField(
        value = market,
        onValueChange = { market = it },
        label = { Text("Praça ou Mercado") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }
    item {
      OutlinedTextField(
        value = stallReference,
        onValueChange = { stallReference = it },
        label = { Text("Nº da banca ou referência") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }
    item {
      Button(
        onClick = {
          onSave(storeName, description, logoURL, phone, whatsapp, province, municipality, neighborhood, market, stallReference)
        },
        enabled = isValid && !isBusy,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("store_save_button"),
      ) {
        Text(if (isBusy) "A guardar…" else if (existingStore == null) "Criar loja gratuita" else "Guardar loja")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductFormView(
  existingProduct: Product?,
  store: Store,
  sellerPhotoURL: String?,
  isBusy: Boolean,
  onCancel: () -> Unit,
  onSave: (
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
    status: String,
  ) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var name by remember { mutableStateOf(existingProduct?.name ?: "") }
  var category by remember { mutableStateOf(existingProduct?.category ?: MutundoCategories.all.first()) }
  var description by remember { mutableStateOf(existingProduct?.description ?: "") }
  var priceText by remember { mutableStateOf(existingProduct?.price?.toString() ?: "") }
  var condition by remember { mutableStateOf(existingProduct?.condition ?: "new") }
  var quantityText by remember { mutableStateOf((existingProduct?.quantity ?: 1L).toString()) }
  var images by remember { mutableStateOf(existingProduct?.images ?: emptyList()) }
  var province by remember { mutableStateOf(existingProduct?.province ?: store.province) }
  var municipality by remember { mutableStateOf(existingProduct?.municipality ?: store.municipality) }
  var neighborhood by remember { mutableStateOf(existingProduct?.neighborhood ?: store.neighborhood) }
  var market by remember { mutableStateOf(existingProduct?.market ?: store.market) }
  var stallReference by remember { mutableStateOf(existingProduct?.stallReference ?: store.stallReference) }
  var whatsapp by remember { mutableStateOf(existingProduct?.whatsapp ?: store.whatsapp) }
  var catExpanded by remember { mutableStateOf(false) }

  val multiPicker = rememberLauncherForActivityResult(
    ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
  ) { uris ->
    if (uris.isNotEmpty()) {
      scope.launch {
        val encoded = uris.mapNotNull { AngolaUtils.compressUriToDataUri(context, it, maxDimension = 500, jpegQuality = 58) }
        images = (images + encoded).take(4)
      }
    }
  }

  val priceVal = priceText.toLongOrNull()
  val qtyVal = quantityText.toLongOrNull() ?: 1L
  val isValid = name.trim().length >= 2 && description.trim().length >= 5 && priceVal != null && priceVal >= 0 && images.isNotEmpty() && whatsapp.trim().length >= 6

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (existingProduct == null) "Publicar produto" else "Editar produto",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
        TextButton(onClick = onCancel) { Text("Cancelar") }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Fotografias (até 4) *", style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          item {
            Card(
              modifier = Modifier
                .size(92.dp)
                .clickable {
                  multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                .testTag("product_add_photos_button"),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
              Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Adicionar fotos", tint = MaterialTheme.colorScheme.primary)
                  Text("Adicionar", style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
          items(images.indices.toList()) { idx ->
            Box(modifier = Modifier.size(92.dp)) {
              MutundoImage(
                source = images[idx],
                contentDescription = "Foto ${idx + 1}",
                modifier = Modifier
                  .fillMaxSize()
                  .clip(MaterialTheme.shapes.small),
              )
              IconButton(
                onClick = { images = images.toMutableList().also { it.removeAt(idx) } },
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .size(26.dp)
                  .background(Color.Black.copy(alpha = 0.6f), CircleShape),
              ) {
                Icon(Icons.Filled.Close, contentDescription = "Remover foto", tint = Color.White, modifier = Modifier.size(14.dp))
              }
            }
          }
        }
      }
    }

    item {
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Nome do produto *") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("product_name_input"),
      )
    }

    item {
      ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
        OutlinedTextField(
          value = category,
          onValueChange = {},
          readOnly = true,
          label = { Text("Categoria *") },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
          modifier = Modifier.fillMaxWidth().menuAnchor(),
        )
        ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
          MutundoCategories.all.forEach { cat ->
            DropdownMenuItem(
              text = { Text(cat) },
              onClick = { category = cat; catExpanded = false },
            )
          }
        }
      }
    }

    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = priceText,
          onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
          label = { Text("Preço (Kz) *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("product_price_input"),
        )
        OutlinedTextField(
          value = quantityText,
          onValueChange = { quantityText = it.filter { ch -> ch.isDigit() } },
          label = { Text("Quantidade *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("product_qty_input"),
        )
      }
    }

    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Estado:", style = MaterialTheme.typography.titleSmall)
        FilterChip(
          selected = condition == "new",
          onClick = { condition = "new" },
          label = { Text("Novo") },
        )
        FilterChip(
          selected = condition == "used",
          onClick = { condition = "used" },
          label = { Text("Usado") },
        )
      }
    }

    item {
      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text("Descrição detalhada *") },
        minLines = 3,
        modifier = Modifier.fillMaxWidth().testTag("product_desc_input"),
      )
    }

    item {
      OutlinedTextField(
        value = whatsapp,
        onValueChange = { whatsapp = it },
        label = { Text("WhatsApp (+244) *") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("product_whatsapp_input"),
      )
    }

    item {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = market,
          onValueChange = { market = it },
          label = { Text("Praça / Mercado") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = stallReference,
          onValueChange = { stallReference = it },
          label = { Text("Banca / Ref.") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }
    }

    item {
      Button(
        onClick = {
          onSave(
            name, description, category, priceVal ?: 0L, condition, qtyVal,
            images, province, municipality, neighborhood, market, stallReference, whatsapp,
            existingProduct?.status ?: "available",
          )
        },
        enabled = isValid && !isBusy,
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("publish_product_button"),
      ) {
        Text(if (isBusy) "A publicar…" else if (existingProduct == null) "Publicar produto" else "Guardar alterações")
      }
    }
  }
}
