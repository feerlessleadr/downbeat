package com.feerlessleadr.downbeat.data

import com.feerlessleadr.downbeat.ma.AdminUser

/**
 * The safety rules for managing users, with no Android in them so they can be tested. The aim is that nobody can lock
 * themselves, or everyone, out of the server from this app:
 * - your own account cannot be deleted, turned off or have its role changed here (do that from another account);
 * - the last enabled administrator cannot be deleted, turned off or lose the admin role.
 * The role name "admin" is the server's own word as far as is known; if no user has exactly that role the last-admin rule
 * simply does not apply (docs/server-admin-research.md lists this as unverified).
 */
object UserRules {
    const val ADMIN = "admin"

    fun isSelf(user: AdminUser, myUserId: String?): Boolean = myUserId != null && user.userId == myUserId

    /** True when [user] is the only enabled administrator. */
    fun isLastAdmin(user: AdminUser, users: List<AdminUser>): Boolean =
        user.enabled && user.role == ADMIN && users.count { it.enabled && it.role == ADMIN } <= 1

    fun canDelete(user: AdminUser, myUserId: String?, users: List<AdminUser>): Boolean =
        !isSelf(user, myUserId) && !isLastAdmin(user, users)

    fun canTurnOff(user: AdminUser, myUserId: String?, users: List<AdminUser>): Boolean =
        user.enabled && !isSelf(user, myUserId) && !isLastAdmin(user, users)

    fun canTurnOn(user: AdminUser): Boolean = !user.enabled

    fun canChangeRole(user: AdminUser, myUserId: String?, users: List<AdminUser>): Boolean =
        !isSelf(user, myUserId) && !isLastAdmin(user, users)

    /** Why an action is not offered, in words, or null when it is allowed. */
    fun whyNot(user: AdminUser, myUserId: String?, users: List<AdminUser>): String? = when {
        isSelf(user, myUserId) -> "This is your own account. Change it from another account so you cannot lock yourself out."
        isLastAdmin(user, users) -> "This is the only administrator. Make someone else an administrator first."
        else -> null
    }

    /** The roles to choose from: the ones already in use, plus the two everyone expects. Order is stable. */
    fun roleChoices(users: List<AdminUser>): List<String> =
        (users.map { it.role }.filter { it.isNotBlank() } + listOf(ADMIN, "user")).distinct()

    /** A problem with a new account's details that can be told before asking the server, or null. */
    fun newUserProblem(username: String, password: String): String? = when {
        username.isBlank() -> "Enter a username."
        username.any { it.isWhitespace() } -> "A username cannot contain spaces."
        password.isBlank() -> "Enter a password."
        else -> null
    }
}
