package com.wallpaperstudio.app.credentials

import com.wallpaperstudio.app.museum.HttpFetcher
import com.wallpaperstudio.app.museum.sources.ArtInstituteSource
import com.wallpaperstudio.app.museum.sources.ArtworkSource
import com.wallpaperstudio.app.museum.sources.ClevelandMuseumSource
import com.wallpaperstudio.app.museum.sources.EuropeanaSource
import com.wallpaperstudio.app.museum.sources.HarvardArtSource
import com.wallpaperstudio.app.museum.sources.FlickrSource
import com.wallpaperstudio.app.museum.sources.LibraryOfCongressSource
import com.wallpaperstudio.app.museum.sources.MetMuseumSource
import com.wallpaperstudio.app.museum.sources.NpsSource
import com.wallpaperstudio.app.museum.sources.NationalGallerySource
import com.wallpaperstudio.app.museum.sources.OpenverseSource
import com.wallpaperstudio.app.museum.sources.RijksmuseumSource
import com.wallpaperstudio.app.museum.sources.SmithsonianSource
import com.wallpaperstudio.app.museum.sources.VictoriaAlbertSource
import com.wallpaperstudio.app.museum.sources.WallhavenSource
import com.wallpaperstudio.app.museum.sources.WikimediaSource

/**
 * Builds the active provider list from the credentials currently stored.
 *
 * Keyless providers are always present; a key-gated provider exists only while a
 * key is stored, so the gallery never offers a chip that can only answer 401.
 * Called again after every credential change, which is what makes saving or
 * clearing a key take effect without restarting the app.
 */
class ApiProviderRegistry(
    private val configuredKeys: () -> Map<ApiProviderId, String>
) {

    fun sources(http: HttpFetcher): List<ArtworkSource> {
        val keys = configuredKeys()
        return buildList {
            add(MetMuseumSource(http))
            add(NationalGallerySource())
            add(ClevelandMuseumSource(http))
            add(ArtInstituteSource(http))
            add(VictoriaAlbertSource(http))
            add(RijksmuseumSource(http))
            add(LibraryOfCongressSource(http))
            keys[ApiProviderId.SMITHSONIAN]?.let { add(SmithsonianSource(http, it)) }
            keys[ApiProviderId.EUROPEANA]?.let { add(EuropeanaSource(http, it)) }
            keys[ApiProviderId.HARVARD]?.let { add(HarvardArtSource(http, it)) }
            add(WikimediaSource(http))
            add(OpenverseSource(http))
            // New content providers. Key-gated sources are only registered when
            // the user has stored a credential; blocked sources are never added.
            keys[ApiProviderId.NPS]?.let { add(NpsSource(http, it)) }
            keys[ApiProviderId.FLICKR]?.let { add(FlickrSource(http, it)) }
            add(WallhavenSource(http, keys[ApiProviderId.WALLHAVEN]))
        }
    }
}
