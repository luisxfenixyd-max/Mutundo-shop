package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MutundoCategories
import com.example.model.Product
import com.example.model.Store
import com.example.model.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.MutundoLogo
import com.example.ui.components.ProductCard
import com.example.ui.components.StoreCard
import com.example.ui.components.categoryIcon
import com.example.util.AngolaUtils

@Composable
fun HomeScreen(
  productsState: UiState<List<Product>>,
  storesState: UiState<List<Store>>,
  favoriteIds: Set<String>,
  isAdmin: Boolean,
  onSearchSubmit: (String) -> Unit,
  onExploreCatalog: () -> Unit,
  onSellClick: () -> Unit,
  onCategoryClick: (String) -> Unit,
  onProductClick: (Product) -> Unit,
  onToggleFavorite: (Product) -> Unit,
  onStoreClick: (Store) -> Unit,
  onOpenAdmin: () -> Unit,
  onOpenInfoPage: (String) -> Unit,
) {
  val context = LocalContext.current
  var searchText by remember { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    // Top Header + Search Bar
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surface)
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          MutundoLogo()
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (isAdmin) {
              IconButton(
                onClick = onOpenAdmin,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("home_admin_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.AdminPanelSettings,
                  contentDescription = "Painel de Administração",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
            OutlinedButton(
              onClick = onSellClick,
              modifier = Modifier.testTag("home_top_sell_button"),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
              Text("Vender", style = MaterialTheme.typography.labelLarge)
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            placeholder = { Text("Pesquisar produtos no Mutundo…") },
            leadingIcon = {
              Icon(Icons.Filled.Search, contentDescription = null)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearchSubmit(searchText) }),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
              .weight(1f)
              .testTag("home_search_input"),
          )
          Button(
            onClick = { onSearchSubmit(searchText) },
            modifier = Modifier
              .height(54.dp)
              .testTag("home_search_button"),
            shape = MaterialTheme.shapes.medium,
          ) {
            Text("Pesquisar")
          }
        }
      }
    }

    // Hero Banner
    item {
      Box(
        modifier = Modifier
          .padding(horizontal = 16.dp)
          .fillMaxWidth()
          .clip(MaterialTheme.shapes.large),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_mutundo_hero),
          contentDescription = "Praça do Mutundo",
          modifier = Modifier
            .fillMaxWidth()
            .height(225.dp),
          contentScale = ContentScale.Crop,
        )
        Box(
          modifier = Modifier
            .matchParentSize()
            .background(
              Brush.verticalGradient(
                listOf(Color(0x33073D26), Color(0xE6073D26))
              )
            ),
        )
        Column(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.secondary,
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = "Praça do Mutundo • Lubango, Huíla",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          Text(
            text = "Encontra tudo no Mutundo, sem sair de casa.",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
              onClick = onExploreCatalog,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
              ),
              modifier = Modifier.testTag("hero_explore_button"),
            ) {
              Text("Explorar produtos", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
              onClick = onSellClick,
              colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
              modifier = Modifier.testTag("hero_sell_button"),
            ) {
              Text("Vender no Mutundo")
            }
          }
        }
      }
    }

    // Categories
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = "Categorias", actionLabel = "Ver catálogo", onAction = onExploreCatalog)
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(MutundoCategories.all) { category ->
            Card(
              modifier = Modifier
                .width(114.dp)
                .clip(MaterialTheme.shapes.medium)
                .clickable { onCategoryClick(category) }
                .testTag("category_card_$category"),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.size(44.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = categoryIcon(category),
                      contentDescription = category,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
                Text(
                  text = category,
                  style = MaterialTheme.typography.labelMedium,
                  textAlign = TextAlign.Center,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }

    // Featured & Recent Products
    item {
      when (productsState) {
        is UiState.Loading -> LoadingStateView()
        is UiState.Error -> ErrorStateView(productsState.message)
        is UiState.Success -> {
          val all = productsState.data
          if (all.isEmpty()) {
            EmptyStateView(
              title = "Ainda não há produtos publicados",
              subtitle = "Sê o primeiro comerciante da Praça do Mutundo a abrir a tua banca digital gratuitamente!",
              actionLabel = "Vender no Mutundo",
              onAction = onSellClick,
            )
          } else {
            val featured = all.sortedByDescending { it.views + it.favoritesCount }.take(6)
            val recent = all.take(6)

            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "Produtos em destaque", actionLabel = "Ver todos", onAction = onExploreCatalog)
                LazyRow(
                  contentPadding = PaddingValues(horizontal = 16.dp),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  items(featured, key = { "feat_${it.id}" }) { product ->
                    ProductCard(
                      product = product,
                      isFavorite = product.id in favoriteIds,
                      onClick = { onProductClick(product) },
                      onToggleFavorite = { onToggleFavorite(product) },
                      modifier = Modifier.width(196.dp),
                    )
                  }
                }
              }

              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "Produtos recentes", actionLabel = "Catálogo", onAction = onExploreCatalog)
                LazyRow(
                  contentPadding = PaddingValues(horizontal = 16.dp),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  items(recent, key = { "rec_${it.id}" }) { product ->
                    ProductCard(
                      product = product,
                      isFavorite = product.id in favoriteIds,
                      onClick = { onProductClick(product) },
                      onToggleFavorite = { onToggleFavorite(product) },
                      modifier = Modifier.width(196.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // Popular Stores
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = "Lojas populares no Mutundo")
        when (storesState) {
          is UiState.Loading -> LoadingStateView("A carregar lojas…")
          is UiState.Error -> ErrorStateView(storesState.message)
          is UiState.Success -> {
            if (storesState.data.isEmpty()) {
              Text(
                text = "As lojas cadastradas aparecerão aqui.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
              )
            } else {
              Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                storesState.data.take(4).forEach { store ->
                  StoreCard(
                    store = store,
                    onClick = { onStoreClick(store) },
                    onWhatsAppClick = { AngolaUtils.openWhatsApp(context, store.whatsapp) },
                  )
                }
              }
            }
          }
        }
      }
    }

    // How it works
    item {
      Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Como funciona",
          style = MaterialTheme.typography.titleLarge,
        )
        HowItWorksCard(
          step = "1",
          icon = Icons.Filled.Search,
          title = "Pesquisa produtos reais",
          desc = "Filtra por categoria, preço em Kz ou localização na Praça do Mutundo.",
        )
        HowItWorksCard(
          step = "2",
          icon = Icons.Filled.Chat,
          title = "Fala no WhatsApp com o vendedor",
          desc = "Confirma stock, tamanho e local da banca diretamente com o comerciante.",
        )
        HowItWorksCard(
          step = "3",
          icon = Icons.Filled.Storefront,
          title = "Publica a tua banca grátis",
          desc = "Cria a tua loja em minutos pelo telemóvel e recebe pedidos sem comissões.",
        )
      }
    }

    // Footer
    item {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MutundoLogo(compact = true)
          Text(
            text = "O melhor mercado digital angolano. Praça do Mutundo, Lubango, Huíla.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            TextButton(onClick = { onOpenInfoPage("about") }) { Text("Sobre Nós") }
            TextButton(onClick = { onOpenInfoPage("contact") }) { Text("Contacto") }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            TextButton(onClick = { onOpenInfoPage("terms") }) { Text("Termos") }
            TextButton(onClick = { onOpenInfoPage("privacy") }) { Text("Privacidade") }
          }
          Text(
            text = "© 2026 Mutundo Shop • Lubango, Angola",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun SectionHeader(
  title: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = title, style = MaterialTheme.typography.titleLarge)
    if (!actionLabel.isNullOrBlank() && onAction != null) {
      TextButton(onClick = onAction) {
        Text(actionLabel, color = MaterialTheme.colorScheme.primary)
      }
    }
  }
}

@Composable
private fun HowItWorksCard(
  step: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  desc: String,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = MaterialTheme.shapes.medium,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = MaterialTheme.colorScheme.secondary,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.size(36.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = step,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondary,
          )
        }
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        Text(
          text = desc,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    }
  }
}
