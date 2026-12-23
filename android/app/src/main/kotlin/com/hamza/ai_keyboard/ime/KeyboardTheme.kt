package com.hamza.ai_keyboard.ime

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.hamza.ai_keyboard.ime.KeyboardSettings.THEME_DARK
import com.hamza.ai_keyboard.ime.KeyboardSettings.THEME_NEON

/** Colours from the approved \"Emerald + Gold\" prototype, plus Dark and Neon. */
data class KeyboardPalette(
    val background: Color,
    val gradientTop: Color,
    val gradientBottom: Color,
    val key: Color,
    val keyPressed: Color,
    val text: Color,
    val suggestion: Color,
    val modeGradientStart: Color,
    val modeGradientEnd: Color,
    val aiGradientStart: Color,
    val aiGradientEnd: Color,
    val card: Color,
    val cardBorder: Color,
    val shadowAlpha: Float,
)

object KeyboardThemes {

    private val Reference: KeyboardPalette = KeyboardPalette(
        background = Color(0xFF17181A),
        gradientTop = Color(0xFF17181A),
        gradientBottom = Color(0xFF17181A),
        key = Color(0xFF2E2F33),
        keyPressed = Color(0xFF3A3B40),
        text = Color(0xFFFFFFFF),
        suggestion = Color(0xFFB3B6BD),
        modeGradientStart = Color(0xFF0E7A5C),
        modeGradientEnd = Color(0xFF12A37C),
        aiGradientStart = Color(0xFF0E7A5C),
        aiGradientEnd = Color(0xFF12A37C),
        card = Color(0xFF1F2023),
        cardBorder = Color(0xFF2E2F33),
        shadowAlpha = 0f,
    )

    val EmeraldLight: KeyboardPalette = Reference

    val Dark: KeyboardPalette = Reference

    val Neon: KeyboardPalette = Reference

    fun fromName(name: String?): KeyboardPalette = Reference
}

/** Applies the theme with Material3 so Text and Button get the right colours. */
@Composable
fun AiKeyboardTheme(
    themeName: String,
    content: @Composable () -> Unit,
) {
    val palette = remember(themeName) { KeyboardThemes.fromName(themeName) }
    val dark = themeName == THEME_DARK || themeName == THEME_NEON
    val scheme = if (dark) {
        darkColorScheme(
            primary = palette.modeGradientEnd,
            onPrimary = Color.White,
            background = palette.background,
            surface = palette.background,
            onSurface = palette.text,
            outline = palette.cardBorder,
        )
    } else {
        lightColorScheme(
            primary = palette.modeGradientStart,
            onPrimary = Color.White,
            background = palette.background,
            surface = palette.background,
            onSurface = palette.text,
            outline = palette.cardBorder,
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
