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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.proflane.app.data.UserDto
import com.proflane.app.ui.components.HairlineDivider
import com.proflane.app.ui.components.HairlineRow
import com.proflane.app.ui.components.IconCircleButton
import com.proflane.app.ui.theme.ProflaneColors
import com.proflane.app.ui.theme.ProflaneType

@Composable
fun AccountScreen(
    user: UserDto?,
    onBack: () -> Unit,
    onSignOut: () -> Unit,
) {
    var recallAlerts by remember { mutableStateOf(true) }
    var serviceReminders by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ProflaneColors.Surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconCircleButton(
                icon = Icons.Outlined.ArrowBack,
                contentDescription = "Back to home",
                onClick = onBack,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "Account",
                style = ProflaneType.labelMd,
                color = ProflaneColors.OnSurfaceVariant,
            )
            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.size(40.dp))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(32.dp),
        ) {
            // Identity
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(ProflaneColors.Obsidian),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = user?.initials ?: "AR",
                        style = ProflaneType.headlineMd,
                        color = Color.White,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user?.name ?: "Alex Rivera",
                        style = ProflaneType.headlineMd,
                        color = ProflaneColors.OnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = user?.email ?: "alex@example.com",
                        style = ProflaneType.bodyMd,
                        color = ProflaneColors.OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Plan
            Column(modifier = Modifier.fillMaxWidth()) {
                HairlineDivider()
                HairlineRow(label = "Plan", value = "${user?.plan ?: "Buyer Pass"} · Active")
                HairlineRow(
                    label = "Reports remaining",
                    value = "${user?.reportsLeft ?: 10} of 10",
                    showDivider = false,
                )
                HairlineDivider()
            }

            // Preferences
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Alerts",
                    style = ProflaneType.labelMd,
                    color = ProflaneColors.OnSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                HairlineDivider()
                AlertToggleRow(
                    label = "Safety recall alerts",
                    checked = recallAlerts,
                    onCheckedChange = { recallAlerts = it },
                )
                HairlineDivider()
                AlertToggleRow(
                    label = "Service interval reminders",
                    checked = serviceReminders,
                    onCheckedChange = { serviceReminders = it },
                )
                HairlineDivider()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 24.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(ProflaneColors.SurfaceContainer)
                    .clickable(role = Role.Button, onClick = onSignOut)
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Sign out",
                    style = ProflaneType.labelLg,
                    color = ProflaneColors.Error,
                )
            }
        }
    }
}

@Composable
private fun AlertToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = ProflaneType.bodyLg,
            color = ProflaneColors.OnSurface,
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ProflaneColors.PrimaryAction,
                checkedBorderColor = ProflaneColors.PrimaryAction,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = ProflaneColors.SurfaceContainerHigh,
                uncheckedBorderColor = ProflaneColors.OutlineVariant,
            ),
        )
    }
}
