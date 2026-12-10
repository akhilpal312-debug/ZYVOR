package com.akhilpal.zyvor

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Small guard test for [ContentSafety].
 *
 * It checks the three things the guard must do: stop adult titles, stop adult links and
 * categories, and let normal titles through (no over-blocking).
 */
class ContentSafetyTest {

    @Test
    fun adultTitlesAreBlocked() {
        val adultTitles = listOf(
            "Porn Star",
            "Desi Sex Video",
            "Hot Bhabhi",
            "XXX Nights",
            "Hentai Collection",
            "Bold Web Series 2024",
            "Blue Film Classic",
        )
        adultTitles.forEach { title ->
            assertTrue("expected blocked: $title", ContentSafety.isBlockedText(title))
        }
    }

    @Test
    fun normalTitlesPass() {
        val normalTitles = listOf(
            "Bhabhi Ji Ghar Par Hain",
            "Sex Education",
            "Essex Boys",
            "Hardcore Henry",
            "Adulting",
            "Gangubai Kathiawadi",
            "The Office",
        )
        normalTitles.forEach { title ->
            assertFalse("expected allowed: $title", ContentSafety.isBlockedText(title))
        }
    }

    @Test
    fun adultLinksAreBlockedAndSafeLinksPass() {
        assertTrue(ContentSafety.isBlockedLink("https://www.pornhub.com/view_video.php?viewkey=1"))
        assertTrue(ContentSafety.isBlockedLink("https://xhamster.com/videos/123"))
        assertTrue(ContentSafety.isBlockedLink("http://xnxx.com/video-1"))

        assertFalse(ContentSafety.isBlockedLink("https://images.example.com/poster.jpg"))
        assertFalse(ContentSafety.isBlockedLink("https://www.netflix.com/title/80100172"))
        assertFalse(ContentSafety.isBlockedLink(null))
        assertFalse(ContentSafety.isBlockedLink(""))
    }

    @Test
    fun adultGenresAreBlockedAndDramaPasses() {
        assertTrue(ContentSafety.isBlockedGenre("Adult"))
        assertTrue(ContentSafety.isBlockedGenre("18+"))
        assertTrue(ContentSafety.isBlockedGenre("Hentai"))
        assertTrue(ContentSafety.isBlockedGenre("Erotic"))

        assertFalse(ContentSafety.isBlockedGenre("Drama"))
        assertFalse(ContentSafety.isBlockedGenre("Action & Adventure"))
        assertFalse(ContentSafety.isBlockedGenre(""))
        assertFalse(ContentSafety.isBlockedGenre(null))
    }

    @Test
    fun adultPostRowIsBlockedAndNormalPostPasses() {
        val adultPost = mapOf(
            "title" to "Hot Web Series 2024",
            "link" to "https://provider.example.com/watch/1",
            "image" to "https://provider.example.com/poster.jpg",
        )
        val normalPost = mapOf(
            "title" to "Bhabhi Ji Ghar Par Hain",
            "link" to "https://provider.example.com/watch/2",
            "genre" to "Comedy",
        )
        val adultLinkPost = mapOf(
            "title" to "Some Show",
            "link" to "https://pornhub.com/watch/3",
        )

        assertTrue(ContentSafety.isBlockedPost(adultPost))
        assertTrue(ContentSafety.isBlockedPost(adultLinkPost))
        assertFalse(ContentSafety.isBlockedPost(normalPost))
        assertFalse(ContentSafety.isBlockedPost(emptyMap()))
    }

    @Test
    fun catalogRowWithAdultFilterIsBlocked() {
        assertTrue(ContentSafety.isBlockedCatalogRow(mapOf("title" to "Latest", "filter" to "xxx")))
        assertTrue(ContentSafety.isBlockedCatalogRow(mapOf("title" to "Adult Movies")))
        assertFalse(ContentSafety.isBlockedCatalogRow(mapOf("title" to "Trending", "filter" to "trending")))
    }

    @Test
    fun visibleListsDropOnlyBlockedRows() {
        val rows = listOf(
            mapOf("title" to "Trending", "filter" to "trending"),
            mapOf("title" to "Porn", "filter" to "porn"),
            mapOf("title" to "Action", "filter" to "action"),
        )
        val visible = ContentSafety.visibleCatalog(rows)
        assertTrue(visible.size == 2)
        assertTrue(visible.none { it["title"] == "Porn" })
    }
}
