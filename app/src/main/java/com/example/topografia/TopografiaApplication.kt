package com.example.topografia

import android.app.Application

class TopografiaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        TemaTela.aplicarSalvo(this)
    }
}
