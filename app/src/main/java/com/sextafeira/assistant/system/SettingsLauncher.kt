package com.sextafeira.assistant.system

import android.content.Context
import android.content.Intent
import android.provider.Settings

/** Só abre telas do sistema via Intent público — nenhuma delas muda nada
 *  sozinha, quem decide é sempre o usuário na própria tela de Ajustes. */
class SettingsLauncher(private val context: Context) {

    fun abrirGeral(): Boolean = abrir(Settings.ACTION_SETTINGS)
    fun abrirWifi(): Boolean = abrir(Settings.ACTION_WIFI_SETTINGS)
    fun abrirBluetooth(): Boolean = abrir(Settings.ACTION_BLUETOOTH_SETTINGS)

    private fun abrir(acao: String): Boolean {
        return try {
            context.startActivity(Intent(acao).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: Exception) {
            false
        }
    }
}
