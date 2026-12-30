package com.sextafeira.assistant.state

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Guarda o estado atual e valida transições. A máquina em si não decide
 * QUANDO transicionar — isso é responsabilidade do serviço, que reage a
 * eventos (palavra-chave detectada, comando reconhecido, timeout etc.) e
 * chama transitionTo(). Mantê-la "burra" assim facilita testar cada parte
 * separadamente, e deixa óbvio no código qual transição é válida vinda de
 * qual estado.
 */
class AssistantStateMachine {

    private val _state = MutableStateFlow(AssistantState.AGUARDANDO_PALAVRA_CHAVE)
    val state: StateFlow<AssistantState> = _state

    private val allowedTransitions: Map<AssistantState, Set<AssistantState>> = mapOf(
        AssistantState.AGUARDANDO_PALAVRA_CHAVE to setOf(
            AssistantState.PALAVRA_CHAVE_RECONHECIDA
        ),
        AssistantState.PALAVRA_CHAVE_RECONHECIDA to setOf(
            AssistantState.RESPOSTA_DE_ATIVACAO
        ),
        AssistantState.RESPOSTA_DE_ATIVACAO to setOf(
            AssistantState.AGUARDANDO_COMANDO
        ),
        AssistantState.AGUARDANDO_COMANDO to setOf(
            AssistantState.PROCESSANDO_COMANDO,
            AssistantState.RETORNO_AO_MODO_ESPERA // timeout sem comando nenhum
        ),
        AssistantState.PROCESSANDO_COMANDO to setOf(
            AssistantState.EXECUTANDO_ACAO,
            AssistantState.AGUARDANDO_CONFIRMACAO, // comando sensível: precisa de "sim/não" antes de agir
            AssistantState.AGUARDANDO_DITADO // Módulo 6: falta o conteúdo (ex.: texto de uma mensagem)
        ),
        AssistantState.AGUARDANDO_DITADO to setOf(
            AssistantState.AGUARDANDO_CONFIRMACAO, // texto ditado → ler de volta e confirmar
            AssistantState.EXECUTANDO_ACAO, // qualquer resposta que não precise de confirmação
            AssistantState.RETORNO_AO_MODO_ESPERA // silêncio ou erro: cancela
        ),
        AssistantState.AGUARDANDO_CONFIRMACAO to setOf(
            AssistantState.EXECUTANDO_ACAO, // tanto para "sim" quanto para "não" — os dois são uma ação
            AssistantState.RETORNO_AO_MODO_ESPERA // timeout da confirmação, tratado como "não"
        ),
        AssistantState.EXECUTANDO_ACAO to setOf(
            AssistantState.RETORNO_AO_MODO_ESPERA
        ),
        AssistantState.RETORNO_AO_MODO_ESPERA to setOf(
            AssistantState.AGUARDANDO_PALAVRA_CHAVE
        )
    )

    /**
     * @return true se a transição foi aceita, false se foi rejeitada por
     * não ser uma transição válida a partir do estado atual.
     */
    fun transitionTo(next: AssistantState): Boolean {
        val current = _state.value
        val isValid = allowedTransitions[current]?.contains(next) == true
        if (isValid) {
            _state.value = next
        }
        return isValid
    }

    fun current(): AssistantState = _state.value
}
