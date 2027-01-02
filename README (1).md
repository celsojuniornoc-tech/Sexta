# Sexta-Feira

Assistente de voz para Android em português do Brasil, escrito em Kotlin. Versão 0.8.0, em desenvolvimento.

## Recursos

- Ativação pelo botão “Falar agora” ou por 4 toques no volume. A palavra-chave “Sexta-Feira” está prevista na estrutura do código.
- Abre aplicativos pelo nome: “abra o Instagram”, “abra a câmera”.
- Busca e reprodução no YouTube Music: “toque músicas do Legião Urbana no YouTube Music”.
- Integrações com WhatsApp, redes sociais e navegador.
- Confirmação por voz (sim/não) antes de ações sensíveis, como ligações.
- Três perfis de voz (Elegante, Aveludada e Executiva), com ajuste de velocidade e volume.

## Tecnologia

- Reconhecimento de fala offline com [Vosk](https://alphacephei.com/vosk/), usando o modelo `vosk-model-small-pt-0.3` (licença Apache 2.0).
- Fala pela síntese de voz do Android. Os perfis Elegante e Aveludada usam vozes “network”, que precisam de internet e processam o texto online.
- `minSdk` 29 (Android 10), `targetSdk` 33, `compileSdk` 34 e Java 17.

## Como compilar

1. Abra a pasta do projeto no Android Studio.
2. Tenha internet na primeira compilação: o Gradle baixa o modelo de voz para `app/src/main/assets/vosk-model-pt-br/`, que fica fora do Git.
3. Rode o módulo `app` em um aparelho com Android 10 ou superior.

## Permissões

- **Microfone:** para ouvir os comandos.
- **Notificações** (Android 13+): para mostrar o status do serviço.
- **Sobrepor a outros apps:** para abrir aplicativos com a assistente em segundo plano.

## Assinatura de release

Crie um `keystore.properties` na raiz com `storeFile`, `storePassword`, `keyAlias` e `keyPassword`. Um caminho relativo em `storeFile` parte da pasta `app/`.

Não envie esse arquivo nem o keystore ao Git. O `.gitignore` já exclui `keystore.properties`, `*.jks` e `*.keystore`.

## Limitações

- Os comandos são interpretados por regras, e frases fora dos padrões não são entendidas.
- A integração com o YouTube Music ainda não foi testada em aparelho.
