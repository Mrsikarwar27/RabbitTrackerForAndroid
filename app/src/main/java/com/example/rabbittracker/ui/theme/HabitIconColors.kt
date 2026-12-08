package com.example.rabbittracker.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.abs

// ---------------------------------------------------------------------------
// Per-icon habit colours — the single source of truth.
//
// A habit's colour is derived from the icon ID that is already stored with the
// habit (Habit.iconName). Nothing is persisted beyond the icon, so existing
// habits pick up their colour automatically and no database migration is
// needed.
//
// Every icon in the icon picker gets its own unique pair:
//   * light background = soft pastel tint of the hue
//   * light glyph      = clearly darker, saturated version of the same hue
// The dark variants are derived here, never hand-picked per screen:
//   * dark background  = light background at 20% alpha over CardDark (#151A18)
//   * dark glyph       = light glyph lightened by ~27% (same hue)
// ---------------------------------------------------------------------------

/** The light-theme half of an icon colour pair. */
data class HabitIconColorPair(
    val background: Color,
    val glyph: Color
)

private fun pair(background: Long, glyph: Long) =
    HabitIconColorPair(Color(background), Color(glyph))

// ---------------------------------------------------------------------------
// Palette — rows 1-16 are the app's existing colour families, rows 17-24 extend
// the same formula (very light pastel background + darker saturated glyph).
// ---------------------------------------------------------------------------
private val Amber = pair(0xFFFFDA8D, 0xFFB87900)
private val Coral = pair(0xFFFFB190, 0xFFD33608)
private val Blue = pair(0xFF92D0FF, 0xFF1A66A9)
private val Green = pair(0xFF9DE9B8, 0xFF0F8849)
private val Violet = pair(0xFFC294FF, 0xFF612FA6)
private val Teal = pair(0xFF9AEAE2, 0xFF057A70)
private val Rose = pair(0xFFFF96C2, 0xFFBF1551)
private val Indigo = pair(0xFF95A4FF, 0xFF123ED0)
private val Sky = pair(0xFF93DEFF, 0xFF006CA7)
private val Crimson = pair(0xFFFF9999, 0xFFC81A1A)
private val Lime = pair(0xFFD9F88F, 0xFF597C00)
private val Plum = pair(0xFFF89AE9, 0xFF962596)
private val Coffee = pair(0xFFECC59A, 0xFF82552B)
private val Olive = pair(0xFFE0EC9A, 0xFF6A7710)
private val Slate = pair(0xFFB2C7DC, 0xFF455A6F)
private val Tangerine = pair(0xFFFFC987, 0xFFB36200)

// Extended hues (same formula as the rows above).
private val Sage = pair(0xFFB8DCAE, 0xFF486A37)
private val Mauve = pair(0xFFDBACDB, 0xFF76397F)
private val Mustard = pair(0xFFFBE486, 0xFF836700)
private val Clay = pair(0xFFF5B093, 0xFF984126)
private val Denim = pair(0xFFA5C5E6, 0xFF2A557D)
private val Lavender = pair(0xFFC3A0F8, 0xFF4733B2)
private val Apricot = pair(0xFFFFC390, 0xFFAE530E)
private val Emerald = pair(0xFFA0EAC6, 0xFF01785B)

// ---------------------------------------------------------------------------
// Icon ID -> colour. Keys are exactly the IDs in HabitIcons.kt; do not rename
// them, since the stored Habit.iconName is the lookup key.
// ---------------------------------------------------------------------------
private val HabitIconColors: Map<String, HabitIconColorPair> = mapOf(
    "water_drop" to Teal,          // Water / drink
    "directions_walk" to Olive,    // Walk / steps
    "menu_book" to Blue,           // Book / reading
    "fitness_center" to Green,     // Gym / dumbbell
    "self_improvement" to Violet,  // Meditation
    "hotel" to Lavender,           // Rest / sleep
    "spa" to Sage,                 // Spa / wellness
    "directions_run" to Coral,     // Run / running
    "edit_note" to Sky,            // Study / pen
    "wb_sunny" to Tangerine,       // Sun / morning
    "psychology" to Mauve,         // Mind / brain
    "restaurant" to Lime,          // Food
    "schedule" to Mustard,         // Time / schedule
    "palette" to Rose,             // Art / palette
    "code" to Indigo,              // Code
    "headphones" to Plum,          // Music
    "attach_money" to Amber,       // Money / wallet
    "home" to Clay,                // Home
    "sentiment_satisfied" to Apricot, // Mood / happy
    "eco" to Coffee,               // Nature / earth
    "laptop_mac" to Denim,         // Work / laptop
    "nightlight" to Slate,         // Sleep / moon
    "check_circle" to Emerald,     // Done / success
    "favorite" to Crimson          // Heart / health
)

/** Light-theme pair for an icon. Never random; pure function of the icon ID. */
fun habitIconColor(iconName: String): HabitIconColorPair =
    HabitIconColors[iconName] ?: fallbackIconColor(iconName)

/**
 * Fully-resolved chip colours for the current theme.
 *
 * Dark backgrounds are pre-composited over the dark card so the chip looks
 * identical whether it sits on a card or directly on the screen background.
 */
fun habitIconChipColors(iconName: String, dark: Boolean): HabitChipColors {
    val light = habitIconColor(iconName)
    return HabitChipColors(
        background = if (dark) iconDarkBackground(light.background) else light.background,
        content = if (dark) iconDarkGlyph(light.glyph) else light.glyph
    )
}

private const val DARK_BG_ALPHA = 0.35f
private const val DARK_GLYPH_LIGHTEN = 0.40f
private const val DARK_GLYPH_SATURATE = 1.25f

/** The light pastel tint at 35% over the dark card (#151A18), opaque result. */
private fun iconDarkBackground(light: Color): Color {
    val a = DARK_BG_ALPHA
    return Color(
        red = light.red * a + CardDark.red * (1f - a),
        green = light.green * a + CardDark.green * (1f - a),
        blue = light.blue * a + CardDark.blue * (1f - a)
    )
}

/** Brightens and saturates each channel, preserving the hue family. */
private fun iconDarkGlyph(light: Color): Color {
    val luma = 0.299f * light.red + 0.587f * light.green + 0.114f * light.blue
    fun boosted(c: Float): Float {
        val saturated = (luma + (c - luma) * DARK_GLYPH_SATURATE).coerceIn(0f, 1f)
        return saturated + (1f - saturated) * DARK_GLYPH_LIGHTEN
    }
    return Color(
        red = boosted(light.red),
        green = boosted(light.green),
        blue = boosted(light.blue)
    )
}

/**
 * Deterministic safety net for an unknown/legacy icon ID (there are none in the
 * picker today). Derives a unique pastel pair from the name hash so it can
 * never collapse to a shared neutral grey.
 */
private fun fallbackIconColor(iconName: String): HabitIconColorPair {
    val hue = (abs(iconName.hashCode()) % 360).toFloat()
    return HabitIconColorPair(
        background = Color.hsl(hue, 0.55f, 0.90f),
        glyph = Color.hsl(hue, 0.62f, 0.38f)
    )
}
