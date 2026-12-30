# Testes reais — Módulo 6 (integração com apps), Poco F3

**Nenhum foi executado.** Não há APK compilado nem aparelho no ambiente em
que o código foi escrito. Marque `APROVADO`, `REPROVADO` ou `LIMITAÇÃO` e
anote a data. A única verificação feita foi uma simulação em Python das
expressões regulares com as frases dos exemplos — isso valida a
interpretação do texto, **não** o app.

## Pré-requisitos

- [ ] "Acesso a notificações" habilitado (leitura de notificações).
- [ ] "Exibir sobre outros apps" habilitado (abrir telas a partir do
      segundo plano).
- [ ] Minha Agenda com ao menos "minha irmã" e "minha mãe" cadastradas,
      com números válidos de WhatsApp.
- [ ] WhatsApp, YouTube Music, Facebook e Instagram instalados e logados.
- [ ] Modelo Vosk PT-BR no lugar (sem ele nenhum comando é ouvido).

## Testes

| # | Teste | Resultado | Data | Observações |
|---|---|---|---|---|
| 1 | "Abra o Facebook / Instagram / YouTube / YouTube Music / fotos" | NÃO EXECUTADO | | |
| 2 | "Abra o navegador" abre o navegador padrão | NÃO EXECUTADO | | |
| 3 | App que não existe: avisa que não está instalado/encontrado | NÃO EXECUTADO | | |
| 4 | App conhecido desinstalado (ex.: Instagram): "não está instalado" | NÃO EXECUTADO | | |
| 5 | "Procure Evidências no YouTube Music" abre a busca no app | NÃO EXECUTADO | | |
| 6 | "Toque músicas do Gusttavo Lima" abre a busca (sem tocar sozinho) | NÃO EXECUTADO | | |
| 7 | "Quero uma playlist romântica" abre a busca "playlist romântica" | NÃO EXECUTADO | | |
| 8 | Álbum e gênero (ex.: "toque o álbum X", "toque sertanejo") | NÃO EXECUTADO | | |
| 9 | "Músicas curtidas no YouTube Music" / "minhas playlists no YouTube Music" | NÃO EXECUTADO | | |
| 10 | Depois de tocar algo: "pause a música" / "próxima música" | NÃO EXECUTADO | | |
| 11 | "Abra a conversa com minha irmã" abre a conversa certa | NÃO EXECUTADO | | |
| 12 | Apelido inexistente: avisa que não está cadastrado | NÃO EXECUTADO | | |
| 13 | "Prepare uma mensagem para minha mãe": pergunta o texto, lê destinatário e texto, só com "sim" abre o WhatsApp com o texto escrito | NÃO EXECUTADO | | |
| 14 | O WhatsApp NÃO envia sozinho (você precisa tocar em enviar) | NÃO EXECUTADO | | |
| 15 | Mesmo pedido com "não", silêncio ou resposta ambígua: não abre nada | NÃO EXECUTADO | | |
| 16 | "...dizendo que chego às oito": pula o ditado e vai direto à confirmação | NÃO EXECUTADO | | |
| 17 | A assistente NÃO capta a própria pergunta como resposta (microfone abre depois da fala) | NÃO EXECUTADO | | |
| 18 | "Mande um áudio para minha mãe": avisa que não prepara áudio e abre a conversa | NÃO EXECUTADO | | |
| 19 | "Leia minhas notificações do WhatsApp" (aparelho desbloqueado) | NÃO EXECUTADO | | |
| 20 | Mesmo pedido com o aparelho BLOQUEADO: recusa, não lê | NÃO EXECUTADO | | |
| 21 | Mesmo pedido sem "Acesso a notificações": avisa a permissão | NÃO EXECUTADO | | |
| 22 | "Responda para minha irmã" com contato cadastrado: lê a mensagem, pede o texto, confirma | NÃO EXECUTADO | | |
| 23 | "Responda" a alguém não cadastrado: abre a conversa e avisa o limite | NÃO EXECUTADO | | |
| 24 | "Procure [nome] no Facebook" abre a busca (app ou navegador) | NÃO EXECUTADO | | |
| 25 | "Procure [nome] no Instagram" abre o app e avisa que não há busca por link | NÃO EXECUTADO | | |
| 26 | "Pesquise [assunto]" abre a pesquisa na web | NÃO EXECUTADO | | |
| 27 | "Abra o site google ponto com" abre google.com e diz o endereço | NÃO EXECUTADO | | |
| 28 | Endereço sem sentido: "não entendi o endereço", nada abre | NÃO EXECUTADO | | |
| 29 | Todos os acima com a tela apagada / app em segundo plano | NÃO EXECUTADO | | |
| 30 | Número de contato sem "+" e com DDD: chega ao WhatsApp como +55 | NÃO EXECUTADO | | |

## Dúvidas que só o aparelho responde

- O app do Facebook abre a busca ou só a página inicial?
- O Android 13/HyperOS deixa o serviço abrir esses apps em segundo plano
  (precisa de "Exibir sobre outros apps")?
- `miui.gallery` é mesmo o pacote da galeria no seu Poco F3?
