package com.example.rabbittracker.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.rabbittracker.ui.theme.Spacing
import kotlinx.coroutines.flow.distinctUntilChanged

@Stable
class BottomBarScrollController {
    var isVisible by mutableStateOf(true)
        private set

    fun show() {
        if (!isVisible) isVisible = true
    }

    fun hide() {
        if (isVisible) isVisible = false
    }
}

val LocalBottomBarScrollController = staticCompositionLocalOf<BottomBarScrollController?> { null }

/**
 * Connects a [ScrollState] to [LocalBottomBarScrollController]:
 * - Scrolling down past a small threshold hides the bottom bar.
 * - Stopping scroll or scrolling back up shows the bottom bar immediately.
 */
@Composable
fun BindBottomBarScroll(scrollState: ScrollState) {
    val controller = LocalBottomBarScrollController.current ?: return
    val thresholdPx = with(LocalDensity.current) { 12.dp.toPx() }

    DisposableEffect(controller) {
        onDispose { controller.show() }
    }

    LaunchedEffect(scrollState, controller, thresholdPx) {
        var prevOffset = scrollState.value
        var downDeltaPx = 0f

        snapshotFlow { scrollState.isScrollInProgress to scrollState.value }
            .distinctUntilChanged()
            .collect { (inProgress, currentOffset) ->
                if (!inProgress) {
                    downDeltaPx = 0f
                    controller.show()
                    prevOffset = currentOffset
                    return@collect
                }

                val delta = (currentOffset - prevOffset).toFloat()
                prevOffset = currentOffset

                when {
                    delta > 0f -> {
                        downDeltaPx += delta
                        if (downDeltaPx >= thresholdPx) {
                            controller.hide()
                        }
                    }
                    delta < 0f -> {
                        downDeltaPx = 0f
                        controller.show()
                    }
                }
            }
    }
}

/**
 * Connects a [LazyListState] to [LocalBottomBarScrollController]:
 * - Scrolling down past a small threshold hides the bottom bar.
 * - Stopping scroll or scrolling back up shows the bottom bar immediately.
 */
@Composable
fun BindBottomBarScroll(listState: LazyListState) {
    val controller = LocalBottomBarScrollController.current ?: return
    val thresholdPx = with(LocalDensity.current) { 12.dp.toPx() }

    DisposableEffect(controller) {
        onDispose { controller.show() }
    }

    LaunchedEffect(listState, controller, thresholdPx) {
        var prevIndex = listState.firstVisibleItemIndex
        var prevOffset = listState.firstVisibleItemScrollOffset
        var downDeltaPx = 0f

        snapshotFlow {
            Triple(
                listState.isScrollInProgress,
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset
            )
        }
            .distinctUntilChanged()
            .collect { (inProgress, index, offset) ->
                if (!inProgress) {
                    downDeltaPx = 0f
                    controller.show()
                    prevIndex = index
                    prevOffset = offset
                    return@collect
                }

                when {
                    index > prevIndex -> {
                        downDeltaPx = thresholdPx
                        controller.hide()
                    }
                    index < prevIndex -> {
                        downDeltaPx = 0f
                        controller.show()
                    }
                    else -> {
                        val delta = (offset - prevOffset).toFloat()
                        if (delta > 0f) {
                            downDeltaPx += delta
                            if (downDeltaPx >= thresholdPx) {
                                controller.hide()
                            }
                        } else if (delta < 0f) {
                            downDeltaPx = 0f
                            controller.show()
                        }
                    }
                }
                prevIndex = index
                prevOffset = offset
            }
    }
}

/**
 * Distance between the bottom of the screen and the floating bar.
 *
 * The bar sits [Spacing.bottomBarLift] above the navigation-bar inset, but the
 * gesture area is never allowed to be smaller than
 * [Spacing.bottomBarGestureFloor].
 */
@Composable
fun floatingBarBottomGap(): Dp {
    val navigationBarInset = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    return maxOf(navigationBarInset, Spacing.bottomBarGestureFloor) + Spacing.bottomBarLift
}

/**
 * Total space a scrollable screen must reserve after its last item so the item
 * can scroll fully above the floating bar with breathing room left over.
 * Collapses smoothly to the system navigation-bar inset when the bar hides on scroll.
 */
@Composable
fun floatingBarContentClearance(): Dp {
    val barVisible = LocalBottomBarScrollController.current?.isVisible ?: true
    val navigationBarInset = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    val fullClearance = Spacing.bottomBarHeight +
        floatingBarBottomGap() +
        Spacing.bottomBarBreathingRoom

    val animatedClearance by animateDpAsState(
        targetValue = if (barVisible) fullClearance else navigationBarInset,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "floatingBarClearance"
    )
    return animatedClearance
}

/** Bottom spacer used by every scrollable screen. */
@Composable
fun FloatingBarClearance(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(floatingBarContentClearance())
    )
}
