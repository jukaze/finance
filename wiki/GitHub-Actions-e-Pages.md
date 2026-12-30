# GitHub Actions, Releases e Pages

O repositório inclui o workflow [`.github/workflows/release-and-pages.yml`](../.github/workflows/release-and-pages.yml), que automatiza dois processos em paralelo:

1. **Hospedagem Web (`deploy-pages`)**: publica `index.html`, `CHANGELOG.md` e `LICENSE` (com `.nojekyll`) no **GitHub Pages** a cada push em `main` ou disparo manual.
2. **Compilação e Release Android (`build-and-release-apk`)**: instala JDK 17 e Android SDK 35 (com cache), compila e assina o APK via `make release`, gera `financas-v<versao>.apk` e `financas-v<versao>.apk.sha256`, extrai as notas do `CHANGELOG.md` e publica na aba **Releases**.

## Configuração inicial no GitHub

1. Abra **Settings → Actions → General**.
2. Em **Workflow permissions**, marque **Read and write permissions** e clique em **Save**.
3. Abra **Settings → Pages**.
4. Em **Build and deployment → Source**, selecione **GitHub Actions**.

## Secrets opcionais de assinatura

O workflow funciona **mesmo sem nenhum secret configurado**. Quando `ANDROID_KEYSTORE_BASE64` está vazio, o CI cria automaticamente uma keystore temporária válida com senha aleatória de 32 caracteres (`openssl rand -hex 16`), mascarada nos logs (`::add-mask::`).

> **Atenção:** sem uma keystore fixa, cada release terá uma assinatura diferente e o Android impedirá instalar a atualização por cima do APK anterior sem desinstalar antes.

Para usar sempre a mesma keystore nas releases:

```bash
keytool -genkeypair \
  -keystore release.keystore \
  -alias financas \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass "SUA_SENHA_MIN_6_CHARS" \
  -keypass "SUA_SENHA_MIN_6_CHARS" \
  -dname "CN=Financas,O=Financas,C=BR"

base64 -w 0 release.keystore > release.keystore.b64
```

Cadastre em **Settings → Secrets and variables → Actions**:

| Secret | Obrigatório | Função |
| --- | --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Não | Conteúdo de `release.keystore.b64` em uma linha |
| `ANDROID_KEYSTORE_PASSWORD` | Se usar keystore própria | Senha da keystore (**mínimo 6 caracteres**) |
| `ANDROID_KEY_ALIAS` | Não | Alias da chave (`financas` padrão com secret) |
| `ANDROID_KEY_PASSWORD` | Não | Senha da chave (**mínimo 6 caracteres**; se vazia, reutiliza `ANDROID_KEYSTORE_PASSWORD`) |

## Como o workflow evita o erro de senha curta do `keytool`

O erro `keytool error: java.lang.Exception: Key password must be at least 6 characters` acontece normalmente quando um secret não configurado vira string vazia (`""`) ou possui menos de 6 caracteres. Para impedir isso:

- Se **não** houver `ANDROID_KEYSTORE_BASE64`: o workflow ignora senhas vazias/curtas (emitindo aviso se houver valor curto) e gera automaticamente uma senha segura de 32 caracteres.
- Se **houver** `ANDROID_KEYSTORE_BASE64`: o workflow valida antes de executar `keytool`/`apksigner` e falha com mensagem clara indicando qual secret precisa ser ajustado.
- Em ambos os casos, as senhas são passadas via variáveis de ambiente (`-storepass:env` / `-keypass:env` e `--ks-pass env:` / `--key-pass env:`), e a keystore temporária é removida ao final (`if: always()`).

## Gatilhos de execução

- **Push na branch `main`**: atualiza o GitHub Pages e gera/atualiza a release correspondente à `VERSION_NAME` do `Makefile`.
- **Push de tag `v*`** (ex.: `v3.1.2`): compila e publica a release com o nome da tag.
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
git commit -m "Publicar documentação da wiki do Finanças v3.1.2"
git push
```
