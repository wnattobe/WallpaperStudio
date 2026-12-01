package com.wallpaperstudio.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.credentials.ApiProviderId
import com.wallpaperstudio.app.credentials.ApiTestResult
import com.wallpaperstudio.app.museum.MuseumGraph
import com.wallpaperstudio.app.ui.theme.AppColors
import kotlinx.coroutines.launch

/**
 * One provider's settings: current status, secure key entry, real connection
 * test, key replacement and removal.
 *
 * The stored key is never shown in full again — the screen only displays the
 * masked value the repository exposes. Typing a new value replaces the saved one
 * after a confirmation-free save; deleting asks first.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiProviderDetailScreen(
    providerKey: String,
    onBack: () -> Unit
) {
    val provider = ApiProviderId.fromKey(providerKey)
    if (provider == null) {
        ApiProviderMissing(onBack)
        return
    }

    val context = LocalContext.current
    val credentials = remember { MuseumGraph.credentials }
    val states by credentials.states.collectAsState()
    val state = states.firstOrNull { it.id == provider }
    val scope = rememberCoroutineScope()

    var input by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<ApiTestResult?>(null) }
    var showDelete by remember { mutableStateOf(false) }

    val hasKey = state?.hasKey == true
    val masked = state?.maskedKey

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(provider.label, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(14.dp), color = AppColors.surfaceVariant) {
                    Icon(
                        providerIcon(provider),
                        contentDescription = null,
                        tint = AppColors.onBackground,
                        modifier = Modifier.size(48.dp).padding(12.dp)
                    )
                }
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    if (state != null) ProviderStatusChip(state.status)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (provider.requiresKey) {
                            "API anahtarı gerekli (${provider.keyParameter})"
                        } else {
                            "API anahtarı gerekmez"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                provider.description,
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.onSurfaceVariant
            )

            if (masked != null) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AppColors.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            "Kayıtlı anahtar",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppColors.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            masked,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = AppColors.onBackground
                        )
                        Text(
                            "Tam anahtar hiçbir zaman gösterilmez; değiştirmek için yeni anahtarı gir.",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppColors.onSurfaceVariant
                        )
                    }
                }
            }

            if (provider.requiresKey) {
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("API Anahtarı") },
                    singleLine = true,
                    visualTransformation = if (visible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrect = false,
                        imeAction = ImeAction.Done
                    ),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (visible) "Anahtarı gizle" else "Anahtarı göster"
                            )
                        }
                    },
                    supportingText = {
                        Text(
                            if (hasKey) "Yeni anahtar kaydetmek, mevcut anahtarın yerine geçer."
                            else "Anahtarı yapıştırabilirsin. Boşluklar temizlenir."
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val candidate = input
                        scope.launch {
                            busy = true
                            result = credentials.save(provider, candidate)
                            // Never keep a verified key in the text field; a rejected
                            // one stays so the user can correct it.
                            if (result?.ok == true) input = ""
                            busy = false
                        }
                    },
                    enabled = !busy && input.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = AppColors.onBackground
                        )
                    } else {
                        Text(if (hasKey) "Anahtarı Değiştir" else "Anahtarı Kaydet")
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    scope.launch {
                        busy = true
                        result = credentials.test(provider)
                        busy = false
                    }
                },
                enabled = !busy && (hasKey || !provider.requiresKey),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Bağlantıyı Test Et")
            }

            if (provider.requiresKey && hasKey) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { showDelete = true },
                    enabled = !busy,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Anahtarı Sil")
                }
            }

            result?.let { outcome ->
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (outcome.ok) AppColors.secondary.copy(alpha = 0.14f)
                    else MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            if (outcome.ok) "Bağlantı Başarılı" else "Bağlantı Başarısız",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (outcome.ok) AppColors.secondary else MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            outcome.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.onBackground
                        )
                        if (outcome.sampleRecords > 0) {
                            Text(
                                "${outcome.sampleRecords} kayıt doğrulandı · ${formatMoment(outcome.at)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AppColors.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                state?.lastSuccessAt?.let {
                    InfoLine("Son başarılı bağlantı", formatMoment(it))
                }
                state?.lastAttemptAt?.let {
                    InfoLine("Son deneme", formatMoment(it))
                }
                state?.lastError?.let {
                    InfoLine("Son hata", it, error = true)
                }
            }

            provider.registrationUrl?.let { url ->
                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Resmî API kayıt sayfasını aç")
                }
                Text(
                    url,
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AppColors.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Anahtar, Android Keystore anahtarıyla AES/GCM şifrelenerek yalnızca bu cihazda " +
                        "saklanır; yedeklere ve günlüklere yazılmaz. Yine de bir istemci anahtarı, " +
                        "cihaza fiziksel erişimi olan biri tarafından çıkarılabilir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Anahtarı Sil") },
            text = {
                Text(
                    "${provider.label} anahtarı cihazdan silinecek ve sağlayıcı devre dışı kalacak. " +
                        "İndirdiğin görseller ve favorilerin korunur."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    scope.launch {
                        busy = true
                        credentials.delete(provider)
                        result = null
                        input = ""
                        busy = false
                    }
                }) { Text("Anahtarı Sil", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text("Vazgeç") }
            }
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String, error: Boolean = false) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = AppColors.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            value,
            style = MaterialTheme.typography.labelSmall,
            color = if (error) MaterialTheme.colorScheme.error else AppColors.onBackground
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApiProviderMissing(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("API Sağlayıcıları") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        Text(
            "Bilinmeyen sağlayıcı.",
            color = AppColors.onBackground,
            modifier = Modifier.padding(padding).padding(16.dp)
        )
    }
}
