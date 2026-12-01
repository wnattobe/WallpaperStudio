package com.wallpaperstudio.app.museum.sources

import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId

/** One page of results from a provider. */
data class MuseumPage(
    val artworks: List<MuseumArtwork>,
    val hasMore: Boolean
)

/**
 * A museum Open Access provider.
 *
 * Every provider maps its own metadata into [MuseumArtwork]; callers never see
 * provider-specific shapes. [remote] is false for providers whose metadata is a
 * local index and only the image bytes come from the network.
 */
interface ArtworkSource {
    val id: MuseumSourceId
    val remote: Boolean

    /** Searches (or lists, when [query] is blank) one page of results. */
    suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage

    /** A small curated set for the gallery's featured row. */
    suspend fun featured(limit: Int): List<MuseumArtwork>

    /** Resolves a single record by the museum's own object id. */
    suspend fun artworkById(sourceId: String): MuseumArtwork?
}
