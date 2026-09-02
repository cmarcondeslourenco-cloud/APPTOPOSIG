package com.example.topografia

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar

/**
 * Hospeda o SettingsFragment (androidx.preference) que já lê as opções
 * diretamente de res/xml/preferences.xml. Mantém tudo num único lugar
 * em vez de duplicar a UI manualmente aqui.
 */
class SettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_settings)
        findViewById<MaterialToolbar>(R.id.toolbarSettings).apply {
            title = "Configurações do aplicativo"
            setNavigationIcon(android.R.drawable.ic_menu_revert)
            setNavigationOnClickListener { finish() }
        }

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.settingsContainer, SettingsFragment())
                .commit()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
