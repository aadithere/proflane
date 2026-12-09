package com.proflane.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.PhoneIphone
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import com.proflane.app.ui.components.FieldLabel
import com.proflane.app.ui.components.HairlineDivider
import com.proflane.app.ui.components.IconCircleButton
import com.proflane.app.ui.components.OutlineButton
import com.proflane.app.ui.components.PrimaryButton
import com.proflane.app.ui.components.ProflaneTextField
import com.proflane.app.ui.components.Wordmark
import com.proflane.app.ui.theme.ProflaneColors
import com.proflane.app.ui.theme.ProflaneType

@Composable
fun LoginScreen(
    busy: Boolean,
    error: String?,
    onBack: () -> Unit,
    onSignIn: (email: String, password: String) -> Unit,
    onProvider: (provider: String) -> Unit,
    onSignUp: () -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ProflaneColors.Surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconCircleButton(
                icon = Icons.Outlined.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
            )
            Spacer(modifier = Modifier.weight(1f))
            Wordmark(iconSize = 32.dp)
            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.size(40.dp))
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Sign in",
            style = ProflaneType.display,
            color = ProflaneColors.OnSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Access your saved vehicle reports and chassis scans.",
            style = ProflaneType.bodyMd,
            color = ProflaneColors.OnSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(24.dp))

        FieldLabel(text = "Email")
        Spacer(modifier = Modifier.height(4.dp))
        ProflaneTextField(
            value = email,
            onValueChange = { email = it },
            placeholder = "alex@example.com",
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
            ),
        )

        Spacer(modifier = Modifier.height(16.dp))

        FieldLabel(
            text = "Password",
            trailing = {
                Text(
                    text = "Forgot password?",
                    style = ProflaneType.labelMd,
                    color = ProflaneColors.PrimaryAction,
                    modifier = Modifier.clickable { },
                )
            },
        )
        Spacer(modifier = Modifier.height(4.dp))
        ProflaneTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = "Enter your password",
            isPassword = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (error != null) {
            Text(
                text = error,
                style = ProflaneType.labelMd,
                color = ProflaneColors.Error,
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        PrimaryButton(
            label = if (busy) "Signing in…" else "Sign in",
            onClick = { if (!busy) onSignIn(email, password) },
        )

        Spacer(modifier = Modifier.height(24.dp))

        OrDivider()

        Spacer(modifier = Modifier.height(24.dp))

        OutlineButton(
            label = "Continue with Apple",
            onClick = { if (!busy) onProvider("apple") },
            icon = Icons.Outlined.PhoneIphone,
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlineButton(
            label = "Continue with Google",
            onClick = { if (!busy) onProvider("google") },
            icon = Icons.Outlined.Mail,
        )

        Spacer(modifier = Modifier.height(32.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "New to Proflane? ",
                style = ProflaneType.bodyMd,
                color = ProflaneColors.OnSurfaceVariant,
            )
            Text(
                text = "Create account",
                style = ProflaneType.labelMd,
                color = ProflaneColors.PrimaryAction,
                modifier = Modifier.clickable(onClick = onSignUp),
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
internal fun OrDivider(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(modifier = Modifier.weight(1f)) { HairlineDivider() }
        Text(
            text = "or",
            style = ProflaneType.labelMd,
            color = ProflaneColors.OnSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Box(modifier = Modifier.weight(1f)) { HairlineDivider() }
    }
}
