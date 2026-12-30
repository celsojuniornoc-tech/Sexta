package com.sextafeira.assistant.integration

import com.sextafeira.assistant.commands.CommandOutcome

/**
 * "Abra o Facebook / o Instagram / fotos / o app X". Apps conhecidos têm
 * pacote e apelidos próprios (assim dá para dizer com certeza "não está
 * instalado"); qualquer outro app instalado é achado pelo rótulo do
 * launcher (AppLauncher, Módulo 4). É sempre a ÚLTIMA integração tentada,
 * porque vários pedidos que começam com "abra" são de outras integrações
 * ("abra a conversa com...", "abra o site...").
 */
class AbrirAplicativoIntegration : AppIntegration {

    override val id = "abrir_aplicativo"

    private class Conhecido(val nome: String, val apelidos: List<String>, val pacotes: List<String>)

    // Pacotes conhecidos; o do Poco F3 (galeria da Xiaomi) não foi confirmado
    // no aparelho. Para apelidos novos, é só acrescentar aqui.
    private val conhecidos = listOf(
        Conhecido("Facebook", listOf("facebook", "face", "feice"), listOf("com.facebook.katana")),
        Conhecido("Instagram", listOf("instagram", "insta"), listOf("com.instagram.android")),
        Conhecido("YouTube", listOf("youtube", "you tube"), listOf("com.google.android.youtube")),
        Conhecido(
            "YouTube Music",
            listOf("youtube music", "you tube music", "yt music", "ytmusic"),
            listOf("com.google.android.apps.youtube.music")
        ),
        Conhecido("WhatsApp", listOf("whatsapp", "whats app", "zap", "zapzap"), listOf("com.whatsapp", "com.whatsapp.w4b")),
        Conhecido(
            "Fotos",
            listOf("fotos", "google fotos", "galeria"),
            listOf("com.google.android.apps.photos", "com.miui.gallery", "com.android.gallery3d")
        )
    )

    // Apelidos mais longos primeiro: "youtube music" tem que ganhar de "youtube".
    private val porApelido = conhecidos
        .flatMap { c -> c.apelidos.map { it to c } }
        .sortedByDescending { it.first.length }

    private val verbo = Regex("^(?:abrir|abra|abre|iniciar|inicie|executar|execute)\\s+(.+)$")
    private val artigos = Regex("^(?:(?:o|a|os|as|meu|minha|aplicativo|app|aplicacao)\\s+)+")

    override suspend fun tratar(pedido: Pedido, ctx: ContextoIntegracao): CommandOutcome? {
        val dito = pedido.grupo(verbo) ?: return null
        val nome = Texto.normalizar(dito).replace(artigos, "").trim()
        if (nome.isBlank()) return CommandOutcome.Resposta("Qual aplicativo, chefe?")

        val conhecido = porApelido.firstOrNull { (apelido, _) ->
            Regex("\\b${Regex.escape(apelido)}\\b").containsMatchIn(nome)
        }?.second

        if (conhecido != null) {
            val pacote = ctx.apps.pacoteInstalado(conhecido.pacotes)
                ?: return CommandOutcome.Resposta("O ${conhecido.nome} não está instalado.")
            return if (ctx.apps.abrirPacote(pacote)) {
                CommandOutcome.Silenciosa
            } else {
                CommandOutcome.Resposta("Não consegui abrir o ${conhecido.nome}.")
            }
        }

        return if (ctx.apps.abrir(nome)) {
            CommandOutcome.Silenciosa
        } else {
            CommandOutcome.Resposta("Não encontrei um aplicativo chamado \"$nome\" instalado.")
        }
    }
}
