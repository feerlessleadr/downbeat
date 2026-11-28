package com.feerlessleadr.downbeat.data

import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryTabsTest {
    @Test fun radioIsOffByDefaultAndNothingMeansDefault() {
        assertEquals(listOf("albums", "artists", "playlists", "tracks"), LibraryTabs.DEFAULT)
        assertEquals(LibraryTabs.DEFAULT, LibraryTabs.sanitize(emptyList()))
        assertEquals(LibraryTabs.DEFAULT, LibraryTabs.decode(null))
    }

    @Test fun unknownAndRepeatedTabsAreDroppedAndTheOrderIsKept() {
        assertEquals(listOf("tracks", "albums"), LibraryTabs.sanitize(listOf("tracks", "bogus", "albums", "tracks")))
        assertEquals(listOf("radios", "artists"), LibraryTabs.decode(LibraryTabs.encode(listOf("radios", "artists"))))
    }

    @Test fun theSummaryFollowsTheShownTabsAndSkipsUnknownCounts() {
        val counts = mapOf("albums" to 1, "artists" to 1480, "tracks" to 2)
        assertEquals("1 album · 1,480 artists · 2 tracks", LibraryTabs.summary(listOf("albums", "artists", "playlists", "tracks"), counts))
        assertEquals("1,480 artists", LibraryTabs.summary(listOf("artists"), counts))
        assertEquals("", LibraryTabs.summary(listOf("radios"), counts))
    }
}

class DetailSummaryTest {
    private fun track(seconds: Int) = com.feerlessleadr.downbeat.ma.MediaItem(itemId = "t$seconds", provider = "p", mediaType = "track", name = "t", duration = seconds)

    @Test fun anAlbumSaysHowManyTracksAndHowLong() {
        val album = com.feerlessleadr.downbeat.ma.MediaItem(itemId = "a", provider = "p", mediaType = "album", name = "A")
        assertEquals("2 tracks · 7 min", com.feerlessleadr.downbeat.ui.detailSummary(album, listOf(track(200), track(220))))
        assertEquals("1 track · 1 h 5 min", com.feerlessleadr.downbeat.ui.detailSummary(album, listOf(track(3900))))
        assertEquals("", com.feerlessleadr.downbeat.ui.detailSummary(album, emptyList()))
    }

    @Test fun anArtistCountsAlbums() {
        val artist = com.feerlessleadr.downbeat.ma.MediaItem(itemId = "x", provider = "p", mediaType = "artist", name = "X")
        val album = com.feerlessleadr.downbeat.ma.MediaItem(itemId = "a", provider = "p", mediaType = "album", name = "A")
        assertEquals("1 album", com.feerlessleadr.downbeat.ui.detailSummary(artist, listOf(album)))
        assertEquals("2 albums", com.feerlessleadr.downbeat.ui.detailSummary(artist, listOf(album, album)))
    }
}
