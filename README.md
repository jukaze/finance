# Finanças

Aplicativo pessoal de controle financeiro **100% offline**, com visual **Monokai Pro** (Automático, Claro e Escuro) e paridade entre duas versões no mesmo diretório plano:

- **Web (`index.html`)**: arquivo único com HTML, CSS e JavaScript puros, ícones SVG inline e armazenamento local (`IndexedDB`, com migração automática segura do `localStorage`).
- **Android (`Financas.java`)**: aplicativo nativo em **Java puro** (API 26+, Android 8.0+), sem Gradle, Kotlin, WebView ou bibliotecas externas.

Versão atual: **v3.4.0** (ver [`CHANGELOG.md`](./CHANGELOG.md)) · Documentação completa na **[Wiki](./wiki/Home.md)**.

## Funcionalidades

- **Visão Geral & Lançamentos**
  - Registro de receitas e despesas com data, descrição, categoria e valor.
  - KPIs em tempo real (receitas, despesas, saldo líquido, economia e ticket médio).
  - Gráficos interativos de categorias (rosca) e fluxo mensal, com filtro ao clicar.
  - Busca, filtros por tipo/categoria/período, ordenação, paginação e modo de agrupamento (BETA) com adição rápida dentro do grupo.
  - Exportação em **CSV** e em **PDF** visual com resumo do período, opção agrupada e duas páginas finais com gráficos de participação de despesas e receitas.
- **Cartão de Crédito**
  - Múltiplos cartões com nome, cor e dia de vencimento independentes.
  - Compras à vista e parceladas, projeção de 8 meses, lançamento e desfazer fatura diretamente nos lançamentos.
  - Confirmação automática ao abrir o app no dia do vencimento da fatura quando houver compras no ciclo atual.
- **Mensalidades**
  - Cadastro de contas fixas e assinaturas vinculadas a cartão ou outros meios de pagamento.
  - Status mensal (Pago / Pendente / Pausada), progresso do mês e lançamento automático.
- **Notificações & Lembretes Programáveis**
  - Alertas de vencimento de faturas, mensalidades (1 dia antes) e resumo do fim do mês.
  - Horários individuais personalizáveis nas Configurações (padrões `07:00`, `09:00` e `20:00`).
- **Lançamentos Similares (BETA)**
  - Página dedicada com detecção automática, seleção múltipla para ignorar grupos, fila de alterações, revisão com ignorados ocultos por padrão e confirmação final de ação irreversível.
- **Retrospectiva (BETA)**
  - Experiência mensal e anual com animações suaves, evolução mensal de **receitas e despesas** em torres e cartão completo exportável em **PNG** e **PDF**.
- **Lixeira, Backup & Configurações**
  - Restauração individual/em lote na lixeira preservando vínculos de cartão.
  - Importação e exportação em **JSON** (arquivo ou texto) compatível com backups v3 legados, com opção de **Mesclar** ou **Substituir**.
  - Backup automático nativo do Android via `BackupAgent`.
  - Tela de carregamento animada em operações pesadas e visualização integrada do changelog.

## Versão Web

### Executar localmente

Sirva a pasta do projeto com qualquer servidor HTTP estático:

```bash
# Python 3
python3 -m http.server 3000

# Ou via script do package.json
npm run dev
```

Depois acesse `http://localhost:3000`.

### GitHub Pages (hospedagem automática)

O workflow [`.github/workflows/release-and-pages.yml`](./.github/workflows/release-and-pages.yml) publica automaticamente `index.html`, `CHANGELOG.md` e `LICENSE` no GitHub Pages a cada push na branch `main` (ou disparo manual).

Para ativar no repositório:

1. Acesse **Settings → Pages**.
2. Em **Build and deployment → Source**, selecione **GitHub Actions**.
3. Envie um push para `main` ou execute o workflow manualmente na aba **Actions**.

## App Android (Java puro, sem Gradle)

O projeto compila diretamente com `aapt2`, `javac`, `d8`, `zipalign` e `apksigner` por meio do [`Makefile`](./Makefile) (Debian 12+ / Ubuntu 22.04+).

### Pré-requisitos

```bash
sudo apt-get install -y curl unzip zip tar ca-certificates
```

### Comandos principais

```bash
# Baixa JDK 17 (Temurin) e Android SDK 35 em .build/ e cria a keystore local
make setup

# Compila APK Debug (.build/out/financas-debug.apk)
make debug

# Compila APK Release (.build/out/financas-release.apk)
make release

# Instala o APK Debug via adb no dispositivo conectado
make install

# Acompanha logs do app no adb
make log

# Limpa apenas saídas de build ou tudo em .build/
make clean
make distclean
```

### Assinatura personalizada local

Você pode informar sua própria keystore e senhas (mínimo de **6 caracteres**):

```bash
STORE_PASS="sua_senha_forte" \
KEY_PASS="sua_senha_forte" \
make release KEYSTORE=/caminho/release.keystore KEY_ALIAS=financas
```

## GitHub Actions (APK nas Releases + GitHub Pages)

O workflow [`.github/workflows/release-and-pages.yml`](./.github/workflows/release-and-pages.yml) executa dois jobs:

1. **`deploy-pages`**: publica a versão web estática no GitHub Pages (em pushes para `main` ou execução manual).
2. **`build-and-release-apk`**: compila, assina, verifica com `apksigner`, gera checksum `.sha256` e publica o APK `financas-v<versao>.apk` nas **GitHub Releases** (em pushes para `main`, tags `v*` ou execução manual).

### Configurar permissões no repositório

1. Acesse **Settings → Actions → General**.
2. Em **Workflow permissions**, selecione **Read and write permissions** e salve.
3. Ative **Settings → Pages → Source: GitHub Actions**.

### Assinatura do APK nas Releases (Secrets do repositório)

O workflow utiliza a sua keystore pré-definida codificada em base64 nos Secrets do repositório para garantir uma assinatura persistente entre versões.

Para gerar a keystore e obter a string em base64 (a senha **deve ter pelo menos 6 caracteres**):

```bash
# 1. Gerar a keystore (se ainda não possuir uma)
keytool -genkeypair \
  -keystore release.keystore \
  -alias financas \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass "SUA_SENHA_MIN_6_CHARS" \
  -keypass "SUA_SENHA_MIN_6_CHARS" \
  -dname "CN=Financas,O=Financas,C=BR"

# 2. Codificar para base64 em uma única linha
base64 -w 0 release.keystore > release.keystore.b64
```

Cadastre em **Settings → Secrets and variables → Actions** (**Repository secrets**):

| Secret | Obrigatório | Descrição |
| --- | --- | --- |
| `ANDROID_KEYSTORE_BASE64` | **Sim** | Conteúdo do arquivo `release.keystore.b64` (string base64) |
| `ANDROID_KEYSTORE_PASSWORD` | **Sim** | Senha da keystore (**mínimo 6 caracteres**) |
| `ANDROID_KEY_ALIAS` | Não | Alias da chave (padrão: `financas` ou detectado automaticamente via `keytool`) |
| `ANDROID_KEY_PASSWORD` | Não | Senha da chave privada (**mínimo 6 caracteres**; se omitido, usa a mesma senha da keystore) |

### Prevenção do erro `Key password must be at least 6 characters`

O workflow e o `Makefile` realizam validações defensivas automáticas:
- Valida o tamanho mínimo de 6 caracteres para `ANDROID_KEYSTORE_PASSWORD` e `ANDROID_KEY_PASSWORD` antes de invocar o `keytool` ou `apksigner`.
- Remove quebras de linha (`\r\n`) e espaços de `ANDROID_KEYSTORE_BASE64` ao decodificar, evitando falhas ao colar o valor no formulário do GitHub.
- Auto-detecta o alias da chave privada caso `ANDROID_KEY_ALIAS` não seja informado.
- Valida a abertura da keystore com `keytool -list` antes do build.
- Registra as senhas com `::add-mask::` para que nunca apareçam nos logs da Action e as passa via variáveis de ambiente seguras (`-storepass:env` / `--ks-pass env:`).

## Estrutura do projeto

```text
.
├── .github/
│   └── workflows/
│       └── release-and-pages.yml  # CI/CD: APK na Release + deploy no GitHub Pages
├── AndroidManifest.xml            # Manifesto Android (Java puro, API 26+)
├── CHANGELOG.md                   # Histórico de versões sincronizado
├── Financas.java                  # App Android nativo completo em arquivo único
├── LICENSE                        # Domínio público (The Unlicense)
├── Makefile                       # Pipeline portátil JDK 17 + Android SDK 35
├── README.md                      # Este guia
├── wiki/                          # Páginas prontas para GitHub Wiki
├── index.html                     # App Web completo em arquivo único
└── package.json                   # Scripts locais (dev, build, lint)
```

## Privacidade

O aplicativo não depende de servidor próprio, login ou envio de dados para terceiros. Todos os registros permanecem armazenados localmente no dispositivo do usuário.

## Licença

Liberado em domínio público sob [The Unlicense](./LICENSE).
