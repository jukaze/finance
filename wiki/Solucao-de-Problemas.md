# Solução de Problemas

## `keytool error: java.lang.Exception: Key password must be at least 6 characters`

**Causa**: a senha passada para `-keypass` ou `-storepass` está vazia ou tem menos de 6 caracteres (comum quando um secret do GitHub não foi preenchido).

**Como resolver**:
- Se você usa `ANDROID_KEYSTORE_BASE64`, verifique em **Settings → Secrets and variables → Actions** se `ANDROID_KEYSTORE_PASSWORD` (e `ANDROID_KEY_PASSWORD`, caso exista) tem **pelo menos 6 caracteres**.
- Se você não precisa de assinatura fixa ainda, remova o secret `ANDROID_KEYSTORE_BASE64` — o workflow gerará automaticamente uma keystore temporária válida com senha aleatória de 32 caracteres.
- Localmente via `make`, passe `STORE_PASS` e `KEY_PASS` com pelo menos 6 caracteres ou deixe-os em branco para usar o padrão `android`.

## Android diz "App não instalado" ao atualizar por cima de uma versão antiga

**Causa**: o APK novo foi assinado com uma chave diferente da versão já instalada.

**Como resolver**:
- Use sempre a mesma keystore persistente via `ANDROID_KEYSTORE_BASE64` nas releases do GitHub Actions.
- Se estiver trocando de keystore temporária para fixa pela primeira vez, faça backup em JSON pelo app, desinstale a versão antiga, instale a nova e importe o backup.

## GitHub Actions falha ao publicar a Release (erro 403 / permissão negada)

**Como resolver**:
1. Acesse **Settings → Actions → General**.
2. Em **Workflow permissions**, selecione **Read and write permissions** e salve.
3. Reexecute o workflow na aba **Actions**.

## GitHub Pages não publica ou retorna 404

**Como resolver**:
1. Acesse **Settings → Pages**.
2. Em **Build and deployment → Source**, escolha **GitHub Actions** (não use "Deploy from a branch").
3. Faça um push em `main` ou dispare o workflow manualmente em **Actions → Release APK & Deploy GitHub Pages**.

## Lembretes ou notificações não aparecem no Android

- Confira em **Configurações → Notificações & Lembretes** se o interruptor geral e o tipo de lembrete estão ativados.
- No Android 13+, garanta que a permissão de notificações do sistema esteja concedida para o app **Finanças**.
- Alguns fabricantes restringem tarefas em segundo plano; desative otimização agressiva de bateria para o app caso os horários atrasem.

## Backup JSON não importa cartões ou faturas corretamente

- Certifique-se de que o arquivo é um JSON válido exportado pelo próprio Finanças (incluindo formatos v3 legados).
- Use **Mesclar** para adicionar itens sem apagar os atuais, ou **Substituir** para restaurar um backup completo do zero.

## Versão Web não salva ou não abre corretamente via `file://`

- Sirva a pasta por HTTP (`python3 -m http.server 3000` ou `npm run dev`) ou acesse via GitHub Pages (HTTPS). Alguns navegadores isolam ou restringem `localStorage` quando arquivos são abertos diretamente via `file://`.
