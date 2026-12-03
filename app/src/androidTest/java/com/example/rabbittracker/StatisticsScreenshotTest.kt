package com.example.rabbittracker

import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.rabbittracker.data.Habit
import com.example.rabbittracker.data.HabitLog
import com.example.rabbittracker.ui.screens.StatisticsContent
import com.example.rabbittracker.ui.theme.RabbitTrackerTheme
import com.example.rabbittracker.utils.StatisticsEngine
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Renders the redesigned Statistics screen with a deterministic short-history habit
 * (started ~2 weeks before [TODAY], with known missed days) and writes light + dark PNGs.
 *
 * Hand-checkable data for habit A ("Drink Water", daily):
 *   start 2026-11-19 .. today 2026-12-03 inclusive = 15 scheduled days
 *   missed 2026-11-21, 2026-11-22, 2026-11-28 = 3 missed
 *   done = 12 of 15 => 80%
 */
@RunWith(AndroidJUnit4::class)
class StatisticsScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val today = LocalDate.of(2026, 12, 3)

    private fun habit(id: Int, name: String, accent: String) = Habit(
        id = id,
        name = name,
        category = "Wellness",
        frequency = "Daily",
        iconName = "check_circle",
        colorAccent = accent
    )

    private fun logs(habitId: Int, start: LocalDate, missed: Set<LocalDate>): List<HabitLog> {
        val entries = mutableListOf<HabitLog>()
        var date = start
        while (!date.isAfter(today)) {
            if (date !in missed) {
                entries += HabitLog(habitId = habitId, date = date.toString(), completed = true)
            }
            date = date.plusDays(1)
        }
        return entries
    }

    private fun targetContext() =
        androidx.test.InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun captureLightAndDark() {
        val water = habit(1, "Drink Water", "Carrot")
        val read = habit(2, "Read", "Teal")
        val habits = listOf(water, read)

        val allLogs = logs(
            habitId = 1,
            start = LocalDate.of(2026, 11, 19),
            missed = setOf(
                LocalDate.of(2026, 11, 21),
                LocalDate.of(2026, 11, 22),
                LocalDate.of(2026, 11, 28)
            )
        ) + logs(
            habitId = 2,
            start = LocalDate.of(2026, 11, 10),
            missed = setOf(
                LocalDate.of(2026, 11, 15),
                LocalDate.of(2026, 11, 16),
                LocalDate.of(2026, 11, 29)
            )
        )

        val outputDir = File(
            targetContext().getExternalFilesDir(null),
            "statistics_screenshots"
        ).apply { mkdirs() }

        val themeState = mutableStateOf("light")
        val habitState = mutableStateOf<Int?>(1)

        composeTestRule.setContent {
            val themeMode = themeState.value
            val selectedHabitId = habitState.value
            val result = remember(selectedHabitId) {
                StatisticsEngine.compute(habits, allLogs, today, selectedHabitId)
            }
            val selectedDateKey = remember(result) {
                result.weeks.flatMap { it.days }.filterNotNull().lastOrNull()?.date?.toString()
            }
            RabbitTrackerTheme(themeMode = themeMode, accentColor = "Carrot") {
                StatisticsContent(
                    habits = habits,
                    result = result,
                    selectedHabitId = selectedHabitId,
                    selectedDateKey = selectedDateKey,
                    onSelectHabit = {},
                    onSelectDate = {}
                )
            }
        }

        data class Shot(val habitId: Int?, val theme: String, val name: String)
        val shots = listOf(
            Shot(1, "light", "habit1_light"),
            Shot(1, "dark", "habit1_dark"),
            Shot(null, "light", "all_light"),
            Shot(null, "dark", "all_dark")
        )

        for (shot in shots) {
            habitState.value = shot.habitId
            themeState.value = shot.theme
            composeTestRule.waitForIdle()

            val file = File(outputDir, "statistics_${shot.name}.png")
            val bitmap = composeTestRule.onRoot().captureToImage().asAndroidBitmap()
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            android.util.Log.i("StatisticsScreenshotTest", "wrote ${file.absolutePath}")
        }

        // Grid must begin on the week that contains the habit's start date (no earlier empty weeks).
        val startWeek = LocalDate.of(2026, 11, 19).with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        habitState.value = 1
        themeState.value = "light"
        composeTestRule.waitForIdle()
        val singleResult = StatisticsEngine.compute(habits, allLogs, today, 1)
        check(singleResult.weeks.first().weekStart == startWeek) { "grid starts ${singleResult.weeks.first().weekStart}, expected $startWeek" }
        check(singleResult.weeks.first().days.take(3).all { it == null }) { "days before start must be absent" }

        // Summary + labels + legend + detail line rendered for the short-history habit.
        assertAnyText("80%")
        assertAnyText("Current streak")
        assertAnyText("Best streak")
        assertAnyText("Completed")
        assertAnyText("Drink Water")
        assertAnyText("Missed")
        assertAnyText("Done")
        assertAnyText("Mon")
        assertAnyText("3 Dec")

        // All-habits view renders the per-habit list and both habits.
        habitState.value = null
        composeTestRule.waitForIdle()
        assertAnyText("All habits")
        assertAnyText("Read")
        assertAnyText("Drink Water")
    }

    private fun assertAnyText(text: String) {
        val matches = composeTestRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes()
        check(matches.isNotEmpty()) { "expected to find text: $text" }
    }
}