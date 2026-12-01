package com.wallpaperstudio.app.ui.components
import com.wallpaperstudio.app.ui.theme.AppColors

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.ImageRequest
import com.wallpaperstudio.app.R

/**
 * Resolves an app image reference to a Coil model.
 *
 * `res://drawable/<name>` points at a bundled drawable (samples and the Daily
 * Art artworks); anything else is passed through as a file/content URI.
 * Returns null when a `res://` name does not exist in this APK.
 */
private fun resolveModel(context: Context, uri: String): Any? = when {
    uri.startsWith("res://") -> {
        val name = uri.removePrefix("res://")
        val id = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (id != 0) id else null
    }
    else -> uri
}

/**
 * Loads a wallpaper/art image from either a res:// reference (bundled samples)
 * or a file/content URI, showing a tonal placeholder while loading. Coil caches
 * results so scrolling grids stay lazy and light.
 */
@Composable
fun WallpaperAsyncImage(
    uri: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val model = resolveModel(context, uri)

    if (model == null) {
        // Unresolvable reference: a labelled empty state, never another artwork.
        // Showing an unrelated painting would look like a working image.
        MissingImageBox(contentDescription, modifier)
        return
    }

    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(model)
            .crossfade(true)
            .build(),
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier
    ) {
        when (painter.state) {
            is AsyncImagePainter.State.Loading -> Placeholder(modifier)
            is AsyncImagePainter.State.Error -> MissingImageBox(contentDescription, modifier)
            else -> SubcomposeAsyncImageContent()
        }
    }
}

/**
 * Artwork presentation for the Daily Art detail screen: keeps the painting's
 * own aspect ratio (no stretching), fits the whole canvas inside the width and
 * never crops the composition. A bundled public-domain painting is shown when
 * the record's own resource cannot be resolved.
 */
@Composable
fun ArtworkImage(
    uri: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp
) {
    val context = LocalContext.current
    val fallback = R.drawable.art_water_lilies
    val model = remember(uri) { resolveModel(context, uri) ?: fallback }

    // Aspect ratio is learned from the decoded image; until then a neutral
    // landscape box keeps the layout stable (never "Size is unspecified").
    var ratio by remember(uri) { mutableStateOf(1.4f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .clip(RoundedCornerShape(cornerRadius))
            .background(AppColors.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context).data(model).crossfade(true).build(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        ) {
            when (painter.state) {
                is AsyncImagePainter.State.Loading -> CircularProgressIndicator(
                    color = AppColors.primary,
                    strokeWidth = 2.dp
                )
                is AsyncImagePainter.State.Error -> Image(
                    painter = painterResource(fallback),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                else -> {
                    val intrinsic = painter.intrinsicSize
                    if (intrinsic != Size.Unspecified && intrinsic.height > 0f) {
                        val measured = (intrinsic.width / intrinsic.height).coerceIn(0.6f, 2.4f)
                        if (measured > 0f && kotlin.math.abs(measured - ratio) > 0.01f) {
                            SideEffect { ratio = measured }
                        }
                    }
                    SubcomposeAsyncImageContent()
                }
            }
        }
    }
}

/** Labelled, deliberately neutral placeholder for an image we could not load. */
@Composable
private fun MissingImageBox(contentDescription: String?, modifier: Modifier) {
    Box(
        modifier = modifier.background(AppColors.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Text(
            contentDescription?.take(28)?.let { "$it\nGörsel yüklenemedi" } ?: "Görsel yüklenemedi",
            style = MaterialTheme.typography.labelSmall,
            color = AppColors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun Placeholder(modifier: Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            color = AppColors.primary,
            strokeWidth = 2.dp
        )
    }
}
