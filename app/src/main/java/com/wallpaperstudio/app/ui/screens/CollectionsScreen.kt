package com.wallpaperstudio.app.ui.screens
import com.wallpaperstudio.app.ui.theme.AppColors

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.data.FavoritesRepository
import com.wallpaperstudio.app.ui.navigation.ViewModels

/**
 * Collections management: create, rename, delete (with confirmation), and open
 * a collection. Backed by Room so all changes persist.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionsScreen(
    onBack: () -> Unit,
    onOpenCollection: (Long) -> Unit
) {
    val context = LocalContext.current
    val vm = ViewModels.settings()
    val collections by vm.collections.collectAsState(initial = emptyList())

    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Koleksiyonlar") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(onClick = { showCreate = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Yeni koleksiyon")
                    }
                }
            )
        }
    ) { padding ->
        if (collections.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(padding).padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Henüz koleksiyon yok", style = MaterialTheme.typography.titleMedium, color = AppColors.onBackground)
                Text(
                    "Kendi temalarını oluşturmak için + simgesine dokun.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(collections, key = { it.id }) { c ->
                    var confirmDelete by remember { mutableStateOf(false) }
                    var renaming by remember { mutableStateOf<String?>(null) }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenCollection(c.id) },
                        shape = RoundedCornerShape(18.dp),
                        color = AppColors.surface
                    ) {
                        Row(
                            Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(c.name, style = MaterialTheme.typography.titleMedium, color = AppColors.onBackground)
                                Text("Koleksiyon", style = MaterialTheme.typography.bodySmall, color = AppColors.onSurfaceVariant)
                            }
                            IconButton(onClick = { renaming = c.name }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Yeniden adlandır", tint = AppColors.onBackground)
                            }
                            IconButton(onClick = { confirmDelete = true }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Sil", tint = AppColors.onBackground)
                            }
                        }
                    }

                    if (confirmDelete) {
                        AlertDialog(
                            onDismissRequest = { confirmDelete = false },
                            title = { Text("Koleksiyonu sil?") },
                            text = { Text("\"${c.name}\" ve içindeki duvar kâğıtları kaybolur.") },
                            confirmButton = {
                                TextButton(onClick = {
                                    vm.deleteCollection(c.id)
                                    confirmDelete = false
                                }) { Text("Sil", color = androidx.compose.material3.MaterialTheme.colorScheme.error) }
                            },
                            dismissButton = {
                                TextButton(onClick = { confirmDelete = false }) { Text("Vazgeç") }
                            }
                        )
                    }

                    if (renaming != null) {
                        RenameDialog(
                            initial = renaming!!,
                            onDismiss = { renaming = null },
                            title = "Yeniden adlandır",
                            onConfirm = { newName ->
                                vm.renameCollection(c.id, newName)
                                renaming = null
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCreate) {
        RenameDialog(
            initial = "",
            onDismiss = { showCreate = false },
            title = "Yeni koleksiyon adı",
            onConfirm = { newName ->
                vm.createCollection(newName) { id -> onOpenCollection(id) }
                showCreate = false
            }
        )
    }
}

@Composable
private fun RenameDialog(
    initial: String,
    onDismiss: () -> Unit,
    title: String,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                label = { Text("Ad") }
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value) }) { Text("Kaydet", color = AppColors.primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}