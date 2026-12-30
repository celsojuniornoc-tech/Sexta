package com.sextafeira.assistant.commands

/**
 * Ponto de extensão para os módulos futuros de inteligência/NLU (ponto 6
 * do Módulo 2). O serviço de reconhecimento de voz não sabe, e não
 * precisa saber, como um comando é interpretado — só manda o texto
 * reconhecido para cá e espera um resultado. Trocar DeviceCommandExecutor
 * (Módulo 4) por uma implementação com um modelo de linguagem, por
 * exemplo, não deve exigir tocar em mais nada no resto do app.
 */
interface CommandExecutor {
    suspend fun execute(commandText: String): CommandOutcome
}

sealed class CommandOutcome {
    /** Comando executado e a assistente deve falar [message] em seguida. */
    data class Resposta(val message: String) : CommandOutcome()

    /** Comando executado sem necessidade de resposta falada. */
    object Silenciosa : CommandOutcome()

    /** Não foi possível entender/mapear o comando para nenhuma ação. */
    object NaoReconhecido : CommandOutcome()

    /**
     * Comando sensível (ex.: ligar para alguém) que precisa de confirmação
     * por voz antes de executar — Módulo 5. O serviço fala [pergunta], abre
     * uma nova janela de escuta só para "sim"/"não", e chama [aoConfirmar]
     * ou [aoCancelar] de acordo com a resposta (ou [aoCancelar] se não
     * houver resposta dentro do tempo — nunca presume "sim" por timeout).
     */
    data class PrecisaConfirmacao(
        val pergunta: String,
        val aoConfirmar: suspend () -> CommandOutcome,
        val aoCancelar: suspend () -> CommandOutcome
    ) : CommandOutcome()

    /**
     * Módulo 6: o comando precisa de um texto livre (ex.: o conteúdo de uma
     * mensagem). O serviço fala [pergunta], escuta UMA fala e entrega o
     * texto a [aoReceber], que devolve o próximo resultado — normalmente um
     * PrecisaConfirmacao lendo o texto de volta. Silêncio ou erro cancelam.
     */
    data class PrecisaDitado(
        val pergunta: String,
        val aoReceber: suspend (String) -> CommandOutcome
    ) : CommandOutcome()
}
