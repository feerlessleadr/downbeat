package com.feerlessleadr.downbeat.local

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** These tests target the faults seen in another player: a shuffle that stops early or favours the top of a long list. */
class PlayQueueTest {
    private fun ids(n: Int) = List(n) { "id$it" }

    @Test
    fun shuffledQueuePlaysEverySongExactlyOnceAndThenEnds() {
        val all = ids(20_000)
        val q = PlayQueue.of(all, shuffle = true, random = Random(1))
        val played = ArrayList<String>(all.size)
        played.add(q.current!!)
        while (true) played.add(q.next(auto = true) ?: break)
        assertEquals(all.size, played.size)
        assertEquals(all.toSet(), played.toSet())
        assertNull(q.next(auto = true))
    }

    @Test
    fun shuffleDoesNotFavourTheTopOfALongList() {
        val n = 20_000
        val topQuarter = (0 until n / 4).map { "id$it" }.toSet()
        // Over many shuffles, about a quarter of the songs played first must come from the first quarter of the list.
        var fromTop = 0
        var total = 0
        for (seed in 1..50) {
            val q = PlayQueue.of(ids(n), shuffle = true, random = Random(seed))
            for (id in q.ids.take(200)) { total++; if (id in topQuarter) fromTop++ }
        }
        val share = fromTop.toDouble() / total
        assertTrue("share from the top quarter was $share", share in 0.23..0.27)
    }

    @Test
    fun everyPositionIsRoughlyEquallyLikelyForTheFirstSong() {
        val n = 100
        val counts = IntArray(n)
        repeat(20_000) { seed ->
            val q = PlayQueue.of(ids(n), shuffle = true, random = Random(seed))
            counts[q.current!!.removePrefix("id").toInt()]++
        }
        // Expected 200 each; allow a wide band (about 5 standard deviations).
        assertTrue("min ${counts.min()} max ${counts.max()}", counts.min() > 130 && counts.max() < 270)
    }

    @Test
    fun chosenSongStartsAndTheRestAreShuffledAcrossTheWholeList() {
        val all = ids(5_000)
        val q = PlayQueue.of(all, shuffle = true, startId = "id4000", random = Random(7))
        assertEquals("id4000", q.current)
        assertEquals(all.size, q.size)
        assertEquals(all.toSet(), q.ids.toSet())
        // The next songs must not cluster just after the chosen song or near the top.
        val next200 = q.ids.drop(1).take(200).map { it.removePrefix("id").toInt() }
        assertTrue(next200.max() > 3_500 && next200.min() < 1_500)
    }

    @Test
    fun unshuffledStartAtAChosenSongKeepsTheListOrder() {
        val q = PlayQueue.of(ids(10), shuffle = false, startId = "id4")
        assertEquals("id4", q.current)
        assertEquals("id5", q.next())
        assertEquals("id4", q.previous())
        assertEquals(10, q.size)
    }

    @Test
    fun windowIsSmallAndStaysInsideTheList() {
        val q = PlayQueue.of(ids(20_000), shuffle = false)
        assertEquals(listOf("id0", "id1", "id2", "id3", "id4", "id5", "id6", "id7", "id8"), q.window(before = 2, after = 8))
        q.jumpTo(19_999)
        assertEquals(listOf("id19997", "id19998", "id19999"), q.window(before = 2, after = 8))
    }

    @Test
    fun repeatAllStartsAFreshShuffledRoundWithoutRepeatingTheLastSongFirst() {
        val q = PlayQueue.of(ids(50), shuffle = true, random = Random(3))
        q.repeat = RepeatMode.All
        val firstRound = q.ids
        repeat(49) { q.next(auto = true) }
        val last = q.current
        val wrapped = q.next(auto = true)
        assertNotEquals(last, wrapped)
        assertEquals(firstRound.toSet(), q.ids.toSet())
        assertNotEquals(firstRound, q.ids)
    }

    @Test
    fun repeatOneKeepsTheSongOnAutoAdvanceButSkipStillMoves() {
        val q = PlayQueue.of(ids(5), shuffle = false)
        q.repeat = RepeatMode.One
        assertEquals("id0", q.next(auto = true))
        assertEquals("id1", q.next(auto = false))
    }

    @Test
    fun turningShuffleOffAndOnKeepsTheCurrentSong() {
        val q = PlayQueue.of(ids(1_000), shuffle = false, startId = "id500")
        q.setShuffle(true)
        assertEquals("id500", q.current)
        assertEquals(0, q.position)
        assertEquals(1_000, q.size)
        q.next(); q.next()
        val now = q.current
        q.setShuffle(false)
        assertEquals(now, q.current)
        assertEquals(now!!.removePrefix("id").toInt(), q.position)
    }

    @Test
    fun playNextAndAddToEndPlaceSongsCorrectly() {
        val q = PlayQueue.of(ids(3), shuffle = false)
        q.playNext("x")
        q.addToEnd("y")
        assertEquals(listOf("id0", "x", "id1", "id2", "y"), q.ids)
        assertEquals("x", q.next())
    }

    @Test
    fun emptyQueueIsSafe() {
        val q = PlayQueue.of(emptyList(), shuffle = true)
        assertTrue(q.isEmpty)
        assertNull(q.current)
        assertNull(q.next())
        assertNull(q.previous())
        assertTrue(q.window().isEmpty())
        q.addToEnd("a")
        assertEquals("a", q.current)
        assertFalse(q.isEmpty)
    }
}
