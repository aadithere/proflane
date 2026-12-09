package com.proflane.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.proflane.app.ui.theme.ProflaneColors
import com.proflane.app.ui.theme.ProflaneType
import kotlinx.coroutines.delay
import kotlin.math.min

private val waterEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val loadEase = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

/**
 * Save button from the design: a black wave rises into the circle over 720 ms,
 * the wave surface keeps gliding, and one blue ripple runs when it fills.
 */
@Composable
fun SaveReportButton(
    saved: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rise by animateFloatAsState(
        targetValue = if (saved) 1f else 0f,
        animationSpec = tween(720, easing = waterEase),
        label = "save-wave-rise",
    )
    val glide = rememberInfiniteTransition(label = "save-wave")
    val phase by glide.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "save-wave-glide",
    )
    val ripple = remember { Animatable(0f) }
    LaunchedEffect(saved) {
        if (saved) {
            ripple.snapTo(0f)
            ripple.animateTo(1f, tween(750, easing = waterEase))
        } else {
            ripple.snapTo(0f)
        }
    }
    val iconTint by animateColorAsState(
        targetValue = if (saved) Color.White else ProflaneColors.OnSurface,
        animationSpec = tween(500),
        label = "save-icon-tint",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (saved) 1.1f else 1f,
        animationSpec = tween(500),
        label = "save-icon-scale",
    )

    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(ProflaneColors.SurfaceContainer)
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { contentDescription = if (saved) "Remove from saved" else "Save report" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val amplitude = size.height * 0.055f
            val period = size.width
            // 1.05h (below the circle) up to -0.12h (just past the top).
            val top = size.height * (1.05f - 1.17f * rise)
            if (top < size.height) {
                val shift = phase * period
                val path = Path()
                path.moveTo(-period + shift, top)
                var x = -period + shift
                while (x < size.width + period) {
                    path.quadraticBezierTo(x + period / 4f, top - amplitude, x + period / 2f, top)
                    path.quadraticBezierTo(x + period * 0.75f, top + amplitude, x + period, top)
                    x += period
                }
                path.lineTo(size.width + period, size.height)
                path.lineTo(-period, size.height)
                path.close()
                drawPath(path, color = ProflaneColors.Obsidian)
            }

            if (ripple.value > 0f) {
                val t = ripple.value
                val radius = (size.minDimension / 2f - 1f) * (0.92f + 0.68f * t)
                drawCircle(
                    color = ProflaneColors.PrimaryAction.copy(alpha = 0.45f * (1f - t)),
                    radius = radius,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }

        Icon(
            imageVector = if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
            contentDescription = null,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
            tint = iconTint,
        )
    }
}

private enum class RegisterPhase { Idle, Morphing, Registered }

/**
 * Register button from the design: the pill shrinks to a 52 dp circle, a green ring
 * loads around it, then it turns green and a tick pops and draws in. Tap again to reset.
 */
@Composable
fun RegisterMarketplaceButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    var phase by remember { mutableStateOf(RegisterPhase.Idle) }

    val ring = remember { Animatable(0f) }
    val tickPop = remember { Animatable(0f) }
    val tickStroke = remember { Animatable(0f) }

    LaunchedEffect(phase) {
        when (phase) {
            RegisterPhase.Idle -> {
                ring.snapTo(0f)
                tickPop.snapTo(0f)
                tickStroke.snapTo(0f)
            }
            RegisterPhase.Morphing -> {
                ring.snapTo(0f)
                ring.animateTo(1f, tween(620, easing = loadEase))
                delay(20)
                phase = RegisterPhase.Registered
            }
            RegisterPhase.Registered -> {
                tickPop.snapTo(0f)
                tickStroke.snapTo(0f)
                tickPop.animateTo(1f, tween(480, easing = waterEase))
                delay(120)
                tickStroke.animateTo(1f, tween(360, easing = waterEase))
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val fullWidth = maxWidth
        val width by animateDpAsState(
            targetValue = if (phase == RegisterPhase.Idle) fullWidth else 52.dp,
            animationSpec = tween(460, easing = waterEase),
            label = "register-width",
        )
        val background by animateColorAsState(
            targetValue = if (phase == RegisterPhase.Registered) {
                ProflaneColors.Success
            } else {
                ProflaneColors.SurfaceContainer
            },
            animationSpec = tween(420),
            label = "register-bg",
        )
        val border by animateColorAsState(
            targetValue = if (phase == RegisterPhase.Registered) {
                ProflaneColors.Success
            } else {
                ProflaneColors.Outline
            },
            animationSpec = tween(420),
            label = "register-border",
        )
        val content by animateColorAsState(
            targetValue = if (phase == RegisterPhase.Registered) {
                Color.White
            } else {
                ProflaneColors.OnSurface
            },
            animationSpec = tween(320),
            label = "register-content",
        )
        val labelAlpha by animateFloatAsState(
            targetValue = if (phase == RegisterPhase.Idle) 1f else 0f,
            animationSpec = tween(220),
            label = "register-label-alpha",
        )
        val labelScale by animateFloatAsState(
            targetValue = if (phase == RegisterPhase.Idle) 1f else 0.85f,
            animationSpec = tween(220),
            label = "register-label-scale",
        )

        Box(
            modifier = Modifier
                .width(width)
                .height(52.dp)
                .clip(CircleShape)
                .background(background)
                .border(1.dp, border, CircleShape)
                .clickable(role = Role.Button) {
                    when (phase) {
                        RegisterPhase.Idle -> {
                            onClick()
                            phase = RegisterPhase.Morphing
                        }
                        else -> phase = RegisterPhase.Idle
                    }
                }
                .semantics {
                    contentDescription = when (phase) {
                        RegisterPhase.Idle -> "Register on marketplace"
                        RegisterPhase.Morphing -> "Registering"
                        RegisterPhase.Registered -> "Registered on marketplace"
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Register on marketplace",
                style = ProflaneType.labelLg,
                color = content,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .graphicsLayer {
                        alpha = labelAlpha
                        scaleX = labelScale
                        scaleY = labelScale
                    },
            )

            if (phase == RegisterPhase.Morphing) {
                Canvas(modifier = Modifier.size(52.dp)) {
                    val t = ring.value
                    val sweep = 360f * min(t / 0.75f, 1f)
                    // The ring fades out on the last quarter of the load.
                    val alpha = if (t <= 0.75f) 1f else (1f - (t - 0.75f) / 0.25f).coerceIn(0f, 1f)
                    if (sweep > 0f) {
                        drawArc(
                            color = ProflaneColors.Success.copy(alpha = alpha),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
            }

            if (phase == RegisterPhase.Registered) {
                val t = tickPop.value
                val scale = if (t < 0.6f) {
                    0.2f + (1.16f - 0.2f) * (t / 0.6f)
                } else {
                    1.16f + (1f - 1.16f) * ((t - 0.6f) / 0.4f)
                }
                val rotation = if (t < 0.6f) {
                    -65f + 73f * (t / 0.6f)
                } else {
                    8f - 8f * ((t - 0.6f) / 0.4f)
                }
                Canvas(
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            rotationZ = rotation
                        },
                ) {
                    val tick = Path().apply {
                        moveTo(size.width * 5f / 24f, size.height * 12.5f / 24f)
                        lineTo(size.width * 10f / 24f, size.height * 17.5f / 24f)
                        lineTo(size.width * 19f / 24f, size.height * 7.5f / 24f)
                    }
                    val measure = PathMeasure()
                    measure.setPath(tick, false)
                    val drawn = Path()
                    val end = measure.length * tickStroke.value.coerceIn(0f, 1f)
                    if (end > 0f) {
                        measure.getSegment(0f, end, drawn, true)
                    }
                    drawPath(
                        path = drawn,
                        color = Color.White,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }
        }
    }
}
