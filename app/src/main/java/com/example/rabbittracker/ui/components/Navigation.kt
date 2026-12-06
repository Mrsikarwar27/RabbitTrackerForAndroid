package com.example.rabbittracker.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Today : Screen("today", "Today", Icons.Rounded.CheckCircle)
    object Habits : Screen("habits", "Habits", Icons.Rounded.FormatListBulleted)
    object Statistics : Screen("statistics", "Stats", Icons.Rounded.BarChart)
    object Settings : Screen("settings", "Settings", Icons.Rounded.Settings)
}
