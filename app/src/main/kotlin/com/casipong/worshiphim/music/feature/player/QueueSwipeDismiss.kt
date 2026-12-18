package com.casipong.worshiphim.music.feature.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun rememberQueueDismissConnection(
    offsetY: Animatable<Float, AnimationVector1D>,
    scope: CoroutineScope,
    onDismiss: () -> Unit
): NestedScrollConnection {
    val thresholdPx = with(LocalDensity.current) { 90.dp.toPx() }
    return remember(offsetY, thresholdPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f && offsetY.value > 0f) {
                    val consumed = available.y.coerceAtLeast(-offsetY.value)
                    scope.launch { offsetY.snapTo((offsetY.value + consumed).coerceAtLeast(0f)) }
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f && source == NestedScrollSource.UserInput) {
                    scope.launch { offsetY.snapTo((offsetY.value + available.y).coerceAtLeast(0f)) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (offsetY.value > thresholdPx || (offsetY.value > 24f && available.y > 900f)) {
                    onDismiss()
                    return available
                }
                if (offsetY.value > 0f) {
                    offsetY.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium))
                }
                return Velocity.Zero
            }
        }
    }
}

internal fun Modifier.queueHeaderSwipeDismiss(
    offsetY: Animatable<Float, AnimationVector1D>,
    scope: CoroutineScope,
    onDismiss: () -> Unit
): Modifier = pointerInput(offsetY) {
    val thresholdPx = 80.dp.toPx()
    detectVerticalDragGestures(
        onVerticalDrag = { _, dy -> scope.launch { offsetY.snapTo((offsetY.value + dy).coerceAtLeast(0f)) } },
        onDragEnd = {
            scope.launch {
                if (offsetY.value > thresholdPx) onDismiss()
                else offsetY.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium))
            }
        }
    )
}
