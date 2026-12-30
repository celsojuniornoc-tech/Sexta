package com.sextafeira.assistant.integration

import android.net.Uri
import com.sextafeira.assistant.commands.CommandOutcome

/**
 * YouTube Music por LINK PROFUNDO: https://music.youtube.com/... é
 * entregue pelo Android ao app (app link), que abre a busca ou a
 * biblioteca. Limites reais, que esta integração não disfarça:
 *  - não existe link oficial que COMECE a tocar; o app abre os resultados
 *    e você toca. (Depois que algo está tocando, "pause", "próxima" etc.
 *    funcionam pelo controle de mídia do Módulo 4);
 *  - playlists/curtidas exigem que você esteja logado no app;
 *  - se a versão instalada do app ignorar o link, ele só abre.
 * Nada disto foi testado no aparelho.
 */
class YouTubeMusicIntegration : AppIntegration {

    override val id = "youtube_music"

    private val pacote = "com.google.android.apps.youtube.music"

    private val mencao = Regex("(?:you\\s?tube|yt)\\s?music|ytmusic")
    private val verboBusca = Regex("^(?:procure|procurar|pesquise|pesquisar|busque|buscar|encontre)\\s+(.+)$")
    private val verboToque = Regex("^(?:toque|tocar|coloque|colocar|ouvir|quero ouvir)\\s+(.+)$")
    private val verboQuero = Regex("^quero\\s+(.+)$")
    private val ehArtista = Regex("^(?:(?:as|algumas|umas)\\s+)?musicas?\\s+(?:do|da|de|dos|das)\\s+(.+)$")
    private val ehAlbum = Regex("^(?:o\\s+)?album\\s+(?:do\\s+|da\\s+|de\\s+)?(.+)$")
    private val ehPlaylist = Regex("^(?:(?:uma?|a|as)\\s+)?playlists?\\s+(.+)$")
    private val ehMusica = Regex("^(?:(?:a|uma)\\s+)?musica\\s+(.+)$")
    private val removerApp = Regex("(?i)\\s*\\b(?:(?:no|na|pelo|pela|em)\\s+)?(?:you\\s?tube|yt)\\s?music\\b")

    override suspend fun tratar(pedido: Pedido, ctx: ContextoIntegracao): CommandOutcome? {
        if (pedido.contem("spotify", "deezer")) return null
        val menciona = mencao.containsMatchIn(pedido.norm)

        val favoritas = menciona || pedido.contem("favorit")
        if (favoritas && pedido.contem("musicas curtidas", "musicas favoritas")) {
            return abrirLink(ctx, "https://music.youtube.com/playlist?list=LM", "suas músicas curtidas")
        }
        if (favoritas && pedido.contem("minhas playlists", "playlists favoritas", "playlists salvas", "minha biblioteca")) {
            return abrirLink(ctx, "https://music.youtube.com/library/playlists", "suas playlists")
        }

        val busca = pedido.grupo(verboBusca)
        val toque = pedido.grupo(verboToque)
        val quero = pedido.grupo(verboQuero)
        val resto: String = when {
            menciona && busca != null -> busca
            toque != null -> toque
            quero != null && Regex("playlist|musica|album").containsMatchIn(Texto.normalizar(quero)) -> quero
            else -> return null
        }

        if (ctx.apps.pacoteInstalado(listOf(pacote)) == null) {
            return CommandOutcome.Resposta("O YouTube Music não está instalado.")
        }

        val limpo = resto.replace(removerApp, "").replace(Regex("(?i)\\s*por favor\\s*$"), "").trim()
        if (limpo.isBlank()) return CommandOutcome.Resposta("O que devo procurar no YouTube Music, chefe?")

        val q = Pedido(limpo)
        val consulta = q.grupo(ehArtista)
            ?: q.grupo(ehAlbum)?.let { "$it álbum" }
            ?: q.grupo(ehPlaylist)?.let { "playlist $it" }
            ?: q.grupo(ehMusica)
            ?: limpo

        val url = "https://music.youtube.com/search?q=${Uri.encode(consulta)}"
        return when (ctx.links.abrir(url, listOf(pacote))) {
            ResultadoLink.NO_APP ->
                CommandOutcome.Resposta("Abri no YouTube Music a busca por $consulta. Toque no resultado para reproduzir.")
            ResultadoLink.NO_NAVEGADOR ->
                CommandOutcome.Resposta("O app não aceitou o link; abri a busca por $consulta no navegador.")
            ResultadoLink.FALHOU ->
                CommandOutcome.Resposta("Não consegui abrir a busca no YouTube Music.")
        }
    }

    private fun abrirLink(ctx: ContextoIntegracao, url: String, o_que: String): CommandOutcome {
        if (ctx.apps.pacoteInstalado(listOf(pacote)) == null) {
            return CommandOutcome.Resposta("O YouTube Music não está instalado.")
        }
        return when (ctx.links.abrir(url, listOf(pacote))) {
            ResultadoLink.NO_APP ->
                CommandOutcome.Resposta("Abri $o_que no YouTube Music. Precisa estar logado no app.")
            ResultadoLink.NO_NAVEGADOR ->
                CommandOutcome.Resposta("O app não aceitou o link; abri $o_que no navegador.")
            ResultadoLink.FALHOU ->
                CommandOutcome.Resposta("Não consegui abrir $o_que.")
        }
    }
}
