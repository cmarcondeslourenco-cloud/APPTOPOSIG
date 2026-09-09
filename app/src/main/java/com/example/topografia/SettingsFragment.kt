package com.example.topografia

import android.os.Bundle
import androidx.preference.ListPreference
import androidx.preference.PreferenceFragmentCompat

class SettingsFragment : PreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences, rootKey)
        configurarNumero("pref_filter_radius_meters", 1.0, 100000.0)
        configurarNumero("pref_min_zoom_heavy_layers", 0.0, 22.0)
        findPreference<ListPreference>(TemaTela.CHAVE_MODO)
            ?.setOnPreferenceChangeListener { _, novoModo ->
                TemaTela.aplicar(novoModo as? String)
                true
            }
    }

    private fun configurarNumero(chave: String, minimo: Double, maximo: Double) {
        findPreference<androidx.preference.EditTextPreference>(chave)?.apply {
            setOnBindEditTextListener { campo ->
                campo.inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            }
            setOnPreferenceChangeListener { _, valor ->
                val numero = valor.toString().trim().replace(',', '.').toDoubleOrNull()
                val valido = numero != null && numero.isFinite() && numero in minimo..maximo
                if (!valido) android.widget.Toast.makeText(requireContext(),
                    "Informe um valor entre $minimo e $maximo.", android.widget.Toast.LENGTH_LONG).show()
                if (valido) {
                    text = numero.toString()
                    false
                } else false
            }
        }
    }
}

