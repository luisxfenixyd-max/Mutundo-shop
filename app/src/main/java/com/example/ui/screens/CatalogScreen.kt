package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.AngolaLocations
import com.example.model.MutundoCategories
import com.example.model.Product
import com.example.model.SortOption
import com.example.model.UiState
import com.example.ui.CatalogFilterState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.ProductCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
  filteredState: UiState<List<Product>>,
  filters: CatalogFilterState,
  favoriteIds: Set<String>,
  onQueryChange: (String) -> Unit,
  onCategorySelect: (String?) -> Unit,
  onPriceRangeApply: (Long?, Long?) -> Unit,
  onLocationApply: (String?, String?) -> Unit,
  onSortSelect: (SortOption) -> Unit,
  onClearFilters: () -> Unit,
  onProductClick: (Product) -> Unit,
  onToggleFavorite: (Product) -> Unit,
) {
  var showFilterSheet by remember { mutableStateOf(false) }
  var showSortMenu by remember { mutableStateOf(false) }

  Column(modifier = Modifier.fillMaxSize()) {
    // Search & filter bar
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = filters.searchQuery,
        onValueChange = onQueryChange,
        placeholder = { Text("Procurar produto, loja ou categoria…") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (filters.searchQuery.isNotEmpty()) {
            IconButton(
              onClick = { onQueryChange("") },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Limpar pesquisa")
            }
          }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("catalog_search_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = { showFilterSheet = true },
          modifier = Modifier.testTag("catalog_filter_button"),
        ) {
          Icon(Icons.Filled.FilterList, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("Filtros")
        }

        BoxWrapperForMenu(
          sortOption = filters.sortOption,
          expanded = showSortMenu,
          onOpen = { showSortMenu = true },
          onDismiss = { showSortMenu = false },
          onSelect = {
            onSortSelect(it)
            showSortMenu = false
          },
        )

        if (filters.selectedCategory != null || filters.minPrice != null || filters.maxPrice != null || filters.selectedProvince != null || filters.selectedMarket != null) {
          TextButton(
            onClick = onClearFilters,
            modifier = Modifier.testTag("catalog_clear_filters"),
          ) {
            Text("Limpar")
          }
        }
      }

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item {
          FilterChip(
            selected = filters.selectedCategory == null,
            onClick = { onCategorySelect(null) },
            label = { Text("Todas") },
          )
        }
        items(MutundoCategories.all) { cat ->
          FilterChip(
            selected = filters.selectedCategory == cat,
            onClick = { onCategorySelect(if (filters.selectedCategory == cat) null else cat) },
            label = { Text(cat) },
          )
        }
      }
    }

    when (filteredState) {
      is UiState.Loading -> LoadingStateView("A carregar catálogo…")
      is UiState.Error -> ErrorStateView(filteredState.message)
      is UiState.Success -> {
        val products = filteredState.data
        if (products.isEmpty()) {
          EmptyStateView(
            title = "Nenhum produto encontrado",
            subtitle = "Tenta ajustar a pesquisa, categoria, faixa de preço ou localização.",
            actionLabel = "Limpar filtros",
            onAction = onClearFilters,
          )
        } else {
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 165.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(products, key = { it.id }) { product ->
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
  }

  if (showFilterSheet) {
    var minText by remember { mutableStateOf(filters.minPrice?.toString() ?: "") }
    var maxText by remember { mutableStateOf(filters.maxPrice?.toString() ?: "") }
    var province by remember { mutableStateOf(filters.selectedProvince ?: "") }
    var market by remember { mutableStateOf(filters.selectedMarket ?: "") }

    ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("Filtrar por Preço e Localização", style = MaterialTheme.typography.titleLarge)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = minText,
            onValueChange = { minText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Preço mín. (Kz)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = maxText,
            onValueChange = { maxText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Preço máx. (Kz)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }

        Text("Província", style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = province.isBlank(),
              onClick = { province = "" },
              label = { Text("Todas") },
            )
          }
          items(AngolaLocations.provinces) { prov ->
            FilterChip(
              selected = province == prov,
              onClick = { province = if (province == prov) "" else prov },
              label = { Text(prov) },
            )
          }
        }

        Text("Praça / Mercado", style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = market.isBlank(),
              onClick = { market = "" },
              label = { Text("Todos") },
            )
          }
          items(AngolaLocations.markets) { m ->
            FilterChip(
              selected = market == m,
              onClick = { market = if (market == m) "" else m },
              label = { Text(m) },
            )
          }
        }

        Spacer(Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = {
              onClearFilters()
              showFilterSheet = false
            },
            modifier = Modifier.weight(1f),
          ) {
            Text("Limpar tudo")
          }
          Button(
            onClick = {
              onPriceRangeApply(minText.toLongOrNull(), maxText.toLongOrNull())
              onLocationApply(province.ifBlank { null }, market.ifBlank { null })
              showFilterSheet = false
            },
            modifier = Modifier
              .weight(1f)
              .testTag("apply_filters_button"),
          ) {
            Text("Aplicar")
          }
        }
        Spacer(Modifier.height(16.dp))
      }
    }
  }
}

@Composable
private fun BoxWrapperForMenu(
  sortOption: SortOption,
  expanded: Boolean,
  onOpen: () -> Unit,
  onDismiss: () -> Unit,
  onSelect: (SortOption) -> Unit,
) {
  androidx.compose.foundation.layout.Box {
    OutlinedButton(
      onClick = onOpen,
      modifier = Modifier.testTag("catalog_sort_button"),
    ) {
      Icon(Icons.Filled.SwapVert, contentDescription = null)
      Spacer(Modifier.width(6.dp))
      Text(sortOption.label)
    }
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
      SortOption.entries.forEach { option ->
        DropdownMenuItem(
          text = { Text(option.label) },
          onClick = { onSelect(option) },
        )
      }
    }
  }
}
