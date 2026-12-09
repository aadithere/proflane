package com.proflane.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.proflane.app.ui.components.FieldLabel
import com.proflane.app.ui.components.IconCircleButton
import com.proflane.app.ui.components.OutlineButton
import com.proflane.app.ui.components.PrimaryButton
import com.proflane.app.ui.components.ProflaneTextField
import com.proflane.app.ui.components.Wordmark
import com.proflane.app.ui.theme.ProflaneColors
import com.proflane.app.ui.theme.ProflaneType

@Composable
fun SignUpScreen(
    busy: Boolean,
    error: String?,
    onBack: () -> Unit,
    onCreated: (name: String, email: String, password: String) -> Unit,
    onSignIn: () -> Unit,
) {
    var fullName by remember { mutableStateOf("") }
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
            text = "Create account",
            style = ProflaneType.display,
            color = ProflaneColors.OnSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Save chassis scans and track vehicle maintenance.",
            style = ProflaneType.bodyMd,
            color = ProflaneColors.OnSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(24.dp))

        FieldLabel(text = "Full name")
        Spacer(modifier = Modifier.height(4.dp))
        ProflaneTextField(
            value = fullName,
            onValueChange = { fullName = it },
            placeholder = "Alex Rivera",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )

        Spacer(modifier = Modifier.height(16.dp))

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

        FieldLabel(text = "Password")
        Spacer(modifier = Modifier.height(4.dp))
        ProflaneTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = "At least 8 characters",
            isPassword = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (error != null) {
            Text(
                text = error,
                style = ProflaneType.labelMd,
                color = ProflaneColors.Error,
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        PrimaryButton(
            label = if (busy) "Creating account…" else "Create account",
            onClick = { if (!busy) onCreated(fullName, email, password) },
        )

        Spacer(modifier = Modifier.height(24.dp))

        OrDivider()

        Spacer(modifier = Modifier.height(24.dp))

        OutlineButton(
            label = "Continue with Apple",
            onClick = { if (!busy) onCreated(fullName, email, password) },
            icon = Icons.Outlined.PhoneIphone,
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlineButton(
            label = "Continue with Google",
            onClick = { if (!busy) onCreated(fullName, email, password) },
            icon = Icons.Outlined.Mail,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "Already have an account? ",
                style = ProflaneType.bodyMd,
                color = ProflaneColors.OnSurfaceVariant,
            )
            Text(
                text = "Sign in",
                style = ProflaneType.labelMd,
                color = ProflaneColors.PrimaryAction,
                modifier = Modifier.clickable(onClick = onSignIn),
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "I agree to the Terms of Service and Privacy Policy.",
            style = ProflaneType.labelSm,
            color = ProflaneColors.OnSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}
