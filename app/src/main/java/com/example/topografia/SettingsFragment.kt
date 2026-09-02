package com.example.topografia

import android.os.Bundle
import androidx.preference.ListPreference
import androidx.preference.PreferenceFragmentCompat

class SettingsFragment : PreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences, rootKey)
        findPreference<ListPreference>(TemaTela.CHAVE_MODO)
            ?.setOnPreferenceChangeListener { _, novoModo ->
                TemaTela.aplicar(novoModo as? String)
                true
            }
    }
}

