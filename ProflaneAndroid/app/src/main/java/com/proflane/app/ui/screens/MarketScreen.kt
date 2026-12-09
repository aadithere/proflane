package com.proflane.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.proflane.app.data.Vehicle
import com.proflane.app.data.VehicleStatus
import com.proflane.app.ui.components.IconCircleButton
import com.proflane.app.ui.components.ProflaneBottomNav
import com.proflane.app.ui.components.ProflaneTab
import com.proflane.app.ui.components.RubberBandController
import com.proflane.app.ui.components.StatusBadge
import com.proflane.app.ui.components.Wordmark
import com.proflane.app.ui.components.rememberRubberBand
import com.proflane.app.ui.components.rubberBand
import com.proflane.app.ui.theme.ProflaneColors
import com.proflane.app.ui.theme.ProflaneType

@Composable
fun MarketScreen(
    vehicles: List<Vehicle>,
    onHome: () -> Unit,
    onScan: () -> Unit,
    onSaved: () -> Unit,
    onAccount: () -> Unit,
    onOpenVehicle: (Vehicle) -> Unit,
) {
    val scrollState = rememberScrollState()
    val rubberBand = rememberRubberBand()

    Box(modifier = Modifier.fillMaxSize().background(ProflaneColors.Surface)) {
        // Revealed behind the content while the list is pulled down.
        PullHint(
            controller = rubberBand,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 20.dp),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .rubberBand(rubberBand, scrollState)
                .verticalScroll(scrollState)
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
                Wordmark(iconSize = 24.dp, label = "Market")
                Spacer(modifier = Modifier.weight(1f))
                IconCircleButton(
                    icon = Icons.Outlined.Person,
                    contentDescription = "Account profile",
                    onClick = onAccount,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Verified marketplace",
                style = ProflaneType.headlineLg,
                color = ProflaneColors.OnSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "200+ point inspected cars ready to buy.",
                style = ProflaneType.bodyMd,
                color = ProflaneColors.OnSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(24.dp))

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                vehicles.forEach { vehicle ->
                    ListingCard(vehicle = vehicle, onClick = { onOpenVehicle(vehicle) })
                }
            }
        }

        ProflaneBottomNav(
            selected = ProflaneTab.Market,
            onSelect = { tab ->
                when (tab) {
                    ProflaneTab.Home -> onHome()
                    ProflaneTab.Scan -> onScan()
                    ProflaneTab.Market -> Unit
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

/** A chevron that fades in, grows and flips as the list is pulled down. */
@Composable
private fun PullHint(controller: RubberBandController, modifier: Modifier = Modifier) {
    val maxPullPx = with(LocalDensity.current) { 148.dp.toPx() }
    val pull = (controller.offset / maxPullPx).coerceIn(0f, 1f)
    if (pull <= 0.02f) return

    Box(
        modifier = modifier
            .size(34.dp)
            .graphicsLayer {
                alpha = pull
                scaleX = 0.55f + pull * 0.45f
                scaleY = 0.55f + pull * 0.45f
            }
            .clip(CircleShape)
            .background(ProflaneColors.OnSurface),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(13.dp)) {
            val stroke = 1.8.dp.toPx()
            drawLine(
                color = Color.White,
                start = Offset(size.width * 0.1f, size.height * 0.34f),
                end = Offset(size.width * 0.5f, size.height * 0.7f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color.White,
                start = Offset(size.width * 0.5f, size.height * 0.7f),
                end = Offset(size.width * 0.9f, size.height * 0.34f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun ListingCard(vehicle: Vehicle, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ProflaneColors.Card)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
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
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = vehicle.name,
                    style = ProflaneType.titleMd,
                    color = ProflaneColors.OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = vehicle.price,
                    style = ProflaneType.titleMd,
                    color = ProflaneColors.OnSurface,
                    maxLines = 1,
                )
            }
            Text(
                text = "${vehicle.miles} · Score ${vehicle.score}/100",
                style = ProflaneType.bodyMd,
                color = ProflaneColors.OnSurfaceVariant,
            )
            if (vehicle.salesPerson.isNotBlank()) {
                Text(
                    text = vehicle.salesPerson,
                    style = ProflaneType.labelSm,
                    color = ProflaneColors.OnSurfaceVariant,
                )
            }
        }
    }
}
