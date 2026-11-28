package com.feerlessleadr.downbeat.data

import com.feerlessleadr.downbeat.ma.AdminUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class UsrStore(var session: Session?) : SessionStore {
    override fun load() = session
    override fun save(session: Session) { this.session = session }
    override fun clear() { session = null }
}

class UserRulesTest {
    private fun u(id: String, role: String = "user", enabled: Boolean = true) = AdminUser(userId = id, username = id, role = role, enabled = enabled)

    private val me = u("me", "admin")
    private val other = u("other", "admin")
    private val kid = u("kid", "user")

    @Test fun yourOwnAccountCannotBeDeletedTurnedOffOrChanged() {
        val users = listOf(me, other, kid)
        assertFalse(UserRules.canDelete(me, "me", users))
        assertFalse(UserRules.canTurnOff(me, "me", users))
        assertFalse(UserRules.canChangeRole(me, "me", users))
        assertTrue(UserRules.canDelete(kid, "me", users))
        assertTrue(UserRules.canTurnOff(kid, "me", users))
        assertTrue(UserRules.canChangeRole(kid, "me", users))
    }

    @Test fun theLastEnabledAdministratorIsProtectedEvenFromAnotherAccount() {
        // "me" is a plain user here and "other" is the only administrator.
        val users = listOf(u("me"), other, kid)
        assertTrue(UserRules.isLastAdmin(other, users))
        assertFalse(UserRules.canDelete(other, "me", users))
        assertFalse(UserRules.canTurnOff(other, "me", users))
        assertFalse(UserRules.canChangeRole(other, "me", users))
        // With a second enabled administrator neither is the last.
        assertTrue(UserRules.canDelete(other, "me", users + u("third", "admin")))
        // A disabled administrator does not count as a way in.
        assertTrue(UserRules.isLastAdmin(other, users + u("old", "admin", enabled = false)))
    }

    @Test fun turningOnIsOnlyOfferedForADisabledAccount() {
        assertTrue(UserRules.canTurnOn(u("a", enabled = false)))
        assertFalse(UserRules.canTurnOn(kid))
        assertFalse(UserRules.canTurnOff(u("a", enabled = false), "me", listOf(me)))
    }

    @Test fun ifTheAppDoesNotKnowWhoItIsNothingIsTreatedAsYou() {
        assertFalse(UserRules.isSelf(kid, null))
        assertTrue(UserRules.canDelete(kid, null, listOf(me, kid)))
    }

    @Test fun whyNotExplainsInWords() {
        val users = listOf(u("me"), other)
        assertTrue(UserRules.whyNot(me, "me", listOf(me, other))!!.contains("your own account"))
        assertTrue(UserRules.whyNot(other, "me", users)!!.contains("only administrator"))
        assertNull(UserRules.whyNot(kid, "me", users + kid))
    }

    @Test fun roleChoicesAreTheOnesInUseAndAdminAndUser() {
        assertEquals(listOf("guest", "admin", "user"), UserRules.roleChoices(listOf(u("a", "guest"), u("b", ""), u("c", "guest"))))
        assertEquals(listOf("admin", "user"), UserRules.roleChoices(emptyList()))
        assertEquals(listOf("admin", "user"), UserRules.roleChoices(listOf(me, kid)))
    }

    @Test fun newUserDetailsAreCheckedBeforeAskingTheServer() {
        assertEquals("Enter a username.", UserRules.newUserProblem("  ", "x"))
        assertEquals("A username cannot contain spaces.", UserRules.newUserProblem("a b", "x"))
        assertEquals("Enter a password.", UserRules.newUserProblem("ab", " "))
        assertNull(UserRules.newUserProblem("ab", "secret"))
    }
}

class ServerUserControllerTest {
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
        repo = MusicRepository(OkHttpClient(), UsrStore(Session(fake.url(), "good")), scope, requireHttps = false, backoffMs = listOf(50))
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

    @Test fun creatingAUserSendsOnlyTheFieldsGiven() = runBlocking {
        online()
        assertNull(controller.createUser("  kid  ", "secret", "user", "Kid"))
        val a = args("auth/user/create")
        assertEquals("kid", a["username"]!!.jsonPrimitive.content)
        assertEquals("secret", a["password"]!!.jsonPrimitive.content)
        assertEquals("user", a["role"]!!.jsonPrimitive.content)
        assertEquals("Kid", a["display_name"]!!.jsonPrimitive.content)
        assertNull(controller.createUser("solo", "pw", null, " "))
        val b = args("auth/user/create")
        assertFalse("role" in b)
        assertFalse("display_name" in b)
    }

    @Test fun roleAndPasswordChangesAreOneFieldEach() = runBlocking {
        online()
        assertNull(controller.setUserRole("u1", "admin"))
        val r = args("auth/user/update")
        assertEquals(setOf("user_id", "role"), r.keys)
        assertNull(controller.setUserPassword("u1", "newpw"))
        val p = args("auth/user/update")
        assertEquals(setOf("user_id", "password"), p.keys)
    }

    @Test fun turnOnTurnOffAndDeleteSendTheUserId() = runBlocking {
        online()
        assertNull(controller.turnUserOff("u1"))
        assertEquals("u1", args("auth/user/disable")["user_id"]!!.jsonPrimitive.content)
        assertNull(controller.turnUserOn("u1"))
        assertEquals("u1", args("auth/user/enable")["user_id"]!!.jsonPrimitive.content)
        assertNull(controller.deleteUser("u2"))
        assertEquals("u2", args("auth/user/delete")["user_id"]!!.jsonPrimitive.content)
    }

    @Test fun whoAmIReadsTheSignedInUserAndFailsQuietly() = runBlocking {
        assertNull(controller.whoAmI())
        online()
        fake.results["auth/me"] = """{"user_id":"u-me","username":"kev","role":"admin"}"""
        assertEquals("u-me", controller.whoAmI())
        fake.errors["auth/me"] = "nope"
        assertNull(controller.whoAmI())
    }

    @Test fun aRefusalComesBackAsTheServersMessage() = runBlocking {
        online()
        fake.errors["auth/user/create"] = "Username already exists"
        assertEquals("Username already exists", controller.createUser("kid", "pw", null, null))
    }
}
