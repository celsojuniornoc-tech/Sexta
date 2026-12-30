package com.sextafeira.assistant.integration

import android.net.Uri
import com.sextafeira.assistant.commands.CommandOutcome
import com.sextafeira.assistant.contacts.Apelido
import com.sextafeira.assistant.media.MediaNotificationListenerService

/**
 * WhatsApp por meios oficiais:
 *  - conversa e mensagem: link https://wa.me/<número>?text=... aberto
 *    DIRETO no app. O texto aparece escrito, mas quem toca em "enviar" é
 *    sempre o usuário — esta integração nunca envia nada sozinha, nem
 *    tenta (não usa RemoteInput nem acessibilidade);
 *  - destinatário e texto são lidos de volta e exigem "sim" antes de abrir;
 *  - áudio: o WhatsApp não tem como preparar áudio por link/intent. Em vez
 *    de simular, a assistente avisa e abre a conversa;
 *  - notificações: lidas só sob pedido, via acesso a notificações, e NÃO
 *    com o aparelho bloqueado.
 *
 * Só enxerga contatos cadastrados em Minha Agenda (Módulo 5): o app não
 * lê a agenda inteira do telefone. Nada disto foi testado no aparelho.
 */
class WhatsAppIntegration : AppIntegration {

    override val id = "whatsapp"

    private val pacotes = listOf("com.whatsapp", "com.whatsapp.w4b")

    private val mencao = Regex("whats\\s?app|\\bzap\\b")
    private val verboLeitura = Regex("\\b(?:leia|ler|consulte|consultar|verifique|verificar|tenho|quais)\\b")
    private val conversaCom = Regex("conversa\\s+(?:com|do|da|de)\\s+(.+)$")
    private val mensagemPara = Regex("(?:mensagem|msg|audio)\\s+(?:para|pra|pro)\\s+(.+)$")
    private val responder = Regex("^(?:responda|responder|prepare uma resposta|prepare resposta)\\b(?:\\s+(?:a|ao|para|pra|pro|de|da|do)\\s+(.+))?$")
    private val marcadorConteudo = Regex("\\s+(?:dizendo(?:\\s+que)?|diga que|diga|falando que|escrevendo|com o texto)\\s+")
    private val sufixoApp = Regex("(?i)\\s+(?:no|pelo|pela|via)\\s+(?:whats\\s?app|zap)$")

    override suspend fun tratar(pedido: Pedido, ctx: ContextoIntegracao): CommandOutcome? {
        val menciona = mencao.containsMatchIn(pedido.norm)

        if (menciona && verboLeitura.containsMatchIn(pedido.norm) && pedido.contem("notificac", "mensage")) {
            return lerNotificacoes(ctx)
        }

        if (responder.containsMatchIn(pedido.norm)) {
            return responderMensagem(ctx, pedido.grupo(responder))
        }

        pedido.grupo(mensagemPara)?.let { return mensagemParaContato(ctx, pedido, it) }
        pedido.grupo(conversaCom)?.let { return abrirConversa(ctx, it.replace(sufixoApp, "").trim()) }
        return null
    }

    // ---------- conversa e mensagem ----------

    private fun resolver(ctx: ContextoIntegracao, falado: String): Apelido? =
        ctx.contatos.buscarPorApelido(falado) ?: ctx.contatos.buscarPorNome(falado)

    private fun semCadastro(falado: String) =
        CommandOutcome.Resposta("Não tenho ninguém cadastrado como \"$falado\" na Minha Agenda.")

    /** Mensagem de erro se não dá para usar o WhatsApp com [dest]; senão null. */
    private fun erro(ctx: ContextoIntegracao, dest: Apelido): String? = when {
        ctx.apps.pacoteInstalado(pacotes) == null -> "O WhatsApp não está instalado."
        numeroParaWhatsApp(dest.numero) == null ->
            "O número de ${dest.nomeContato} não parece um número válido para o WhatsApp."
        else -> null
    }

    private fun abrirChat(ctx: ContextoIntegracao, dest: Apelido, texto: String?): Boolean {
        val pacote = ctx.apps.pacoteInstalado(pacotes) ?: return false
        val numero = numeroParaWhatsApp(dest.numero) ?: return false
        val url = "https://wa.me/$numero" + (texto?.let { "?text=${Uri.encode(it.take(1000))}" } ?: "")
        return ctx.links.abrirSomenteNoApp(url, pacote)
    }

    private fun abrirConversa(ctx: ContextoIntegracao, falado: String): CommandOutcome {
        val dest = resolver(ctx, falado) ?: return semCadastro(falado)
        erro(ctx, dest)?.let { return CommandOutcome.Resposta(it) }
        return if (abrirChat(ctx, dest, null)) {
            CommandOutcome.Resposta("Abrindo a conversa com ${Texto.paraSegundaPessoa(dest.apelido)}.")
        } else {
            CommandOutcome.Resposta("Não consegui abrir a conversa no WhatsApp.")
        }
    }

    private fun mensagemParaContato(ctx: ContextoIntegracao, pedido: Pedido, resto: String): CommandOutcome {
        val sub = Pedido(resto)
        val corte = marcadorConteudo.find(sub.norm)
        val destinoBruto = if (corte != null) sub.fatia(0, corte.range.first) else resto
        val destino = destinoBruto.replace(sufixoApp, "").trim()
        val conteudo = corte?.let { sub.fatia(it.range.last + 1, sub.norm.length).trim() }

        val dest = resolver(ctx, destino) ?: return semCadastro(destino)
        erro(ctx, dest)?.let { return CommandOutcome.Resposta(it) }

        if (pedido.contem("audio")) {
            val aberto = abrirChat(ctx, dest, null)
            return CommandOutcome.Resposta(
                "O WhatsApp não permite preparar áudio por comando. " +
                    if (aberto) "Abri a conversa com ${dest.nomeContato} para você gravar."
                    else "E também não consegui abrir a conversa."
            )
        }
        return prepararMensagem(ctx, dest, conteudo, null)
    }

    /**
     * Fluxo: (se faltar o texto) pergunta e escuta → lê DESTINATÁRIO e TEXTO
     * de volta → só com "sim" abre o WhatsApp com o texto escrito. Mesmo
     * depois do "sim", quem envia é o usuário, tocando em enviar.
     */
    private fun prepararMensagem(
        ctx: ContextoIntegracao,
        dest: Apelido,
        conteudo: String?,
        prefacio: String?
    ): CommandOutcome {
        val quem = "${Texto.paraSegundaPessoa(dest.apelido)}, ${dest.nomeContato}"
        if (conteudo.isNullOrBlank()) {
            return CommandOutcome.PrecisaDitado(
                pergunta = (prefacio?.let { "$it " } ?: "") +
                    "Chefe, o que devo escrever para ${Texto.paraSegundaPessoa(dest.apelido)}?",
                aoReceber = { texto -> confirmar(ctx, dest, texto, quem) }
            )
        }
        return confirmar(ctx, dest, conteudo, quem)
    }

    private fun confirmar(ctx: ContextoIntegracao, dest: Apelido, texto: String, quem: String): CommandOutcome =
        CommandOutcome.PrecisaConfirmacao(
            pergunta = "Chefe, vou preparar para $quem a mensagem: $texto. Posso abrir no WhatsApp?",
            aoConfirmar = {
                if (abrirChat(ctx, dest, texto)) {
                    CommandOutcome.Resposta("Pronto, chefe. A mensagem está escrita no WhatsApp; é só tocar em enviar.")
                } else {
                    CommandOutcome.Resposta("Não consegui abrir o WhatsApp.")
                }
            },
            aoCancelar = { CommandOutcome.Resposta("Entendido, chefe. Não preparei nada.") }
        )

    // ---------- notificações ----------

    private val semAcesso = CommandOutcome.Resposta(
        "Preciso do acesso a notificações para isso. Ative nas configurações, em acesso especial de apps."
    )

    private val bloqueado = CommandOutcome.Resposta(
        "O aparelho está bloqueado, chefe. Desbloqueie e peça de novo; não leio mensagens com a tela bloqueada."
    )

    private fun lerNotificacoes(ctx: ContextoIntegracao): CommandOutcome {
        if (!MediaNotificationListenerService.conectado()) return semAcesso
        if (ctx.dispositivoBloqueado()) return bloqueado

        val lista = MediaNotificationListenerService.notificacoes(pacotes)
        if (lista.isEmpty()) return CommandOutcome.Resposta("Não há notificações do WhatsApp agora.")

        val falas = lista.take(5).joinToString(" ") { "De ${it.titulo}: ${it.texto.take(200)}." }
        val extra = if (lista.size > 5) " E mais ${lista.size - 5}." else ""
        val total = if (lista.size == 1) "uma notificação" else "${lista.size} notificações"
        return CommandOutcome.Resposta("Você tem $total do WhatsApp. $falas$extra")
    }

    private fun responderMensagem(ctx: ContextoIntegracao, quem: String?): CommandOutcome {
        if (!MediaNotificationListenerService.conectado()) return semAcesso
        if (ctx.dispositivoBloqueado()) return bloqueado

        val recentes = MediaNotificationListenerService.notificacoes(pacotes)
        val candidato = if (quem.isNullOrBlank()) {
            recentes.firstOrNull()
        } else {
            val procurado = Texto.normalizar(quem)
            recentes.firstOrNull { Texto.normalizar(it.titulo).contains(procurado) }
        }
        val alvo = candidato ?: return CommandOutcome.Resposta(
            "Não encontrei uma mensagem recente${if (quem.isNullOrBlank()) "" else " de $quem"} para responder."
        )

        val dest = ctx.contatos.buscarPorNome(alvo.titulo)
        if (dest != null && erro(ctx, dest) == null) {
            return prepararMensagem(ctx, dest, null, "${alvo.titulo} escreveu: ${alvo.texto.take(200)}.")
        }

        // Sem número cadastrado não há como deixar o texto escrito: abre a
        // própria conversa (o mesmo que tocar na notificação).
        val aberto = try {
            alvo.abrir?.send()
            alvo.abrir != null
        } catch (e: Exception) {
            false
        }
        return CommandOutcome.Resposta(
            if (aberto) "Não tenho ${alvo.titulo} na Minha Agenda, então não consigo deixar a resposta escrita. Abri a conversa para você responder."
            else "Não tenho ${alvo.titulo} na Minha Agenda e não consegui abrir a conversa."
        )
    }
}

/**
 * Número no formato que o wa.me exige: só dígitos, com código do país.
 * ASSUME BRASIL (55) quando o número não começa com "+": é uma suposição
 * minha — contatos de outros países precisam estar salvos com "+".
 */
internal fun numeroParaWhatsApp(bruto: String): String? {
    val digitos = bruto.filter { it.isDigit() }
    if (digitos.length < 10) return null
    if (bruto.trim().startsWith("+")) return digitos
    val semZero = digitos.trimStart('0')
    return when {
        semZero.startsWith("55") && semZero.length in 12..13 -> semZero
        semZero.length in 10..11 -> "55$semZero"
        else -> null
    }
}
