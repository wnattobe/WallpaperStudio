package com.wallpaperstudio.app.ui.screens
import com.wallpaperstudio.app.ui.theme.AppColors

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.domain.model.WallpaperCategory
import com.wallpaperstudio.app.domain.model.WallpaperItem
import com.wallpaperstudio.app.ui.components.ScreenHeader
import com.wallpaperstudio.app.ui.components.WallpaperCard
import com.wallpaperstudio.app.ui.navigation.ViewModels

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    onOpenWallpaper: (Long) -> Unit,
    onOpenMuseum: () -> Unit = {}
) {
    val vm = ViewModels.catalog()
    val items by vm.items.collectAsState()
    val selectedCategory by vm.selectedCategory.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Keşfet", "Sana uygun duvar kâğıdını bul")

        OutlinedTextField(
            value = query,
            onValueChange = { new ->
                query = new
                vm.setQuery(new)
            },
            placeholder = { Text("Ara…", color = AppColors.onSurfaceVariant) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AppColors.onSurfaceVariant) },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = {
                        query = ""
                        vm.setQuery("")
                    }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                    }
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { vm.setQuery(query) }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = AppColors.surfaceVariant,
                unfocusedContainerColor = AppColors.surfaceVariant,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )

        androidx.compose.foundation.lazy.LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf(WallpaperCategory.ALL) + WallpaperCategory.entries.filterNot { it == WallpaperCategory.ALL }) { cat ->
                val selected = selectedCategory == cat
                FilterChip(
                    selected = selected,
                    onClick = { vm.selectCategory(cat) },
                    label = { Text(cat.label) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 2.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text(
                text = "${items.size} duvar kâğıdı",
                style = MaterialTheme.typography.titleSmall,
                color = AppColors.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onOpenMuseum, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Müze galerisi")
            }
        }

        if (items.isNotEmpty()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 154.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(items, key = { it.id }) { item ->
                    WallpaperCard(
                        item = item,
                        onClick = { onOpenWallpaper(item.id) },
                        onFavoriteClick = { vmToggleFavorite(vm, item) },
                        modifier = Modifier.height(252.dp)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
            ) {
                Text("Aramana uygun sonuç yok", style = MaterialTheme.typography.titleMedium, color = AppColors.onBackground)
                Text(
                    "Başka bir kelime ya da kategori seçerek yeniden dene.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                TextButton(
                    onClick = {
                        query = ""
                        vm.setQuery("")
                        vm.selectCategory(WallpaperCategory.ALL)
                    },
                    modifier = Modifier.padding(top = 8.dp).heightIn(min = 48.dp)
                ) { Text("Filtreleri temizle") }
            }
        }
    }
}

/** Toggles favorite on the shared VM; card icon updates via observed state. */
private fun vmToggleFavorite(vm: com.wallpaperstudio.app.ui.viewmodel.CatalogViewModel, item: WallpaperItem) {
    vm.toggleFavorite(item.id)
}
