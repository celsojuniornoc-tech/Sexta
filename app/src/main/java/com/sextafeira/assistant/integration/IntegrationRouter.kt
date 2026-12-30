package com.sextafeira.assistant.integration

import android.content.Context
import com.sextafeira.assistant.commands.CommandOutcome

/**
 * Entrega o pedido à integração certa. A ordem importa: as específicas
 * (WhatsApp, YouTube Music, redes, navegador) vêm antes da genérica
 * "abrir aplicativo", que é a última.
 *
 * Para adicionar um app novo: implemente AppIntegration e passe em
 * [extras] (elas são tentadas primeiro) ou acrescente à lista abaixo.
 *
 * Isto é interpretação por regras (verbo + app + objeto), não
 * compreensão de linguagem natural: frases fora dos padrões voltam null e
 * o assistente responde que não entendeu.
 */
class IntegrationRouter(context: Context, extras: List<AppIntegration> = emptyList()) {

    private val ctx = ContextoIntegracao(context)

    private val integracoes: List<AppIntegration> = extras + listOf<AppIntegration>(
        WhatsAppIntegration(),
        YouTubeMusicIntegration(),
        RedesSociaisIntegration(),
        NavegadorIntegration(),
        AbrirAplicativoIntegration()
    )

    // Se o reconhecedor devolver a palavra de ativação junto do comando.
    private val prefixoAtivacao = Regex("^\\s*sexta[-\\s]?feira[,!.\\s]*", RegexOption.IGNORE_CASE)

    suspend fun rotear(texto: String): CommandOutcome? {
        val pedido = Pedido(texto.replace(prefixoAtivacao, "").trim())
        if (pedido.norm.isBlank()) return null
        for (integracao in integracoes) {
            val resultado = integracao.tratar(pedido, ctx)
            if (resultado != null) return resultado
        }
        return null
    }
}
