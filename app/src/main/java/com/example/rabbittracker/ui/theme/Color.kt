package com.example.rabbittracker.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// ---------------------------------------------------------------------------
// "Pastel Light" design tokens
//
// Every screen reads its colours from here (directly or through MaterialTheme),
// so the whole app can be reskinned from this one file in both light and dark.
// ---------------------------------------------------------------------------

val Accent = Color(0xFFE4572E)

val BackgroundLight = Color(0xFFF5F1E8)
val CardLight = Color(0xFFFFFFFF)
val PrimaryTextLight = Color(0xFF1D1B16)
val SecondaryTextLight = Color(0xFF8A8378)
val SectionLabelLight = Color(0xFFA39A89)
val RingTrackLight = Color(0xFFEFE8D8)
val CheckboxBorderLight = Color(0xFFDDD5C2)
val CardShadowLight = Color(0x1F5A462E) // warm rgba(90,70,30,~0.12)
val SubtleFillLight = Color(0xFFF7F1E5)
val SubtleBorderLight = Color(0xFFEFE8D8)

val BackgroundDark = Color(0xFF0B0F0E)
val CardDark = Color(0xFF151A18)
val CardBorderDark = Color(0xFF232A26)
val PrimaryTextDark = Color(0xFFF2F4F2)
val SecondaryTextDark = Color(0xFF9AA39C)
val SectionLabelDark = Color(0xFF9AA39C)
val RingTrackDark = Color(0xFF262C28)
val CheckboxBorderDark = Color(0xFF3A423C)
val SubtleFillDark = Color(0xFF1D2421)
val SubtleBorderDark = Color(0xFF232A26)

// Pastel habit-chip tints (same tints, lowered alpha over the dark card).
val ChipAmberBg = Color(0xFFFDF0D5)
val ChipAmberFg = Color(0xFFD9930D)
val ChipPeachBg = Color(0xFFFDE3D8)
val ChipPeachFg = Color(0xFFE4572E)
val ChipBlueBg = Color(0xFFDDEEFB)
val ChipBlueFg = Color(0xFF2F7FC4)
val ChipGreenBg = Color(0xFFD9F2E2)
val ChipGreenFg = Color(0xFF1F9D5C)
val ChipPurpleBg = Color(0xFFEBDFFB)
val ChipPurpleFg = Color(0xFF7C4DBE)

data class HabitChipColors(
    val background: Color,
    val content: Color
)

/** Extra design tokens Material 3's ColorScheme has no slot for. */
data class RabbitColors(
    val isDark: Boolean,
    val background: Color,
    val cardSurface: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val sectionLabel: Color,
    val accent: Color,
    val onAccent: Color,
    val ringTrack: Color,
    val cardBorder: Color,
    val cardShadow: Color,
    val checkboxBorder: Color,
    val subtleFill: Color,
    val subtleBorder: Color,
    val navDrop: Color,
    val navDropShadow: Color,
    val navSelectedContent: Color,
    val navUnselectedContent: Color,
    val glassTint: Color,
    val noticeContainer: Color,
    val noticeContent: Color
)

internal val LightRabbitColors = RabbitColors(
    isDark = false,
    background = BackgroundLight,
    cardSurface = CardLight,
    primaryText = PrimaryTextLight,
    secondaryText = SecondaryTextLight,
    sectionLabel = SectionLabelLight,
    accent = Accent,
    onAccent = Color.White,
    ringTrack = RingTrackLight,
    cardBorder = Color.Transparent,
    cardShadow = CardShadowLight,
    checkboxBorder = CheckboxBorderLight,
    subtleFill = SubtleFillLight,
    subtleBorder = SubtleBorderLight,
    navDrop = Color.White.copy(alpha = 0.5f),
    navDropShadow = Color(0x335A462E),
    navSelectedContent = PrimaryTextLight,
    navUnselectedContent = SecondaryTextLight,
    glassTint = Color(0xFFFAFAFA).copy(alpha = 0.4f),
    noticeContainer = ChipPeachBg,
    noticeContent = Color(0xFF7A2E1A)
)

internal val DarkRabbitColors = RabbitColors(
    isDark = true,
    background = BackgroundDark,
    cardSurface = CardDark,
    primaryText = PrimaryTextDark,
    secondaryText = SecondaryTextDark,
    sectionLabel = SectionLabelDark,
    accent = Accent,
    onAccent = Color.White,
    ringTrack = RingTrackDark,
    cardBorder = CardBorderDark,
    cardShadow = Color.Transparent,
    checkboxBorder = CheckboxBorderDark,
    subtleFill = SubtleFillDark,
    subtleBorder = SubtleBorderDark,
    navDrop = Color.White.copy(alpha = 0.14f),
    navDropShadow = Color.Transparent,
    navSelectedContent = PrimaryTextDark,
    navUnselectedContent = SecondaryTextDark,
    glassTint = Color(0xFF121212).copy(alpha = 0.4f),
    noticeContainer = Color(0xFF35241D),
    noticeContent = PrimaryTextDark
)

val LocalRabbitColors = staticCompositionLocalOf { LightRabbitColors }

fun rabbitColors(isDark: Boolean): RabbitColors = if (isDark) DarkRabbitColors else LightRabbitColors

/** Maps a habit's stored colour family to the pastel chip palette. */
fun habitTintFor(name: String, dark: Boolean): HabitChipColors {
    val (bg, fg) = when (name) {
        "peach" -> ChipPeachBg to ChipPeachFg
        "light_blue" -> ChipBlueBg to ChipBlueFg
        "mint" -> ChipGreenBg to ChipGreenFg
        "grey" -> ChipPurpleBg to ChipPurpleFg
        "brown" -> ChipAmberBg to ChipAmberFg
        "tan" -> ChipAmberBg to ChipAmberFg
        else -> ChipPeachBg to ChipPeachFg
    }
    return HabitChipColors(
        background = if (dark) bg.copy(alpha = 0.18f) else bg,
        content = fg
    )
}

// ---------------------------------------------------------------------------
// Legacy scheme values, still used to build the Material 3 ColorScheme.
// ---------------------------------------------------------------------------

val SurfaceContainerLight = SubtleFillLight
val SurfaceContainerLowLight = CardLight
val SurfaceContainerHighLight = CardLight
val OnSurfaceLight = PrimaryTextLight
val OnSurfaceVariantLight = SecondaryTextLight

val SecondaryLight = SecondaryTextLight
val OnSecondaryLight = Color.White
val SecondaryContainerLight = SubtleFillLight
val OnSecondaryContainerLight = PrimaryTextLight

val TertiaryLight = SectionLabelLight
val OnTertiaryLight = Color.White

val ErrorLight = Color(0xFFBA1A1A)
val OnErrorLight = Color.White
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF410002)

val SurfaceContainerDark = CardDark
val SurfaceContainerLowDark = CardDark
val SurfaceContainerHighDark = CardDark
val OnSurfaceDark = PrimaryTextDark
val OnSurfaceVariantDark = SecondaryTextDark

val SecondaryDark = SecondaryTextDark
val OnSecondaryDark = BackgroundDark
val SecondaryContainerDark = CardBorderDark
val OnSecondaryContainerDark = PrimaryTextDark

val TertiaryDark = SectionLabelDark
val OnTertiaryDark = BackgroundDark

val ErrorDark = Color(0xFFFFB4AB)
val OnErrorDark = Color(0xFF690005)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerDark = Color(0xFFFFDAD6)

data class AccentOption(
    val name: String,
    val color: Color
)

val AccentOptions: List<AccentOption> = listOf(
    AccentOption("Carrot", Accent),
    AccentOption("Crimson Red", Color(0xFFE5484D)),
    AccentOption("Rose Pink", Color(0xFFE93D82)),
    AccentOption("Violet", Color(0xFF6E56CF)),
    AccentOption("Indigo", Color(0xFF3E63DD)),
    AccentOption("Ocean Blue", Color(0xFF0090FF)),
    AccentOption("Teal", Color(0xFF12A594)),
    AccentOption("Forest Green", Color(0xFF30A46C)),
    AccentOption("Amber", Color(0xFFF5A524)),
    AccentOption("Coral", Color(0xFFF76B15)),
    AccentOption("Slate Grey", Color(0xFF687076))
)

// Canonical full-strength accent colours; identical in light and dark themes.
fun accentColorFor(accent: String): Color = when (accent) {
    "Crimson Red" -> Color(0xFFE5484D)
    "Rose Pink", "Rose" -> Color(0xFFE93D82)
    "Violet", "Purple" -> Color(0xFF6E56CF)
    "Indigo" -> Color(0xFF3E63DD)
    "Ocean Blue" -> Color(0xFF0090FF)
    "Teal" -> Color(0xFF12A594)
    "Forest Green" -> Color(0xFF30A46C)
    "Amber" -> Color(0xFFF5A524)
    "Coral" -> Color(0xFFF76B15)
    "Slate Grey" -> Color(0xFF687076)
    else -> Accent
}

fun onAccentFor(accentColor: Color): Color =
    if (accentColor.luminance() > 0.42f) PrimaryTextLight else Color.White

fun getLightPrimary(accent: String): Color = accentColorFor(accent)

fun getLightPrimaryContainer(accent: String): Color = when (accent) {
    "Carrot" -> ChipPeachBg
    else -> accentColorFor(accent).copy(alpha = 0.16f)
}

fun getDarkPrimary(accent: String): Color = accentColorFor(accent)

fun getDarkPrimaryContainer(accent: String): Color = when (accent) {
    "Carrot" -> Color(0xFF35241D)
    else -> accentColorFor(accent).copy(alpha = 0.24f)
}
