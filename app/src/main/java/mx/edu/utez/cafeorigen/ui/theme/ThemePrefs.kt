package mx.edu.utez.cafeorigen.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object AppThemeState {
    var modoOscuro by mutableStateOf(false)
    var modoDaltonico by mutableStateOf(false)

    private const val PREFS_NAME = "cafe_origen_theme_prefs"
    private const val KEY_DARK = "modo_oscuro"
    private const val KEY_COLORBLIND = "modo_daltonico"

    fun cargar(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        modoOscuro = prefs.getBoolean(KEY_DARK, false)
        modoDaltonico = prefs.getBoolean(KEY_COLORBLIND, false)
    }

    fun cambiarModoOscuro(context: Context, activo: Boolean) {
        modoOscuro = activo
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_DARK, activo).apply()
    }

    fun cambiarModoDaltonico(context: Context, activo: Boolean) {
        modoDaltonico = activo
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_COLORBLIND, activo).apply()
    }
}