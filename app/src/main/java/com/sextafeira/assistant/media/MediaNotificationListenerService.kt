package com.sextafeira.assistant.media

import android.app.Notification
import android.app.PendingIntent
import android.service.notification.NotificationListenerService

/** Uma notificação já resumida para ser lida em voz. Nada disto é gravado. */
data class NotificacaoLida(
    val titulo: String,
    val texto: String,
    val postadaEm: Long,
    /** O mesmo PendingIntent do toque na notificação (abre a conversa). */
    val abrir: PendingIntent?
)

/**
 * Serviço de "acesso a notificações". Tem dois usos, os dois só com o
 * acesso que o usuário concede à mão em Configurações → Apps → Acesso
 * especial de apps → Acesso a notificações → Sexta-Feira (não existe
 * diálogo de permissão em tempo de execução para isso, e não deve ter):
 *
 *  1. Módulo 4: ser o "listener" que a plataforma exige para
 *     MediaSessionManager.getActiveSessions() funcionar.
 *  2. Módulo 6: ler, SOB PEDIDO, as notificações de apps de mensagem
 *     (WhatsApp). Só consulta as notificações já ativas quando o usuário
 *     pede; onNotificationPosted não é usado — nada é guardado, nem em
 *     memória além da consulta, nem em disco, nem em log.
 *
 * O nome da classe ficou "Media..." por já estar registrado no Manifest;
 * trocar só por estética arriscaria quebrar o acesso já concedido.
 */
class MediaNotificationListenerService : NotificationListenerService() {

    companion object {
        @Volatile
        private var instancia: MediaNotificationListenerService? = null

        /** true se o listener está conectado (acesso concedido e ativo). */
        fun conectado(): Boolean = instancia != null

        /** Notificações ativas dos [pacotes], da mais nova para a mais
         *  antiga, sem os resumos de grupo ("3 novas mensagens"). */
        fun notificacoes(pacotes: List<String>): List<NotificacaoLida> {
            val servico = instancia ?: return emptyList()
            return try {
                servico.activeNotifications
                    .filter { it.packageName in pacotes }
                    .filter { (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 }
                    .sortedByDescending { it.postTime }
                    .map {
                        val extras = it.notification.extras
                        NotificacaoLida(
                            titulo = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(),
                            texto = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty(),
                            postadaEm = it.postTime,
                            abrir = it.notification.contentIntent
                        )
                    }
                    .filter { it.titulo.isNotBlank() || it.texto.isNotBlank() }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instancia = this
    }

    override fun onListenerDisconnected() {
        if (instancia === this) instancia = null
        super.onListenerDisconnected()
    }
}
