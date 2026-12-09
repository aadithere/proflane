package com.proflane.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.proflane.app.R
import com.proflane.app.ui.components.PrimaryButton
import com.proflane.app.ui.components.Wordmark
import com.proflane.app.ui.theme.ProflaneColors
import com.proflane.app.ui.theme.ProflaneType

private data class OnboardingStep(
    val title: String,
    val description: String,
    val cta: String,
    val background: Int,
)

private val onboardingSteps = listOf(
    OnboardingStep(
        title = "Scan any car by shape.",
        description = "Point your camera to identify the exact chassis, verify history, and forecast maintenance costs before you buy.",
        cta = "Continue",
        background = R.drawable.bg_road,
    ),
    OnboardingStep(
        title = "Third-party truth only.",
        description = "Independent title, odometer, and structural records—free from dealership spin.",
        cta = "Continue",
        background = R.drawable.bg_handshake,
    ),
    OnboardingStep(
        title = "Avoid maintenance traps.",
        description = "See 12-month and 3-year ownership costs before you make an offer.",
        cta = "Get started",
        background = R.drawable.bg_mechanic,
    ),
)

@Composable
fun OnboardingScreen(
    onSkip: () -> Unit,
    onFinished: () -> Unit,
) {
    var step by remember { mutableIntStateOf(0) }
    val current = onboardingSteps[step]

    Box(modifier = Modifier.fillMaxSize().background(ProflaneColors.Surface)) {

        // Full-bleed backgrounds with a smooth crossfade + scale.
        onboardingSteps.forEachIndexed { index, item ->
            val active = index == step
            val alpha by animateFloatAsState(
                targetValue = if (active) 1f else 0f,
                animationSpec = tween(durationMillis = 550),
                label = "onboarding-bg-alpha-$index",
            )
            val scale by animateFloatAsState(
                targetValue = if (active) 1f else 1.05f,
                animationSpec = tween(durationMillis = 750),
                label = "onboarding-bg-scale-$index",
            )
            Image(
                painter = painterResource(id = item.background),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        this.alpha = alpha
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }

        // Scrims that blend the artwork into the surface.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to ProflaneColors.Surface.copy(alpha = 0.90f),
                            0.45f to Color.Transparent,
                            1f to ProflaneColors.Surface,
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.60f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            0.45f to ProflaneColors.Surface.copy(alpha = 0.95f),
                            1f to ProflaneColors.Surface,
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Wordmark(iconSize = 24.dp)
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Skip",
                    style = ProflaneType.labelMd,
                    color = ProflaneColors.OnSurface,
                    modifier = Modifier.clickable(onClick = onSkip),
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(280))).togetherWith(
                        fadeOut(animationSpec = tween(160)),
                    )
                },
                label = "onboarding-copy",
            ) { index ->
                val item = onboardingSteps[index]
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = item.title,
                        style = ProflaneType.display,
                        color = ProflaneColors.OnSurface,
                    )
                    Text(
                        text = item.description,
                        style = ProflaneType.bodyLg,
                        color = ProflaneColors.OnSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                onboardingSteps.indices.forEach { index ->
                    val active = index == step
                    Box(
                        modifier = Modifier
                            .width(if (active) 24.dp else 6.dp)
                            .height(6.dp)
                            .background(
                                color = if (active) ProflaneColors.Obsidian
                                else ProflaneColors.OutlineVariant,
                                shape = CircleShape,
                            )
                            .clickable { step = index },
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            PrimaryButton(
                label = current.cta,
                onClick = {
                    if (step < onboardingSteps.lastIndex) step++ else onFinished()
                },
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
