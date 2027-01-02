# Backup, Dados e Exportações

O Finanças mantém todos os dados localmente no dispositivo do usuário, sem banco de dados remoto ou conta online.

## Onde os dados ficam salvos

| Plataforma | Chave / Arquivo | Mecanismo |
| --- | --- | --- |
| Web | `financas_db_v1` / `kv` (`financas_data_v3`) | `IndexedDB` do navegador (com migração automática do `localStorage`) |
| Web (boas-vindas) | `financas_db_v1` / `kv` (`financas_welcome_seen_v2`) | `IndexedDB` do navegador (com migração automática do `localStorage`) |
| Android (dados) | `financas_data.json` | Armazenamento interno privado do app (`getFilesDir()`) |
| Android (preferências) | `financas_prefs` | `SharedPreferences` privado |

### Migração segura do `localStorage` para `IndexedDB` (Web)

Ao abrir a versão Web pela primeira vez a partir da v3.4.0, o aplicativo verifica automaticamente se existem registros legados em `localStorage` (`financas_data_v3` e `financas_welcome_seen_v2`), grava os dados no banco **IndexedDB** (`financas_db_v1`), confirma a integridade da gravação com leitura de verificação e mantém a cópia legada intacta até uma limpeza explícita em **Apagar Todos os Dados**. Caso o navegador bloqueie ou não suporte `IndexedDB`, há fallback automático para `localStorage`.

### Backup automático no Android

O app declara `Financas$FinancasBackupAgent` no `AndroidManifest.xml`, junto com as regras de `backup_rules.xml` e `data_extraction_rules.xml`, permitindo backup e restauração automática pelo sistema Android para `financas_prefs.xml` e `financas_data.json`.

## Portabilidade JSON (v3 e legado)

Disponível exclusivamente em **Configurações → Backup & Dados**:

- **Exportar `.json`**: salva o estado completo em arquivo (no Android usa apenas o *Storage Access Framework*, sem pedir permissão ampla de armazenamento).
- **Copiar JSON**: copia todo o backup para a área de transferência.
- **Importar arquivo ou texto**: aceita duas estratégias:
  - **Mesclar**: incorpora os novos registros preservando os existentes.
  - **Substituir**: troca todo o banco atual pelo conteúdo importado.

### Compatibilidade com backups JSON v3 legados

Tanto o parser Web quanto o Android convertem automaticamente backups antigos para o formato interno:

- IDs em texto (`tx-...`, `card-...`, `cc-...`, `sub-...`) são convertidos em IDs numéricos preservando vínculos entre cartões, faturas, compras e mensalidades.
- Lançamentos aceitam `isoDate`, `description`, `isCreditInvoice`, `invoiceCardId` e `invoicePurchases`.
- Compras de cartão aceitam `item`, `installmentValue`, `currentInstallment`, `totalInstallments`, `finished` e `startCycle`.
- Mensalidades aceitam `name`, `cardId`, `method` e `paid`.
- Moedas com espaços extras (ex.: `"R$ "`) são normalizadas automaticamente para `"R$"`.
- Itens aninhados na lixeira são preservados durante a migração.

## Exportação em CSV

- Codificação **UTF-8** com separador `;` (pronto para abrir em LibreOffice Calc e Excel).
- Permite exportar lançamentos (todos ou filtrados), cartão de crédito, mensalidades ou relatório completo.

## Exportação em PDF

O PDF é gerado 100% offline no cliente (Canvas/PDF nativo na Web e `android.graphics.pdf.PdfDocument` no Android):

- **Escopos de período**: mês atual, mês passado, últimos 3/6/12 meses ou intervalo personalizado.
- **Resumo no topo**: receitas, despesas e saldo do período, com cabeçalho escuro Monokai Pro e faixa amarela.
- **Modo agrupado opcional**: exibe nome do grupo e categoria no topo com o valor total alinhado à direita, e abaixo apenas data e valor de cada lançamento do grupo.
- **Duas páginas finais de gráficos**:
  1. Gráfico e tabela de **despesas e participação por categoria**.
  2. Gráfico e tabela de **receitas e participação por categoria**.
- **Exportação da Retrospectiva**: gera PDF de página única com o cartão visual completo (idêntico ao PNG).
