package com.sextafeira.assistant.commands

import android.content.Context
import com.sextafeira.assistant.accessibility.AssistantAccessibilityService
import com.sextafeira.assistant.calls.CallManager
import com.sextafeira.assistant.calls.ResultadoLigacao
import com.sextafeira.assistant.contacts.ContatosRepository
import com.sextafeira.assistant.integration.IntegrationRouter
import com.sextafeira.assistant.integration.Texto
import com.sextafeira.assistant.media.MediaControlManager
import com.sextafeira.assistant.system.AlarmCreator
import com.sextafeira.assistant.system.SettingsLauncher
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Executor ligado ao SextaFeiraService (Módulos 4 a 6). Cada grupo de
 * comando é tratado por uma classe dedicada; este arquivo só decide QUAL
 * delas chamar a partir do texto reconhecido. Comandos do aparelho
 * (mídia, hora, alarme, ligações, configurações, acessibilidade) são
 * tratados aqui; todo o resto vai para o IntegrationRouter (Módulo 6).
 *
 * Mesma ressalva do Módulo 2: isto é casamento de palavras-chave simples
 * (contains), não interpretação de linguagem natural de verdade. Frases
 * fora do esperado caem em NaoReconhecido, nunca em erro.
 */
class DeviceCommandExecutor(context: Context) : CommandExecutor {

    private val mediaControl = MediaControlManager(context)
    private val alarmCreator = AlarmCreator(context)
    private val settingsLauncher = SettingsLauncher(context)
    private val callManager = CallManager(context)
    private val contatosRepository = ContatosRepository(context)
    private val integrationRouter = IntegrationRouter(context)

    override suspend fun execute(commandText: String): CommandOutcome {
        val texto = commandText.lowercase(Locale.forLanguageTag("pt-BR")).trim()

        return when {
            "próxima música" in texto || "proxima musica" in texto ->
                resultadoMidia(mediaControl.proximaFaixa(), "Pulando para a próxima.")

            "música anterior" in texto || "musica anterior" in texto ->
                resultadoMidia(mediaControl.faixaAnterior(), "Voltando para a anterior.")

            "pause a música" in texto || "pausar a música" in texto || "pause a musica" in texto ->
                resultadoMidia(mediaControl.pausar(), "Pausado.")

            "continue tocando" in texto || "continuar tocando" in texto || "retomar" in texto ->
                resultadoMidia(mediaControl.retomar(), "Retomando.")

            "aumente o volume" in texto || "aumentar o volume" in texto || "aumentar volume" in texto -> {
                mediaControl.aumentarVolume()
                // Sem fala de confirmação: o próprio indicador de volume do
                // sistema (FLAG_SHOW_UI) já dá o retorno visual na hora.
                CommandOutcome.Silenciosa
            }

            "diminua o volume" in texto || "diminuir o volume" in texto || "diminuir volume" in texto -> {
                mediaControl.diminuirVolume()
                CommandOutcome.Silenciosa
            }

            "que horas são" in texto || "que horas sao" in texto -> {
                val agora = SimpleDateFormat("HH:mm", Locale.forLanguageTag("pt-BR")).format(Date())
                CommandOutcome.Resposta("Agora são $agora.")
            }

            "criar alarme" in texto || "despertador" in texto -> {
                if (alarmCreator.criar(texto)) {
                    CommandOutcome.Resposta("Alarme a caminho — confirme na tela do despertador.")
                } else {
                    CommandOutcome.Resposta("Não entendi o horário do alarme.")
                }
            }

            "ligar para emergência" in texto || "ligar para emergencia" in texto -> {
                when (callManager.abrirDiscadorParaEmergencia()) {
                    ResultadoLigacao.DiscadorAberto -> CommandOutcome.Silenciosa
                    else -> CommandOutcome.Resposta("Não consegui abrir o discador.")
                }
            }

            "ligue para" in texto || "ligar para" in texto -> {
                val apelidoFalado = texto
                    .replace("ligue para", "")
                    .replace("ligar para", "")
                    .trim()
                val contato = contatosRepository.buscarPorApelido(apelidoFalado)

                if (contato == null) {
                    CommandOutcome.Resposta("Não tenho ninguém cadastrado como \"$apelidoFalado\".")
                } else {
                    CommandOutcome.PrecisaConfirmacao(
                        pergunta = "Chefe, deseja que eu ligue para ${paraSegundaPessoa(contato.apelido)}?",
                        aoConfirmar = {
                            when (callManager.ligarPara(contato.numero)) {
                                ResultadoLigacao.LigacaoIniciada ->
                                    CommandOutcome.Resposta("Perfeitamente, chefe. Iniciando a ligação.")
                                ResultadoLigacao.DiscadorAberto ->
                                    CommandOutcome.Resposta(
                                        "Abri o discador para ${paraSegundaPessoa(contato.apelido)} — é só confirmar."
                                    )
                                ResultadoLigacao.Falhou ->
                                    CommandOutcome.Resposta("Não consegui iniciar essa ligação.")
                            }
                        },
                        aoCancelar = {
                            CommandOutcome.Resposta("Entendido, chefe. Não vou ligar.")
                        }
                    )
                }
            }

            "configurações de wi-fi" in texto || "configuração de wi-fi" in texto ->
                resultadoAcao(settingsLauncher.abrirWifi(), "Abrindo o Wi-Fi.")

            "configurações de bluetooth" in texto || "configuração de bluetooth" in texto ->
                resultadoAcao(settingsLauncher.abrirBluetooth(), "Abrindo o Bluetooth.")

            "abrir configurações" in texto || "abrir as configurações" in texto ->
                resultadoAcao(settingsLauncher.abrirGeral(), "Abrindo as configurações.")

            texto.trim() == "voltar" ->
                resultadoAcessibilidade(AssistantAccessibilityService.voltar())

            "tela inicial" in texto || "ir para o início" in texto || "ir para o inicio" in texto ->
                resultadoAcessibilidade(AssistantAccessibilityService.irParaTelaInicial())

            "aplicativos recentes" in texto || "apps recentes" in texto || texto.trim() == "recentes" ->
                resultadoAcessibilidade(AssistantAccessibilityService.abrirRecentes())

            // Módulo 6: tudo que não é um comando do aparelho vai para as
            // integrações com apps (WhatsApp, YouTube Music, redes,
            // navegador e, por último, "abrir aplicativo"). Fica por
            // último de propósito: "abrir configurações", "abrir tela
            // inicial" etc. também começam com "abrir" e têm prioridade
            // (bug de ordem corrigido na revisão do Módulo 7).
            else -> integrationRouter.rotear(commandText.trim()) ?: CommandOutcome.NaoReconhecido
        }
    }

    private fun resultadoMidia(sucesso: Boolean, mensagemSucesso: String): CommandOutcome {
        return if (sucesso) {
            CommandOutcome.Resposta(mensagemSucesso)
        } else if (!mediaControl.temAcessoANotificacoes()) {
            CommandOutcome.Resposta(
                "Preciso de acesso a notificações para controlar a música — " +
                    "ative isso nas configurações, em acesso especial de apps."
            )
        } else {
            CommandOutcome.Resposta("Não encontrei nenhuma música tocando agora.")
        }
    }

    /** "minha rainha" (como o usuário cadastrou) vira "sua rainha" quando a
     *  ASSISTENTE fala de volta — é exatamente a troca que aparece no
     *  exemplo do Módulo 5 ("deseja que eu ligue para SUA rainha?"). */
    private fun paraSegundaPessoa(apelido: String): String = Texto.paraSegundaPessoa(apelido)

    private fun resultadoAcao(sucesso: Boolean, mensagemSucesso: String): CommandOutcome =
        if (sucesso) CommandOutcome.Resposta(mensagemSucesso)
        else CommandOutcome.Resposta("Não consegui fazer isso agora.")

    private fun resultadoAcessibilidade(sucesso: Boolean): CommandOutcome =
        if (sucesso) {
            CommandOutcome.Silenciosa
        } else {
            CommandOutcome.Resposta(
                "Preciso que você ative o serviço de acessibilidade da Sexta-Feira " +
                    "nas configurações para fazer isso."
            )
        }
}
