package com.wallpaperstudio.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.ImageRequest
import com.wallpaperstudio.app.museum.ArtworkImageResolver
import com.wallpaperstudio.app.museum.MuseumImageHeaders
import com.wallpaperstudio.app.ui.theme.AppColors

/**
 * Museum thumbnail with explicit loading/error states and an image fallback.
 *
 * Requests carry the full browser header set from [MuseumImageHeaders]; the Art
 * Institute's IIIF host sits behind Cloudflare and answers a bare client with
 * `403 text/html` (an HTML challenge page) instead of an image, which is why a
 * handful of AIC cards used to be empty while others loaded.
 *
 * When the primary URL still fails and [title] is known, the work is resolved
 * again through [ArtworkImageResolver] (Wikimedia Commons → Openverse, matched on
 * title *and* artist) and the card retries once with that URL. If nothing matches
 * the card shows a labelled placeholder instead of briefly showing an unrelated
 * painting.
 */
@Composable
fun MuseumImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    label: String? = null,
    title: String? = null,
    artist: String? = null
) {
    val context = LocalContext.current
    var effectiveUrl by remember(url) { mutableStateOf(url) }
    var triedFallback by remember(url) { mutableStateOf(false) }
    var gaveUp by remember(url) { mutableStateOf(false) }

    val request = remember(effectiveUrl) {
        ImageRequest.Builder(context)
            .data(effectiveUrl)
            .crossfade(true)
            .apply {
                MuseumImageHeaders.browserHeaders(effectiveUrl).forEach { (name, value) ->
                    setHeader(name, value)
                }
            }
            .build()
    }

    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier
    ) {
        when (painter.state) {
            is AsyncImagePainter.State.Loading -> Box(
                Modifier.fillMaxSize().background(AppColors.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = AppColors.primary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.fillMaxSize(0.18f)
                )
            }

            is AsyncImagePainter.State.Error -> {
                LaunchedEffect(effectiveUrl) {
                    if (!triedFallback && !title.isNullOrBlank()) {
                        triedFallback = true
                        val fallback = ArtworkImageResolver.resolve(title, artist)
                        if (!fallback.isNullOrBlank() && fallback != effectiveUrl) {
                            effectiveUrl = fallback
                        } else {
                            gaveUp = true
                        }
                    } else {
                        gaveUp = true
                    }
                }
                Box(
                    Modifier.fillMaxSize().background(AppColors.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when {
                            gaveUp -> label?.let { "$it · görsel yok" } ?: "Görsel yüklenemedi"
                            else -> "Yedek kaynak aranıyor…"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            else -> SubcomposeAsyncImageContent()
        }
    }
}
