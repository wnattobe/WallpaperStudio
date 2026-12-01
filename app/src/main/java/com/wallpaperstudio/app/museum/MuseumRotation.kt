package com.wallpaperstudio.app.museum

import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId

/**
 * Legacy/QA candidate pool for wallpaper rotation.
 *
 * Production rotation uses the user's saved `DailyWallpaperConfig.sourceKeys`
 * through DailyWallpaperRepository; this helper is kept for diagnostics only.
 * The set below mirrors every provider currently registered in ApiProviderRegistry
 * (including community sources such as Wikimedia/Openverse), so its old "museums
 * only" wording was inaccurate. Records without a usable image are dropped.
 */
object MuseumRotation {

    /** Actual museum providers; image-search sources are not included. */
    val museumSources: Set<MuseumSourceId> = setOf(
        MuseumSourceId.MET,
        MuseumSourceId.CLEVELAND,
        MuseumSourceId.NGA,
        MuseumSourceId.ARTIC,
        MuseumSourceId.VAM,
        MuseumSourceId.RIJKS,
        MuseumSourceId.SMITHSONIAN,
        MuseumSourceId.HARVARD,
        // Only present while its key is stored; harmless in the set otherwise
        // because the catalog simply has no source with this id.
        MuseumSourceId.EUROPEANA,
        // New content sources; keyless ones are always active, keyed ones only
        // appear in the catalog when their credential is stored.
        MuseumSourceId.NPS,
        MuseumSourceId.FLICKR,
        MuseumSourceId.WALLHAVEN,
        MuseumSourceId.WIKIMEDIA,
        MuseumSourceId.OPENVERSE
    )

    /** Up to [limit] unique, applyable museum artworks in a shuffled order. */
    suspend fun candidates(limit: Int = 6): List<MuseumArtwork> {
        val catalog = MuseumGraph.catalog
        val fromFeatured = runCatching { catalog.featured(perSource = 6) }
            .getOrDefault(emptyList())
            .filter(::isEligible)

        val pool = if (fromFeatured.size >= limit) {
            fromFeatured
        } else {
            val paged = runCatching {
                catalog.page(MuseumQuery(sources = museumSources, page = 0, pageSize = 12))
            }.getOrDefault(null)?.artworks.orEmpty().filter(::isEligible)
            (fromFeatured + paged).distinctBy { it.key }
        }
        return pool.shuffled().take(limit)
    }

    private fun isEligible(art: MuseumArtwork): Boolean =
        art.source in museumSources && art.isApplyable && !art.imageLargeOrThumb().isNullOrBlank()
}
