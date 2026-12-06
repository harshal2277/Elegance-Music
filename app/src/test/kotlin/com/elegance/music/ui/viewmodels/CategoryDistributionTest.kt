package com.elegance.music.ui.viewmodels

import com.elegance.innertube.models.Artist
import com.elegance.innertube.models.SongItem
import com.elegance.music.data.db.CategoryListenStat
import com.elegance.music.data.repository.MusicCategoryClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryDistributionTest {

    @Test
    fun computeCategoryDistribution_returnsEmptyWhenNoStatsAndNoGenres() {
        val shares = HomeViewModel.computeCategoryDistribution(emptyList(), emptySet())
        assertTrue(shares.isEmpty())
    }

    @Test
    fun computeCategoryDistribution_usesEvenStarterSplitWhenNoListeningStats() {
        val two =
            HomeViewModel.computeCategoryDistribution(
                stats = emptyList(),
                preferredGenres = linkedSetOf("Pop", "Jazz", "  "),
            )
        assertEquals(2, two.size)
        assertEquals(50, two[0].percent)
        assertEquals(50, two[1].percent)
        assertTrue(two.all { it.fromSelectionOnly && it.listenedMinutes == 0 })

        val three =
            HomeViewModel.computeCategoryDistribution(
                stats = emptyList(),
                preferredGenres = linkedSetOf("Pop", "Jazz", "Indie"),
            )
        assertEquals(3, three.size)
        assertEquals(100, three.sumOf { it.percent })
        assertEquals(34, three[0].percent)
        assertEquals(33, three[1].percent)
        assertEquals(33, three[2].percent)
        assertTrue(three.all { it.fromSelectionOnly })
    }

    @Test
    fun computeCategoryDistribution_prefersRealListeningStatsAndSumsTo100() {
        val stats =
            listOf(
                CategoryListenStat(category = "Jazz", totalMs = 60_000L, songCount = 1),
                CategoryListenStat(category = "Pop", totalMs = 180_000L, songCount = 3),
                CategoryListenStat(category = "Rock", totalMs = 60_000L, songCount = 1),
            )
        val shares =
            HomeViewModel.computeCategoryDistribution(
                stats = stats,
                preferredGenres = setOf("Classical", "Electronic"),
            )

        assertEquals(3, shares.size)
        assertEquals("Pop", shares[0].name)
        assertEquals(60, shares[0].percent)
        assertEquals(3, shares[0].listenedMinutes)
        assertFalse(shares[0].fromSelectionOnly)

        assertEquals(20, shares[1].percent)
        assertEquals(1, shares[1].listenedMinutes)
        assertEquals(20, shares[2].percent)
        assertEquals(100, shares.sumOf { it.percent })
    }

    @Test
    fun computeCategoryDistribution_largestRemainderHandlesUnevenSplit() {
        val stats =
            listOf(
                CategoryListenStat(category = "Pop", totalMs = 100_000L, songCount = 1),
                CategoryListenStat(category = "Rock", totalMs = 100_000L, songCount = 1),
                CategoryListenStat(category = "Indie", totalMs = 100_000L, songCount = 1),
            )
        val shares = HomeViewModel.computeCategoryDistribution(stats, emptySet())
        assertEquals(3, shares.size)
        assertEquals(100, shares.sumOf { it.percent })
        assertTrue(shares.none { it.fromSelectionOnly })
    }

    @Test
    fun musicCategoryClassifier_respectsHintAndInfersKnownGenres() {
        val hinted =
            SongItem(
                id = "id1",
                title = "Unknown Title",
                artists = listOf(Artist(name = "Some Artist", id = null)),
                thumbnail = "",
            )
        assertEquals("Workout", MusicCategoryClassifier.inferCategory(hinted, hintedCategory = "Workout"))

        val lofi =
            SongItem(
                id = "id2",
                title = "Midnight Lo-Fi Beats to Study",
                artists = listOf(Artist(name = "Chillhop", id = null)),
                thumbnail = "",
            )
        assertEquals("Lo-Fi & Chill", MusicCategoryClassifier.inferCategory(lofi))

        val unknown =
            SongItem(
                id = "id3",
                title = "Track Seven",
                artists = listOf(Artist(name = "Artist X", id = null)),
                thumbnail = "",
            )
        assertEquals("General", MusicCategoryClassifier.inferCategory(unknown))
    }
}
