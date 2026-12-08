package mx.edu.utez.cafeorigen.ui.theme

import androidx.compose.ui.graphics.Color

// --- PALETA CLARA ESTÁNDAR ---
private val LightPrimary = Color(0xFF3E2723)
private val LightSecondary = Color(0xFFD97706)
private val LightTertiary = Color(0xFF15803D)
private val LightNeutralBg = Color(0xFFFBF8F5)
private val LightSurfaceWhite = Color(0xFFFFFFFF)
private val LightInputBg = Color(0xFFF3EFEA)
private val LightTextPrimary = Color(0xFF1F1916)
private val LightTextSecondary = Color(0xFF6B5E57)
private val LightErrorRed = Color(0xFFDC2626)

// --- PALETA OSCURA ---
private val DarkPrimary = Color(0xFFD7CCC8)
private val DarkSecondary = Color(0xFFF59E0B)
private val DarkTertiary = Color(0xFF4ADE80)
private val DarkNeutralBg = Color(0xFF14110F)
private val DarkSurfaceWhite = Color(0xFF211C19)
private val DarkInputBg = Color(0xFF2C2521)
private val DarkTextPrimary = Color(0xFFF5EFEA)
private val DarkTextSecondary = Color(0xFFB8ACA4)
private val DarkErrorRed = Color(0xFFF87171)

// --- PALETA DALTÓNICA SEGURA (AZUL COBALTO vs NARANJA BERMELLÓN) ---
private val CbOkLight = Color(0xFF0072B2)      // Reemplaza verde en claro
private val CbErrorLight = Color(0xFFD55E00)   // Reemplaza rojo en claro
private val CbAccentLight = Color(0xFF009E73)  // Verde azulado distinguible

private val CbOkDark = Color(0xFF56B4E9)       // Azul cielo alto contraste en oscuro
private val CbErrorDark = Color(0xFFE69F00)    // Ámbar intenso en oscuro
private val CbAccentDark = Color(0xFF009E73)

// --- GETTERS REACTIVOS USADOS EN TODAS LAS PANTALLAS ---
val CafePrimary: Color
    get() = if (AppThemeState.modoOscuro) DarkPrimary else LightPrimary

val CafeSecondary: Color
    get() = when {
        AppThemeState.modoDaltonico && AppThemeState.modoOscuro -> CbAccentDark
        AppThemeState.modoDaltonico -> CbAccentLight
        AppThemeState.modoOscuro -> DarkSecondary
        else -> LightSecondary
    }

val CafeTertiary: Color
    get() = when {
        AppThemeState.modoDaltonico && AppThemeState.modoOscuro -> CbOkDark
        AppThemeState.modoDaltonico -> CbOkLight
        AppThemeState.modoOscuro -> DarkTertiary
        else -> LightTertiary
    }

val CafeNeutralBg: Color
    get() = if (AppThemeState.modoOscuro) DarkNeutralBg else LightNeutralBg

val CafeSurfaceWhite: Color
    get() = if (AppThemeState.modoOscuro) DarkSurfaceWhite else LightSurfaceWhite

val CafeInputBg: Color
    get() = if (AppThemeState.modoOscuro) DarkInputBg else LightInputBg

val CafeTextPrimary: Color
    get() = if (AppThemeState.modoOscuro) DarkTextPrimary else LightTextPrimary

val CafeTextSecondary: Color
    get() = if (AppThemeState.modoOscuro) DarkTextSecondary else LightTextSecondary

val CafeErrorRed: Color
    get() = when {
        AppThemeState.modoDaltonico && AppThemeState.modoOscuro -> CbErrorDark
        AppThemeState.modoDaltonico -> CbErrorLight
        AppThemeState.modoOscuro -> DarkErrorRed
        else -> LightErrorRed
    }