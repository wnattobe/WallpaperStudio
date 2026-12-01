package com.wallpaperstudio.app.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wallpaperstudio.app.domain.model.ArtCategory
import com.wallpaperstudio.app.domain.model.ArtPeriod
import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.MuseumFeed
import com.wallpaperstudio.app.museum.MuseumGraph
import com.wallpaperstudio.app.museum.MuseumQuery
import com.wallpaperstudio.app.ui.components.MuseumImage
import com.wallpaperstudio.app.ui.theme.AppColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val PAGE_SIZE = 10

/**
 * The unified Museum Gallery: featured works, search, museum/period/category/
 * artist filters and a lazily loaded, paginated grid over every Open Access
 * provider (Met, Cleveland, NGA, Art Institute of Chicago).
 *
 * Results are merged by [com.wallpaperstudio.app.museum.MuseumCatalogRepository];
 * a provider that fails is reported inline while the others keep working.
 */
/** Filter chip labels stay on one line and ellipsize instead of wrapping/clipping. */
@Composable
private fun ChipLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuseumGalleryScreen(
    onBack: () -> Unit,
    onOpenArtwork: (MuseumSourceId, String) -> Unit
) {
    val context = LocalContext.current
    val repo = remember { MuseumGraph.catalog }
    // Only providers that are actually registered (a key-gated source without a
    // configured key is absent) get a chip. Provider states are observed so a key
    // saved or cleared in Profile → API Providers adds/removes the chip live.
    val providerStates by MuseumGraph.credentials.states.collectAsState()
    val sources = remember(repo, providerStates) { repo.availableSources }
    val scope = rememberCoroutineScope()

    var queryText by remember { mutableStateOf("") }
    var appliedQuery by remember { mutableStateOf("") }
    var selectedSources by remember { mutableStateOf(emptySet<MuseumSourceId>()) }
    var period by remember { mutableStateOf<ArtPeriod?>(null) }
    var category by remember { mutableStateOf<ArtCategory?>(null) }
    var artist by remember { mutableStateOf<String?>(null) }

    var artworks by remember { mutableStateOf(emptyList<MuseumArtwork>()) }
    var featured by remember { mutableStateOf(emptyList<MuseumArtwork>()) }
    var page by remember { mutableStateOf(0) }
    var hasMore by remember { mutableStateOf(true) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var failedSources by remember { mutableStateOf(emptyList<MuseumSourceId>()) }
    var retryToken by remember { mutableStateOf(0) }

    // Debounced search: typing does not fire a request per keystroke.
    LaunchedEffect(queryText) {
        if (queryText != appliedQuery) {
            delay(450)
            appliedQuery = queryText
        }
    }

    LaunchedEffect(appliedQuery, selectedSources, period, category, artist, retryToken, sources) {
        // A provider that disappeared must not keep filtering the query.
        selectedSources = selectedSources.intersect(sources.toSet())
        loading = true
        errorMessage = null
        artworks = emptyList()
        page = 0
        hasMore = true
        runCatching {
            repo.page(
                MuseumQuery(
                    text = appliedQuery,
                    sources = selectedSources,
                    period = period,
                    category = category,
                    artist = artist,
                    page = 0,
                    pageSize = PAGE_SIZE
                )
            )
        }.onSuccess { feed: MuseumFeed ->
            artworks = feed.artworks
            hasMore = feed.hasMore
            failedSources = feed.failedSources
        }.onFailure { throwable ->
            errorMessage = throwable.message ?: "Müzeye bağlanılamadı"
        }
        loading = false
    }

    LaunchedEffect(sources) {
        featured = runCatching { repo.featured(perSource = 3) }.getOrDefault(emptyList())
    }

    fun loadMore() {
        if (loading || loadingMore || !hasMore) return
        loadingMore = true
        val nextPage = page + 1
        scope.launch {
            runCatching {
                repo.page(
                    MuseumQuery(
                        text = appliedQuery,
                        sources = selectedSources,
                        period = period,
                        category = category,
                        artist = artist,
                        page = nextPage,
                        pageSize = PAGE_SIZE
                    )
                )
            }.onSuccess { feed ->
                page = nextPage
                artworks = artworks + feed.artworks
                hasMore = feed.hasMore
                failedSources = feed.failedSources
                errorMessage = null
            }.onFailure { throwable ->
                errorMessage = "Daha fazla yüklenemedi: ${throwable.message ?: "bağlantı hatası"}"
            }
            loadingMore = false
        }
    }

    val gridState = rememberLazyGridState()
    val nearEnd by remember {
        derivedStateOf {
            val info = gridState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd) { if (nearEnd) loadMore() }

    val artistOptions = remember(artworks) {
        artworks.map { it.artist }
            .filter { it.isNotBlank() && it != com.wallpaperstudio.app.museum.UNKNOWN_ARTIST }
            .distinct()
            .take(8)
    }
    val cleanQuery = appliedQuery.isBlank() && selectedSources.isEmpty() &&
        period == null && category == null && artist == null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Müze Galerisi", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Text(
                        "${sources.size} kaynak · müze açık erişimi + fotoğraf & uzay",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = queryText,
                        onValueChange = { queryText = it },
                        placeholder = { Text("Sanatçı, eser, dönem…", color = AppColors.onSurfaceVariant) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = AppColors.onSurfaceVariant)
                        },
                        trailingIcon = {
                            if (queryText.isNotEmpty()) {
                                IconButton(onClick = { queryText = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Aramayı temizle")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { appliedQuery = queryText }),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = AppColors.surfaceVariant,
                            unfocusedContainerColor = AppColors.surfaceVariant,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedSources.isEmpty(),
                            onClick = { selectedSources = emptySet() },
                            label = { ChipLabel("Tüm kaynaklar") }
                        )
                    }
                    items(sources.size) { index ->
                        val source = sources[index]
                        FilterChip(
                            selected = source in selectedSources,
                            onClick = {
                                selectedSources = if (source in selectedSources) {
                                    selectedSources - source
                                } else {
                                    selectedSources + source
                                }
                            },
                            label = { ChipLabel(source.shortLabel) }
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = period == null,
                            onClick = { period = null },
                            label = { ChipLabel("Dönem: tümü") }
                        )
                    }
                    items(ArtPeriod.entries.size) { index ->
                        val option = ArtPeriod.entries[index]
                        FilterChip(
                            selected = period == option,
                            onClick = { period = if (period == option) null else option },
                            label = { ChipLabel(option.label) }
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = category == null,
                            onClick = { category = null },
                            label = { ChipLabel("Kategori: tümü") }
                        )
                    }
                    items(ArtCategory.entries.size) { index ->
                        val option = ArtCategory.entries[index]
                        FilterChip(
                            selected = category == option,
                            onClick = { category = if (category == option) null else option },
                            label = { ChipLabel(option.label) }
                        )
                    }
                }
            }

            if (artistOptions.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(artistOptions.size) { index ->
                            val option = artistOptions[index]
                            FilterChip(
                                selected = artist == option,
                                onClick = { artist = if (artist == option) null else option },
                                label = { ChipLabel(option) }
                            )
                        }
                    }
                }
            }

            if (featured.isNotEmpty() && cleanQuery) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Text(
                            "Öne çıkanlar",
                            style = MaterialTheme.typography.titleSmall,
                            color = AppColors.onBackground,
                            fontWeight = FontWeight.SemiBold
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(top = 8.dp)
                        ) {
                            items(featured.size) { index ->
                                val art = featured[index]
                                FeaturedArtworkCard(
                                    artwork = art,
                                    onClick = { onOpenArtwork(art.source, art.sourceId) }
                                )
                            }
                        }
                    }
                }
            }

            if (failedSources.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AppColors.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Ulaşılamayan kaynak: " +
                                failedSources.joinToString { it.shortLabel } +
                                ". Diğer müzelerin sonuçları gösteriliyor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.tertiary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (loading) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AppColors.primary, strokeWidth = 2.dp)
                    }
                }
            }

            if (!loading && artworks.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            if (errorMessage != null) "Bağlantı kurulamadı" else "Sonuç bulunamadı",
                            style = MaterialTheme.typography.titleMedium,
                            color = AppColors.onBackground
                        )
                        Text(
                            errorMessage ?: "Farklı bir arama veya filtre deneyin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        OutlinedButton(
                            onClick = { retryToken += 1 },
                            modifier = Modifier.padding(top = 12.dp)
                        ) { Text("Yeniden dene") }
                    }
                }
            }

            items(artworks, key = { it.key }) { artwork ->
                MuseumArtworkCard(
                    artwork = artwork,
                    onClick = { onOpenArtwork(artwork.source, artwork.sourceId) }
                )
            }

            if (loadingMore) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            color = AppColors.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            if (!loading && !loadingMore && artworks.isNotEmpty() && !hasMore) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        "Kataloğun bu bölümünün sonu",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MuseumArtworkCard(
    artwork: MuseumArtwork,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = Modifier.heightIn(min = 252.dp),
        shape = shape,
        color = AppColors.surface
    ) {
        Column(Modifier.fillMaxSize().clickable(onClick = onClick)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .background(AppColors.surfaceVariant)
            ) {
                MuseumImage(
                    url = artwork.thumbUrl,
                    contentDescription = "${artwork.title} — ${artwork.artist}",
                    contentScale = ContentScale.Crop,
                    label = artwork.source.shortLabel,
                    title = artwork.title,
                    artist = artwork.artist,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(Modifier.padding(10.dp)) {
                Text(
                    artwork.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = FontFamily.Serif,
                    color = AppColors.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    artwork.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    artwork.source.shortLabel + if (artwork.date.isNotBlank()) " · ${artwork.date}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.tertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FeaturedArtworkCard(
    artwork: MuseumArtwork,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(260.dp)
            .height(170.dp),
        shape = RoundedCornerShape(18.dp),
        color = AppColors.surface
    ) {
        Box(Modifier.fillMaxSize().clickable(onClick = onClick)) {
            MuseumImage(
                url = artwork.thumbUrl,
                contentDescription = "${artwork.title} — ${artwork.artist}",
                contentScale = ContentScale.Crop,
                label = artwork.source.shortLabel,
                title = artwork.title,
                artist = artwork.artist,
                modifier = Modifier.fillMaxSize()
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(10.dp)
            ) {
                Text(
                    artwork.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = FontFamily.Serif,
                    color = AppColors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        artwork.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.onBackground.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        " · ${artwork.source.shortLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.tertiary
                    )
                }
            }
        }
    }
}
