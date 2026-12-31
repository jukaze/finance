# Funcionalidades

Todas as funcionalidades abaixo estão disponíveis de forma equivalente nas versões **Web** (`index.html`) e **Android** (`Financas.java`).

## Menu Lateral e Ações Rápidas

- Navegação organizada por categorias, com **Configurações** fixo na última posição.
- No mobile abre como menu hambúrguer com fundo escurecido; em telas maiores (tablet/laptop) permanece como barra lateral fixa à esquerda.
- Seção de **Ações Rápidas** com atalhos diretos: **Novo Lançamento**, **Exportar do Mês**, **Nova Compra** e **Nova Mensalidade**.

## Visão Geral e Lançamentos

- Cadastro de **receitas** e **despesas** com data, descrição, categoria e valor.
- Indicadores (KPIs) calculados em tempo real: receitas, despesas, saldo líquido, taxa de economia e ticket médio.
- Gráficos interativos **Por Categoria** (rosca) e **Fluxo Mensal** (barras), clicáveis para filtrar os registros.
- Busca textual, filtros por tipo, categoria e período, ordenação e paginação (`15` itens por página).
- **Agrupamento de lançamentos (BETA)**: reúne receitas e despesas com a mesma descrição em um único grupo com saldo líquido calculado, permite alterar a categoria de todos os lançamentos do grupo de uma só vez e **adicionar um novo lançamento direto para o grupo** escolhendo tipo (`Despesa` ou `Receita`), categoria, data (padrão atual) e valor.
- Modos de visualização configuráveis: **Mínima** e **Padrão**.

## Cartão de Crédito

- Suporte a múltiplos cartões com nome, cor personalizada e dia de vencimento.
- Compras à vista (`1/1`) e parceladas, com acompanhamento da parcela atual, valor restante e projeção para os próximos 8 meses.
- Ações para **Lançar Fatura** (registra o total do ciclo como despesa nos lançamentos, preservando os itens vinculados), **Desfazer Fatura**, avançar ciclo em `+1 mês` e limpar compras quitadas.
- **Confirmação automática no vencimento**: ao abrir o app no dia do vencimento da fatura, caso existam compras no ciclo atual, uma janela pergunta se a fatura já foi paga, permitindo quitá-la diretamente.

## Mensalidades

- Cadastro de contas fixas e assinaturas com dia de vencimento, categoria, valor e forma de pagamento (**Cartão de Crédito** ou outros meios: `PIX / Conta`, `Débito Automático`, `Boleto`, `Dinheiro / Outros`).
- Controle de status mensal (**Pago**, **Pendente** ou **Pausada**), distribuição por categoria e barra de progresso do mês.
- Lançamento automático para o cartão selecionado ou diretamente em Lançamentos.

## Notificações e Lembretes Programáveis

- Lembretes para **faturas de cartão de crédito** (1 dia antes e no dia do vencimento quando houver compras no ciclo).
- Lembretes para **mensalidades ativas pendentes** (1 dia antes da cobrança).
- **Resumo financeiro mensal** enviado no último dia do mês com receitas, despesas e saldo do período.
- Em **Configurações → Notificações & Lembretes**, o usuário pode ligar/desligar cada categoria e definir o horário preferido usando seletor 100% personalizado (formato 24h):
  - Faturas: padrão `07:00`
  - Mensalidades: padrão `09:00`
  - Resumo mensal: padrão `20:00`
- No Android usa canal de notificação nativo (`financas_reminders`) com `AlarmManager` e `BroadcastReceiver` (`ReminderReceiver`) reagendado em boot e troca de fuso/horário.

## Lançamentos Similares (BETA)

Fluxo em **página dedicada** usando distância **Damerau-Levenshtein** para detectar descrições parecidas:

1. **Detecção e triagem**: exibe todos os grupos similares encontrados, com modo de **seleção múltipla** para ignorar diversos grupos de uma só vez.
2. **Fila de modificações**: nenhuma alteração é aplicada na hora; cada unificação escolhida vai para uma fila pendente onde pode ser editada ou removida.
3. **Revisão em etapas**: exibe a lista de todas as modificações que serão feitas; os itens ignorados ficam **ocultos por padrão** (com botão para mostrar/ocultar). É possível mover um item de modificações para ignorados ou o inverso (reabrindo o popup de escolha do nome unificado).
4. **Confirmação final**: janela de aviso alertando que a ação é irreversível, com opções de cancelar ou confirmar todas as alterações.

## Retrospectiva (BETA)

- Experiência interativa para análise **mensal** ou **anual** com transições suaves, entrada escalonada, barras/torres animadas e contagem progressiva dos valores.
- Etapas: Resumo inicial (com cartões de Receitas, Despesas e Saldo Líquido centralizados), Destaques do período (maior receita, maior despesa, ticket médio e dia de pico), Top Categorias, Receitas vs Despesas, Evolução Mensal (no modo anual) e Cartão Completo.
- **Evolução Mensal (modo anual)**: exibe tanto **Evolução Mensal de Receitas** quanto **Evolução Mensal de Despesas** com destaque do mês de pico, valores compactos acima das barras e resumo de maior/menor mês.
- **Cartão exportável**: gera o cartão visual completo (1080×1600 no mensal e 1080×1920 no anual) com faixa superior colorida recortada dentro dos cantos arredondados e sem textos de rodapé desnecessários, pronto para baixar em **PNG** ou **PDF**.

## Lixeira

- Registros excluídos vão para a Lixeira antes da remoção definitiva.
- Permite restauração individual ou em lote, preservando vínculos entre cartões, compras e faturas.

## Configurações

Os blocos de Configurações são agrupados por assunto:

- **Aparência e Preferências**: tema Monokai Pro (`Automático`, `Claro`, `Escuro`), modo de visualização e moeda (`R$`, `$`, `€`, `£`).
- **Notificações & Lembretes**: controle geral, alertas individuais e horários.
- **Relatórios**: exclusivamente exportações em **PDF** e **CSV**.
- **Ferramentas & Análises**: atalhos para **Similares (BETA)** e **Retrospectiva (BETA)**.
- **Backup & Dados**: exportar JSON, copiar JSON, importar arquivo/texto (Mesclar ou Substituir), lixeira e limpeza de dados.
- **Sobre o Aplicativo**: tela de Boas-vindas e visualizador integrado do `CHANGELOG.md`.

## Feedback de Carregamento

Qualquer operação pesada que possa travar momentaneamente a tela (importação/exportação JSON, geração de PDF/PNG, detecção de similares, retrospectiva, lixeira e limpeza) escurece a interface e exibe uma animação de carregamento centralizada feita do zero (SVG na Web e `Canvas`/`Path` com `ValueAnimator` no Android).
