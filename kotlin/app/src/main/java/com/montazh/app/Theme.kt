package com.montazh.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

data class Tone(val fg: Color, val bg: Color)

data class AppColors(
    val bg: Color,
    val surface: Color,
    val ink: Color,
    val mut: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
    val accentTone: Tone,
    val idle: Tone,
    val active: Tone,
    val blocked: Tone,
    val done: Tone,
    val work: Tone,
    /** Тёмно-синий блок для главного на экране, как в ClimaSnap. */
    val navy: Color = Color(0xFF0F1A2E),
    val onNavy: Color = Color(0xFFFFFFFF),
    val navyMut: Color = Color(0xFFB7C6DA),
    /** Фон-градиент: сверху голубой, книзу светлее. */
    val bgTop: Color = Color(0xFFDDF0FB),
    val accent2: Color = Color(0xFF13A6D6),
    val purple: Tone = Tone(Color(0xFF4F46E5), Color(0xFFEEEDFE)),
    val amber: Tone = Tone(Color(0xFFB4610F), Color(0xFFFFF4E2)),
) {
    /** Цвет статуса проекта: 0 не начат, 1 в работе, 2 завершён. */
    fun pstatus(i: Int): Tone = when (i) {
        1 -> active
        2 -> done
        else -> idle
    }

    /** Цвет этапа проекта (прежняя схема). */
    fun stage(i: Int): Tone = when (i) {
        1 -> active
        2 -> accentTone
        3 -> work
        4 -> done
        else -> idle
    }

    /** Цвет статуса работы: 0 не начато, 1 в работе, 2 ждём, 3 готово. */
    fun status(i: Int): Tone = when (i) {
        1 -> active
        2 -> blocked
        3 -> done
        else -> idle
    }

    /** Цвет статуса материала: 0 нужно, 1 куплено, 2 привезено, 3 установлено. */
    fun matTone(i: Int): Tone = when (i) {
        1 -> active
        2 -> accentTone
        3 -> done
        else -> idle
    }
}

private val LightColors = AppColors(
    bg = Color(0xFFEEF0F3),
    surface = Color(0xFFFFFFFF),
    ink = Color(0xFF1C1F24),
    mut = Color(0xFF6A717C),
    line = Color(0xFFDDE1E6),
    accent = Color(0xFF3D6AA2),
    onAccent = Color(0xFFFFFFFF),
    accentTone = Tone(Color(0xFF3D6AA2), Color(0xFFE8EEF6)),
    idle = Tone(Color(0xFF4A525D), Color(0xFFEDEFF2)),
    active = Tone(Color(0xFF9A5B13), Color(0xFFFBF0E1)),
    blocked = Tone(Color(0xFFB3261E), Color(0xFFFCE8E6)),
    done = Tone(Color(0xFF1E7B45), Color(0xFFE5F3EA)),
    work = Tone(Color(0xFF5B4BB7), Color(0xFFEEEBFA)),
    navy = Color(0xFF2A2F36),
    onNavy = Color(0xFFFFFFFF),
    navyMut = Color(0xFFAEB5BF),
    bgTop = Color(0xFFEEF0F3),
    accent2 = Color(0xFF3D6AA2),
    purple = Tone(Color(0xFF5B4BB7), Color(0xFFEEEBFA)),
    amber = Tone(Color(0xFF9A5B13), Color(0xFFFBF0E1)),
)

private val DarkColors = AppColors(
    bg = Color(0xFF16191D),
    surface = Color(0xFF22262C),
    ink = Color(0xFFE6E9ED),
    mut = Color(0xFF9AA2AD),
    line = Color(0xFF33383F),
    accent = Color(0xFF7FA6D8),
    onAccent = Color(0xFF0E1622),
    accentTone = Tone(Color(0xFF7FA6D8), Color(0xFF243246)),
    idle = Tone(Color(0xFFC3C9D1), Color(0xFF2C3138)),
    active = Tone(Color(0xFFE2AA62), Color(0xFF3A2C18)),
    blocked = Tone(Color(0xFFF2A39C), Color(0xFF3D1F1C)),
    done = Tone(Color(0xFF7CCB9A), Color(0xFF1B3325)),
    work = Tone(Color(0xFFB9AEF0), Color(0xFF2B2745)),
    navy = Color(0xFF0F1114),
    onNavy = Color(0xFFFFFFFF),
    navyMut = Color(0xFF9AA2AD),
    bgTop = Color(0xFF16191D),
    accent2 = Color(0xFF7FA6D8),
    purple = Tone(Color(0xFFB9AEF0), Color(0xFF2B2745)),
    amber = Tone(Color(0xFFE2AA62), Color(0xFF3A2C18)),
)

val LocalAppColors = staticCompositionLocalOf { LightColors }

/** Inter, как в ClimaSnap. Иврит берётся из системного шрифта автоматически. */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
)

private fun st(size: Int, line: Int, w: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Inter, fontSize = size.sp, lineHeight = line.sp, fontWeight = w)

private val AppTypography = Typography(
    displaySmall = st(32, 38, FontWeight.ExtraBold),
    headlineLarge = st(30, 36, FontWeight.ExtraBold),
    headlineMedium = st(26, 32, FontWeight.ExtraBold),
    headlineSmall = st(22, 28, FontWeight.Bold),
    titleLarge = st(20, 26, FontWeight.Bold),
    titleMedium = st(17, 23, FontWeight.SemiBold),
    titleSmall = st(15, 20, FontWeight.SemiBold),
    bodyLarge = st(16, 23),
    bodyMedium = st(15, 21),
    bodySmall = st(13, 18),
    labelLarge = st(16, 20, FontWeight.Bold),
    labelMedium = st(14, 18, FontWeight.SemiBold),
    labelSmall = st(12, 16, FontWeight.SemiBold),
)

@Composable
fun MontazhTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val c = if (dark) DarkColors else LightColors
    val scheme = if (dark) {
        darkColorScheme(
            primary = c.accent,
            onPrimary = c.onAccent,
            background = c.bg,
            onBackground = c.ink,
            surface = c.surface,
            onSurface = c.ink,
            error = c.blocked.fg,
        )
    } else {
        lightColorScheme(
            primary = c.accent,
            onPrimary = c.onAccent,
            background = c.bg,
            onBackground = c.ink,
            surface = c.surface,
            onSurface = c.ink,
            error = c.blocked.fg,
        )
    }
    CompositionLocalProvider(LocalAppColors provides c) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
    }
}
