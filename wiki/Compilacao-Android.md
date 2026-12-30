# Compilação Android

O aplicativo Android é desenvolvido em **Java puro** em um único arquivo (`Financas.java`), em diretório plano, sem Gradle, Kotlin, WebView ou dependências externas. O `Makefile` gerencia todo o pipeline com `aapt2`, `javac`, `d8`, `zipalign` e `apksigner`.

## Requisitos de plataforma

- Linux (testado em Debian 12+ / Ubuntu 22.04+)
- Utilitários básicos:
  ```bash
  sudo apt-get install -y curl unzip zip tar ca-certificates
  ```
- Android alvo da execução: **Android 8.0 (API 26)** até **API 35** (`minSdk=26`, `targetSdk=35`, `compileSdk=35`).

## Preparação do ambiente (`make setup`)

```bash
make setup
```

Esse comando baixa automaticamente para `.build/`:
- **Eclipse Temurin JDK 17** portátil (`.build/jdk`)
- **Android SDK 35** (`platform-tools`, `platforms;android-35`, `build-tools;35.0.0`) em `.build/android-sdk`
- Keystore local padrão em `.build/debug.keystore`

> Se você já tiver um JDK 17 instalado no sistema, pode evitar o download passando `JDK_DIR="$JAVA_HOME"`.

## Comandos do Makefile

| Comando | Descrição |
| --- | --- |
| `make help` | Lista todos os comandos disponíveis |
| `make setup` | Baixa JDK 17, Android SDK 35 e gera a keystore local |
| `make debug` | Compila APK debug em `.build/out/financas-debug.apk` |
| `make release` | Compila APK release em `.build/out/financas-release.apk` |
| `make install` | Compila debug e instala no aparelho conectado via `adb` |
| `make log` | Exibe logs do app via `adb logcat` |
| `make clean` | Remove apenas `.build/out` e `.build/tmp` |
| `make distclean` | Remove toda a pasta `.build/` |

## Assinatura release com sua própria keystore

Use sempre senhas com **pelo menos 6 caracteres**. O `Makefile` valida o tamanho antes de chamar `keytool` e `apksigner` e envia as senhas via variáveis de ambiente (`-storepass:env` / `-keypass:env` e `--ks-pass env:` / `--key-pass env:`), preservando símbolos especiais com segurança.

```bash
# Gerar uma nova keystore (opcional, caso ainda não tenha)
keytool -genkeypair \
  -keystore release.keystore \
  -alias financas \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass "SUA_SENHA_MIN_6_CHARS" \
  -keypass "SUA_SENHA_MIN_6_CHARS" \
  -dname "CN=Financas,O=Financas,C=BR"

# Compilar e assinar o APK release
STORE_PASS="SUA_SENHA_MIN_6_CHARS" \
KEY_PASS="SUA_SENHA_MIN_6_CHARS" \
make release KEYSTORE="$(pwd)/release.keystore" KEY_ALIAS=financas
```

Se `STORE_PASS` ou `KEY_PASS` forem omitidos ou vazios localmente, o `Makefile` usa o padrão `android` (7 caracteres) para evitar erro no `keytool`.

## Recursos gerados automaticamente

Durante o build, o `Makefile` gera em `.build/out/<debug|release>/res/`:
- `values/app.xml` (`app_name` e `Theme.Financas` edge-to-edge transparente)
- `drawable/ic_launcher.xml` (ícone vetorial adaptativo Monokai Pro)
- `drawable/ic_notification.xml` (ícone vetorial de notificações)
- `xml/backup_rules.xml` e `xml/data_extraction_rules.xml`

## Permissões do `AndroidManifest.xml`

- `android.permission.POST_NOTIFICATIONS` — lembretes financeiros no Android 13+.
- `android.permission.RECEIVE_BOOT_COMPLETED` — reagendar lembretes após reinício do aparelho.

Nenhuma permissão de internet ou armazenamento amplo é solicitada.
