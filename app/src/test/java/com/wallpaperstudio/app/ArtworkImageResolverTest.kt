package com.wallpaperstudio.app

import com.wallpaperstudio.app.museum.ArtworkImageResolver
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The AIC fallback must never substitute a different painting that merely has a
 * similar title, so the matching rules are pinned down here.
 */
class ArtworkImageResolverTest {

    @Test
    fun `exact artwork title matches a commons file name`() {
        assertTrue(
            ArtworkImageResolver.titleMatches(
                "The Bedroom",
                "Vincent van Gogh - The Bedroom - Google Art Project.jpg"
            )
        )
        assertTrue(
            ArtworkImageResolver.titleMatches(
                "Starry Night and the Astronauts",
                "Alma Thomas - Starry Night and the Astronauts - 1972.jpg"
            )
        )
    }

    @Test
    fun `similar but different titles are rejected`() {
        assertFalse(
            ArtworkImageResolver.titleMatches(
                "Starry Night and the Astronauts",
                "The Starry Night"
            )
        )
        assertFalse(
            ArtworkImageResolver.titleMatches(
                "The Bedroom",
                "Bedroom in Arles, second version"
            )
        )
    }

    @Test
    fun `artist must appear in the candidate metadata`() {
        assertTrue(
            ArtworkImageResolver.artistMatches(
                "Alma Thomas",
                "Alma Thomas - Starry Night and the Astronauts"
            )
        )
        assertFalse(
            ArtworkImageResolver.artistMatches(
                "Alma Thomas",
                "Vincent van Gogh - Starry Night"
            )
        )
        // Unknown artist in the catalogue: any candidate is acceptable.
        assertTrue(ArtworkImageResolver.artistMatches("Bilinmeyen sanatçı", "Some file"))
    }
}
