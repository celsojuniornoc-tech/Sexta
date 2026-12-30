package com.sextafeira.assistant.system

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock

/**
 * Usa o fluxo padrão do Android (ACTION_SET_ALARM) — quem de fato cria e
 * guarda o alarme é o app de despertador padrão do aparelho, não este
 * app. EXTRA_SKIP_UI é deixado em false de propósito: é a parte de
 * "confirmação do usuário" pedida no Módulo 4 para uma operação sensível
 * — o app de despertador mostra sua própria tela antes de confirmar, em
 * vez de o alarme ser criado silenciosamente. A permissão SET_ALARM
 * (normal, concedida na instalação) só evita uma camada extra de
 * confirmação do sistema; o app de despertador pode, dependendo do
 * fabricante, ainda pedir a confirmação dele mesmo assim.
 *
 * O parser de horário aqui é propositalmente simples (regex). Frases
 * mais livres ("daqui a 20 minutos", "todo dia às 7") ficam para quando
 * existir o módulo de interpretação de linguagem (mencionado como
 * dependência futura no Módulo 2) — aqui ele só entende algo como
 * "HH", "HH:MM" ou "HHhMM" dentro da frase.
 */
class AlarmCreator(private val context: Context) {

    private val padraoHorario = Regex("""(\d{1,2})\s*(?:h|:)?\s*(\d{2})?""")

    fun criar(textoComando: String, mensagem: String = "Sexta-Feira"): Boolean {
        val match = padraoHorario.find(textoComando) ?: return false
        val hora = match.groupValues[1].toIntOrNull() ?: return false
        val minuto = match.groupValues[2].toIntOrNull() ?: 0

        if (hora !in 0..23 || minuto !in 0..59) return false

        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hora)
            putExtra(AlarmClock.EXTRA_MINUTES, minuto)
            putExtra(AlarmClock.EXTRA_MESSAGE, mensagem)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }
}
