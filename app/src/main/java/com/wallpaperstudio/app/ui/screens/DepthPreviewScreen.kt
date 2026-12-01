package com.wallpaperstudio.app.ui.screens
import com.wallpaperstudio.app.ui.theme.AppColors
import com.wallpaperstudio.app.ui.theme.LocalAppPalette

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * 3D / Depth preview. The bundled content has NO true depth maps, so this is
 * honestly labelled "hafif parallax" (see PRODUCT_BRIEF: don't present it as
 * real 3D). It offers:
 *  - a layered-looking preview using the artwork image with a subtle parallax
 *    driven by a gesture/drag or, when available and enabled, the accelerometer,
 *  - a sensitivity (intensity) slider,
 *  - static fallback when no motion sensor is present.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepthPreviewScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val hasAccelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null

    var motionOn by remember { mutableStateOf(hasAccelerometer) }
    var sensitivity by remember { mutableFloatStateOf(0.5f) }
    var previewX by remember { mutableFloatStateOf(0f) }
    var previewY by remember { mutableFloatStateOf(0f) }
    val parallaxX = remember { Animatable(0f) }
    val parallaxY = remember { Animatable(0f) }

    // A single conflated target driven by the sensor. The previous code started a
    // new coroutine + animation for *every* accelerometer callback (~60 Hz), which
    // piled up concurrent animations and woke the CPU far more than needed. One
    // collector now animates to the latest sample only.
    val target = remember { MutableStateFlow(0f to 0f) }
    LaunchedEffect(target) {
        // StateFlow already conflates: only the newest sensor sample is animated.
        target.collectLatest { (x, y) ->
            kotlinx.coroutines.coroutineScope {
                launch { parallaxX.animateTo(x, tween(140)) }
                launch { parallaxY.animateTo(y, tween(140)) }
            }
        }
    }

    // Accelerometer-driven parallax (only when enabled and present).
    val sensorListener = remember { mutableStateOf<SensorEventListener?>(null) }

    DisposableEffect(motionOn, hasAccelerometer) {
        if (motionOn && hasAccelerometer && sensorManager != null) {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val intensity = sensitivity
                    val x = (event.values[0] * 1.5f * intensity).coerceIn(-1f, 1f)
                    val y = (event.values[1] * 1.5f * intensity).coerceIn(-1f, 1f)
                    // Just publish the newest target; the single collector above
                    // debounces and animates it. No allocation-heavy work here.
                    target.value = x to y
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }
            sensorListener.value = listener
            sensorManager.registerListener(listener, sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sensorListener.value?.let { sensorManager?.unregisterListener(it) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("3D Derinlik (Hafif Parallax)") },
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
        ) {
            // Layered preview box. Drag to preview parallax manually.
            Box(
                Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
                    .height(340.dp),
                contentAlignment = Alignment.Center
            ) {
                // Background layer — themed, not a hardcoded violet gradient.
                val previewPalette = LocalAppPalette.current
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(
                        Brush.verticalGradient(
                            listOf(previewPalette.background, previewPalette.elevatedSurface)
                        )
                    )
                }
                Box(
                    Modifier
                        .size(260.dp)
                        .graphicsLayer {
                            translationX = parallaxX.value * 12f
                            translationY = parallaxY.value * 12f
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(shape = RoundedCornerShape(20.dp), color = AppColors.surfaceVariant, modifier = Modifier.size(240.dp)) {
                        com.wallpaperstudio.app.ui.components.WallpaperAsyncImage(
                            uri = com.wallpaperstudio.app.data.SampleWallpapers.byId(5)?.uri ?: "res://drawable/veil_5",
                            contentDescription = "Parallax önizleme",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                // Foreground hint layer (subtle, honest depth suggestion).
                Canvas(Modifier.fillMaxSize().graphicsLayer {
                    translationX = parallaxX.value * -6f
                    translationY = parallaxY.value * -6f
                }) {
                    drawCircle(
                        color = Color(0x8800D4FF),
                        radius = size.minDimension * 0.04f,
                        center = Offset(size.width * 0.15f, size.height * 0.8f)
                    )
                }
            }

            Column(Modifier.padding(horizontal = 16.dp)) {
                Text("Katman önizleme", style = MaterialTheme.typography.titleSmall, color = AppColors.onBackground, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Text("Örnek içerikte gerçek derinlik haritası yok; gösterilen hafif hareket efekti parallax'tır, gerçek 3D değildir.", color = AppColors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)

                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Hareket (sensör)", color = AppColors.onBackground, style = MaterialTheme.typography.bodyLarge)
                        Text("İvme ölçer", color = AppColors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = motionOn,
                        onCheckedChange = { motionOn = it },
                        enabled = hasAccelerometer
                    )
                }
                if (!hasAccelerometer) {
                    Text("Bu cihazda hareket sensörü yok; statik önizleme kullanılıyor.", color = AppColors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(Modifier.height(8.dp))
                Text("Hassasiyet", color = AppColors.onBackground, style = MaterialTheme.typography.bodyLarge)
                Slider(
                    value = sensitivity,
                    onValueChange = { sensitivity = it },
                    valueRange = 0.1f..1f
                )

                Spacer(Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AppColors.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "3D modu için katmanlı (ön/orta/arka plan) içerik gereklidir. "
                            + "Mevcut sürümde bu içerik yerine hafif parallax önizleme sunulur.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}
