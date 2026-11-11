package dev.relony.pinry.ui.pin

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val PeekMaxScale = 5f
private val DismissDistance = 96.dp
private val DismissVelocity = 1000.dp
private const val DismissShrink = 0.25f
private const val DismissFade = 1.4f
private val DismissSpring = spring<Float>(stiffness = Spring.StiffnessLow)
private val ReturnSpring = spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)

internal fun zoomAround(offset: Offset, centroid: Offset, oldScale: Float, newScale: Float, pan: Offset): Offset =
    centroid + pan - (centroid - offset) * (newScale / oldScale)

@Composable
fun Modifier.peekZoom(): Modifier {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    return this
        .zIndex(1f)
        .pointerInput(Unit) {
            coroutineScope {
                var settle: Job? = null
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var pinched = false
                    var released = false
                    do {
                        val event = awaitPointerEvent()
                        val fingers = event.changes.count { it.pressed }
                        if (fingers >= 2 && !released) {
                            if (!pinched) {
                                pinched = true
                                settle?.cancel()
                            }
                            val next = (scale * event.calculateZoom()).coerceIn(1f, PeekMaxScale)
                            offset = zoomAround(offset, event.calculateCentroid(useCurrent = false), scale, next, event.calculatePan())
                            scale = next
                        } else if (pinched && !released) {
                            released = true
                            val fromScale = scale
                            val fromOffset = offset
                            settle = launch {
                                animate(1f, 0f) { fraction, _ ->
                                    scale = lerp(1f, fromScale, fraction)
                                    offset = fromOffset * fraction
                                }
                            }
                        }
                        if (pinched) event.changes.forEach { it.consume() }
                    } while (fingers > 0)
                }
            }
        }
        .graphicsLayer {
            transformOrigin = TransformOrigin(0f, 0f)
            scaleX = scale
            scaleY = scale
            translationX = offset.x
            translationY = offset.y
        }
}

@Composable
fun Modifier.dismissOnSwipeDown(enabled: Boolean, onDismiss: () -> Unit): Modifier {
    val dismiss by rememberUpdatedState(onDismiss)
    val active by rememberUpdatedState(enabled)
    var drag by remember { mutableFloatStateOf(0f) }
    return this
        .pointerInput(Unit) {
            coroutineScope {
                var settle: Job? = null
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val start = awaitVerticalTouchSlopOrCancellation(down.id) { change, _ ->
                        if (currentEvent.changes.count { it.pressed } == 1) change.consume()
                    } ?: return@awaitEachGesture
                    settle?.cancel()
                    val velocity = VelocityTracker()
                    velocity.addPointerInputChange(start)
                    var lifted = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == start.id } ?: break
                        if (!change.pressed) {
                            lifted = true
                            break
                        }
                        if (change.isConsumed || event.changes.count { it.pressed } > 1) break
                        velocity.addPointerInputChange(change)
                        if (active) drag = (drag + change.positionChange().y).coerceAtLeast(0f)
                        change.consume()
                    }
                    val from = drag
                    val speed = velocity.calculateVelocity().y
                    if (active && lifted && (from > DismissDistance.toPx() || speed > DismissVelocity.toPx())) {
                        dismiss()
                        settle = launch { animate(from, size.height.toFloat(), speed, DismissSpring) { value, _ -> drag = value } }
                    } else {
                        settle = launch { animate(from, 0f, speed, ReturnSpring) { value, _ -> drag = value } }
                    }
                }
            }
        }
        .graphicsLayer {
            val progress = (drag / size.height).coerceIn(0f, 1f)
            val shrink = 1f - DismissShrink * progress
            translationY = drag
            scaleX = shrink
            scaleY = shrink
            alpha = 1f - (DismissFade * progress).coerceAtMost(1f)
        }
}
