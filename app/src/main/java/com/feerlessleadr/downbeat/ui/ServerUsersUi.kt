package com.feerlessleadr.downbeat.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import com.feerlessleadr.downbeat.data.formatWhen
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.feerlessleadr.downbeat.R
import com.feerlessleadr.downbeat.data.UserRules
import com.feerlessleadr.downbeat.ma.AdminUser

private fun nameOf(user: AdminUser) = user.displayName?.takeIf { it.isNotBlank() } ?: user.username

/**
 * A password box with the little eye that shows or hides what was typed, so a password can be checked before it is
 * saved. Hidden by default. The text is passed on as typed and never kept by this box beyond the dialog.
 */
@Composable
fun PasswordField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    painterResource(if (visible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                    contentDescription = if (visible) "Hide the password" else "Show the password",
                )
            }
        },
        modifier = modifier,
    )
}

/** Roles as one row of joined buttons with the chosen role highlighted. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoleSelector(roles: List<String>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        roles.forEachIndexed { index, role ->
            SegmentedButton(
                selected = role == selected,
                onClick = { onSelect(role) },
                shape = SegmentedButtonDefaults.itemShape(index, roles.size),
                label = { Text(role.replaceFirstChar { it.uppercase() }, maxLines = 1) },
            )
        }
    }
}

/**
 * What can be done to one user, as a sheet that slides up over the list: an avatar and name with small status pills, a
 * grouped card of actions with icons, and the dangerous one (delete) set apart. Anything that could lock someone out is
 * not offered, and a short note says why (see [UserRules]): your own account, and the only administrator. Swipe it down
 * to close.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserActionsDialog(
    user: AdminUser,
    myUserId: String?,
    users: List<AdminUser>,
    onTurnOn: () -> Unit,
    onTurnOff: () -> Unit,
    roleChoices: List<String>,
    onSetRole: (String) -> Unit,
    onSetPassword: (String) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    var page by remember { mutableStateOf(UserPage.Main) }
    val why = UserRules.whyNot(user, myUserId, users)
    val canToggle = UserRules.canTurnOn(user) || UserRules.canTurnOff(user, myUserId, users)
    val line = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetScope = rememberCoroutineScope()
    fun closeThen(action: () -> Unit) { sheetScope.launch { sheetState.hide() }.invokeOnCompletion { action() } }
    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheetState) {
        BackHandler(enabled = page != UserPage.Main) { page = UserPage.Main }
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState())) {
            // Header: avatar, name, username, pills, joined date.
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        nameOf(user).take(1).uppercase(), style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(nameOf(user), style = MaterialTheme.typography.titleLarge)
                Text(user.username, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill(user.role.ifBlank { "user" }.replaceFirstChar { it.uppercase() }, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                    if (user.enabled) {
                        Pill("Active", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                    } else {
                        Pill("Turned off", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                    }
                    if (UserRules.isSelf(user, myUserId)) {
                        Pill("You", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Text(
                    "Joined ${formatWhen(user.createdAt)}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp),
                )
            }
            Spacer(Modifier.height(16.dp))

            AnimatedContent(
                targetState = page,
                transitionSpec = { (fadeIn(tween(220, delayMillis = 90)) togetherWith fadeOut(tween(90))).using(SizeTransform(clip = false)) },
                label = "userPage",
            ) { shown -> when (shown) {
                UserPage.Role -> RolePage(user, roleChoices, onBack = { page = UserPage.Main }, onSave = { r -> closeThen { onSetRole(r) } })
                UserPage.Password -> PasswordPage(onBack = { page = UserPage.Main }, onSave = { pw -> closeThen { onSetPassword(pw) } })
                UserPage.Delete -> DeletePage(user, onBack = { page = UserPage.Main }, onConfirm = { closeThen(onDelete) })
                UserPage.Main -> Column {
            // Why something is missing.
            why?.let {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(painterResource(R.drawable.ic_lock), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 10.dp))
                }
                Spacer(Modifier.height(12.dp))
            }

            // The safe actions, in one grouped card.
            Surface(shape = RoundedCornerShape(12.dp), border = BorderStroke(0.5.dp, line), color = MaterialTheme.colorScheme.surface) {
                Column {
                    if (canToggle) {
                        SheetRow(
                            icon = R.drawable.ic_power, title = "Account on",
                            subtitle = if (user.enabled) "This person can sign in" else "Turned off: this person cannot sign in",
                            onClick = { closeThen { if (user.enabled) onTurnOff() else onTurnOn() } },
                            trailing = {
                                Switch(checked = user.enabled, onCheckedChange = { on -> closeThen { if (on) onTurnOn() else onTurnOff() } })
                            },
                        )
                        HorizontalDivider(Modifier.padding(start = 54.dp), color = line)
                    }
                    if (UserRules.canChangeRole(user, myUserId, users)) {
                        SheetRow(
                            icon = R.drawable.ic_shield, title = "Role", subtitle = user.role.ifBlank { "user" }.replaceFirstChar { it.uppercase() },
                            onClick = { page = UserPage.Role }, trailing = { Chevron() },
                        )
                        HorizontalDivider(Modifier.padding(start = 54.dp), color = line)
                    }
                    SheetRow(
                        icon = R.drawable.ic_key, title = "Set a new password", subtitle = "The old one stops working at once",
                        onClick = { page = UserPage.Password }, trailing = { Chevron() },
                    )
                }
            }

            // Delete, set apart from the rest.
            if (UserRules.canDelete(user, myUserId, users)) {
                Spacer(Modifier.height(14.dp))
                Surface(shape = RoundedCornerShape(12.dp), border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)), color = MaterialTheme.colorScheme.surface) {
                    SheetRow(
                        icon = R.drawable.ic_delete, title = "Delete account", subtitle = "Asks you to confirm first",
                        onClick = { page = UserPage.Delete }, titleColor = MaterialTheme.colorScheme.error, iconTint = MaterialTheme.colorScheme.error,
                    )
                }
            }
                }
            }
            }
        }
    }
}

private enum class UserPage { Main, Role, Password, Delete }

@Composable
internal fun PageTop(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack) {
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, modifier = Modifier.size(18.dp).rotate(180f))
            Text("Back", modifier = Modifier.padding(start = 4.dp))
        }
    }
    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 10.dp))
}

/** Pick a role with the joined buttons, then save. Nothing changes until Save is pressed. */
@Composable
private fun RolePage(user: AdminUser, choices: List<String>, onBack: () -> Unit, onSave: (String) -> Unit) {
    var role by remember { mutableStateOf(user.role.ifBlank { choices.firstOrNull().orEmpty() }) }
    Column {
        PageTop("Change role", onBack)
        Text("The server decides what each role may do.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        RoleSelector(choices, role, onSelect = { role = it })
        Spacer(Modifier.height(16.dp))
        Button(onClick = { onSave(role) }, enabled = role != user.role && role.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Save role") }
    }
}

/** Type a new password (eye to check it), then save. */
@Composable
private fun PasswordPage(onBack: () -> Unit, onSave: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    Column {
        PageTop("Set a new password", onBack)
        Text("The old password stops working at once. Use the eye to check what you typed.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        PasswordField(password, { password = it }, "New password", Modifier.fillMaxWidth().padding(top = 12.dp))
        Spacer(Modifier.height(16.dp))
        Button(onClick = { onSave(password) }, enabled = password.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Save password") }
    }
}

/** The confirmation for deleting, in the same sheet. */
@Composable
private fun DeletePage(user: AdminUser, onBack: () -> Unit, onConfirm: () -> Unit) {
    Column {
        PageTop("Delete this account?", onBack)
        Text("The account ${user.username} is removed and can no longer sign in. This cannot be undone.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onConfirm, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
        ) { Text("Delete ${nameOf(user)}") }
    }
}

@Composable
internal fun SheetRow(
    icon: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing?.invoke()
    }
}

@Composable
internal fun Chevron() {
    Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun Pill(text: String, container: Color, content: Color) {
    Text(
        text, style = MaterialTheme.typography.labelMedium, color = content,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(container).padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

@Composable
fun AddUserDialog(roles: List<String>, onCreate: (username: String, password: String, role: String, displayName: String) -> Unit, onClose: () -> Unit) {
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(roles.firstOrNull { it == "user" } ?: roles.firstOrNull().orEmpty()) }
    var problem by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Add a user") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = displayName, onValueChange = { displayName = it }, label = { Text("Name shown (optional)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                PasswordField(password, { password = it }, "Password", Modifier.fillMaxWidth().padding(top = 8.dp))
                Text("Role", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
                RoleSelector(roles, role, onSelect = { role = it })
                problem?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp)) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val p = UserRules.newUserProblem(username, password)
                if (p != null) problem = p else onCreate(username, password, role, displayName)
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}
