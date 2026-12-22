package com.feerlessleadr.downbeat.ma

import org.junit.Assert.assertEquals
import org.junit.Test

class LenientIntTest {
    @Test
    fun `durations sent as floats still decode (server 2_11)`() {
        val json = """{"player_id":"p1","volume_level":40.0,"current_media":{"uri":"x","duration":92.0}}"""
        val p = MaJson.decodeFromString(Player.serializer(), json)
        assertEquals(92, p.currentMedia?.duration)
        assertEquals(40, p.volumeLevel)
    }

    @Test
    fun `whole numbers still decode`() {
        val p = MaJson.decodeFromString(Player.serializer(), """{"player_id":"p1","volume_level":40}""")
        assertEquals(40, p.volumeLevel)
    }
}
