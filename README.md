# Sexta-Feira

Assistente pessoal por voz para Android (Kotlin), feita para o Poco F3 /
Android 13 / HyperOS. Escuta uma palavra de ativação, executa comandos de
voz e responde com voz local.

## Estado real do projeto — leia antes de instalar

- **Nunca foi compilado nem testado em aparelho.** O código foi escrito em
  um ambiente sem Android SDK/Gradle. O primeiro build (local ou no GitHub
  Actions) pode revelar erros de compilação; é esperado corrigi-los.
- **Ainda não responde à palavra "Sexta-Feira"**: `OpenWakeWordEngine` é um
  esqueleto sem o modelo `.onnx` treinado.
- **Comandos de voz exigem o modelo Vosk PT-BR** (não incluído) e a
  assinatura da API do Vosk ainda precisa ser confirmada.
- **Não aprende nem evolui sozinha**: não existe módulo de aprendizado nem
  de interpretação de linguagem natural. Os comandos são casamento de
  palavras-chave.
- A revisão do Módulo 7 foi refeita depois do Módulo 6 (ver
  `REVISAO_MODULO_7.md`), mas é revisão de **código lido**, sem
  compilador: o que ela não pode garantir está listado lá.

## Repositório e continuidade

Este é o repositório oficial do projeto. O histórico de commits está
organizado por área (build, núcleo, voz, controles, integrações, docs).
**Módulo 8** (identidade visual, interface definitiva e APK Release) ainda
**não foi iniciado**: depende do texto do módulo e da imagem de referência
da personagem, que não chegaram. A interface atual é provisória (três
botões e um ícone simples).

## O que existe (código)

| Módulo | Conteúdo |
|---|---|
| 1 | Serviço em primeiro plano, ativação por palavra-chave e por 4x volume +, boot, notificação de status |
| 2 | Máquina de estados, reconhecimento de comando (Vosk), modos conversação e comando direto |
| 3 | 3 perfis de voz (Elegante, Aveludada, Executiva), prévia, velocidade/volume, escolha salva |
| 4 | Mídia (MediaSession), abrir apps, hora, alarme, configurações, ações de acessibilidade |
| 5 | Minha Agenda (apelidos), ligar com confirmação por voz, emergência abre só o discador |
| 6 | Integração com apps: abrir apps por nome/apelido, YouTube Music (links profundos), WhatsApp (conversa/mensagem preparada com confirmação, leitura de notificações), Facebook/Instagram, navegador e links |
| 7 | Revisão, correções, CI, assinatura, documentação |

Arquitetura: `service/SextaFeiraService` orquestra tudo; `wakeword/`,
`recognition/`, `commands/` (`CommandExecutor` é o ponto de extensão para
inteligência futura), `voice/`, `media/`, `apps/`, `system/`,
`accessibility/`, `contacts/`, `calls/`, `receivers/`, `state/`.

## Integrações com apps (Módulo 6)

`integration/IntegrationRouter` recebe o texto do comando e tenta cada
`AppIntegration` na ordem: WhatsApp, YouTube Music, redes sociais,
navegador e, por último, "abrir aplicativo". Cada uma escolhe: link
profundo/intent oficial → abrir o app → avisar o limite real. É
interpretação por regras (verbo + app + objeto), não compreensão de
linguagem natural.

**Adicionar um app novo:** crie uma classe que implementa `AppIntegration`
(devolve `null` se o pedido não é dela) e passe-a em `extras` no
`IntegrationRouter` — nada mais precisa mudar.

Limites reais, já assumidos no código:

- **YouTube Music**: abre a busca/biblioteca por link; não existe link
  oficial que comece a tocar. Playlists e curtidas exigem login no app.
- **WhatsApp**: o texto fica escrito na conversa, mas **você** toca em
  enviar; nada é enviado sozinho. Áudio não pode ser preparado (a
  assistente avisa e abre a conversa). Só conversa com contatos
  cadastrados em Minha Agenda; números sem "+" são tratados como do
  Brasil (+55). Notificações só são lidas sob pedido e **não com o
  aparelho bloqueado**.
- **Instagram**: não há link de busca; abre o app. **Facebook**: abre o
  link de busca, que o app pode ignorar.
- Acessibilidade não é usada para digitar ou tocar em apps de terceiros.

## Compilar

Requisitos: Android Studio (ou JDK 17 + Android SDK 33) e Gradle 8.5+.

1. Abra a pasta no Android Studio e deixe sincronizar (ele gera o wrapper).
2. Confirme as versões de `vosk-android` e `onnxruntime-android` em
   `app/build.gradle.kts`.
3. `gradle :app:assembleDebug` → `app/build/outputs/apk/debug/`.

Pelo GitHub: a aba **Actions** → *Build APK* → o APK sai como artefato
`sexta-feira-apks`. Release assinado: ver `ASSINATURA.md`.

## Instalar no Poco F3

1. Copie o APK, abra, permita "instalar apps desconhecidos" para o app que
   abriu o arquivo.
2. Abra a Sexta-Feira uma vez e conceda microfone, notificações e ligação.

## Permissões que só você pode conceder

- **Acesso a notificações** (Configurações → Apps → Acesso especial):
  controle de mídia.
- **Acessibilidade** (Configurações → Acessibilidade → Sexta-Feira): voltar,
  início, recentes. Só usa ações globais.
- **Exibir sobre outros apps**: provavelmente necessário para abrir apps,
  discador e despertador a partir do segundo plano (restrição do Android
  10+). Não verificado no aparelho.

## Bateria e segundo plano (HyperOS)

- Configurações → Apps → Sexta-Feira → Economia de bateria → **Sem restrições**.
- Ligar **Autostart**.
- Travar o app nos recentes (cadeado no cartão).
- Sem isso, o HyperOS tende a encerrar o serviço e as duas ativações param.

## Segurança

Sem leitura geral de contatos (usa o seletor do sistema), sem
`QUERY_ALL_PACKAGES`, ligações só após confirmação por voz (silêncio ou
dúvida = não), nenhum atalho para tela de bloqueio ou emergência, áudio
processado localmente. Chaves de assinatura nunca vão ao Git.

## Atualizar

Aumente `versionCode`/`versionName` em `app/build.gradle.kts`, assine com
**a mesma chave** (`ASSINATURA.md`) e instale por cima.

## Testes

`TESTES_MODULO_4.md`, `TESTES_MODULO_5.md`, `TESTES_MODULO_6.md` e
`TESTES_FINAIS_MODULO_7.md`.
Nenhum foi executado ainda.
