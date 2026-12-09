package com.proflane.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.proflane.app.data.ReportRow
import com.proflane.app.data.RowTone
import com.proflane.app.data.Vehicle
import com.proflane.app.data.VehicleStatus
import com.proflane.app.ui.components.HairlineRow
import com.proflane.app.ui.components.IconCircleButton
import com.proflane.app.ui.components.PrimaryButton
import com.proflane.app.ui.components.RegisterMarketplaceButton
import com.proflane.app.ui.components.SaveReportButton
import com.proflane.app.ui.components.StatusBadge
import com.proflane.app.ui.theme.ProflaneColors
import com.proflane.app.ui.theme.ProflaneType
import kotlinx.coroutines.delay

private val reportTabs = listOf("History", "Condition", "Future Cost")

@Composable
fun VehicleReportScreen(
    vehicle: Vehicle,
    saved: Boolean,
    busy: Boolean,
    onBack: () -> Unit,
    onToggleSave: () -> Unit,
    onScanAnother: () -> Unit,
    onInspect: () -> Unit = {},
) {
    var tab by remember { mutableIntStateOf(0) }
    val scroll = rememberScrollState()

    // Entry: the page fades up once, then the hero drifts as the page scrolls.
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(40)
        entered = true
    }
    val enterAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "enter-alpha",
    )
    val enterOffset by animateFloatAsState(
        targetValue = if (entered) 0f else 24f,
        animationSpec = tween(520, easing = FastOutSlowInEasing),
        label = "enter-offset",
    )
    val heroScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.94f,
        animationSpec = tween(620, easing = FastOutSlowInEasing),
        label = "hero-scale",
    )
    val badgeScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.7f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "badge-scale",
    )

    val parallax by remember {
        derivedStateOf { (scroll.value.coerceAtMost(420) * 0.35f) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ProflaneColors.Surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp)
            .graphicsLayer {
                alpha = enterAlpha
                translationY = enterOffset.dp.toPx()
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconCircleButton(
                icon = Icons.Outlined.ArrowBack,
                contentDescription = "Back to home",
                onClick = onBack,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "Verified Report",
                style = ProflaneType.labelMd,
                color = ProflaneColors.OnSurfaceVariant,
            )
            Spacer(modifier = Modifier.weight(1f))
            SaveReportButton(
                saved = saved,
                onToggle = { if (!busy) onToggleSave() },
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Hero with a slow scale-in and a light parallax while the page moves.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(ProflaneColors.SurfaceContainer),
        ) {
            Image(
                painter = painterResource(id = vehicle.image),
                contentDescription = "${vehicle.name} profile",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = heroScale * 1.12f
                        scaleY = heroScale * 1.12f
                        translationY = parallax
                    },
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = vehicle.name,
                style = ProflaneType.headlineLg,
                color = ProflaneColors.OnSurface,
                modifier = Modifier.weight(1f, fill = false),
            )
            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = badgeScale
                    scaleY = badgeScale
                    alpha = badgeScale.coerceIn(0f, 1f)
                },
            ) {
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

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = vehicle.vin,
                style = ProflaneType.monoMd,
                color = ProflaneColors.OnSurfaceVariant,
            )
            Text(text = "·", color = ProflaneColors.OnSurfaceVariant)
            Text(
                text = vehicle.miles,
                style = ProflaneType.bodyMd,
                color = ProflaneColors.OnSurfaceVariant,
            )
        }

        if (vehicle.engine.isNotBlank() || vehicle.bodyClass.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = listOf(vehicle.engine, vehicle.bodyClass, vehicle.fuel, vehicle.drive)
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                style = ProflaneType.labelSm,
                color = ProflaneColors.OnSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        SegmentedTabs(selected = tab, onSelect = { tab = it })

        Spacer(modifier = Modifier.height(24.dp))

        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                (fadeIn(tween(240, delayMillis = 60)) + slideIn())
                    .togetherWith(fadeOut(tween(120)))
            },
            label = "report-tab",
        ) { index ->
            val rows: List<ReportRow> = when (index) {
                0 -> vehicle.history
                1 -> vehicle.condition
                else -> vehicle.costs
            }.ifEmpty { listOf(ReportRow("Report", "Checking records…")) }

            Column(modifier = Modifier.fillMaxWidth()) {
                rows.forEachIndexed { rowIndex, row ->
                    StaggeredRow(index = rowIndex) {
                        HairlineRow(
                            label = row.label,
                            value = row.value,
                            valueColor = toneColor(row.tone),
                            showDivider = rowIndex != rows.lastIndex,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        StaggeredRow(index = 0, delayMillis = 220) {
            BodyScanEntry(onClick = onInspect)
        }

        Spacer(modifier = Modifier.height(8.dp))

        StaggeredRow(index = 1, delayMillis = 260) {
            PrimaryButton(label = "Scan another vehicle", onClick = onScanAnother)
        }

        Spacer(modifier = Modifier.height(8.dp))

        StaggeredRow(index = 2, delayMillis = 300) {
            RegisterMarketplaceButton()
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

/** Entry to the AI body scan: photo per panel, defects marked on the photo. */
@Composable
private fun BodyScanEntry(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ProflaneColors.SurfaceContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "AI body scan",
                style = ProflaneType.labelLg,
                color = ProflaneColors.OnSurface,
            )
            Text(
                text = "Mark dents, scratches and paint repair on each panel",
                style = ProflaneType.labelSm,
                color = ProflaneColors.OnSurfaceVariant,
            )
        }
        Text(
            text = "Start",
            style = ProflaneType.labelMd,
            color = ProflaneColors.PrimaryAction,
        )
    }
}

@Composable
private fun SegmentedTabs(selected: Int, onSelect: (Int) -> Unit) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(ProflaneColors.SurfaceContainer)
            .padding(4.dp),
    ) {
        val segment = maxWidth / reportTabs.size
        val indicatorX by animateDpAsState(
            targetValue = segment * selected,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
            label = "tab-indicator",
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorX)
                .width(segment)
                .height(32.dp)
                .clip(CircleShape)
                .background(ProflaneColors.Surface),
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            reportTabs.forEachIndexed { index, label ->
                val active = index == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Tab) { onSelect(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = ProflaneType.labelMd,
                        color = if (active) ProflaneColors.OnSurface
                        else ProflaneColors.OnSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Rows fade and rise in one after another. */
@Composable
private fun StaggeredRow(
    index: Int,
    delayMillis: Long = 0,
    content: @Composable () -> Unit,
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(delayMillis + index * 55L)
        shown = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        label = "row-alpha",
    )
    val rise by animateFloatAsState(
        targetValue = if (shown) 0f else 16f,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "row-rise",
    )
    Box(
        modifier = Modifier.graphicsLayer {
            this.alpha = alpha
            translationY = rise.dp.toPx()
        },
    ) {
        content()
    }
}

private fun slideIn() = androidx.compose.animation.slideInVertically(
    animationSpec = tween(260, easing = FastOutSlowInEasing),
    initialOffsetY = { it / 14 },
)

private fun toneColor(tone: RowTone): Color = when (tone) {
    RowTone.Success -> ProflaneColors.Success
    RowTone.Warning -> ProflaneColors.Warning
    RowTone.Error -> ProflaneColors.Error
    RowTone.Neutral -> ProflaneColors.OnSurface
}
