package com.wallpaperstudio.app

import com.wallpaperstudio.app.credentials.ApiProviderId
import com.wallpaperstudio.app.data.local.RotationHistoryEntity
import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.domain.model.RightsStatus
import com.wallpaperstudio.app.domain.model.RotationStrategy
import com.wallpaperstudio.app.museum.MiniJson
import com.wallpaperstudio.app.museum.asObject
import com.wallpaperstudio.app.museum.child
import com.wallpaperstudio.app.museum.children
import com.wallpaperstudio.app.museum.flickrArtwork
import com.wallpaperstudio.app.museum.npsArtwork
import com.wallpaperstudio.app.museum.wallhavenArtwork
import com.wallpaperstudio.app.motion.MotionSourceId
import com.wallpaperstudio.app.worker.DailyRotationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderExpansionTest {

    @Test
    fun removedProvidersAreAbsentFromEveryRegistry() {
        for (key in listOf("nasa", "inaturalist", "polyhaven")) {
            assertNull("museum source $key", MuseumSourceId.fromKey(key))
            assertNull("api provider $key", ApiProviderId.fromKey(key))
            assertNull("motion source $key", MotionSourceId.entries.firstOrNull { it.key == key })
        }
    }

    @Test
    fun npsMapperKeepsParkImageAndAttribution() {
        val json = MiniJson.parseObject(
            """{"id":"yell","fullName":"Yellowstone","url":"https://www.nps.gov/yell/index.htm",
               "images":[{"url":"https://www.nps.gov/subjects/yell/photo.jpg",
               "title":"Grand Prismatic","credit":"NPS / C. Gansecki"}]}"""
        )!!
        val art = npsArtwork(json)!!
        assertEquals("Grand Prismatic", art.title)
        assertEquals("NPS / C. Gansecki", art.attribution)
        assertEquals(RightsStatus.OPEN_ACCESS, art.rights)
        assertTrue(art.hasImage)
    }

    @Test
    fun flickrRejectsAllRightsReservedAndNdLicences() {
        fun record(license: String) = MiniJson.parseObject(
            """{"id":"123","title":"Mountain","owner":"u1","ownername":"Photographer",
               "license":"$license","url_l":"https://live.staticflickr.com/1/123_b.jpg",
               "url_z":"https://live.staticflickr.com/1/123_z.jpg"}"""
        )!!
        assertNull(flickrArtwork(record("0")))
        assertNull(flickrArtwork(record("3")))
        assertNull(flickrArtwork(record("6")))
        val art = flickrArtwork(record("4"))!!
        assertEquals("Photographer", art.artist)
        assertTrue(art.attribution.contains("CC BY"))
        assertEquals(RightsStatus.RESTRICTED, art.rights)
    }

    @Test
    fun wallhavenIsSfwOnlyAndNeverClaimedAsCc0() {
        val nsfw = MiniJson.parseObject(
            """{"id":"abc","purity":"nsfw","path":"https://w.wallhaven.cc/a/abc.jpg",
               "dimension_x":1920,"dimension_y":1080}"""
        )!!
        assertNull(wallhavenArtwork(nsfw))
        val sfw = MiniJson.parseObject(
            """{"id":"def","purity":"sfw","path":"https://w.wallhaven.cc/d/def.jpg",
               "thumbs":{"large":"https://th.wallhaven.cc/lg/d/def.jpg"},
               "category":"general","dimension_x":2560,"dimension_y":1440,
               "uploader":{"username":"artist"}}"""
        )!!
        val art = wallhavenArtwork(sfw)!!
        assertEquals(RightsStatus.UNKNOWN, art.rights)
        assertTrue(art.attribution.contains("artist"))
    }

    @Test
    fun rotationExcludesRecentDuplicatesAndBalancesProviders() {
        val now = 1_800_000_000_000L
        val candidates = listOf("a:1", "a:2", "b:1", "b:2")
        val recent = listOf(
            RotationHistoryEntity(contentType = "static", providerId = "a", remoteItemId = "1",
                contentHash = "a:1", selectedAt = now - 86_400_000L),
            RotationHistoryEntity(contentType = "static", providerId = "a", remoteItemId = "2",
                contentHash = "a:2", selectedAt = now - 86_400_000L)
        )
        val picked = DailyRotationEngine.pick(
            candidates = candidates,
            recent = recent,
            now = now,
            strategy = RotationStrategy.BALANCED,
            keyOf = { it },
            providerOf = { it.substringBefore(':') }
        )
        assertNotNull(picked)
        assertTrue(picked!!.startsWith("b:"))
    }

    @Test
    fun categoryStrategyPrefersLeastRecentlyUsedCategory() {
        val now = 1_800_000_000_000L
        val candidates = listOf("n" to "NATURE", "m" to "MOUNTAIN")
        val recent = listOf(
            RotationHistoryEntity(contentType = "static", providerId = "x", remoteItemId = "n",
                contentHash = "n", category = "NATURE", selectedAt = now - 1_000L)
        )
        val picked = DailyRotationEngine.pick(
            candidates = candidates,
            recent = recent,
            now = now,
            strategy = RotationStrategy.CATEGORY,
            keyOf = { it.first },
            providerOf = { it.first },
            categoryOf = { it.second }
        )
        assertEquals("m", picked?.first)
    }

    @Test
    fun rotationReturnsNullWhenNoFreshCandidateExists() {
        val now = 1_800_000_000_000L
        val recent = listOf(
            RotationHistoryEntity(contentType = "static", providerId = "a", remoteItemId = "1",
                contentHash = "a:1", selectedAt = now - 1_000L)
        )
        assertNull(DailyRotationEngine.pick(
            candidates = listOf("a:1"), recent = recent, now = now,
            keyOf = { it }, providerOf = { it.substringBefore(':') }
        ))
    }

    @Test
    fun olderHistoryOutsideThirtyDayWindowIsIgnored() {
        val now = 1_800_000_000_000L
        val old = RotationHistoryEntity(contentType = "static", providerId = "a", remoteItemId = "1",
            contentHash = "a:1", selectedAt = now - 31L * 86_400_000L)
        assertEquals("a:1", DailyRotationEngine.pick(
            candidates = listOf("a:1"), recent = listOf(old), now = now,
            keyOf = { it }, providerOf = { it.substringBefore(':') }
        ))
    }

    @Test
    fun wikimediaMetadataKeepsLicenseAndUploaderFields() {
        val info = MiniJson.parseObject(
            """{"mime":"video/webm","url":"https://upload.wikimedia.org/o.webm",
               "extmetadata":{"LicenseShortName":{"value":"CC BY-SA"},
               "Artist":{"value":"<a>Wikimedia user</a>"}}}"""
        )!!
        val licence = info.child("extmetadata")?.child("LicenseShortName")?.asObject()?.get("value")
        assertEquals("CC BY-SA", licence)
        assertTrue(info.child("extmetadata")?.child("Artist")?.asObject()?.get("value")
            .toString().contains("Wikimedia user"))
    }
}
