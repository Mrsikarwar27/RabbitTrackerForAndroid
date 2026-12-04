package com.example.rabbittracker.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.example.rabbittracker.ui.theme.Spacing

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
 */
@Composable
fun floatingBarContentClearance(): Dp =
    Spacing.bottomBarHeight +
        floatingBarBottomGap() +
        Spacing.bottomBarBreathingRoom

/** Bottom spacer used by every scrollable screen. */
@Composable
fun FloatingBarClearance(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(floatingBarContentClearance())
    )
}
