package com.proflane.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp

/**
 * iOS-style rubber band for a scrolling column.
 *
 * The pull follows the finger but gets stiffer as it grows, and the content
 * springs back when the finger lifts. Android's stretch glow is replaced.
 */
class RubberBandController internal constructor() {
    /** Current pull in pixels. Positive means pulled down at the top. */
    var offset by mutableFloatStateOf(0f)
        internal set
    internal var job: Job? = null
}

@Composable
fun rememberRubberBand(): RubberBandController = remember { RubberBandController() }

/**
 * Put this on the scroll container, before [androidx.compose.foundation.verticalScroll].
 * The content follows the drag past the ends and springs back on release.
 */
@Composable
fun Modifier.rubberBand(
    controller: RubberBandController,
    scrollState: ScrollState,
    maxPull: Dp = 148.dp,
    tension: Float = 0.7f,
): Modifier {
    val scope = rememberCoroutineScope()
    val maxPullPx = with(LocalDensity.current) { maxPull.toPx() }

    val connection = remember(controller, scrollState, maxPullPx, tension) {
        object : NestedScrollConnection {
            private fun atTop(): Boolean = scrollState.value <= 0

            private fun atBottom(): Boolean {
                val max = scrollState.maxValue
                return max != Int.MAX_VALUE && max > 0 && scrollState.value >= max
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // A new touch takes the rubber band back from the spring.
                if (source == NestedScrollSource.UserInput) controller.job?.cancel()
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
                val pullingDown = available.y > 0f
                if ((pullingDown && !atTop()) || (!pullingDown && !atBottom())) return Offset.Zero

                controller.job?.cancel()
                controller.offset = damp(controller.offset, available.y * tension, maxPullPx)
                // Consume the rest so the system stretch effect does not also run.
                return Offset(0f, available.y)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (controller.offset == 0f) return Velocity.Zero
                controller.job?.cancel()
                controller.job = scope.launch {
                    animate(
                        initialValue = controller.offset,
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 0.42f,
                            stiffness = Spring.StiffnessLow,
                        ),
                    ) { value, _ -> controller.offset = value }
                }
                return Velocity.Zero
            }
        }
    }

    val progress = (controller.offset / maxPullPx).coerceIn(-1f, 1f)

    return this
        .nestedScroll(connection)
        .graphicsLayer {
            translationY = controller.offset
            // A small squash sells the elastic feel without moving the layout.
            val squash = 1f - abs(progress) * 0.02f
            scaleX = squash
            scaleY = squash
        }
}

/** Stiffens as the pull grows, and never goes past [max]. */
private fun damp(current: Float, delta: Float, max: Float): Float {
    val next = current + delta
    val sign = if (next < 0f) -1f else 1f
    val magnitude = abs(next)
    return sign * max * (1f - exp(-magnitude / max))
}
