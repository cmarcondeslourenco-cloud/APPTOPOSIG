package com.example.topografia

import android.app.Application

class TopografiaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        TemaTela.aplicarSalvo(this)
        VozAssistente.inicializar(this)
    }

    override fun onLowMemory() {
        super.onLowMemory()
        GerenciadorCamadasFixas.limparCache()
    }
}
