package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
fun StoreProfileScreen(
  store: Store?,
  storeProducts: List<Product>,
  favoriteIds: Set<String>,
  onBack: () -> Unit,
  onRecordVisit: (Store) -> Unit,
  onProductClick: (Product) -> Unit,
  onToggleFavorite: (Product) -> Unit,
) {
  val context = LocalContext.current

  LaunchedEffect(store?.id) {
    if (store != null) {
      onRecordVisit(store)
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(store?.storeName ?: "Loja", maxLines = 1) },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("store_profile_back"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
          }
        },
      )
    },
  ) { padding ->
    if (store == null) {
      Box(Modifier.fillMaxSize().padding(padding)) {
        EmptyStateView(
          title = "Loja não encontrada",
          subtitle = "Esta loja não está disponível neste momento.",
          actionLabel = "Voltar",
          onAction = onBack,
        )
      }
      return@Scaffold
    }

    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = 165.dp),
      modifier = Modifier
        .fillMaxSize()
        .padding(padding),
      contentPadding = PaddingValues(16.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(span = { GridItemSpan(maxLineSpan) }) {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = MaterialTheme.shapes.large,
        ) {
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
                  Icon(
                    imageVector = Icons.Filled.Storefront,
                    contentDescription = store.storeName,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp),
                  )
                }
              }
              Spacer(Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = store.storeName,
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = buildString {
                      append(store.market)
                      if (store.neighborhood.isNotBlank()) append(" • ${store.neighborhood}")
                      append(", ${store.municipality}, ${store.province}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (store.stallReference.isNotBlank()) {
                  Text(
                    text = "Referência: ${store.stallReference}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }

            Text(
              text = store.description,
              style = MaterialTheme.typography.bodyMedium,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.CalendarToday,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "Na plataforma desde ${AngolaUtils.formatDate(store.createdAt)} • ${storeProducts.size} produto(s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = { AngolaUtils.openWhatsApp(context, store.whatsapp) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("store_whatsapp_cta"),
              ) {
                Icon(Icons.Filled.Chat, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("WhatsApp")
              }
              OutlinedButton(
                onClick = { AngolaUtils.dialPhone(context, store.phone) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("store_call_cta"),
              ) {
                Icon(Icons.Filled.Call, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Ligar")
              }
            }
          }
        }
      }

      item(span = { GridItemSpan(maxLineSpan) }) {
        Text(
          text = "Produtos da loja",
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.padding(top = 4.dp),
        )
      }

      if (storeProducts.isEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }) {
          EmptyStateView(
            title = "Sem produtos publicados",
            subtitle = "Esta loja ainda não adicionou produtos ao catálogo.",
          )
        }
      } else {
        items(storeProducts, key = { it.id }) { product ->
          ProductCard(
            product = product,
            isFavorite = product.id in favoriteIds,
            onClick = { onProductClick(product) },
            onToggleFavorite = { onToggleFavorite(product) },
          )
        }
      }
    }
  }
}
