package com.wallpaperstudio.app.data

import com.wallpaperstudio.app.domain.model.DailyArtwork

/**
 * Local Daily Art gallery.
 *
 * Every entry is a real, public-domain / CC0 artwork whose image is bundled in
 * `app/src/main/res/drawable-nodpi/art_*.jpg`, so the gallery works offline and
 * never depends on a remote URL at runtime.
 *
 * Licensing honesty:
 *  - All six works are published under CC0 by the owning museum (The Met Open
 *    Access, Cleveland Museum of Art Open Access), so [DailyArtwork.isPublicDomainVerified]
 *    is true and the source URL points at the museum record.
 *  - Because the rights holder has released these images for free reuse,
 *    [DailyArtwork.availableForUse] is true: the detail screen enables
 *    "Ana Ekrana Uygula", which sets the home-screen wallpaper only
 *    (WallpaperManager.FLAG_SYSTEM). Copyright/redistribution notes stay
 *    separate from that personal-use action.
 */
object SampleArtwork {

    val gallery: List<DailyArtwork> = listOf(
        DailyArtwork(
            id = 101,
            title = "Water Lilies (Agapanthus)",
            artist = "Claude Monet",
            year = "c. 1915–26",
            movement = "İzlenimcilik",
            description = "Giverny'deki bahçe havuzunun yüzeyine yayılan nilüferler ve mavi zambak (agapanthus) çiçekleri. Monet bu geç dönem çalışmasında neredeyse hiç ufuk çizgisi kullanmaz; su, gökyüzünün ve bitkilerin yansımalarıyla tek bir yüzey hâline gelir.",
            imageUri = "res://drawable/art_water_lilies",
            sourceUrl = "https://www.clevelandart.org/art/1960.81",
            license = "Kamu malı / CC0 — Cleveland Museum of Art Open Access",
            attribution = "Cleveland Museum of Art, 1960.81",
            isPublicDomainVerified = true,
            availableForUse = true
        ),
        DailyArtwork(
            id = 102,
            title = "Moonlight, Wood Island Light",
            artist = "Winslow Homer",
            year = "1894",
            movement = "Amerikan Gerçekçiliği",
            description = "Maine kıyısında ay ışığı: ufukta Wood Island Light feneri, kayalara vuran dalgalar ve ayın denizdeki gümüşi yansıması. Homer'ın gece denizlerini konu alan geç dönem yağlı boya çalışmalarından.",
            imageUri = "res://drawable/art_moonlight",
            sourceUrl = "https://www.metmuseum.org/art/collection/search/11127",
            license = "Kamu malı / CC0 — The Met Open Access",
            attribution = "The Metropolitan Museum of Art, New York",
            isPublicDomainVerified = true,
            availableForUse = true
        ),
        DailyArtwork(
            id = 103,
            title = "Self-Portrait with a Straw Hat",
            artist = "Vincent van Gogh",
            year = "1887",
            movement = "Post-Empresyonizm",
            description = "Van Gogh'un Paris döneminde yaptığı hasır şapkalı otoportresi: kısa, yönlü fırça darbeleri ve sarı-mavi karşıtlığı. Tuvalin arkasında 'The Potato Peeler' (Patates Soyan Kadın) resmi bulunan çift yüzlü bir çalışmadır.",
            imageUri = "res://drawable/art_self_portrait",
            sourceUrl = "https://www.metmuseum.org/art/collection/search/436532",
            license = "Kamu malı / CC0 — The Met Open Access",
            attribution = "The Metropolitan Museum of Art, New York",
            isPublicDomainVerified = true,
            availableForUse = true
        ),
        DailyArtwork(
            id = 104,
            title = "The Rocky Mountains, Lander's Peak",
            artist = "Albert Bierstadt",
            year = "1863",
            movement = "Hudson Nehri Okulu",
            description = "Amerikan Batı'sının panoramik manzarası: karla kaplı kayalık zirveler, şelale ve göl, ön planda atlarıyla bir Kızılderili kampı. Bierstadt'ın 1859 batı gezisinin ardından yaptığı büyük ölçekli tuval.",
            imageUri = "res://drawable/art_rockies",
            sourceUrl = "https://www.metmuseum.org/art/collection/search/10154",
            license = "Kamu malı / CC0 — The Met Open Access",
            attribution = "The Metropolitan Museum of Art, New York",
            isPublicDomainVerified = true,
            availableForUse = true
        ),
        DailyArtwork(
            id = 105,
            title = "Under the Wave off Kanagawa (The Great Wave)",
            artist = "Katsushika Hokusai",
            year = "c. 1830–32",
            movement = "Ukiyo-e",
            description = "Kanagawa açıklarında yükselen dev dalga, dalgaların arasında üç kayık ve ufukta Fuji Dağı. Hokusai'nin 'Fuji Dağı'nın Otuz Altı Görünümü' serisinin en tanınmış baskısı.",
            imageUri = "res://drawable/art_great_wave",
            sourceUrl = "https://www.metmuseum.org/art/collection/search/39799",
            license = "Kamu malı / CC0 — The Met Open Access",
            attribution = "The Metropolitan Museum of Art, New York",
            isPublicDomainVerified = true,
            availableForUse = true
        ),
        DailyArtwork(
            id = 106,
            title = "Wheat Field with Cypresses",
            artist = "Vincent van Gogh",
            year = "1889",
            movement = "Post-Empresyonizm",
            description = "Saint-Rémy'deki buğday tarlası, serviler ve kıvrılan bulutlar. Van Gogh'un aynı manzarayı birkaç kez resmettiği serinin The Met'teki 1889 tarihli tuvali.",
            imageUri = "res://drawable/art_wheat_field",
            sourceUrl = "https://www.metmuseum.org/art/collection/search/436535",
            license = "Kamu malı / CC0 — The Met Open Access",
            attribution = "The Metropolitan Museum of Art, New York",
            isPublicDomainVerified = true,
            availableForUse = true
        )
    )

    fun byId(id: Long): DailyArtwork? = gallery.firstOrNull { it.id == id }

    fun ofToday(): DailyArtwork {
        // Deterministic daily rotation based on the epoch day so it changes once per day.
        val dayIndex = (System.currentTimeMillis() / 86_400_000L).toInt()
        return gallery[((dayIndex % gallery.size) + gallery.size) % gallery.size]
    }

    val byArtist: Map<String, List<DailyArtwork>> = gallery.groupBy { it.artist }
}
