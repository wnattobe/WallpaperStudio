package com.wallpaperstudio.app.credentials

import com.wallpaperstudio.app.domain.model.MuseumSourceId

/**
 * A source the user can configure from Profile → Settings → API Providers.
 *
 * This enum is the single registry the Provider Manager UI, the credential
 * repository and the museum graph all read from, so adding a provider later is
 * one entry here plus its [com.wallpaperstudio.app.museum.sources.ArtworkSource].
 *
 * [keyParameter] documents the parameter the provider's official API expects
 * (the value is never stored here); [registrationUrl] is where the user gets a
 * key.
 */
/** Discovery grouping used by the New Sources screen. */
enum class ProviderGroup(val label: String) {
    ART_AND_MUSEUMS("Sanat & Müzeler"),
    NATURE("Doğa"),
    WILDLIFE("Yaban Hayatı"),
    SPACE_AND_SCIENCE("Uzay & Bilim"),
    PHOTOGRAPHY("Fotoğrafçılık"),
    COMMUNITY("Topluluk Duvar Kâğıtları"),
    THREE_D("3D Varlıklar"),
    MOTION("Hareket & Video")
}

enum class ApiProviderId(
    val key: String,
    val label: String,
    val description: String,
    val museumSource: MuseumSourceId,
    val requiresKey: Boolean,
    val keyParameter: String? = null,
    val registrationUrl: String? = null,
    /** Non-null when no usable official media endpoint could be verified. */
    val blockedReason: String? = null,
    /** Discovery grouping used by the New Sources screen. */
    val group: ProviderGroup = ProviderGroup.ART_AND_MUSEUMS
) {
    SMITHSONIAN(
        key = "smithsonian",
        label = "Smithsonian Open Access",
        description = "Smithsonian müzelerinin açık erişimli görselleri. api.data.gov üzerinden " +
            "alınan ücretsiz anahtar gerekir.",
        museumSource = MuseumSourceId.SMITHSONIAN,
        requiresKey = true,
        keyParameter = "api_key",
        registrationUrl = "https://api.data.gov/signup/"
    ),
    EUROPEANA(
        key = "europeana",
        label = "Europeana",
        description = "Avrupa müzelerinden açık lisanslı görseller. Europeana hesabından alınan " +
            "ücretsiz API anahtarı gerekir.",
        museumSource = MuseumSourceId.EUROPEANA,
        requiresKey = true,
        keyParameter = "wskey",
        registrationUrl = "https://pro.europeana.eu/page/get-api"
    ),
    HARVARD(
        key = "harvard",
        label = "Harvard Art Museums",
        description = "Harvard sanat müzelerinin açık erişimli eserleri. Müzenin API sayfasından " +
            "alınan ücretsiz anahtar gerekir.",
        museumSource = MuseumSourceId.HARVARD,
        requiresKey = true,
        keyParameter = "apikey",
        registrationUrl = "https://harvardartmuseums.org/collections/api"
    ),
    RIJKS(
        key = "rijks",
        label = "Rijksmuseum",
        description = "Rijksmuseum'un kamu malı eserleri. Anahtar gerekmez; Linked Art " +
            "uç noktaları kullanılır.",
        museumSource = MuseumSourceId.RIJKS,
        requiresKey = false
    ),
    NGA(
        key = "nga",
        label = "National Gallery of Art",
        description = "Ulusal Sanat Galerisi'nin açık erişim eserleri. Anahtar gerekmez; " +
            "doğrulanmış yerel indeks kullanılır.",
        museumSource = MuseumSourceId.NGA,
        requiresKey = false
    ),
    CLEVELAND(
        key = "cleveland",
        label = "Cleveland Museum of Art",
        description = "Cleveland Sanat Müzesi'nin açık erişim koleksiyonu. Anahtar gerekmez.",
        museumSource = MuseumSourceId.CLEVELAND,
        requiresKey = false
    ),
    LOC(
        key = "loc",
        label = "Library of Congress",
        description = "Kongre Kütüphanesi'nin fotoğraf koleksiyonu. Anahtar gerekmez.",
        museumSource = MuseumSourceId.LOC,
        requiresKey = false,
        group = ProviderGroup.PHOTOGRAPHY
    ),
    ARTIC(
        key = "artic",
        label = "Art Institute of Chicago",
        description = "Chicago Sanat Enstitüsü'nün açık erişim koleksiyonu. Anahtar gerekmez.",
        museumSource = MuseumSourceId.ARTIC,
        requiresKey = false
    ),
    WIKIMEDIA(
        key = "wikimedia",
        label = "Wikimedia Commons",
        description = "Wikimedia Commons görsel araması. Anahtar gerekmez.",
        museumSource = MuseumSourceId.WIKIMEDIA,
        requiresKey = false
    ),
    OPENVERSE(
        key = "openverse",
        label = "Openverse",
        description = "Açık lisanslı görsel araması. Anahtar gerekmez.",
        museumSource = MuseumSourceId.OPENVERSE,
        requiresKey = false,
        group = ProviderGroup.PHOTOGRAPHY
    ),

    // --- Content expansion -------------------------------------------------
    NPS(
        key = "nps",
        label = "National Park Service",
        description = "ABD ulusal parkları, dağlar, şelaleler ve yaban hayatı. " +
            "developer.nps.gov üzerinden alınan ücretsiz API anahtarı gerekir.",
        museumSource = MuseumSourceId.NPS,
        requiresKey = true,
        keyParameter = "api_key",
        registrationUrl = "https://developer.nps.gov/api/v1/",
        group = ProviderGroup.NATURE
    ),
    USGS(
        key = "usgs",
        label = "USGS",
        description = "Uydu görüntüleri, yanardağlar ve jeolojik oluşumlar.",
        museumSource = MuseumSourceId.USGS,
        requiresKey = false,
        // No official JSON media endpoint was reachable during verification;
        // HTML scraping is deliberately not used as a substitute.
        blockedReason = "Resmî JSON medya uç noktası doğrulanamadı (403/404). " +
            "HTML kazıma kullanılmıyor.",
        group = ProviderGroup.SPACE_AND_SCIENCE
    ),
    NOAA(
        key = "noaa",
        label = "NOAA",
        description = "Okyanus, atmosfer ve deniz yaşamı görselleri.",
        museumSource = MuseumSourceId.NOAA,
        requiresKey = false,
        blockedReason = "noaa.gov/photolib uç noktaları bu ortamdan 403 döndürdü; " +
            "tek bir resmî medya API'si bulunamadı.",
        group = ProviderGroup.NATURE
    ),
    FLICKR(
        key = "flickr",
        label = "Flickr Creative Commons",
        description = "Doğa, şehir, mimari ve makro fotoğraflar. Yalnızca CC lisanslı " +
            "kayıtlar; Flickr API anahtarı gerekir.",
        museumSource = MuseumSourceId.FLICKR,
        requiresKey = true,
        keyParameter = "api_key",
        registrationUrl = "https://www.flickr.com/services/apps/create/",
        group = ProviderGroup.PHOTOGRAPHY
    ),
    WALLHAVEN(
        key = "wallhaven",
        label = "Wallhaven",
        description = "AMOLED, minimal, anime, abstrakt ve 4K duvar kâğıtları. " +
            "Yalnızca SFW içerik; anahtar gerekmez.",
        museumSource = MuseumSourceId.WALLHAVEN,
        requiresKey = false,
        group = ProviderGroup.COMMUNITY
    );

    val isBlocked: Boolean get() = blockedReason != null

    companion object {
        fun fromKey(key: String?): ApiProviderId? = entries.firstOrNull { it.key == key }

        /** Providers whose API needs a user-supplied key. */
        val keyed: List<ApiProviderId> get() = entries.filter { it.requiresKey }
    }
}
