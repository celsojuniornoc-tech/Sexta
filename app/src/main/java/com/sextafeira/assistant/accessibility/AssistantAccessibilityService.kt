package com.sextafeira.assistant.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent

/**
 * Expõe só as "ações globais" do Android (voltar, tela inicial, apps
 * recentes) — nada de ler o conteúdo da tela ou simular toques em
 * elementos de outros apps, o que seria um escopo bem maior (e mais
 * arriscado) do que o Módulo 4 pediu. O usuário precisa habilitar isto
 * manualmente em Configurações → Acessibilidade → Sexta-Feira; o Android
 * mostra um aviso explícito sobre o alcance desse tipo de serviço antes
 * de deixar habilitar, e essa etapa não deve (nem pode, de fato) ser
 * pulada por este app.
 */
class AssistantAccessibilityService : AccessibilityService() {

    companion object {
        private var instanciaAtiva: AssistantAccessibilityService? = null

        fun estaHabilitado(context: Context): Boolean {
            val habilitados = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: ""
            return habilitados.contains(context.packageName)
        }

        fun voltar(): Boolean =
            instanciaAtiva?.performGlobalAction(GLOBAL_ACTION_BACK) ?: false

        fun irParaTelaInicial(): Boolean =
            instanciaAtiva?.performGlobalAction(GLOBAL_ACTION_HOME) ?: false

        fun abrirRecentes(): Boolean =
            instanciaAtiva?.performGlobalAction(GLOBAL_ACTION_RECENTS) ?: false
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanciaAtiva = this
    }

    override fun onDestroy() {
        instanciaAtiva = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Não processa eventos de tela — só as ações globais acima.
    }

    override fun onInterrupt() {}
}
