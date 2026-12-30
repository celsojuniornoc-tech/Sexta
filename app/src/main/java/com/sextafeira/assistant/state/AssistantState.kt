package com.sextafeira.assistant.state

/**
 * Os 7 estados definidos no Módulo 2, mais AGUARDANDO_CONFIRMACAO,
 * acrescentado no Módulo 5: comandos sensíveis (ligar para alguém) agora
 * precisam de uma pergunta de "sim/não" antes de executar, o que é um
 * momento distinto de "processando" ou "executando" — por isso um estado
 * novo, em vez de forçar esse comportamento dentro de um dos 7 originais.
 * A transição entre eles é controlada pela AssistantStateMachine; a
 * lógica de "o que fazer" em cada estado fica no SextaFeiraService, não
 * aqui — a máquina só guarda e valida o estado atual.
 */
enum class AssistantState {
    AGUARDANDO_PALAVRA_CHAVE,
    PALAVRA_CHAVE_RECONHECIDA,
    RESPOSTA_DE_ATIVACAO,
    AGUARDANDO_COMANDO,
    PROCESSANDO_COMANDO,
    AGUARDANDO_CONFIRMACAO,
    AGUARDANDO_DITADO, // Módulo 6: ouvir o texto de uma mensagem antes de confirmar
    EXECUTANDO_ACAO,
    RETORNO_AO_MODO_ESPERA
}
