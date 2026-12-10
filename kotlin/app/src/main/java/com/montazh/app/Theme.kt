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
    bg = Color(0xFFEDF0F4),
    surface = Color(0xFFFFFFFF),
    ink = Color(0xFF11181F),
    mut = Color(0xFF64748B),
    line = Color(0xFFE3E8EE),
    accent = Color(0xFF00707F),
    onAccent = Color(0xFFFFFFFF),
    accentTone = Tone(Color(0xFF00707F), Color(0xFFDFF0F2)),
    idle = Tone(Color(0xFF3E5272), Color(0xFFDBE3F1)),
    active = Tone(Color(0xFF9A5500), Color(0xFFFAECD8)),
    blocked = Tone(Color(0xFFB0342A), Color(0xFFF9E4E1)),
    done = Tone(Color(0xFF0E6B45), Color(0xFFDEF0E7)),
    work = Tone(Color(0xFF553C9A), Color(0xFFF0EAFA)),
)

private val DarkColors = AppColors(
    bg = Color(0xFF0A1016),
    surface = Color(0xFF161E26),
    ink = Color(0xFFE7EEF5),
    mut = Color(0xFF92A3B6),
    line = Color(0xFF242F3A),
    accent = Color(0xFF44C3D2),
    onAccent = Color(0xFF04222A),
    accentTone = Tone(Color(0xFF44C3D2), Color(0xFF0E2E34)),
    idle = Tone(Color(0xFFA9BEDC), Color(0xFF1E2A3C)),
    active = Tone(Color(0xFFE0A253), Color(0xFF2E2312)),
    blocked = Tone(Color(0xFFF08D80), Color(0xFF311815)),
    done = Tone(Color(0xFF5FCB97), Color(0xFF0F2A1E)),
    work = Tone(Color(0xFFBFA8F0), Color(0xFF241C3A)),
)

val LocalAppColors = staticCompositionLocalOf { LightColors }

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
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
