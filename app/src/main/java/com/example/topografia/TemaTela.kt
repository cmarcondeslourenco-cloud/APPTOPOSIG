package com.example.topografia

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.preference.PreferenceManager

/** Aplica a preferência explícita de aparência antes de cada tela ser exibida. */
object TemaTela {
    const val CHAVE_MODO = "pref_theme_mode"
    const val MODO_NORMAL = "normal"
    const val MODO_DARK = "dark"

    fun aplicarSalvo(context: Context) {
        val modo = PreferenceManager.getDefaultSharedPreferences(context)
            .getString(CHAVE_MODO, MODO_DARK)
        aplicar(modo)
    }

    fun aplicar(modo: String?) {
        val nightMode = if (modo == MODO_NORMAL) {
            AppCompatDelegate.MODE_NIGHT_NO
        } else {
            AppCompatDelegate.MODE_NIGHT_YES
        }
        if (AppCompatDelegate.getDefaultNightMode() != nightMode) {
            AppCompatDelegate.setDefaultNightMode(nightMode)
        }
    }
}
