package com.feerlessleadr.downbeat.data

import com.feerlessleadr.downbeat.ma.MaApi
import com.feerlessleadr.downbeat.ma.MaException
import kotlinx.coroutines.CancellationException

/** What reading a text from the server gave: the text, or a sentence saying why not. */
sealed interface TextResult {
    data class Text(val text: String) : TextResult
    data class Failed(val message: String) : TextResult
}

/**
 * Server admin actions (administrators only): background tasks, library sync, access tokens. Every action returns null on
 * success or a short sentence to show the person (the server's own message when it gave one). Nothing here has been tried
 * on the real server yet: see docs/server-admin-research.md.
 */
class ServerController(private val repo: MusicRepository) {
    suspend fun runTask(id: String): String? = run { it.runTask(id) }
    suspend fun cancelTask(id: String): String? = run { it.cancelTask(id) }
    suspend fun retryTask(id: String): String? = run { it.retryTask(id) }
    suspend fun clearFinishedTasks(): String? = run { it.clearFinishedTasks() }
    suspend fun setTaskEnabled(id: String, enabled: Boolean): String? = run { it.setTaskEnabled(id, enabled) }
    suspend fun syncAllLibraries(): String? = run { it.syncAllLibraries() }
    suspend fun revokeToken(tokenId: String): String? = run { it.revokeToken(tokenId) }

    // ---- Users. The safety rules (own account, last administrator) are in UserRules and are checked by the screen. ----

    suspend fun createUser(username: String, password: String, role: String?, displayName: String?): String? =
        run { it.createUser(username.trim(), password, role, displayName?.trim()) }

    suspend fun setUserRole(userId: String, role: String): String? = run { it.setUserRole(userId, role) }
    suspend fun setUserPassword(userId: String, password: String): String? = run { it.setUserPassword(userId, password) }
    suspend fun turnUserOn(userId: String): String? = run { it.enableUser(userId) }
    suspend fun turnUserOff(userId: String): String? = run { it.disableUser(userId) }
    suspend fun deleteUser(userId: String): String? = run { it.deleteUser(userId) }

    // ---- Players (config/players/*). ----

    suspend fun players(): List<com.feerlessleadr.downbeat.ma.PlayerConfig> =
        (repo.api ?: throw IllegalStateException("offline")).playerConfigs()

    suspend fun turnPlayerOn(playerId: String): String? = run { it.setPlayerEnabled(playerId, true) }
    suspend fun turnPlayerOff(playerId: String): String? = run { it.setPlayerEnabled(playerId, false) }
    suspend fun forgetPlayer(playerId: String): String? = run { it.forgetPlayer(playerId) }
    suspend fun savePlayer(playerId: String, values: Map<String, kotlinx.serialization.json.JsonElement?>): String? =
        run { it.savePlayerValues(playerId, values) }

    /** The settings form of one player. */
    suspend fun playerEntries(playerId: String): EntriesResult {
        val api = repo.api ?: return EntriesResult.Failed("Not connected to the server.")
        return try {
            EntriesResult.Loaded(api.playerEntries(playerId))
        } catch (e: CancellationException) {
            throw e
        } catch (e: MaException) {
            EntriesResult.Failed(e.message ?: "The server refused that.")
        } catch (e: Exception) {
            EntriesResult.Failed("Could not read the settings. Try again.")
        }
    }

    /** Runs a button of a player's settings form. */
    suspend fun playerAction(playerId: String, action: String): ActionOutcome {
        val api = repo.api ?: return ActionOutcome(error = "Not connected to the server.")
        return try {
            parseActionResult(api.invokePlayerAction(playerId, action))
        } catch (e: CancellationException) {
            throw e
        } catch (e: MaException) {
            ActionOutcome(error = e.message ?: "The server refused that.")
        } catch (e: Exception) {
            ActionOutcome(error = "Something went wrong. Try again.")
        }
    }

    /** Who this app is signed in as, for the safety rules; null when it could not be read. */
    suspend fun whoAmI(): String? {
        val api = repo.api ?: return null
        return try {
            api.currentUser().userId
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    suspend fun taskLog(id: String): TextResult {
        val api = repo.api ?: return TextResult.Failed("Not connected to the server.")
        return try {
            TextResult.Text(api.taskLog(id))
        } catch (e: CancellationException) {
            throw e
        } catch (e: MaException) {
            TextResult.Failed(e.message ?: "The server refused that.")
        } catch (e: Exception) {
            TextResult.Failed("Something went wrong. Try again.")
        }
    }

    private suspend fun run(block: suspend (MaApi) -> Unit): String? {
        val api = repo.api ?: return "Not connected to the server."
        return try {
            block(api)
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: MaException) {
            e.message ?: "The server refused that."
        } catch (e: Exception) {
            "Something went wrong. Try again."
        }
    }
}
