package app.brainstorm.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// GENERATED — do not hand-edit individual roles.
//
// Both schemes are derived from four brand seeds by Material's tonal palette
// construction (CAM16/HCT): the seeds are the judgement, the ~36 roles are
// arithmetic. Hand-picking a role breaks the fixed tonal relationship it holds
// with the rest of its family, and the failure shows up as a contrast bug on one
// screen out of thirty rather than as a visible mistake here.
//
//   primary   #4F5BD5  — brand: filled buttons, FAB, selected tab
//   secondary #6A6F95  — quiet containers: chips, tonal buttons, selected segment
//   tertiary  #D9A400  — accents and caution markers, used sparingly
//   neutral   #DEDFE8  — seeds every surface, so it decides warm or cool overall
//
// Error stays M3 baseline (hue 25, chroma 84): a safety signal, not a brand choice.
//
// To change the palette, edit the seeds in scripts/gen_scheme.py and re-run it.
// Colours come from MaterialTheme, never literals, and dynamic colour defaults
// off (ADR-0006) so this file is what a user actually sees.

private val AppLightColors =
    lightColorScheme(
        primary = Color(0xFF4450CA),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDEE0FF),
        onPrimaryContainer = Color(0xFF00016E),
        inversePrimary = Color(0xFFBCC2FF),
        secondary = Color(0xFF575C80),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDDE0FF),
        onSecondaryContainer = Color(0xFF14193A),
        tertiary = Color(0xFF795900),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDF98),
        onTertiaryContainer = Color(0xFF261A00),
        error = Color(0xFFBA1B1B),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD4),
        onErrorContainer = Color(0xFF410001),
        background = Color(0xFFF9F9FF),
        onBackground = Color(0xFF191B21),
        surface = Color(0xFFF9F9FF),
        onSurface = Color(0xFF191B21),
        surfaceVariant = Color(0xFFE1E2EC),
        onSurfaceVariant = Color(0xFF44474F),
        surfaceDim = Color(0xFFD8D9E2),
        surfaceBright = Color(0xFFF9F9FF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF2F3FC),
        surfaceContainer = Color(0xFFECEDF6),
        surfaceContainerHigh = Color(0xFFE7E8F1),
        surfaceContainerHighest = Color(0xFFE1E2EB),
        inverseSurface = Color(0xFF2E3037),
        inverseOnSurface = Color(0xFFEFF0F9),
        outline = Color(0xFF74777F),
        outlineVariant = Color(0xFFC4C6D0),
        scrim = Color(0xFF000000),
    )

private val AppDarkColors =
    darkColorScheme(
        primary = Color(0xFFBCC2FF),
        onPrimary = Color(0xFF07159D),
        primaryContainer = Color(0xFF2935B2),
        onPrimaryContainer = Color(0xFFDEE0FF),
        inversePrimary = Color(0xFF4450CA),
        secondary = Color(0xFFBFC4EE),
        onSecondary = Color(0xFF292E50),
        secondaryContainer = Color(0xFF3F4467),
        onSecondaryContainer = Color(0xFFDDE0FF),
        tertiary = Color(0xFFF6BE2B),
        onTertiary = Color(0xFF3F2E00),
        tertiaryContainer = Color(0xFF5C4300),
        onTertiaryContainer = Color(0xFFFFDF98),
        error = Color(0xFFFFB4A9),
        onError = Color(0xFF680003),
        errorContainer = Color(0xFF930006),
        onErrorContainer = Color(0xFFFFDAD4),
        background = Color(0xFF101319),
        onBackground = Color(0xFFE1E2EB),
        surface = Color(0xFF101319),
        onSurface = Color(0xFFE1E2EB),
        surfaceVariant = Color(0xFF44474F),
        onSurfaceVariant = Color(0xFFC4C6D0),
        surfaceDim = Color(0xFF101319),
        surfaceBright = Color(0xFF363940),
        surfaceContainerLowest = Color(0xFF0B0E14),
        surfaceContainerLow = Color(0xFF191B21),
        surfaceContainer = Color(0xFF1D2026),
        surfaceContainerHigh = Color(0xFF272A31),
        surfaceContainerHighest = Color(0xFF32353C),
        inverseSurface = Color(0xFFE1E2EB),
        inverseOnSurface = Color(0xFF2E3037),
        outline = Color(0xFF8E9099),
        outlineVariant = Color(0xFF44474F),
        scrim = Color(0xFF000000),
    )

internal val LightColors = AppLightColors
internal val DarkColors = AppDarkColors
