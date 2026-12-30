package com.sextafeira.assistant.integration

import android.net.Uri
import com.sextafeira.assistant.commands.CommandOutcome

/**
 * Navegador: abrir o navegador padrão, pesquisar na web e abrir um
 * endereço ditado ("abra o site google ponto com"). Só http/https, e a
 * resposta sempre diz o endereço aberto, para você notar um reconhecimento
 * de voz errado.
 */
class NavegadorIntegration : AppIntegration {

    override val id = "navegador"

    private val abrirNavegador = Regex("^(?:abrir|abra|abre)\\s+(?:o\\s+)?(?:navegador|browser|internet)$")
    private val abrirSite = Regex("^(?:abrir|abra|abre|acesse|acessar)\\s+(?:o\\s+)?(?:site|link|endereco|pagina)\\s+(.+)$")
    private val pesquisa = Regex("^(?:pesquise|pesquisar|procure|procurar|busque|buscar)\\s+(.+)$")
    private val sufixoWeb = Regex("(?i)\\s+(?:na\\s+internet|na\\s+web|no\\s+google|no\\s+navegador)$")
    private val sufixoYoutube = Regex("(?i)\\s+(?:no|pelo|em)\\s+(?:o\\s+)?youtube$")

    override suspend fun tratar(pedido: Pedido, ctx: ContextoIntegracao): CommandOutcome? {
        if (abrirNavegador.containsMatchIn(pedido.norm)) {
            return if (ctx.links.abrirNavegadorPadrao()) {
                CommandOutcome.Silenciosa
            } else {
                CommandOutcome.Resposta("Não consegui abrir o navegador.")
            }
        }

        pedido.grupo(abrirSite)?.let { falado ->
            val url = Texto.urlFalada(falado)
                ?: return CommandOutcome.Resposta("Não entendi o endereço, chefe. Diga, por exemplo: google ponto com.")
            val host = Uri.parse(url).host ?: url
            return when (ctx.links.abrir(url)) {
                ResultadoLink.NO_APP, ResultadoLink.NO_NAVEGADOR -> CommandOutcome.Resposta("Abrindo $host.")
                ResultadoLink.FALHOU -> CommandOutcome.Resposta("Não consegui abrir $host.")
            }
        }

        val busca = pedido.grupo(pesquisa) ?: return null
        // Pedidos para outros apps são das integrações específicas.
        if (pedido.contem("youtube music", "yt music", "ytmusic", "whatsapp", "facebook", "instagram")) return null

        if (pedido.contem("youtube")) {
            val q = busca.replace(sufixoYoutube, "").trim()
            if (q.isBlank()) return CommandOutcome.Resposta("O que devo procurar no YouTube, chefe?")
            val url = "https://www.youtube.com/results?search_query=${Uri.encode(q)}"
            return when (ctx.links.abrir(url, listOf("com.google.android.youtube"))) {
                ResultadoLink.NO_APP -> CommandOutcome.Resposta("Abri a busca por $q no YouTube.")
                ResultadoLink.NO_NAVEGADOR -> CommandOutcome.Resposta("Abri a busca por $q no navegador.")
                ResultadoLink.FALHOU -> CommandOutcome.Resposta("Não consegui abrir a busca no YouTube.")
            }
        }

        val q = busca.replace(sufixoWeb, "").trim()
        if (q.isBlank()) return CommandOutcome.Resposta("O que devo pesquisar, chefe?")
        return if (ctx.links.pesquisarNaWeb(q)) {
            CommandOutcome.Resposta("Pesquisando $q.")
        } else {
            CommandOutcome.Resposta("Não consegui abrir a pesquisa.")
        }
    }
}
