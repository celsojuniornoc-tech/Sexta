package com.sextafeira.assistant

import android.app.Application
import android.content.Context

/** Dá acesso ao contexto do app para quem é criado sem Context (motor de wake word). */
class SextaFeiraApp : Application() {
    companion object {
        lateinit var contexto: Context
            private set
    }

    override fun onCreate() {
        super.onCreate()
        contexto = applicationContext
    }
}
