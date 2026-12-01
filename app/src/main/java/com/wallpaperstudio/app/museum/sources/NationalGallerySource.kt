package com.wallpaperstudio.app.museum.sources

import com.wallpaperstudio.app.domain.model.MuseumArtwork
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.museum.ngaArtwork

/**
 * National Gallery of Art Open Access.
 *
 * NGA has no search API; its catalog is published as CSV dumps (see
 * [NationalGalleryIndex]). Browsing/search over that verified extract is local,
 * while the image bytes are fetched on demand from NGA's IIIF endpoint — so this
 * source works offline for metadata and online for pictures, like the others.
 */
class NationalGallerySource : ArtworkSource {

    override val id: MuseumSourceId = MuseumSourceId.NGA
    override val remote: Boolean = false

    private val artworks: List<MuseumArtwork> by lazy {
        NationalGalleryIndex.entries.map(::ngaArtwork)
    }

    override suspend fun search(query: String, page: Int, pageSize: Int): MuseumPage {
        val matches = filter(query)
        val from = page * pageSize
        if (from >= matches.size) return MuseumPage(emptyList(), false)
        val slice = matches.subList(from, minOf(matches.size, from + pageSize))
        return MuseumPage(slice, hasMore = from + pageSize < matches.size)
    }

    override suspend fun featured(limit: Int): List<MuseumArtwork> =
        artworks.take(limit)

    override suspend fun artworkById(sourceId: String): MuseumArtwork? =
        artworks.firstOrNull { it.sourceId == sourceId }

    private fun filter(query: String): List<MuseumArtwork> {
        val q = query.trim().lowercase()
        if (q.isBlank()) return artworks
        return artworks.filter { art ->
            art.title.lowercase().contains(q) ||
                art.artist.lowercase().contains(q) ||
                art.date.lowercase().contains(q) ||
                art.medium.lowercase().contains(q)
        }
    }
}
