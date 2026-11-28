package com.feerlessleadr.downbeat.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.feerlessleadr.downbeat.R
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.feerlessleadr.downbeat.data.MusicRepository
import com.feerlessleadr.downbeat.data.SignInResult
import kotlinx.coroutines.launch

@Composable
fun SignInScreen(repo: MusicRepository, notice: String?) {
    var address by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    // The password is deliberately not saveable: it never goes into saved instance state.
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun submit() {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            val result = repo.signIn(address, username.trim(), password)
            busy = false
            when (result) {
                SignInResult.Success -> password = ""
                SignInResult.InvalidCredentials -> error = "That username or password isn't right."
                is SignInResult.Failed -> error = result.message
            }
        }
    }

    var showPassword by remember { mutableStateOf(false) }
    val canSubmit = !busy && address.isNotBlank() && username.isNotBlank() && password.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppMark()
        Spacer(Modifier.height(14.dp))
        Text("Downbeat", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "Control your Music Assistant",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))

        // A failed sign-in is an error card, a reason for being back here (signed out, token expired) is a quiet one.
        (error ?: notice)?.let { message ->
            val isError = error != null
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            ) {
                Text(
                    message, style = MaterialTheme.typography.bodyMedium,
                    color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }

        FormHeading("Server")
        PillField(
            value = address, onValueChange = { address = it }, placeholder = "https://music.example.com", icon = R.drawable.ic_server,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Next),
        )
        FormHeading("Account")
        PillField(
            value = username, onValueChange = { username = it }, placeholder = "Username", icon = R.drawable.ic_person,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(8.dp))
        PillField(
            value = password, onValueChange = { password = it }, placeholder = "Password", icon = R.drawable.ic_lock,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (canSubmit) submit() }),
            trailing = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        painterResource(if (showPassword) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                        contentDescription = if (showPassword) "Hide the password" else "Show the password",
                    )
                }
            },
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = ::submit,
            enabled = canSubmit,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Sign in")
        }
    }
}

@Composable
private fun FormHeading(title: String) {
    Text(
        title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 12.dp, bottom = 6.dp),
    )
}

/** A rounded field with an icon, in the same shape as the Search field. */
@Composable
private fun PillField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: Int,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailing: (@Composable () -> Unit)? = null,
) {
    TextField(
        value = value, onValueChange = onValueChange,
        placeholder = { Text(placeholder) }, singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent, errorIndicatorColor = Color.Transparent,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant, unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        leadingIcon = { Icon(painterResource(icon), contentDescription = null) },
        trailingIcon = trailing,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** The app icon (a record with a beat rippling out) drawn at 72dp, for the top of the sign-in screen. */
@Composable
private fun AppMark() {
    Box(Modifier.size(72.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFFFF6B35)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(72.dp)) {
            val c = Offset(size.width / 2, size.height / 2)
            val u = size.width / 108f
            drawCircle(Color(0x66FFD166), radius = 33f * u, center = c, style = Stroke(width = 2.5f * u))
            drawCircle(Color(0x99FFD166), radius = 28.5f * u, center = c, style = Stroke(width = 2.5f * u))
            drawCircle(Color(0xFF1A1A1A), radius = 23f * u, center = c)
            drawCircle(Color(0xFF333333), radius = 17f * u, center = c, style = Stroke(width = 1.2f * u))
            drawCircle(Color(0xFF333333), radius = 11.5f * u, center = c, style = Stroke(width = 1.2f * u))
            drawCircle(Color(0xFFFFD166), radius = 7f * u, center = c)
        }
    }
}
