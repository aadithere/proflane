package com.proflane.app.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.proflane.app.data.Vehicle
import com.proflane.app.data.VehicleStatus
import com.proflane.app.ui.components.IconCircleButton
import com.proflane.app.ui.components.PrimaryButton
import com.proflane.app.ui.components.ProflaneBottomNav
import com.proflane.app.ui.components.ProflaneTab
import com.proflane.app.ui.components.StatusBadge
import com.proflane.app.ui.components.Wordmark
import com.proflane.app.ui.theme.ProflaneColors
import com.proflane.app.ui.theme.ProflaneType

@Composable
fun SavedVehiclesScreen(
    vehicles: List<Vehicle>,
    error: String?,
    onHome: () -> Unit,
    onScan: () -> Unit,
    onMarket: () -> Unit,
    onAccount: () -> Unit,
    onDelete: (Vehicle) -> Unit,
    onOpenVehicle: (Vehicle) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().background(ProflaneColors.Surface)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 112.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Wordmark(iconSize = 24.dp, label = "Saved")
                Spacer(modifier = Modifier.weight(1f))
                IconCircleButton(
                    icon = Icons.Outlined.Person,
                    contentDescription = "Account profile",
                    onClick = onAccount,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (vehicles.size == 1) "1 vehicle" else "${vehicles.size} vehicles",
                style = ProflaneType.display,
                color = ProflaneColors.OnSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tap the arrow to open a report, or slide left to delete.",
                style = ProflaneType.bodyMd,
                color = ProflaneColors.OnSurfaceVariant,
            )

            if (error != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = error, style = ProflaneType.labelMd, color = ProflaneColors.Error)
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (vehicles.isEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = "No saved vehicles yet. Scan or verify a car to keep its report here.",
                        style = ProflaneType.bodyMd,
                        color = ProflaneColors.OnSurfaceVariant,
                    )
                    PrimaryButton(
                        label = "Check a car",
                        onClick = onHome,
                        modifier = Modifier.fillMaxWidth(0.6f),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    vehicles.forEach { vehicle ->
                        key(vehicle.vin) {
                            SwipeToDeleteCard(
                                vehicle = vehicle,
                                onOpen = { onOpenVehicle(vehicle) },
                                onDelete = { onDelete(vehicle) },
                            )
                        }
                    }
                }
            }
        }

        ProflaneBottomNav(
            selected = ProflaneTab.Saved,
            onSelect = { tab ->
                when (tab) {
                    ProflaneTab.Home -> onHome()
                    ProflaneTab.Scan -> onScan()
                    ProflaneTab.Market -> onMarket()
                    ProflaneTab.Saved -> Unit
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .fillMaxWidth(),
        )
    }
}

@Composable
private fun SwipeToDeleteCard(
    vehicle: Vehicle,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        },
        positionalThreshold = { distance -> distance * 0.3f },
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ProflaneColors.Error)
                    .padding(end = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = Color.White,
                    )
                    Text(
                        text = "Delete",
                        style = ProflaneType.labelMd,
                        color = Color.White,
                    )
                }
            }
        },
    ) {
        SavedCard(vehicle = vehicle, onOpen = onOpen)
    }
}

@Composable
private fun SavedCard(vehicle: Vehicle, onOpen: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ProflaneColors.Card)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                Image(
                    painter = painterResource(id = vehicle.image),
                    contentDescription = vehicle.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(48.dp)
                        .height(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(ProflaneColors.Surface),
                )
                Text(
                    text = vehicle.name,
                    style = ProflaneType.titleMd,
                    color = ProflaneColors.OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            StatusBadge(
                text = vehicle.status.label,
                containerColor = if (vehicle.status == VehicleStatus.Clean) {
                    ProflaneColors.Success
                } else {
                    ProflaneColors.Warning
                },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SavedStat("Score", "${vehicle.score} / 100", Modifier.weight(1f))
                SavedStat("Mileage", vehicle.miles, Modifier.weight(1f))
                SavedStat(
                    "3-yr cost",
                    vehicle.threeYearCost.ifBlank { "—" },
                    Modifier.weight(1f),
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(ProflaneColors.Obsidian)
                    .clickable(role = Role.Button, onClick = onOpen),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.ArrowOutward,
                    contentDescription = "Open ${vehicle.name} report",
                    modifier = Modifier.size(18.dp),
                    tint = Color.White,
                )
            }
        }
    }
}

@Composable
private fun SavedStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = ProflaneType.labelSm,
            color = ProflaneColors.OnSurfaceVariant,
        )
        Text(
            text = value,
            style = ProflaneType.labelMd,
            color = ProflaneColors.OnSurface,
            maxLines = 1,
        )
    }
}
