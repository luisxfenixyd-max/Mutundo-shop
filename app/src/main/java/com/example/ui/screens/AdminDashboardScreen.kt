package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Product
import com.example.model.Store
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.util.AngolaUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
  isAdmin: Boolean,
  usersState: UiState<List<UserProfile>>,
  storesState: UiState<List<Store>>,
  productsState: UiState<List<Product>>,
  isBusy: Boolean,
  onBack: () -> Unit,
  onSetProductStatus: (String, String) -> Unit,
  onDeleteProduct: (String) -> Unit,
  onSetStoreStatus: (String, String) -> Unit,
  onSetUserStatus: (String, String) -> Unit,
  onSeedDemo: () -> Unit,
  onClearDemo: () -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  var deleteTarget by remember { mutableStateOf<Product?>(null) }
  var confirmClearDemo by remember { mutableStateOf(false) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Administração Mutundo Shop") },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("admin_back"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
          }
        },
      )
    },
  ) { padding ->
    if (!isAdmin) {
      Box(Modifier.fillMaxSize().padding(padding)) {
        EmptyStateView(
          title = "Acesso restrito",
          subtitle = "Apenas administradores autorizados podem aceder a esta área.",
          actionLabel = "Voltar",
          onAction = onBack,
        )
      }
      return@Scaffold
    }

    val users = (usersState as? UiState.Success)?.data ?: emptyList()
    val stores = (storesState as? UiState.Success)?.data ?: emptyList()
    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val sellersCount = users.count { it.accountType == "seller" }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding),
    ) {
      // General Stats + Demo Management
      Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AdminStat("Utilizadores", "${users.size}", Modifier.weight(1f))
          AdminStat("Vendedores", "$sellersCount", Modifier.weight(1f))
          AdminStat("Lojas", "${stores.size}", Modifier.weight(1f))
          AdminStat("Produtos", "${products.size}", Modifier.weight(1f))
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onSeedDemo,
            enabled = !isBusy,
            modifier = Modifier.weight(1f).testTag("admin_seed_demo_button"),
          ) {
            Text("Carregar exemplos", maxLines = 1)
          }
          OutlinedButton(
            onClick = { confirmClearDemo = true },
            enabled = !isBusy,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.weight(1f).testTag("admin_clear_demo_button"),
          ) {
            Text("Eliminar exemplos", maxLines = 1)
          }
        }
      }

      TabRow(selectedTabIndex = selectedTab) {
        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Produtos") })
        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Lojas") })
        Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Contas") })
      }

      when (selectedTab) {
        0 -> {
          when (productsState) {
            is UiState.Loading -> LoadingStateView()
            is UiState.Error -> ErrorStateView(productsState.message)
            is UiState.Success -> {
              LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(products, key = { it.id }) { prod ->
                  Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                      Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      Text(
                        "${prod.storeName} • ${AngolaUtils.formatKz(prod.price)} • Estado: ${prod.status}" +
                          if (prod.demoSample) " • [DEMO]" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (prod.status == "suspended") {
                          Button(
                            onClick = { onSetProductStatus(prod.id, "available") },
                            modifier = Modifier.weight(1f),
                          ) {
                            Text("Aprovar")
                          }
                        } else {
                          OutlinedButton(
                            onClick = { onSetProductStatus(prod.id, "suspended") },
                            modifier = Modifier.weight(1f),
                          ) {
                            Text("Suspender")
                          }
                        }
                        IconButton(
                          onClick = { deleteTarget = prod },
                          modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                          Icon(Icons.Filled.Delete, contentDescription = "Eliminar produto", tint = MaterialTheme.colorScheme.error)
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
        1 -> {
          when (storesState) {
            is UiState.Loading -> LoadingStateView()
            is UiState.Error -> ErrorStateView(storesState.message)
            is UiState.Success -> {
              LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(stores, key = { it.id }) { store ->
                  Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(store.storeName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                          "${store.formattedLocation()} • ${store.status}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Spacer(Modifier.width(8.dp))
                      if (store.status == "suspended") {
                        Button(onClick = { onSetStoreStatus(store.id, "active") }) { Text("Ativar") }
                      } else {
                        OutlinedButton(onClick = { onSetStoreStatus(store.id, "suspended") }) { Text("Suspender") }
                      }
                    }
                  }
                }
              }
            }
          }
        }
        else -> {
          when (usersState) {
            is UiState.Loading -> LoadingStateView()
            is UiState.Error -> ErrorStateView(usersState.message)
            is UiState.Success -> {
              LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(users, key = { it.uid }) { user ->
                  Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(user.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                          "${user.email} • ${user.accountType} • ${user.status}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Spacer(Modifier.width(8.dp))
                      if (user.status == "suspended") {
                        Button(onClick = { onSetUserStatus(user.uid, "active") }) { Text("Reativar") }
                      } else {
                        OutlinedButton(onClick = { onSetUserStatus(user.uid, "suspended") }) { Text("Suspender") }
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

  deleteTarget?.let { target ->
    ConfirmActionDialog(
      title = "Remover anúncio?",
      message = "Eliminar permanentemente \"${target.name}\"?",
      confirmLabel = "Eliminar",
      onConfirm = {
        onDeleteProduct(target.id)
        deleteTarget = null
      },
      onDismiss = { deleteTarget = null },
    )
  }

  if (confirmClearDemo) {
    ConfirmActionDialog(
      title = "Eliminar todos os exemplos?",
      message = "Isto irá remover todos os produtos e lojas marcados como Exemplo de Demonstração.",
      confirmLabel = "Eliminar exemplos",
      onConfirm = {
        onClearDemo()
        confirmClearDemo = false
      },
      onDismiss = { confirmClearDemo = false },
    )
  }
}

@Composable
private fun AdminStat(label: String, value: String, modifier: Modifier = Modifier) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}
