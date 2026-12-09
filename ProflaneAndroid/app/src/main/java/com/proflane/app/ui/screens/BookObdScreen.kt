package com.proflane.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.proflane.app.ui.components.FieldLabel
import com.proflane.app.ui.components.HairlineDivider
import com.proflane.app.ui.components.HairlineRow
import com.proflane.app.ui.components.IconCircleButton
import com.proflane.app.ui.components.PrimaryButton
import com.proflane.app.ui.components.ProflaneTextField
import com.proflane.app.ui.theme.ProflaneColors
import com.proflane.app.ui.theme.ProflaneType

private val timeWindows = listOf("10:00 AM", "1:00 PM", "4:00 PM")

@Composable
fun BookObdScreen(onBack: () -> Unit) {
    var registration by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("2026-12-10") }
    var timeWindow by remember { mutableStateOf(timeWindows.first()) }
    var timeMenuOpen by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(ProflaneColors.Surface)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 150.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconCircleButton(
                    icon = Icons.Outlined.ArrowBack,
                    contentDescription = "Back to home",
                    onClick = onBack,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Specialist Scan",
                    style = ProflaneType.labelMd,
                    color = ProflaneColors.OnSurfaceVariant,
                )
                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.size(40.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Book an OBD specialist",
                style = ProflaneType.headlineLg,
                color = ProflaneColors.OnSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "An independent technician meets you at the seller's location for a live diagnostic check.",
                style = ProflaneType.bodyMd,
                color = ProflaneColors.OnSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(32.dp))

            FieldLabel(text = "Registration or VIN")
            Spacer(modifier = Modifier.height(4.dp))
            ProflaneTextField(
                value = registration,
                onValueChange = { registration = it },
                placeholder = "e.g. JM3KFBCM5M0148291",
                textStyle = ProflaneType.monoMd,
            )

            Spacer(modifier = Modifier.height(16.dp))

            FieldLabel(text = "Inspection address")
            Spacer(modifier = Modifier.height(4.dp))
            ProflaneTextField(
                value = address,
                onValueChange = { address = it },
                placeholder = "Street address or dealership name",
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel(text = "Date")
                    Spacer(modifier = Modifier.height(4.dp))
                    ProflaneTextField(
                        value = date,
                        onValueChange = { date = it },
                        placeholder = "YYYY-MM-DD",
                        keyboardOptions = KeyboardOptions.Default,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel(text = "Time window")
                    Spacer(modifier = Modifier.height(4.dp))
                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ProflaneColors.SurfaceContainer)
                                .border(1.dp, ProflaneColors.Outline, RoundedCornerShape(12.dp))
                                .clickable(role = Role.DropdownList) { timeMenuOpen = true }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = timeWindow,
                                style = ProflaneType.bodyMd,
                                color = ProflaneColors.OnSurface,
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = Icons.Outlined.ArrowDropDown,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = ProflaneColors.OnSurfaceVariant,
                            )
                        }
                        DropdownMenu(
                            expanded = timeMenuOpen,
                            onDismissRequest = { timeMenuOpen = false },
                        ) {
                            timeWindows.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option,
                                            style = ProflaneType.bodyMd,
                                            color = ProflaneColors.OnSurface,
                                        )
                                    },
                                    onClick = {
                                        timeWindow = option
                                        timeMenuOpen = false
                                    },
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                HairlineDivider()
                listOf(
                    "ECU & live fault codes",
                    "Battery & alternator health",
                    "Paint depth & chassis check",
                ).forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item,
                            style = ProflaneType.bodyMd,
                            color = ProflaneColors.OnSurfaceVariant,
                        )
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = ProflaneColors.Success,
                        )
                    }
                    if (index != 2) HairlineDivider()
                }
                HairlineDivider()
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(ProflaneColors.Surface)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Fixed specialist fee",
                    style = ProflaneType.bodyMd,
                    color = ProflaneColors.OnSurfaceVariant,
                )
                Text(
                    text = "$89",
                    style = ProflaneType.headlineMd,
                    color = ProflaneColors.OnSurface,
                )
            }
            PrimaryButton(label = "Confirm specialist booking", onClick = { })
        }
    }
}
