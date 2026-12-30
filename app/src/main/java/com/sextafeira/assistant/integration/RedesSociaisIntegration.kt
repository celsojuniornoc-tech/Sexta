package com.sextafeira.assistant.integration

import android.net.Uri
import com.sextafeira.assistant.commands.CommandOutcome

/**
 * Facebook e Instagram. Nenhum dos dois oferece uma API/intent oficial de
 * busca para outros apps, então:
 *  - Facebook: abre o link de busca (https://www.facebook.com/search/top/?q=)
 *    no app, se ele aceitar o link, ou no navegador. O app pode abrir a
 *    página inicial em vez da busca — depende da versão.
 *  - Instagram: não existe link de busca; abre o app e avisa para você
 *    pesquisar na lupa. Acessibilidade NÃO é usada para digitar por você.
 */
class RedesSociaisIntegration : AppIntegration {

    override val id = "redes_sociais"

    private val facebook = listOf("com.facebook.katana")
    private val instagram = listOf("com.instagram.android")

    private val verboBusca = Regex("^(?:procure|procurar|pesquise|pesquisar|busque|buscar|encontre|encontrar)\\s+(.+)$")
    private val removerApp = Regex("(?i)\\s*\\b(?:(?:no|na|pelo|pela|em)\\s+)?(?:o\\s+)?(?:facebook|instagram)\\b")
    private val tipoAlvo = Regex("^(?:(?:a|o|as|os)\\s+)?(?:pagina|perfil|pessoa|paginas|perfis|pessoas)\\s+(?:de\\s+|do\\s+|da\\s+)?(.+)$")

    override suspend fun tratar(pedido: Pedido, ctx: ContextoIntegracao): CommandOutcome? {
        val busca = pedido.grupo(verboBusca) ?: return null
        val noFacebook = pedido.contem("facebook")
        val noInstagram = pedido.contem("instagram")
        if (!noFacebook && !noInstagram) return null

        val limpo = busca.replace(removerApp, "").trim()
        val consulta = Pedido(limpo).grupo(tipoAlvo) ?: limpo
        if (consulta.isBlank()) return CommandOutcome.Resposta("O que devo pesquisar, chefe?")

        return if (noFacebook) pesquisarNoFacebook(ctx, consulta) else abrirInstagram(ctx, consulta)
    }

    private fun pesquisarNoFacebook(ctx: ContextoIntegracao, consulta: String): CommandOutcome {
        val instalado = ctx.apps.pacoteInstalado(facebook) != null
        val url = "https://www.facebook.com/search/top/?q=${Uri.encode(consulta)}"
        return when (ctx.links.abrir(url, if (instalado) facebook else emptyList())) {
            ResultadoLink.NO_APP ->
                CommandOutcome.Resposta("Abri a busca por $consulta no Facebook. Se aparecer a página inicial, pesquise na lupa.")
            ResultadoLink.NO_NAVEGADOR ->
                CommandOutcome.Resposta(
                    (if (instalado) "O app não aceitou o link; " else "O Facebook não está instalado; ") +
                        "abri a busca por $consulta no navegador."
                )
            ResultadoLink.FALHOU -> CommandOutcome.Resposta("Não consegui abrir a busca no Facebook.")
        }
    }

    private fun abrirInstagram(ctx: ContextoIntegracao, consulta: String): CommandOutcome {
        val pacote = ctx.apps.pacoteInstalado(instagram)
            ?: return CommandOutcome.Resposta("O Instagram não está instalado.")
        return if (ctx.apps.abrirPacote(pacote)) {
            CommandOutcome.Resposta(
                "Abri o Instagram. Ele não tem link oficial de busca, então pesquise por $consulta na lupa."
            )
        } else {
            CommandOutcome.Resposta("Não consegui abrir o Instagram.")
        }
    }
}
