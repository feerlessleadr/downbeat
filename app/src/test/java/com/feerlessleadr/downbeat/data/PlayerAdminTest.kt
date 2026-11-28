package com.feerlessleadr.downbeat.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class PlrStore(var session: Session?) : SessionStore {
    override fun load() = session
    override fun save(session: Session) { this.session = session }
    override fun clear() { session = null }
}

class PlayerAdminTest {
    private val fake = FakeMaServer()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var repo: MusicRepository
    private lateinit var controller: ServerController

    @Before fun setUp() {
        fake.start()
        fake.tokens.add("good")
        fake.results["players/all"] = "[]"
        fake.results["player_queues/all"] = "[]"
        fake.results["config/providers"] = "[]"
        repo = MusicRepository(OkHttpClient(), PlrStore(Session(fake.url(), "good")), scope, requireHttps = false, backoffMs = listOf(50))
        controller = ServerController(repo)
    }

    @After fun tearDown() {
        repo.signOut()
        scope.cancel()
        fake.stop()
    }

    private fun online() = runBlocking {
        repo.start()
        withTimeout(10_000) { repo.state.first { it.phase == Phase.Online } }
    }

    private fun args(command: String) = fake.received.last { it.first == command }.second!!

    @Test fun playersAreListedWithTheNameTheServerGave() = runBlocking {
        online()
        fake.results["config/players"] =
            """[{"player_id":"p1","provider":"sonos","enabled":true,"name":"Kitchen","default_name":"Sonos One"},
                {"player_id":"p2","provider":"chromecast","enabled":false,"default_name":"TV"},
                {"player_id":"p3","provider":"x"}]"""
        val list = controller.players()
        assertEquals(listOf("Kitchen", "TV", "p3"), list.map { it.displayName })
        assertTrue(!list[1].enabled)
        val a = args("config/players")
        assertEquals(true, a["include_disabled"]!!.jsonPrimitive.boolean)
        assertEquals(true, a["include_unavailable"]!!.jsonPrimitive.boolean)
    }

    @Test fun turnOnOffForgetAndSaveSendThePlayerId() = runBlocking {
        online()
        assertNull(controller.turnPlayerOff("p1"))
        val off = args("config/players/save")
        assertEquals("p1", off["player_id"]!!.jsonPrimitive.content)
        assertEquals(false, off["values"]!!.jsonObject["enabled"]!!.jsonPrimitive.boolean)
        assertNull(controller.turnPlayerOn("p1"))
        assertEquals(true, args("config/players/save")["values"]!!.jsonObject["enabled"]!!.jsonPrimitive.boolean)
        assertNull(controller.forgetPlayer("p2"))
        assertEquals("p2", args("config/players/remove")["player_id"]!!.jsonPrimitive.content)
        assertNull(controller.savePlayer("p1", mapOf("name" to JsonPrimitive("Den"))))
        assertEquals("Den", args("config/players/save")["values"]!!.jsonObject["name"]!!.jsonPrimitive.content)
    }

    @Test fun aSettingsFormAndAButtonComeFromThePlayerCommands() = runBlocking {
        online()
        fake.results["config/players/get_entries"] = """[{"key":"name","type":"string","label":"Name"}]"""
        val loaded = controller.playerEntries("p1") as EntriesResult.Loaded
        assertEquals("name", loaded.entries.single().key)
        assertEquals("p1", args("config/players/get_entries")["player_id"]!!.jsonPrimitive.content)
        fake.results["config/players/invoke_action"] = """{"message":"Done"}"""
        assertEquals("Done", controller.playerAction("p1", "go").message)
        assertEquals("go", args("config/players/invoke_action")["action"]!!.jsonPrimitive.content)
    }
}

class LibraryCountTest {
    private val fake = FakeMaServer()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var repo: MusicRepository

    @Before fun setUp() {
        fake.start()
        fake.tokens.add("good")
        fake.results["players/all"] = "[]"
        fake.results["player_queues/all"] = "[]"
        fake.results["config/providers"] = "[]"
        repo = MusicRepository(OkHttpClient(), PlrStore(Session(fake.url(), "good")), scope, requireHttps = false, backoffMs = listOf(50))
    }

    @After fun tearDown() {
        repo.signOut()
        scope.cancel()
        fake.stop()
    }

    @Test fun countsComeFromTheCountCommandOfEachKind() = runBlocking {
        repo.start()
        withTimeout(10_000) { repo.state.first { it.phase == Phase.Online } }
        fake.results["music/albums/count"] = "312"
        fake.results["music/radios/count"] = "null"
        val source = LibrarySource(repo)
        assertEquals(312, source.count("albums"))
        assertEquals(0, source.count("radios"))
        assertTrue(fake.received.any { it.first == "music/albums/count" })
    }
}
