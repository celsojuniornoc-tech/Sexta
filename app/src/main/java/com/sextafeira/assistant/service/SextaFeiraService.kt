package com.sextafeira.assistant.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.sextafeira.assistant.commands.CommandExecutor
import com.sextafeira.assistant.commands.DeviceCommandExecutor
import com.sextafeira.assistant.commands.CommandOutcome
import com.sextafeira.assistant.integration.Texto
import com.sextafeira.assistant.receivers.VolumeTriggerReceiver
import com.sextafeira.assistant.recognition.CommandRecognizer
import com.sextafeira.assistant.recognition.VoskCommandRecognizer
import com.sextafeira.assistant.state.AssistantState
import com.sextafeira.assistant.state.AssistantStateMachine
import com.sextafeira.assistant.voice.VoiceResponder
import com.sextafeira.assistant.wakeword.OpenWakeWordEngine
import com.sextafeira.assistant.wakeword.WakeWordEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/**
 * Único lugar que conhece a máquina de estados inteira. As duas formas de
 * ativação (palavra-chave do Módulo 1 e os 4 toques de volume) convergem
 * em onAtivacaoDetectada(), então o resto do fluxo não precisa saber qual
 * delas disparou.
 */
class SextaFeiraService : Service() {

    companion object {
        private const val CHANNEL_ID = "sexta_feira_status"
        private const val NOTIFICATION_ID = 1
        private const val COMANDO_TIMEOUT_MS = 7000L
        private const val DITADO_TIMEOUT_MS = 10_000L
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var timeoutJob: Job? = null

    private val stateMachine = AssistantStateMachine()
    private lateinit var wakeWordEngine: WakeWordEngine
    private lateinit var commandRecognizer: CommandRecognizer
    private lateinit var commandExecutor: CommandExecutor
    private lateinit var voiceResponder: VoiceResponder
    private lateinit var volumeTriggerReceiver: VolumeTriggerReceiver

    override fun onCreate() {
        super.onCreate()
        criarCanalDeNotificacao()
        startForeground(NOTIFICATION_ID, construirNotificacao("Aguardando a palavra-chave"))

        voiceResponder = VoiceResponder(this)
        commandExecutor = DeviceCommandExecutor(this)
        wakeWordEngine = OpenWakeWordEngine()

        // Caminho onde o app deve ter o modelo PT-BR do Vosk descompactado
        // (baixado na primeira execução ou empacotado nos assets e copiado
        // para cá). Isto NÃO baixa nem descompacta nada sozinho — é só o
        // contrato que o VoskCommandRecognizer espera.
        val modeloVosk = File(filesDir, "vosk-model-pt-br")
        commandRecognizer = VoskCommandRecognizer(this, modeloVosk)

        volumeTriggerReceiver = VolumeTriggerReceiver(this) { onAtivacaoDetectada() }
        volumeTriggerReceiver.registrar()

        // Carrega o modelo de voz em segundo plano, para a primeira janela de
        // comando não demorar.
        serviceScope.launch { commandRecognizer.preparar() }

        iniciarEscutaDaPalavraChave()
    }

    private fun iniciarEscutaDaPalavraChave() {
        stateMachine.transitionTo(AssistantState.AGUARDANDO_PALAVRA_CHAVE)
        voiceResponder.resetCicloDeAtivacao()
        atualizarNotificacao("Aguardando a palavra-chave")
        wakeWordEngine.start { onAtivacaoDetectada() }
    }

    /**
     * Ponto de entrada único para QUALQUER forma de ativação. Ignora
     * gatilhos que cheguem fora do estado de espera (ex.: alguém mexe no
     * volume enquanto já está no meio de um comando) — é uma das
     * proteções contra ativação falsa/indevida pedidas no Módulo 2.
     */
    fun onAtivacaoDetectada() {
        if (stateMachine.current() != AssistantState.AGUARDANDO_PALAVRA_CHAVE) return

        wakeWordEngine.stop() // libera o microfone para o CommandRecognizer
        stateMachine.transitionTo(AssistantState.PALAVRA_CHAVE_RECONHECIDA)

        stateMachine.transitionTo(AssistantState.RESPOSTA_DE_ATIVACAO)
        voiceResponder.speakActivation()

        stateMachine.transitionTo(AssistantState.AGUARDANDO_COMANDO)
        atualizarNotificacao("Ouvindo o comando...")
        abrirJanelaDeComando()
    }

    /**
     * Uma única janela de escuta resolve os dois modos do Módulo 2: se o
     * usuário já falou o comando junto com a palavra-chave (modo comando
     * direto), o reconhecedor devolve o texto quase na hora; se falou só
     * "Sexta-Feira!" e fez uma pausa (modo conversação), o reconhecedor
     * simplesmente espera, até o timeout.
     */
    private fun abrirJanelaDeComando() {
        // AtomicBoolean em vez de "var jaRespondeu = false": o callback do
        // reconhecedor de voz e a coroutine de timeout podem rodar em
        // threads diferentes, e um "var" comum não garante que só um dos
        // dois vença a corrida. compareAndSet(false, true) garante isso.
        // Encontrado na revisão do Módulo 7 — antes, em teoria (rara, mas
        // possível), dava para processar o mesmo comando duas vezes.
        val jaRespondeu = java.util.concurrent.atomic.AtomicBoolean(false)

        commandRecognizer.start(
            onResult = { texto ->
                // O reconhecedor abre logo depois do "Sim, chefe." e pode
                // captar a própria voz da assistente; esse "eco" não é um
                // comando e não deve gastar a janela. (Mitigação — se o
                // aparelho captar o eco de outra forma, só o teste real
                // mostra.)
                if (!ehEcoDaAtivacao(texto) &&
                    texto.isNotBlank() &&
                    jaRespondeu.compareAndSet(false, true)
                ) {
                    timeoutJob?.cancel()
                    processarComando(texto)
                }
            },
            onError = {
                if (jaRespondeu.compareAndSet(false, true)) {
                    timeoutJob?.cancel()
                    commandRecognizer.stop()
                    voiceResponder.speakFailure()
                    voltarAoModoDeEspera()
                }
            }
        )

        timeoutJob = serviceScope.launch {
            delay(COMANDO_TIMEOUT_MS)
            if (jaRespondeu.compareAndSet(false, true)) {
                // Timeout silencioso: o usuário simplesmente não disse
                // nada. Decisão de design — só falar uma frase de falha
                // quando houve fala incompreensível, não quando houve
                // silêncio.
                voltarAoModoDeEspera()
            }
        }
    }

    private fun processarComando(texto: String) {
        commandRecognizer.stop()
        stateMachine.transitionTo(AssistantState.PROCESSANDO_COMANDO)
        atualizarNotificacao("Processando: \"$texto\"")

        serviceScope.launch {
            val resultado = commandExecutor.execute(texto)
            lidarComResultado(resultado)
        }
    }

    /**
     * Ponto único que trata o que um CommandOutcome significa. Um comando
     * normal vai direto para EXECUTANDO_ACAO; PrecisaConfirmacao (Módulo 5)
     * desvia para AGUARDANDO_CONFIRMACAO e abre uma segunda janela de
     * escuta, só para "sim"/"não" — sem isso, um comando como "ligar para"
     * executaria na hora, o que é exatamente o que o Módulo 5 pediu para
     * nunca acontecer.
     */
    private suspend fun lidarComResultado(resultado: CommandOutcome) {
        when (resultado) {
            is CommandOutcome.Resposta -> {
                stateMachine.transitionTo(AssistantState.EXECUTANDO_ACAO)
                voiceResponder.speak(resultado.message)
                voltarAoModoDeEspera()
            }
            is CommandOutcome.NaoReconhecido -> {
                stateMachine.transitionTo(AssistantState.EXECUTANDO_ACAO)
                voiceResponder.speakFailure()
                voltarAoModoDeEspera()
            }
            CommandOutcome.Silenciosa -> {
                stateMachine.transitionTo(AssistantState.EXECUTANDO_ACAO)
                voltarAoModoDeEspera()
            }
            is CommandOutcome.PrecisaConfirmacao -> {
                stateMachine.transitionTo(AssistantState.AGUARDANDO_CONFIRMACAO)
                // Espera a pergunta terminar ANTES de abrir o microfone;
                // senão o reconhecedor escuta a própria voz da assistente.
                voiceResponder.speakAndWait(resultado.pergunta)
                atualizarNotificacao("Aguardando confirmação (sim/não)...")
                abrirJanelaDeConfirmacao(resultado)
            }
            is CommandOutcome.PrecisaDitado -> {
                stateMachine.transitionTo(AssistantState.AGUARDANDO_DITADO)
                voiceResponder.speakAndWait(resultado.pergunta)
                atualizarNotificacao("Ouvindo o texto...")
                abrirJanelaDeDitado(resultado)
            }
        }
    }

    /**
     * Módulo 6: escuta UMA fala livre (ex.: o texto de uma mensagem) e a
     * entrega ao comando, que normalmente responde com uma confirmação
     * lendo o texto de volta. Silêncio ou erro cancelam — nunca seguem
     * adiante com texto vazio. Limite conhecido: o reconhecedor entrega a
     * primeira frase (até a primeira pausa); a leitura de volta é o que
     * deixa você recusar um texto cortado.
     */
    private fun abrirJanelaDeDitado(pendente: CommandOutcome.PrecisaDitado) {
        val jaRespondeu = java.util.concurrent.atomic.AtomicBoolean(false)

        commandRecognizer.start(
            onResult = { texto ->
                if (texto.isNotBlank() && jaRespondeu.compareAndSet(false, true)) {
                    timeoutJob?.cancel()
                    commandRecognizer.stop()
                    serviceScope.launch { lidarComResultado(pendente.aoReceber(texto)) }
                }
            },
            onError = {
                if (jaRespondeu.compareAndSet(false, true)) {
                    timeoutJob?.cancel()
                    commandRecognizer.stop()
                    serviceScope.launch {
                        voiceResponder.speak("Não consegui entender. Cancelei.")
                        voltarAoModoDeEspera()
                    }
                }
            }
        )

        timeoutJob = serviceScope.launch {
            delay(DITADO_TIMEOUT_MS)
            if (jaRespondeu.compareAndSet(false, true)) {
                commandRecognizer.stop()
                voiceResponder.speak("Não ouvi nada, cancelei.")
                voltarAoModoDeEspera()
            }
        }
    }

    /**
     * Reaproveita o mesmo CommandRecognizer da janela de comando normal,
     * só que agora o texto reconhecido é interpretado como sim/não, nunca
     * mandado de volta para commandExecutor.execute(). Por segurança:
     * timeout, erro de reconhecimento, ou qualquer resposta que não seja
     * claramente um "sim" caem todos em aoCancelar() — nunca em
     * aoConfirmar(). Uma ligação só acontece com uma confirmação positiva
     * inequívoca.
     */
    private fun abrirJanelaDeConfirmacao(pendente: CommandOutcome.PrecisaConfirmacao) {
        // Mesma correção de condição de corrida de abrirJanelaDeComando —
        // ainda mais importante aqui, já que é esta janela que decide se
        // uma ligação acontece ou não.
        val jaRespondeu = java.util.concurrent.atomic.AtomicBoolean(false)

        fun finalizarCom(confirmou: Boolean) {
            timeoutJob?.cancel()
            commandRecognizer.stop()
            serviceScope.launch {
                val resultadoFinal = if (confirmou) pendente.aoConfirmar() else pendente.aoCancelar()
                stateMachine.transitionTo(AssistantState.EXECUTANDO_ACAO)
                quandoConfirmacaoResolvida(resultadoFinal)
            }
        }

        commandRecognizer.start(
            onResult = { texto ->
                if (jaRespondeu.compareAndSet(false, true)) {
                    finalizarCom(ehConfirmacaoPositiva(texto))
                }
            },
            onError = {
                // Não entendeu a resposta: trata como "não", não como "sim".
                if (jaRespondeu.compareAndSet(false, true)) finalizarCom(false)
            }
        )

        timeoutJob = serviceScope.launch {
            delay(COMANDO_TIMEOUT_MS)
            // Sem resposta nenhuma: também "não". Nunca presumir "sim" por
            // timeout numa operação como ligar para alguém.
            if (jaRespondeu.compareAndSet(false, true)) finalizarCom(false)
        }
    }

    private suspend fun quandoConfirmacaoResolvida(resultado: CommandOutcome) {
        when (resultado) {
            is CommandOutcome.Resposta -> voiceResponder.speak(resultado.message)
            is CommandOutcome.NaoReconhecido -> voiceResponder.speakFailure()
            CommandOutcome.Silenciosa -> { /* nada a falar */ }
            is CommandOutcome.PrecisaConfirmacao, is CommandOutcome.PrecisaDitado -> {
                // Uma confirmação não deveria pedir outra confirmação (nem
                // um ditado) em cadeia — tratado como falha, por
                // segurança, em vez de abrir mais uma janela de escuta.
                voiceResponder.speakFailure()
            }
        }
        voltarAoModoDeEspera()
    }

    private fun ehEcoDaAtivacao(texto: String): Boolean {
        val limpo = Texto.normalizar(texto).replace(Regex("[^a-z ]"), "").trim()
        return limpo == "sim chefe" || limpo == "sim"
    }

    private fun ehConfirmacaoPositiva(texto: String): Boolean {
        val normalizado = texto.lowercase(Locale.forLanguageTag("pt-BR")).trim()
        val palavrasDeConfirmacao = listOf("sim", "pode", "confirmo", "isso", "exato", "afirmativo")
        return palavrasDeConfirmacao.any { normalizado == it || normalizado.startsWith("$it ") }
    }

    private fun voltarAoModoDeEspera() {
        commandRecognizer.stop()
        stateMachine.transitionTo(AssistantState.RETORNO_AO_MODO_ESPERA)
        iniciarEscutaDaPalavraChave()
    }

    private fun criarCanalDeNotificacao() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Status da Sexta-Feira",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun construirNotificacao(texto: String): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Sexta-Feira")
            .setContentText(texto)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()

    private fun atualizarNotificacao(texto: String) {
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, construirNotificacao(texto))
    }

    override fun onDestroy() {
        wakeWordEngine.stop()
        commandRecognizer.stop()
        volumeTriggerReceiver.cancelarRegistro()
        voiceResponder.shutdown()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }
}
