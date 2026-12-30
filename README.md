# Finanças

Aplicativo pessoal de controle financeiro **100% offline**, com visual **Monokai Pro** (Automático, Claro e Escuro) e paridade entre duas versões no mesmo diretório plano:

- **Web (`index.html`)**: arquivo único com HTML, CSS e JavaScript puros, ícones SVG inline e armazenamento local (`localStorage`).
- **Android (`Financas.java`)**: aplicativo nativo em **Java puro** (API 26+, Android 8.0+), sem Gradle, Kotlin, WebView ou bibliotecas externas.

Versão atual: **v3.1.3** (ver [`CHANGELOG.md`](./CHANGELOG.md)) · Documentação completa na **[Wiki](./wiki/Home.md)**.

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

### Assinatura do APK nas Releases (Secrets opcionais)

O workflow funciona **sem nenhum secret configurado** — nesse caso ele gera uma keystore temporária válida com senha aleatória segura (32 caracteres hexadecimais) para evitar falhas de assinatura.

> **Importante:** se você quiser permitir que os usuários **atualizem** o app por cima de uma versão anterior sem desinstalar, use sempre a mesma keystore persistente via Secrets.

Para gerar uma keystore própria (a senha **deve ter pelo menos 6 caracteres**):

```bash
keytool -genkeypair \
  -keystore release.keystore \
  -alias financas \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass "TROQUE_POR_SENHA_MIN_6_CHARS" \
  -keypass "TROQUE_POR_SENHA_MIN_6_CHARS" \
  -dname "CN=Financas,O=Financas,C=BR"

base64 -w 0 release.keystore > release.keystore.b64
```

Depois cadastre em **Settings → Secrets and variables → Actions**:

| Secret | Obrigatório | Descrição |
| --- | --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Não | Conteúdo de `release.keystore.b64` em uma única linha |
| `ANDROID_KEYSTORE_PASSWORD` | Se usar keystore própria | Senha da keystore (**mínimo 6 caracteres**) |
| `ANDROID_KEY_ALIAS` | Não | Alias da chave (padrão: `financas` com secret, `financas-release` sem secret) |
| `ANDROID_KEY_PASSWORD` | Não | Senha da chave (**mínimo 6 caracteres**; se omitida, usa `ANDROID_KEYSTORE_PASSWORD`) |

### Prevenção do erro `Key password must be at least 6 characters`

Tanto o `Makefile` quanto o workflow validam o tamanho das senhas antes de executar `keytool` e `apksigner`, passando-as via variáveis de ambiente (`-storepass:env` / `-keypass:env` e `--ks-pass env:` / `--key-pass env:`):

- Se nenhum secret de keystore estiver definido, o CI gera automaticamente uma senha forte com `openssl rand -hex 16` (32 caracteres) e a mascara nos logs com `::add-mask::`.
- Se `ANDROID_KEYSTORE_BASE64` estiver definido e a senha estiver vazia ou tiver menos de 6 caracteres, o pipeline interrompe com uma mensagem clara indicando qual secret corrigir.
- No uso local via `make`, `STORE_PASS` e `KEY_PASS` assumem `android` (7 caracteres) por padrão quando omitidos ou vazios.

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
