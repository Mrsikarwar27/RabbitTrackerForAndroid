package com.example.rabbittracker.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Single spacing scale for the whole app.
 *
 * Screen-level spacing must come from [screenHorizontal], [screenTop],
 * [sectionGap] and [groupGap]. The remaining values are the shared 4/8/16/24
 * scale used inside cards and groups.
 */
object Spacing {
    val micro = 4.dp
    val small = 8.dp
    val compact = 12.dp
    val medium = 16.dp
    val large = 24.dp
    val xlarge = 32.dp

    /** Left/right gutter for every screen's content. */
    val screenHorizontal = medium

    /** Space between the status-bar inset and the first content. */
    val screenTop = medium

    /** Space between independent sections or cards in a column. */
    val sectionGap = medium

    /** Space between items that belong to the same group. */
    val groupGap = small

    // Floating glass navigation bar metrics. The bar's own size and glass are
    // unchanged; these values only place it and clear content underneath it.
    val bottomBarHeight = 62.dp
    val bottomBarLift = 6.dp
    val bottomBarGestureFloor = 15.dp
    val bottomBarGutter = 19.dp
    val bottomBarBreathingRoom = medium
}
