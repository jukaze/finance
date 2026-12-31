# Finanças — Wiki

Bem-vindo à documentação completa do **Finanças** (v3.3.2), um aplicativo de controle financeiro pessoal **100% offline** com paridade entre **Web** (`index.html`) e **Android nativo em Java puro** (`Financas.java`).

## Navegação rápida

- [Funcionalidades](Funcionalidades) — Guia completo de cada tela e ferramenta do aplicativo.
- [Backup, Dados e Exportações](Backup-e-Dados) — Armazenamento local, backup automático, JSON v3 (incluindo legado), CSV e PDF gráfico.
- [Compilação Android](Compilacao-Android) — Como compilar o APK sem Gradle via `Makefile` (JDK 17 + Android SDK 35).
- [GitHub Actions e Pages](GitHub-Actions-e-Pages) — Publicação automática do APK nas Releases, hospedagem no GitHub Pages e como subir esta Wiki.
- [Arquitetura e Design](Arquitetura-e-Design) — Estrutura plana, tema Monokai Pro, componentes feitos do zero e paridade Web/Android.
- [Solução de Problemas](Solucao-de-Problemas) — Erros comuns (`keytool`, assinatura, Pages, permissões, notificações) e como resolver.

## Resumo da versão atual

| Item | Valor |
| --- | --- |
| Versão | `3.3.2` (`versionCode` `30302`) |
| Licença | Domínio público ([The Unlicense](../LICENSE)) |
| Web | Arquivo único `index.html` (HTML/CSS/JS puros, `localStorage`) |
| Android | Arquivo único `Financas.java` (Java puro, API 26+ / Android 8.0+) |
| Tema | Monokai Pro (`Automático`, `Claro` e `Escuro`) |
| Ícones | Exclusivamente SVG inline (Web) e `Canvas`/`Path` (Android) |
| Privacidade | Sem servidor próprio, sem login e sem envio de dados para terceiros |

## Por onde começar?

1. Para usar no navegador ou no celular sem compilar nada, veja a seção de publicação em [GitHub Actions e Pages](GitHub-Actions-e-Pages).
2. Para gerar o APK localmente no Linux, siga [Compilação Android](Compilacao-Android).
3. Para migrar backups antigos ou entender o formato de dados, consulte [Backup, Dados e Exportações](Backup-e-Dados).
