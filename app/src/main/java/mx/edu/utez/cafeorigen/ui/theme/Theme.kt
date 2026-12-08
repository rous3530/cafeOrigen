package mx.edu.utez.cafeorigen.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun CafeOrigenTheme(
    content: @Composable () -> Unit
) {
    val esOscuro = AppThemeState.modoOscuro

    val colorScheme = if (esOscuro) {
        darkColorScheme(
            primary = CafePrimary,
            onPrimary = Color(0xFF1F1916),
            secondary = CafeSecondary,
            onSecondary = Color(0xFF14110F),
            tertiary = CafeTertiary,
            background = CafeNeutralBg,
            onBackground = CafeTextPrimary,
            surface = CafeSurfaceWhite,
            onSurface = CafeTextPrimary,
            surfaceVariant = CafeInputBg,
            onSurfaceVariant = CafeTextSecondary,
            error = CafeErrorRed
        )
    } else {
        lightColorScheme(
            primary = CafePrimary,
            onPrimary = Color.White,
            secondary = CafeSecondary,
            onSecondary = Color.White,
            tertiary = CafeTertiary,
            background = CafeNeutralBg,
            onBackground = CafeTextPrimary,
            surface = CafeSurfaceWhite,
            onSurface = CafeTextPrimary,
            surfaceVariant = CafeInputBg,
            onSurfaceVariant = CafeTextSecondary,
            error = CafeErrorRed
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}