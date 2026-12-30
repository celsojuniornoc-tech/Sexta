# Assinatura do APK

O Android só instala um APK assinado. Há dois casos:

- **APK de teste (debug)**: o Gradle assina sozinho com uma chave de
  depuração. Instala normalmente, serve para testar.
- **APK final (release)**: assinado com a **sua** chave. É ela que
  identifica o app; atualizações futuras só instalam por cima se forem
  assinadas com a **mesma** chave.

## Gerar a sua chave (uma vez, no seu computador)

```bash
keytool -genkeypair -v -keystore sexta-feira.jks -alias sextafeira \
  -keyalg RSA -keysize 2048 -validity 10000
```

Anote as duas senhas (do arquivo e da chave). **Eu não gero nem guardo
essa chave** — ela precisa ficar só com você.

## Proteger a chave

- Nunca comite `sexta-feira.jks` nem `keystore.properties` (o
  `.gitignore` já bloqueia `*.jks`, `*.keystore` e `keystore.properties`).
- Guarde duas cópias fora do repositório (gerenciador de senhas ou
  pendrive). **Perdeu a chave = não dá mais para atualizar o app sem
  desinstalar o anterior.**
- Nunca cole senha ou chave em chat, issue ou commit.

## Assinar localmente

Crie `keystore.properties` na raiz (fica fora do Git):

```properties
storeFile=/caminho/completo/sexta-feira.jks
storePassword=SUA_SENHA
keyAlias=sextafeira
keyPassword=SUA_SENHA_DA_CHAVE
```

Depois: `gradle :app:assembleRelease` (ou `./gradlew`, se você gerar o
wrapper com `gradle wrapper`). O APK sai em `app/build/outputs/apk/release/`.

## Assinar pelo GitHub Actions

Em *Settings → Secrets and variables → Actions*, crie:

| Secret | Valor |
|---|---|
| `KEYSTORE_BASE64` | saída de `base64 -w0 sexta-feira.jks` |
| `KEYSTORE_PASSWORD` | senha do arquivo |
| `KEY_ALIAS` | `sextafeira` |
| `KEY_PASSWORD` | senha da chave |

Secrets não aparecem nos logs nem no código.

## Verificar

```bash
apksigner verify --verbose app-release.apk
```

Um APK `app-release-unsigned.apk` **não instala**.
