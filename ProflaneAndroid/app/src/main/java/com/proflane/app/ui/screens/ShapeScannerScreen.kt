package com.proflane.app.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.proflane.app.R
import com.proflane.app.data.ScanSnapshot
import com.proflane.app.data.Vehicle
import com.proflane.app.ui.components.HairlineDivider
import com.proflane.app.ui.components.IconCircleButton
import com.proflane.app.ui.theme.ProflaneColors
import com.proflane.app.ui.theme.ProflaneType
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

private val scanModes = listOf("1. Shape", "2. VIN", "3. Plate")
private val scanSteps = listOf("shape", "vin", "plate")

@Composable
fun ShapeScannerScreen(
    scan: ScanSnapshot?,
    busy: Boolean,
    error: String?,
    onClose: () -> Unit,
    onStart: () -> Unit,
    onStep: (step: String, image: ByteArray) -> Unit,
    onComplete: (Vehicle) -> Unit,
) {
    var flashOn by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // The emulator has no camera feed, so the bundled viewfinder photo is the frame we upload.
    val frame: ByteArray = remember {
        val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.scanner_viewfinder)
        val out = ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, out)
        out.toByteArray()
    }

    LaunchedEffect(Unit) { onStart() }

    val completed = (scan?.step ?: 0).coerceIn(0, 3)
    val report = scan?.report
    val done = scan?.complete == true && report != null

    val hint = when (completed) {
        0 -> "Step 1 of 3 · Outer condition & shape"
        1 -> "Step 2 of 3 · Align windshield or door VIN"
        2 -> "Step 3 of 3 · Align rear or front plate"
        else -> "All 3 checks stored"
    }
    val status = when {
        done -> "All 3 verified · Combined score ready"
        completed == 0 -> if (busy) "Reading the photo…" else "Hold the car in the frame"
        completed == 1 -> scan?.shape?.headline ?: "Shape recorded"
        completed == 2 -> scan?.vinStep?.headline ?: "VIN recorded"
        else -> scan?.plateStep?.headline ?: "Plate recorded"
    }
    val carName = when {
        completed == 0 -> if (busy) "Identifying…" else "Scanning vehicle…"
        else -> scan?.vinStep?.value ?: scan?.shape?.value ?: "Vehicle matched"
    }
    val score = when {
        done -> "${report?.score ?: 0} / 100"
        else -> "$completed / 3"
    }
    val cta = when {
        done -> "Open verification report"
        busy -> "Reading photo…"
        completed == 0 -> "Confirm outer & scan VIN"
        completed == 1 -> "Confirm VIN & scan Plate"
        else -> "Confirm plate & build report"
    }

    val reticleStep = completed.coerceAtMost(2)
    val reticleWidth by animateDpAsState(
        targetValue = when (reticleStep) {
            0 -> 300.dp
            1 -> 280.dp
            else -> 220.dp
        },
        label = "reticle-width",
    )
    val reticleRatio by animateFloatAsState(
        targetValue = when (reticleStep) {
            0 -> 4f / 3f
            1 -> 16f / 5f
            else -> 2f / 1f
        },
        label = "reticle-ratio",
    )

    Box(modifier = Modifier.fillMaxSize().background(ProflaneColors.DarkSurface)) {
        Image(
            painter = painterResource(id = R.drawable.scanner_viewfinder),
            contentDescription = "Live camera view for shape recognition",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to ProflaneColors.DarkSurface.copy(alpha = 0.85f),
                            0.45f to Color.Transparent,
                            1f to ProflaneColors.DarkSurface.copy(alpha = 0.95f),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            // Top scanner controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconCircleButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = "Close scanner",
                    onClick = onClose,
                    containerColor = ProflaneColors.DarkSurfaceContainer,
                    contentColor = ProflaneColors.DarkOnSurface,
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(ProflaneColors.DarkSurfaceContainer.copy(alpha = 0.9f))
                        .border(1.dp, ProflaneColors.DarkOutline, CircleShape)
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    scanModes.forEachIndexed { index, label ->
                        val active = index == reticleStep
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(
                                    if (active) ProflaneColors.DarkPrimary else Color.Transparent,
                                )
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = ProflaneType.labelMd,
                                color = if (active) ProflaneColors.DarkSurface
                                else ProflaneColors.DarkOnSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }

                IconCircleButton(
                    icon = if (flashOn) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                    contentDescription = "Toggle flash",
                    onClick = { flashOn = !flashOn },
                    containerColor = ProflaneColors.DarkSurfaceContainer,
                    contentColor = ProflaneColors.DarkOnSurface,
                )
            }

            // Recognition area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = hint,
                    style = ProflaneType.labelSm,
                    color = ProflaneColors.DarkOnSurface,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ProflaneColors.DarkSurface.copy(alpha = 0.75f))
                        .border(1.dp, ProflaneColors.DarkOutline, CircleShape)
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                )

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .width(reticleWidth)
                        .aspectRatio(reticleRatio),
                ) {
                    ReticleCorners()
                }
            }

            // Scan sheet
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(ProflaneColors.DarkSurfaceContainer.copy(alpha = 0.95f))
                    .border(1.dp, ProflaneColors.DarkOutline, RoundedCornerShape(24.dp))
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = status,
                            style = ProflaneType.labelMd,
                            color = ProflaneColors.DarkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = carName,
                            style = ProflaneType.headlineMd,
                            color = ProflaneColors.DarkOnSurface,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Scan score",
                            style = ProflaneType.labelSm,
                            color = ProflaneColors.DarkOnSurfaceVariant,
                        )
                        Text(
                            text = score,
                            style = ProflaneType.headlineMd,
                            color = if (done) ProflaneColors.Success
                            else ProflaneColors.DarkOnSurface,
                        )
                    }
                }

                Column {
                    HairlineDivider(color = ProflaneColors.DarkOutline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ScanCheckItem(
                            label = "1. Outer",
                            value = scan?.shape?.let {
                                "Clean · ${(it.confidence * 100).roundToInt()}%"
                            } ?: if (busy && completed == 0) "Reading" else "Pending",
                            valueColor = if (scan?.shape != null) ProflaneColors.Success
                            else ProflaneColors.DarkOnSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        ScanCheckItem(
                            label = "2. VIN",
                            value = when {
                                scan?.vinStep != null -> "Verified"
                                completed == 1 -> "Next"
                                else -> "Pending"
                            },
                            valueColor = if (scan?.vinStep != null) ProflaneColors.Success
                            else ProflaneColors.DarkOnSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        ScanCheckItem(
                            label = "3. Plate",
                            value = when {
                                scan?.plate != null -> scan.plate!!
                                completed == 2 -> "Next"
                                else -> "Pending"
                            },
                            valueColor = if (scan?.plate != null) ProflaneColors.Success
                            else ProflaneColors.DarkOnSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            alignEnd = true,
                        )
                    }
                }

                if (error != null) {
                    Text(
                        text = error,
                        style = ProflaneType.labelSm,
                        color = Color(0xFFFFB4AB),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(
                            if (busy) ProflaneColors.PrimaryAction.copy(alpha = 0.6f)
                            else ProflaneColors.PrimaryAction,
                        )
                        .clickable(role = Role.Button) {
                            when {
                                done -> onComplete(report!!)
                                busy -> Unit
                                else -> onStep(scanSteps[completed], frame)
                            }
                        }
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = cta,
                        style = ProflaneType.labelLg,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ScanCheckItem(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
    ) {
        Text(
            text = label,
            style = ProflaneType.labelSm,
            color = ProflaneColors.DarkOnSurfaceVariant,
        )
        Text(
            text = value,
            style = ProflaneType.labelMd,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ReticleCorners() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val stroke = 2.dp.toPx()
        val len = 28.dp.toPx()
        val color = ProflaneColors.ElectricBlue
        val w = size.width
        val h = size.height

        drawLine(color, Offset(0f, 0f), Offset(len, 0f), stroke, StrokeCap.Round)
        drawLine(color, Offset(0f, 0f), Offset(0f, len), stroke, StrokeCap.Round)
        drawLine(color, Offset(w, 0f), Offset(w - len, 0f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w, 0f), Offset(w, len), stroke, StrokeCap.Round)
        drawLine(color, Offset(0f, h), Offset(len, h), stroke, StrokeCap.Round)
        drawLine(color, Offset(0f, h), Offset(0f, h - len), stroke, StrokeCap.Round)
        drawLine(color, Offset(w, h), Offset(w - len, h), stroke, StrokeCap.Round)
        drawLine(color, Offset(w, h), Offset(w, h - len), stroke, StrokeCap.Round)
    }
}
