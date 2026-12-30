# GitHub Actions, Releases e Pages

O repositório inclui o workflow [`.github/workflows/release-and-pages.yml`](../.github/workflows/release-and-pages.yml), que automatiza dois processos em paralelo:

1. **Hospedagem Web (`deploy-pages`)**: publica `index.html`, `CHANGELOG.md` e `LICENSE` (com `.nojekyll`) no **GitHub Pages** a cada push em `main` ou disparo manual.
2. **Compilação e Release Android (`build-and-release-apk`)**: instala JDK 17 e Android SDK 35 (com cache), compila e assina o APK via `make release`, gera `financas-v<versao>.apk` e `financas-v<versao>.apk.sha256`, extrai as notas do `CHANGELOG.md` e publica na aba **Releases**.

## Configuração inicial no GitHub

1. Abra **Settings → Actions → General**.
2. Em **Workflow permissions**, marque **Read and write permissions** e clique em **Save**.
3. Abra **Settings → Pages**.
4. Em **Build and deployment → Source**, selecione **GitHub Actions**.

## Secrets de assinatura da keystore pré-definida

O workflow utiliza uma keystore pré-definida codificada em base64 e armazenada nos **Secrets** do repositório, garantindo que todas as builds usem a mesma chave criptográfica e permitam aos usuários atualizar o app sem perder dados.

Para gerar uma keystore própria e extrair a string base64:

```bash
# 1. Gerar a keystore (caso ainda não possua uma)
keytool -genkeypair \
  -keystore release.keystore \
  -alias financas \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass "SUA_SENHA_MIN_6_CHARS" \
  -keypass "SUA_SENHA_MIN_6_CHARS" \
  -dname "CN=Financas,O=Financas,C=BR"

# 2. Obter a string em base64 em uma linha
base64 -w 0 release.keystore > release.keystore.b64
```

Cadastre os seguintes segredos em **Settings → Secrets and variables → Actions** (**Repository secrets**):

| Secret | Obrigatório | Função |
| --- | --- | --- |
| `ANDROID_KEYSTORE_BASE64` | **Sim** | Conteúdo do arquivo `release.keystore.b64` (string base64) |
| `ANDROID_KEYSTORE_PASSWORD` | **Sim** | Senha da keystore (**mínimo 6 caracteres**) |
| `ANDROID_KEY_ALIAS` | Não | Alias da chave privada (padrão: `financas` ou detectado automaticamente via `keytool`) |
| `ANDROID_KEY_PASSWORD` | Não | Senha da chave privada (**mínimo 6 caracteres**; se omitido, reutiliza `ANDROID_KEYSTORE_PASSWORD`) |

## Como o workflow evita o erro de senha do `keytool`

O erro `keytool error: java.lang.Exception: Key password must be at least 6 characters` acontece quando uma senha curta ou vazia é passada. O workflow previne isso com verificações estritas:

- Verifica se `ANDROID_KEYSTORE_BASE64` e `ANDROID_KEYSTORE_PASSWORD` foram preenchidos antes de iniciar o processo de build.
- Valida se as senhas possuem comprimento maior ou igual a 6 caracteres.
- Remove automaticamente quebras de linha (`\r\n`), tabulações e espaços do secret em base64 antes de gravar o arquivo `.keystore`.
- Detecta automaticamente o alias da chave através de `keytool -list` se `ANDROID_KEY_ALIAS` for deixado em branco.
- Valida a integridade da keystore e das credenciais com `keytool -list` antes de executar `make release`.
- Mascara as senhas com `::add-mask::` e as transmite via variáveis de ambiente seguras (`-storepass:env` / `--ks-pass env:`).
- A keystore temporária é removida ao término da execução (`if: always()`).

## Gatilhos de execução

- **Push na branch `main`**: atualiza o GitHub Pages e gera/atualiza a release correspondente à `VERSION_NAME` do `Makefile`.
- **Push de tag `v*`** (ex.: `v3.1.3`): compila e publica a release com o nome da tag.
- **Execução manual (`workflow_dispatch`)**: pode ser disparada diretamente pela aba **Actions**.

## Como publicar esta pasta `/wiki/` no GitHub Wiki

O GitHub não lê arquivos da pasta `/wiki/` diretamente — a aba **Wiki** usa um repositório Git separado (`<seu-repo>.wiki.git`). Para ativar a sincronização automática já configurada no workflow (`sync-wiki`):

1. No repositório do GitHub, confirme que **Settings → General → Features → Wikis** está marcado.
2. Abra a aba **Wiki** e crie uma primeira página qualquer (isso inicializa o repositório da wiki — necessário apenas uma vez).
3. Envie um push para `main` ou execute o workflow na aba **Actions**. O job `sync-wiki` copiará automaticamente todos os arquivos de `wiki/*.md` para a aba Wiki (incluindo `Home.md`, `_Sidebar.md` e `_Footer.md`).

Se preferir enviar manualmente pela linha de comando:

```bash
git clone https://github.com/SEU_USUARIO/SEU_REPOSITORIO.wiki.git
cp wiki/*.md SEU_REPOSITORIO.wiki/
cd SEU_REPOSITORIO.wiki
git add .
git commit -m "Publicar documentação da wiki do Finanças v3.1.3"
git push
```
