package com.example.rabbittracker

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.rabbittracker.data.Habit
import com.example.rabbittracker.ui.screens.HabitDetailRow
import com.example.rabbittracker.ui.theme.RabbitTrackerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HabitRowLongPressTest {

    @get:Rule
    val rule = createComposeRule()

    private val habit = Habit(
        id = 1,
        name = "Read",
        category = "Growth",
        frequency = "Daily",
        iconName = "menu_book",
        colorAccent = "peach"
    )

    private fun showRow(onLongClick: () -> Unit) {
        rule.setContent {
            RabbitTrackerTheme {
                HabitDetailRow(
                    habit = habit,
                    completed = false,
                    selectionMode = false,
                    selected = false,
                    onToggleDone = {},
                    onToggleSelected = {},
                    onClick = {},
                    onLongClick = onLongClick
                )
            }
        }
    }

    @Test
    fun longPressOnRowText() {
        var count = 0
        showRow { count++ }
        rule.onNodeWithText("Read").performTouchInput { longClick() }
        rule.runOnIdle { assertEquals(1, count) }
    }

    @Test
    fun longPressOnCheckbox() {
        var count = 0
        showRow { count++ }
        rule.onNodeWithContentDescription("Check").performTouchInput { longClick() }
        rule.runOnIdle { assertEquals(1, count) }
    }
}
