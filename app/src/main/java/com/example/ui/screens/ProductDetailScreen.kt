package com.example.ui.screens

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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Product
import com.example.model.Store
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MutundoImage
import com.example.ui.components.ProductCard
import com.example.util.AngolaUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
  product: Product?,
  store: Store?,
  similarProducts: List<Product>,
  isFavorite: Boolean,
  favoriteIds: Set<String>,
  onBack: () -> Unit,
  onViewed: (Product) -> Unit,
  onToggleFavorite: (Product) -> Unit,
  onOpenStore: (String) -> Unit,
  onProductClick: (Product) -> Unit,
) {
  val context = LocalContext.current

  LaunchedEffect(product?.id) {
    if (product != null) {
      onViewed(product)
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Detalhes do Produto", maxLines = 1) },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("product_detail_back"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
          }
        },
        actions = {
          if (product != null) {
            IconButton(
              onClick = { onToggleFavorite(product) },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("product_detail_fav_top"),
            ) {
              Icon(
                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = if (isFavorite) "Remover dos favoritos" else "Adicionar aos favoritos",
                tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        },
      )
    },
  ) { padding ->
    if (product == null) {
      Box(Modifier.fillMaxSize().padding(padding)) {
        EmptyStateView(
          title = "Produto não encontrado",
          subtitle = "Este anúncio pode ter sido removido ou suspenso.",
          actionLabel = "Voltar",
          onAction = onBack,
        )
      }
      return@Scaffold
    }

    val gallery = product.images.ifEmpty { listOf("") }
    val pagerState = rememberPagerState(pageCount = { gallery.size })

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding),
      contentPadding = PaddingValues(bottom = 32.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Gallery
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(290.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
          HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
          ) { page ->
            MutundoImage(
              source = gallery[page],
              contentDescription = "${product.name} foto ${page + 1}",
              modifier = Modifier.fillMaxSize(),
            )
          }
          if (gallery.size > 1) {
            Row(
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              repeat(gallery.size) { index ->
                Box(
                  modifier = Modifier
                    .size(if (pagerState.currentPage == index) 8.dp else 6.dp)
                    .clip(CircleShape)
                    .background(if (pagerState.currentPage == index) MaterialTheme.colorScheme.secondary else Color.White.copy(alpha = 0.6f)),
                )
              }
            }
          }
        }
      }

      // Main details
      item {
        Column(
          modifier = Modifier.padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              color = if (product.isAvailable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = if (product.isAvailable) "Disponível (${product.quantity})" else "Esgotado",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = product.conditionLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = product.category,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
            if (product.demoSample) {
              Surface(
                color = MaterialTheme.colorScheme.secondary,
                shape = RoundedCornerShape(8.dp),
              ) {
                Text(
                  text = "Exemplo Demonstração",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSecondary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
          }

          Text(
            text = product.name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )

          Text(
            text = AngolaUtils.formatKz(product.price),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = buildString {
                  append(product.location)
                  if (product.stallReference.isNotBlank()) append(" • ${product.stallReference}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Visibility,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = "${product.views} visualizações",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Text("Descrição", style = MaterialTheme.typography.titleMedium)
          Text(
            text = product.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Action Buttons
      item {
        Column(
          modifier = Modifier.padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = { AngolaUtils.openWhatsApp(context, product.whatsapp, product.name) },
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("buy_whatsapp_button"),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = Color.White,
            ),
          ) {
            Icon(Icons.Filled.Chat, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Comprar pelo WhatsApp", style = MaterialTheme.typography.titleMedium)
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = { AngolaUtils.dialPhone(context, store?.phone ?: product.whatsapp) },
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("contact_seller_button"),
            ) {
              Icon(Icons.Filled.Call, contentDescription = null)
              Spacer(Modifier.width(6.dp))
              Text("Contactar vendedor")
            }

            OutlinedButton(
              onClick = { onToggleFavorite(product) },
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("add_favorite_button"),
            ) {
              Icon(
                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = null,
                tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.width(6.dp))
              Text(if (isFavorite) "Nos favoritos" else "Guardar")
            }
          }

          Text(
            text = "Negociação, confirmação do stock e entrega são combinadas diretamente com o vendedor.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Seller / Store card
      item {
        Card(
          modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { onOpenStore(product.storeId) }
            .testTag("product_store_card"),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              val avatar = store?.logoURL?.takeIf { it.isNotBlank() } ?: product.sellerPhotoURL
              if (avatar.isNotBlank()) {
                MutundoImage(
                  source = avatar,
                  contentDescription = product.storeName,
                  modifier = Modifier.fillMaxSize(),
                )
              } else {
                Icon(
                  imageVector = Icons.Filled.Storefront,
                  contentDescription = product.storeName,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(product.storeName, style = MaterialTheme.typography.titleMedium)
              Text(
                text = AngolaUtils.formatDisplayPhone(product.whatsapp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "Ver loja e todos os produtos →",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }

      // Similar Products
      if (similarProducts.isNotEmpty()) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Produtos semelhantes",
              style = MaterialTheme.typography.titleLarge,
              modifier = Modifier.padding(horizontal = 16.dp),
            )
            LazyRow(
              contentPadding = PaddingValues(horizontal = 16.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(similarProducts, key = { "sim_${it.id}" }) { item ->
                ProductCard(
                  product = item,
                  isFavorite = item.id in favoriteIds,
                  onClick = { onProductClick(item) },
                  onToggleFavorite = { onToggleFavorite(item) },
                  modifier = Modifier.width(188.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}
