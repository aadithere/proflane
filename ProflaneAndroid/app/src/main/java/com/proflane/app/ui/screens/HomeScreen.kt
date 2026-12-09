package com.proflane.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.proflane.app.R
import com.proflane.app.data.Vehicle
import com.proflane.app.data.VehicleStatus
import com.proflane.app.ui.components.HairlineDivider
import com.proflane.app.ui.components.IconCircleButton
import com.proflane.app.ui.components.PrimaryButton
import com.proflane.app.ui.components.ProflaneBottomNav
import com.proflane.app.ui.components.ProflaneTab
import com.proflane.app.ui.components.StatusBadge
import com.proflane.app.ui.components.Wordmark
import com.proflane.app.ui.theme.ProflaneColors
import com.proflane.app.ui.theme.ProflaneType

@Composable
fun HomeScreen(
    userName: String,
    marketplace: List<Vehicle>,
    recent: List<Vehicle>,
    busy: Boolean,
    error: String?,
    onAccount: () -> Unit,
    onScan: () -> Unit,
    onMarket: () -> Unit,
    onSaved: () -> Unit,
    onVerify: (String) -> Unit,
    onBookObd: () -> Unit,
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
                Wordmark(iconSize = 24.dp)
                Spacer(modifier = Modifier.weight(1f))
                IconCircleButton(
                    icon = Icons.Outlined.Person,
                    contentDescription = "Account profile",
                    onClick = onAccount,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Good morning, $userName",
                style = ProflaneType.headlineLg,
                color = ProflaneColors.OnSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Inspect any used car or browse verified listings.",
                style = ProflaneType.bodyMd,
                color = ProflaneColors.OnSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(16.dp))

            CheckACarCard(busy = busy, onScan = onScan, onVerify = onVerify)

            if (error != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = error,
                    style = ProflaneType.labelMd,
                    color = ProflaneColors.Error,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            QuickTiles(onScan = onScan, onBookObd = onBookObd)

            Spacer(modifier = Modifier.height(32.dp))
            HairlineDivider()
            Spacer(modifier = Modifier.height(16.dp))

            // Verified marketplace
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Verified marketplace",
                        style = ProflaneType.headlineMd,
                        color = ProflaneColors.OnSurface,
                    )
                    Text(
                        text = "200+ point inspected cars ready to buy",
                        style = ProflaneType.bodyMd,
                        color = ProflaneColors.OnSurfaceVariant,
                    )
                }
                Text(
                    text = "Browse all",
                    style = ProflaneType.labelMd,
                    color = ProflaneColors.PrimaryAction,
                    modifier = Modifier.clickable(onClick = onMarket),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(0.dp),
            ) {
                items(marketplace, key = { it.vin }) { vehicle ->
                    MarketplaceCard(vehicle = vehicle, onClick = { onOpenVehicle(vehicle) })
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
            HairlineDivider()
            Spacer(modifier = Modifier.height(16.dp))

            // Recently checked
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Recently checked",
                        style = ProflaneType.headlineMd,
                        color = ProflaneColors.OnSurface,
                    )
                    Text(
                        text = "Your previously verified vehicles",
                        style = ProflaneType.bodyMd,
                        color = ProflaneColors.OnSurfaceVariant,
                    )
                }
                Text(
                    text = "View all",
                    style = ProflaneType.labelMd,
                    color = ProflaneColors.PrimaryAction,
                    modifier = Modifier.clickable(onClick = onSaved),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                recent.forEach { vehicle ->
                    RecentRow(vehicle = vehicle, onClick = { onOpenVehicle(vehicle) })
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TrustPillar(Icons.Outlined.VerifiedUser, "200+ checks", Modifier.weight(1f))
                TrustPillar(Icons.Outlined.QrCodeScanner, "VIN verified", Modifier.weight(1f))
                TrustPillar(Icons.Outlined.Savings, "3-yr forecast", Modifier.weight(1f))
            }
        }

        ProflaneBottomNav(
            selected = ProflaneTab.Home,
            onSelect = { tab ->
                when (tab) {
                    ProflaneTab.Home -> Unit
                    ProflaneTab.Scan -> onScan()
                    ProflaneTab.Market -> onMarket()
                    ProflaneTab.Saved -> onSaved()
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
private fun CheckACarCard(busy: Boolean, onScan: () -> Unit, onVerify: (String) -> Unit) {
    var query by remember { mutableStateOf("") }

    val clearIcon: (@Composable () -> Unit)? = if (query.isNotEmpty()) {
        {
            IconButton(onClick = { query = "" }) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Clear search",
                    modifier = Modifier.size(18.dp),
                    tint = ProflaneColors.OnSurface,
                )
            }
        }
    } else {
        null
    }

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
            Text(
                text = "Check a car",
                style = ProflaneType.headlineMd,
                color = ProflaneColors.OnSurface,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.clickable(onClick = onScan),
            ) {
                Icon(
                    imageVector = Icons.Outlined.CenterFocusWeak,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = ProflaneColors.PrimaryAction,
                )
                Text(
                    text = "360° Scan",
                    style = ProflaneType.labelMd,
                    color = ProflaneColors.PrimaryAction,
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = "Enter plate or 17-digit VIN",
                    style = ProflaneType.bodyMd,
                    color = ProflaneColors.OnSurfaceVariant,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = ProflaneColors.OnSurfaceVariant,
                )
            },
            trailingIcon = clearIcon,
            singleLine = true,
            shape = CircleShape,
            textStyle = ProflaneType.bodyMd,
            keyboardOptions = KeyboardOptions.Default,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = ProflaneColors.Surface,
                unfocusedContainerColor = ProflaneColors.Surface,
                focusedBorderColor = ProflaneColors.ElectricBlue,
                unfocusedBorderColor = ProflaneColors.Outline,
                focusedTextColor = ProflaneColors.OnSurface,
                unfocusedTextColor = ProflaneColors.OnSurface,
                focusedPlaceholderColor = ProflaneColors.OnSurfaceVariant,
                unfocusedPlaceholderColor = ProflaneColors.OnSurfaceVariant,
                cursorColor = ProflaneColors.ElectricBlue,
            ),
        )

        PrimaryButton(
            label = if (busy) "Checking…" else "Verify vehicle",
            onClick = { if (!busy) onVerify(query) },
        )
    }
}

@Composable
private fun QuickTiles(onScan: () -> Unit, onBookObd: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(ProflaneColors.Card)
                .clickable(onClick = onScan)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.tile_scanner),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ProflaneColors.Surface),
            )
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = "Shape & VIN",
                    style = ProflaneType.labelLg,
                    color = ProflaneColors.OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Live 3-step check",
                    style = ProflaneType.labelSm,
                    color = ProflaneColors.OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(ProflaneColors.Card)
                .clickable(onClick = onBookObd)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ProflaneColors.Surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Engineering,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = ProflaneColors.PrimaryAction,
                )
            }
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = "Book OBD",
                    style = ProflaneType.labelLg,
                    color = ProflaneColors.OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "On-site diagnostic",
                    style = ProflaneType.labelSm,
                    color = ProflaneColors.OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MarketplaceCard(vehicle: Vehicle, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(224.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ProflaneColors.Card)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .background(ProflaneColors.Surface),
        ) {
            Image(
                painter = painterResource(id = vehicle.image),
                contentDescription = vehicle.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            StatusBadge(
                text = vehicle.status.label,
                containerColor = if (vehicle.status == VehicleStatus.Clean) {
                    ProflaneColors.Success
                } else {
                    ProflaneColors.Warning
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
            )
        }
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = vehicle.name,
                    style = ProflaneType.labelLg,
                    color = ProflaneColors.OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = vehicle.price,
                    style = ProflaneType.labelLg,
                    color = ProflaneColors.OnSurface,
                    maxLines = 1,
                )
            }
            Text(
                text = "${vehicle.miles} · Score ${vehicle.score}/100",
                style = ProflaneType.labelSm,
                color = ProflaneColors.OnSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RecentRow(vehicle: Vehicle, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ProflaneColors.CardSubtle)
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = vehicle.name,
                style = ProflaneType.titleMd,
                color = ProflaneColors.OnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${vehicle.miles} · ${vehicle.recentNote}",
                style = ProflaneType.bodyMd,
                color = ProflaneColors.OnSurfaceVariant,
                maxLines = 1,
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
}

@Composable
private fun TrustPillar(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ProflaneColors.CardStrong)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = ProflaneColors.PrimaryAction,
        )
        Text(
            text = label,
            style = ProflaneType.labelSm,
            color = ProflaneColors.OnSurface,
        )
    }
}
