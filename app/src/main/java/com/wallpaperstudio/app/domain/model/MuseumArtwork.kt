package com.wallpaperstudio.app.domain.model

/**
 * The four museum Open Access providers integrated into the app. Every provider
 * has its own native metadata shape; all of them are mapped into the single
 * [MuseumArtwork] model below.
 */
enum class MuseumSourceId(
    val key: String,
    val label: String,
    val shortLabel: String,
    val homeUrl: String
) {
    MET("met", "The Metropolitan Museum of Art", "The Met", "https://www.metmuseum.org"),
    CLEVELAND("cleveland", "Cleveland Museum of Art", "Cleveland", "https://www.clevelandart.org"),
    NGA("nga", "National Gallery of Art", "NGA", "https://www.nga.gov"),
    ARTIC("artic", "Art Institute of Chicago", "Art Institute", "https://www.artic.edu"),

    VAM("vam", "Victoria and Albert Museum", "V&A", "https://www.vam.ac.uk"),
    RIJKS("rijks", "Rijksmuseum", "Rijksmuseum", "https://www.rijksmuseum.nl"),
    SMITHSONIAN("smithsonian", "Smithsonian Open Access", "Smithsonian", "https://www.si.edu"),
    HARVARD("harvard", "Harvard Art Museums", "Harvard", "https://www.harvardartmuseums.org"),
    EUROPEANA("europeana", "Europeana", "Europeana", "https://www.europeana.eu"),

    /** Photography and space collections (not museums). */
    LOC("loc", "Library of Congress", "LoC", "https://www.loc.gov"),

    /** Supplementary image sources (not museums): searched for artwork images. */
    WIKIMEDIA("wikimedia", "Wikimedia Commons", "Wikimedia", "https://commons.wikimedia.org"),
    OPENVERSE("openverse", "Openverse", "Openverse", "https://openverse.org"),

    // --- Content expansion: non-art image providers ------------------------
    NPS("nps", "National Park Service", "NPS", "https://www.nps.gov"),
    USGS("usgs", "USGS", "USGS", "https://www.usgs.gov"),
    NOAA("noaa", "NOAA", "NOAA", "https://www.noaa.gov"),
    FLICKR("flickr", "Flickr Creative Commons", "Flickr", "https://www.flickr.com"),
    WALLHAVEN("wallhaven", "Wallhaven", "Wallhaven", "https://wallhaven.cc");

    companion object {
        fun fromKey(key: String?): MuseumSourceId? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Rights of a single museum record, taken from what the museum API itself says.
 * Nothing here is inferred from the artist or the age of the work: when the API
 * does not state an open licence the record is [RESTRICTED] or [UNKNOWN].
 */
enum class RightsStatus(val label: String) {
    OPEN_ACCESS("Açık erişim (kamu malı)"),
    CC0("CC0"),
    RESTRICTED("Telif korumalı / yalnızca görüntüleme"),
    UNKNOWN("Lisans bilgisi yok");

    /** True when the museum publishes the image for free reuse. */
    val isFreeToReuse: Boolean get() = this == OPEN_ACCESS || this == CC0
}

/** Approximate art period, derived from the catalog date only. */
enum class ArtPeriod(val label: String) {
    CLASSICAL("Klasik / Antik"),
    MEDIEVAL("Orta Çağ"),
    RENAISSANCE("Rönesans"),
    BAROQUE("Barok"),
    ROMANTICISM("Romantizm"),
    IMPRESSIONISM("İzlenimcilik"),
    POST_IMPRESSIONISM("Post-Empresyonizm"),
    MODERN("Modern"),
    UNKNOWN("Bilinmiyor")
}

/** Subject/genre category, derived from title, medium and department keywords. */
enum class ArtCategory(val label: String) {
    MUSEUM_ART("Müze sanatı"),
    LANDSCAPE("Manzara"),
    PORTRAIT("Portre"),
    STILL_LIFE("Natürmort"),
    RELIGIOUS("Dini"),
    JAPANESE("Japon sanatı"),
    ABSTRACT("Soyut"),
    OTHER("Diğer"),

    // Content-provider categories (nature, wildlife, science, community, 3D).
    NATURE("Doğa"),
    OCEAN("Okyanus"),
    WILDLIFE("Yaban hayatı"),
    BIRDS("Kuşlar"),
    FLOWERS("Çiçekler"),
    SPACE("Uzay"),
    PLANETS("Gezegenler"),
    ARCHITECTURE("Mimari"),
    CITIES("Şehirler"),
    AUTOMOTIVE("Otomotiv"),
    AMOLED("AMOLED"),
    MINIMAL("Minimal"),
    ANIME("Anime"),
    PHOTOGRAPHY("Fotoğrafçılık"),
    MACRO("Makro"),
    THREE_D("3D / Derinlik")
}

/**
 * Date/keyword based classifier.
 *
 * These buckets are approximations used only for browsing filters, and the UI
 * labels them as approximate; they never change the rights information of a
 * record. Derivation is deterministic so it can be unit tested.
 */
object ArtClassifier {

    private val yearRegex = Regex("""\b(1[0-9]{3}|20[0-9]{2})\b""")

    // Short roots occur inside very common museum words: "cardboard", "Carved",
    // "Postcard", "Seated", "Four Seasons". Match whole words only.
    private val carWord = Regex("""\bcar\b""")
    private val seaWord = Regex("""\bsea\b""")
    private val parkWord = Regex("""\bpark\b""")
    private val threeDWord = Regex("""\b3d\b""")

    /** First 4-digit year found in a catalog date string ("c. 1872–73" → 1872). */
    fun firstYear(date: String?): Int? {
        if (date.isNullOrBlank()) return null
        return yearRegex.find(date)?.value?.toIntOrNull()
    }

    fun period(year: Int?, date: String?): ArtPeriod {
        val y = year ?: firstYear(date) ?: return ArtPeriod.UNKNOWN
        return when {
            y < 500 -> ArtPeriod.CLASSICAL
            y < 1400 -> ArtPeriod.MEDIEVAL
            y < 1600 -> ArtPeriod.RENAISSANCE
            y < 1750 -> ArtPeriod.BAROQUE
            y < 1850 -> ArtPeriod.ROMANTICISM
            y < 1886 -> ArtPeriod.IMPRESSIONISM
            y < 1910 -> ArtPeriod.POST_IMPRESSIONISM
            else -> ArtPeriod.MODERN
        }
    }

    fun category(
        title: String,
        medium: String?,
        department: String?,
        culture: String?,
        classification: String?
    ): ArtCategory {
        val titleText = title.lowercase()
        val all = listOfNotNull(title, medium, department, culture, classification)
            .joinToString(" ")
            .lowercase()
        return when {
            all.contains("japan") || all.contains("ukiyo") -> ArtCategory.JAPANESE
            titleText.contains("portrait") || titleText.contains("self-portrait") -> ArtCategory.PORTRAIT
            all.contains("still life") -> ArtCategory.STILL_LIFE
            all.contains("abstract") -> ArtCategory.ABSTRACT
            titleText.contains("landscape") || titleText.contains("view of") ||
                titleText.contains("mountain") || titleText.contains("river") ||
                seaWord.containsMatchIn(titleText) || titleText.contains("forest") ||
                titleText.contains("garden") || titleText.contains("harbor") ||
                titleText.contains("beach") -> ArtCategory.LANDSCAPE
            all.contains("madonna") || all.contains("virgin") || all.contains("saint") ||
                all.contains("christ") || all.contains("annunciation") ||
                all.contains("adoration") -> ArtCategory.RELIGIOUS
            all.contains("ocean") || all.contains("underwater") || all.contains("coral") ||
                all.contains("whale") || all.contains("reef") || all.contains("marine") ->
                ArtCategory.OCEAN
            all.contains("bird") || all.contains("eagle") || all.contains("butterfly") ||
                all.contains("insect") -> ArtCategory.BIRDS
            all.contains("flower") || all.contains("orchid") || all.contains("bloom") ->
                ArtCategory.FLOWERS
            all.contains("wildlife") || all.contains("animal") || all.contains("mammal") ->
                ArtCategory.WILDLIFE
            all.contains("planet") || all.contains("galaxy") || all.contains("nebula") ||
                all.contains("rocket") -> ArtCategory.SPACE
            all.contains("city") || all.contains("street") || all.contains("urban") ->
                ArtCategory.CITIES
            carWord.containsMatchIn(all) || all.contains("automobile") ||
                all.contains("vehicle") -> ArtCategory.AUTOMOTIVE
            all.contains("macro") -> ArtCategory.MACRO
            all.contains("hdri") || threeDWord.containsMatchIn(all) ||
                all.contains("texture") -> ArtCategory.THREE_D
            all.contains("forest") || all.contains("waterfall") || all.contains("mountain") ||
                parkWord.containsMatchIn(all) -> ArtCategory.NATURE
            else -> ArtCategory.OTHER
        }
    }
}

/**
 * One artwork from one museum, mapped into a common shape.
 *
 * [key] is the stable internal identifier (`<museum>:<museum id>`) and is what
 * the UI, favorites and the image cache use. [sourceId] is the museum's own
 * identifier so the original record can always be reopened. Missing metadata is
 * left empty rather than invented.
 */
data class MuseumArtwork(
    val key: String,
    val sourceId: String,
    val source: MuseumSourceId,
    val title: String,
    val artist: String,
    val date: String,
    val medium: String,
    val dimensions: String,
    val department: String,
    val thumbUrl: String?,
    val imageUrl: String?,
    val sourceUrl: String,
    val rights: RightsStatus,
    val license: String,
    val attribution: String,
    /** Catalog year (negative = BCE) when the provider exposes a numeric date. */
    val year: Int? = null,
    val culture: String? = null,
    val classification: String? = null
) {
    /** Approximate period bucket used by the browse filters. */
    val period: ArtPeriod get() = ArtClassifier.period(year, date)

    /** Approximate subject bucket used by the browse filters. */
    val category: ArtCategory
        get() = ArtClassifier.category(title, medium, department, culture, classification)

    /** The source did hand us an image reference for this record. */
    val hasImage: Boolean get() = !imageLargeOrThumb().isNullOrBlank()

    /** The URL used for a download: the full image when known, else the thumb. */
    fun imageLargeOrThumb(): String? = imageUrl ?: thumbUrl

    /**
     * URL used for on-screen display.
     *
     * IIIF catalogs often point at the archival master (`/full/full/`): the Art
     * Institute's `The Bedroom` is 12614×9875 px, which cannot be decoded into a
     * bitmap on a phone and failed with a blank hero image even though the
     * thumbnail loaded. On-screen we ask the IIIF server for a 1600 px render;
     * the full master is only fetched for an explicit download.
     */
    val displayUrl: String?
        get() = (imageUrl ?: thumbUrl)?.let { url ->
            when {
                url.contains("/full/full/") -> url.replace("/full/full/", "/full/1600,/")
                // Rijksmuseum's IIIF endpoints use /full/max/ for the master.
                url.contains("/full/max/") -> url.replace("/full/max/", "/full/1600,/")
                else -> url
            }
        }

    /**
     * Download / "apply as wallpaper" availability.
     *
     * This is a *technical* question — is there an image we can fetch and draw?
     * The rights fields are informational: the app is for the owner's personal
     * use, so a museum's redistribution caveat must never disable the personal
     * wallpaper action. Rights stay visible in their own panel.
     */
    val isApplyable: Boolean get() = hasImage

}
