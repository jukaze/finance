# Changelog

## 3.4.0 - 2027-01-02 - 04:41: 5 mudanças

- Armazenamento Web migrado para **IndexedDB** com transição segura
  - Persistência da versão Web substituída de `localStorage` para **IndexedDB** (`financas_db_v1`) com fila de gravação sequencial e fallback automático caso o navegador restrinja o banco
  - Migração automática sem perda de dados: detecta e importa registros legados (`financas_data_v3` e `financas_welcome_seen_v2`), valida a integridade da gravação em round-trip antes de registrar a migração e preserva a cópia legada até limpeza explícita pelo usuário
- Ajuste de escala das bandeiras Visa e Mastercard (Web e Android)
  - Reduzido em 20% o tamanho da logo/bandeira **Visa** e ajustado o enquadramento e a escala da **Mastercard** para equivalência visual entre as duas bandeiras
- Atualização da documentação (`README.md` e Wiki) com os detalhes do armazenamento em IndexedDB
- Erros/bugs corrigidos nesta versão: 0
  - Versão e changelog sincronizados entre Web, Android e documentação

## 3.3.4 - 2026-12-31 - 06:29: 3 mudanças

- Edição de categoria nos grupos de lançamentos (Web e Android)
  - Formulário rápido "Adicionar neste grupo" passa a contar com campo editável de **Categoria** (pré-preenchido conforme o tipo selecionado e atualizado em tempo real)
  - Adicionado controle **Categoria do grupo** na janela do grupo para modificar e aplicar uma nova categoria a todos os lançamentos do grupo de uma só vez
- Erros/bugs corrigidos nesta versão: 0
  - Melhoria funcional sincronizada entre Web, Android e documentação

## 3.3.3 - 2026-12-31 - 06:19: 4 mudanças

- Grupos de lançamentos agora unificam despesas e receitas (Web e Android)
  - Agrupamento de Lançamentos (BETA) passa a agrupar registros pela descrição independente do tipo, reunindo receitas e despesas no mesmo grupo com contagem separada e saldo líquido calculado automaticamente
  - Janela do grupo passa a listar todas as receitas e despesas daquela descrição com totais separados de entradas, saídas e saldo do grupo
  - Formulário rápido "Adicionar neste grupo" ganha seletor de Tipo (`Despesa` ou `Receita`) com categoria e badge atualizados conforme o tipo escolhido
- Erros/bugs corrigidos nesta versão: 0
  - Melhoria funcional sincronizada entre Web, Android e documentação

## 3.3.2 - 2026-12-31 - 06:11: 3 mudanças

- Vetorização completa das 9 logos e bandeiras dos cartões (Web e Android)
  - Todas as logos e bandeiras enviadas (Nubank, Mercado Pago, Santander, Banco do Brasil, Caixa Econômica Federal, Bradesco, PicPay, Visa e Amex) convertidas em vetores puros (`SVG` inline na Web e `Canvas`/`Path` nativos no Android com preenchimento `EVEN_ODD` e cache em memória)
  - Removidas as imagens rasterizadas dos cartões e da etapa `drawable-nodpi/` do APK, garantindo nitidez em qualquer escala e adaptação automática ao contraste do cartão
- Erros/bugs corrigidos nesta versão: 0
  - Melhoria visual e estrutural sincronizada entre Web e Android

## 3.3.1 - 2026-12-31 - 05:59: 3 mudanças

- Substituição de logos e bandeiras de cartões
  - Identidades visuais de Nubank, Santander, Banco do Brasil, Caixa Econômica Federal, Bradesco, PicPay, Visa e Amex atualizadas conforme os modelos oficiais enviados
- Reordenamento e filtro por ciclo atual em Compras nos Cartões
  - Seção **Compras nos Cartões** movida para cima da seção de Projeção / Categorias da Fatura na aba Cartão de Crédito
  - Aba **Ativas** passa a exibir apenas compras com parcela ativa no ciclo do mês atual; demais compras não quitadas de ciclos futuros/outros meses passam a ser listadas na aba **Futuras**
- Erros/bugs corrigidos nesta versão: 0
  - Refinamentos visuais e de navegação de ciclo sincronizados entre Web e Android

## 3.3.0 - 2026-12-31 - 05:29: 7 mudanças

- Novo design realista dos cartões de crédito (Web e Android)
  - Cartões agora replicam cartões físicos reais com proporção oficial (`1.586:1`), gradiente, brilho sutil, chip metálico opcional e símbolo de aproximação
  - Posições de logo, bandeira e/ou apelido customizáveis entre os 4 cantos (com troca automática para evitar sobreposição) e pré-visualização ao vivo na criação e edição
- Presets e 11 logos/bandeiras vetoriais
  - Presets com cores reais dos bancos: Nubank (logo no canto superior esquerdo e bandeira no canto inferior direito), Mercado Pago, Santander, Banco do Brasil, Caixa Econômica Federal, Bradesco, PicPay e Personalizado
  - 11 logos/bandeiras vetoriais offline (SVG inline na Web e `Canvas`/`Path` no Android): Nubank, Mercado Pago, Santander, Banco do Brasil, Caixa Econômica Federal, Bradesco, PicPay, Visa, Mastercard, Amex e Hiper
- Janela de detalhes ao tocar no cartão
  - Exibe o cartão no topo e abaixo todas as informações e ações (vencimento, fatura atual, próximo mês, seletor de ciclo, `Lançar Fatura`, `Editar`, `+ Compra` e itens do ciclo clicáveis)
- Lista unificada de Compras nos Cartões
  - Passa a listar compras de todos os cartões com status calculado pelo ciclo de cada cartão, busca por nome do cartão e indicador colorido do cartão ao lado de cada descrição
- Erros/bugs corrigidos nesta versão: 0
  - Melhorias visuais e funcionais sincronizadas entre Web e Android

## 3.2.0 - 2026-12-31 - 05:08: 6 mudanças

- Remoção do modo de visualização Detalhada
  - Removidos formulário inline, tabela e barra de filtros exclusivos do modo Detalhado (Web e Android)
  - Preferências antigas salvas como `detalhada` são migradas automaticamente para o modo Padrão
- Renomeação da visualização Simples para Padrão
  - Rótulo atualizado em Configurações, documentação e comentários em Web e Android
- Barra de pesquisa com filtros integrados em Lançamentos Recentes
  - Botão e janela antiga de filtragem substituídos por uma barra de pesquisa com seletores de Tipo, Categoria, De e Até integrados
- Menus suspensos ancorados nos seletores
  - Seletores customizados agora abrem lista de opções logo abaixo do próprio botão (como um select nativo do navegador), invertendo automaticamente quando falta espaço inferior e com navegação por teclado na Web
- Erros/bugs corrigidos nesta versão: 0
  - Melhorias de interface e simplificação sincronizadas entre Web e Android

## 3.1.3 - 2026-12-30 - 19:12: 3 mudanças

- Inversão das cores da logo (Web, Favicon e Android)
  - Fundo da logo alterado para `#19181A` na barra lateral (Web e Android), no favicon SVG e no ícone adaptativo `ic_launcher.xml`
  - Símbolo em primeiro plano alterado para o gradiente amarelo-coral (`#FFD866` para `#FC9867`) mantendo traço vetorial idêntico entre Web e Android
- Erros/bugs corrigidos nesta versão: 0
  - Atualização visual sincronizada em todas as plataformas

## 3.1.2 - 2026-12-29 - 14:50: 4 mudanças

- Centralização dos cartões iniciais da Retrospectiva
  - Cartões de Receitas, Despesas e Saldo Líquido na primeira etapa da Retrospectiva agora ficam centralizados horizontalmente e com alinhamento interno simétrico
- Evolução Mensal de Receitas na Retrospectiva anual (Web e Android)
  - Etapa anual de torres passa a exibir ambos os gráficos empilhados: Evolução Mensal de Receitas e Evolução Mensal de Despesas com maior e menor mês
  - Cartão anual exportável em PNG e PDF (1080×1920) agora inclui a Evolução Mensal de Receitas acima da Evolução Mensal de Despesas com linhas de referência, valores compactos e destaque de pico
- Erros/bugs corrigidos nesta versão: 1
  - Corrigido alinhamento descentrado dos 3 cartões KPI iniciais dentro da etapa introdutória da Retrospectiva na Web

## 3.1.1 - 2026-12-29 - 14:44: 4 mudanças

- Ajustes visuais no cartão da Retrospectiva (Web e Android)
  - Aumentada a altura do cartão exportado (1080×1600) e o espaçamento interno entre blocos para evitar elementos apertados
  - Gráfico anual de torres redesenhado com altura maior, linhas de referência, rótulos numéricos compactos e destaque do mês de pico para evidenciar diferenças entre meses
- Correção de recorte e limpeza do cartão
  - Faixa colorida superior estritamente recortada dentro das bordas arredondadas do cartão sem vazar para fora
  - Removidos os textos "Monokai Pro" e "Gerado offline em Finanças" do rodapé do cartão
- Erros/bugs corrigidos nesta versão: 3
  - Corrigida proporção das torres no gráfico anual da retrospectiva (Web e Android)
  - Corrigido vazamento da barra colorida superior fora dos cantos arredondados do cartão
  - Corrigido espaçamento apertado entre seções no cartão exportado em PNG e PDF

## 3.1.0 - 2026-12-29 - 13:52: 6 mudanças

- Nova página dedicada para Lançamentos Similares (BETA)
  - Substitui o antigo popup por uma página própria mantendo a detecção por similaridade existente
  - Suporte a modo de seleção múltipla na etapa inicial para selecionar e ignorar diversos grupos de uma só vez
- Fila de modificações pendentes e revisão em etapas
  - As unificações escolhidas vão para uma fila aguardando confirmação final, com opção de editar ou remover itens da fila
  - Etapa de revisão exibindo todas as modificações que serão aplicadas nos lançamentos e mantendo os itens ignorados ocultos por padrão com botão para mostrar/ocultar
  - Permite remover itens da lista de modificações (movendo-os para ignorados) e mover itens ignorados para modificações abrindo o popup de escolha do nome unificado
- Confirmação final de ação irreversível
  - Janela final antes de aplicar alertando que as alterações são irreversíveis com opções de cancelar ou confirmar mudanças
- Erros/bugs corrigidos nesta versão: 0
  - Melhoria completa de fluxo sincronizada entre Web e Android

## 3.0.1 - 2026-12-29 - 13:28: 4 mudanças

- Reorganização dos blocos em Configurações por assunto
  - Bloco "Relatórios" dedicado exclusivamente às exportações em PDF e CSV
  - Novo bloco "Ferramentas & Análises" reunindo Similares (BETA) e Retrospectiva (BETA)
  - Novo bloco "Sobre o Aplicativo" agrupando Boas-vindas e Changelog
- Erros/bugs corrigidos nesta versão: 0
  - Melhoria estrutural mantendo Web e Android sincronizados

## 3.0.0 - 2026-12-29 - 13:11: 9 mudanças

- Notificações e lembretes financeiros programáveis
  - Lembretes de faturas de cartão de crédito 1 dia antes e no dia do vencimento quando houver compras no ciclo atual
  - Confirmação automática ao abrir o app no dia de vencimento da fatura perguntando se ela já foi paga (com opção de marcar como paga e lançar nas despesas)
  - Lembrete de mensalidades ativas pendentes enviado 1 dia antes da cobrança
  - Resumo financeiro enviado no último dia do mês com total de receitas, despesas e saldo do período
- Configuração de horários e permissões nas Configurações
  - Card dedicado "Notificações & Lembretes" com interruptor geral e controles individuais para faturas, mensalidades e resumo mensal
  - Seletor de horário 100% personalizado no tema Monokai Pro (padrões 07:00, 09:00 e 20:00), sem usar seletores nativos do sistema
  - Botão de permissão (Web Notification e POST_NOTIFICATIONS no Android 13+) e botão de teste imediato
- Agendamento nativo no Android e fallback na Web
  - AlarmManager com BroadcastReceiver (`ReminderReceiver`) e reagendamento automático após reinicialização, mudança de hora ou fuso horário
  - Fallback visual por toast na Web quando notificações do navegador não estiverem disponíveis ou permitidas
- Erros/bugs corrigidos nesta versão: 0
  - Nenhum erro corrigido; atualização focada no novo sistema de notificações e lembretes

## 2.5.0 - 2026-12-29 - 04:46: 7 mudanças

- Novo relatório PDF visual com resumo e agrupamento de lançamentos
  - Cabeçalho escuro Monokai Pro com faixa amarela, período e data/hora de emissão
  - Cartões de resumo no topo com Receitas no Período, Despesas no Período e Saldo do Período
  - Opção "Agrupar lançamentos similares" na janela de exportação PDF (ativada por padrão para lançamentos)
  - Cada grupo exibe nome, categoria e valor total à direita, com sub-tabela simplificada contendo apenas Data e Valor
- Páginas finais com gráficos de participação por categoria
  - Penúltima página dedicada a Despesas por Categoria com gráfico de rosca e tabela de participação (barra, percentual, quantidade e total)
  - Última página dedicada a Receitas por Categoria no mesmo formato, com estado vazio claro quando não houver registros
- Erros/bugs corrigidos nesta versão: 1
  - Corrigida limitação do PDF antigo que gerava apenas texto simples sem gráficos, acentuação nativa ou paginação com total de páginas

## 2.4.0 - 2026-12-29 - 04:31: 6 mudanças

- Tela de carregamento personalizada em ações pesadas
  - Overlay escuro com spinner animado em SVG (Web) e Canvas/Path com ValueAnimator (Android) no centro da tela
  - Controle por contagem de tarefas ativas evitando fechamento prematuro em operações encadeadas
- Execução assíncrona em Web e Android
  - No Android, leitura/gravação de arquivos, importação JSON, detecção de similares e geração de PDF/PNG rodam em thread separada
  - Na Web, ações bloqueantes cedem quadro antes de executar para exibir o carregamento suavemente
- Cobertura completa de operações demoradas
  - Aplicado em importação/exportação/cópia JSON, mesclagem e substituição, PDF, CSV, similares, retrospectiva, lixeira e limpeza de dados
- Erros/bugs corrigidos nesta versão: 1
  - Corrigido congelamento aparente da tela durante processamento de backups, relatórios e análises sem retorno visual

## 2.3.0 - 2026-12-29 - 04:26: 8 mudanças

- Adição rápida dentro da janela de lançamentos agrupados
  - Novo formulário integrado que herda descrição, categoria e tipo do grupo
  - Permite definir data (padrão atual) e valor, atualizando o grupo imediatamente
- Retrospectiva aprimorada com animações suaves e cartão exportável
  - Transições direcionais (deslizar e fade) com entrada escalonada, barras e torres animadas e contagem progressiva dos valores
  - Nova etapa de destaques com maior receita, maior despesa, ticket médio, categoria líder e dia de maior gasto
  - Cartão visual completo reunindo todos os dados do período com prévia na tela e exportação direta em PNG e PDF idênticos
- Barra lateral atualizada com Ações Rápidas
  - Seção Sobre removida do menu lateral e substituída por 4 ações rápidas: Novo Lançamento, Exportar do Mês, Nova Compra e Nova Mensalidade
  - Boas-vindas e Changelog permanecem acessíveis em Configurações; novo escopo Mês Atual adicionado à exportação PDF
- Erros/bugs corrigidos nesta versão: 2
  - Corrigida exportação PDF da retrospectiva que gerava apenas texto simples em vez do cartão visual completo
  - Corrigida ausência de atalho direto para exportar lançamentos do mês atual no PDF

## 2.2.0 - 2026-12-29 - 03:11: 7 mudanças

- Compatibilidade completa com backups JSON v3 legados e internos
  - Suporte a IDs em texto (`tx-...`, `card-...`, `cc-...`, `sub-...`) convertidos para IDs numéricos preservando vínculos entre cartões, faturas, compras e mensalidades
  - Mapeamento automático de campos de lançamentos (`isoDate`, `description`, `isCreditInvoice`, `invoiceCardId`, `invoicePurchases`) para o formato interno
  - Mapeamento automático de compras no cartão (`item`, `installmentValue`, `currentInstallment`, `totalInstallments`, `finished`, `startCycle`) com cálculo de ciclo inicial e valor total
  - Mapeamento automático de mensalidades (`name`, `cardId`, `method`, `paid`) preservando forma de pagamento e status pago no mês
  - Normalização de moeda com espaços extras (ex.: `"R$ "` para `"R$"`) e itens aninhados na lixeira
- Mesclagem e substituição sincronizadas entre Web e Android
  - Mesmo normalizador de duplo esquema aplicado em `index.html` e `Financas.java` para importação por arquivo ou texto
- Erros/bugs corrigidos nesta versão: 5
  - Corrigida perda de datas e descrições ao importar lançamentos no formato legado v3
  - Corrigida perda de vínculos de cartão e itens detalhados em faturas importadas
  - Corrigido cálculo zerado de compras parceladas sem `totalAmount` ou `startMonth` explícitos
  - Corrigida perda da forma de pagamento e do status pago ao importar mensalidades legadas
  - Corrigida falha na seleção de moeda causada por espaço em branco à direita em `prefs.currency`

## 2.1.0 - 2026-12-29 - 03:05: 7 mudanças

- Remoção total de emojis e glifos de sistema
  - Todos os ícones da interface web substituídos por SVGs inline no estilo Monokai Pro
  - Todos os ícones do app Android substituídos por ícones vetoriais desenhados em `Canvas`/`Path`
- Correções de design e componentes 100% do zero
  - Corrigida estilização de campos `input`, `textarea`, `chart-wrap`, `chart-legend`, `color-dot` e classes de cor Monokai Pro
  - Corrigido backdrop do menu hambúrguer mobile e adicionadas barras de rolagem personalizadas
  - Substituídos inputs numéricos nativos por seletor stepper customizado (`-` / `+`)
- Erros/bugs corrigidos nesta versão: 5
  - Corrigidos campos de texto e número sem estilo Monokai Pro por divergência de classe CSS
  - Corrigido backdrop invisível ao abrir o menu hambúrguer no mobile
  - Corrigida altura e legenda ausentes nos gráficos web
  - Corrigida ausência de cores semânticas nos KPIs e valores de lista
  - Removidos todos os emojis e glifos nativos de botões, seletores e tela de boas-vindas

## 2.0.0 - 2026-12-29 - 02:48: 12 mudanças

- Arquitetura unificada e estrutura plana de arquivos
  - App Android nativo em Java puro (`Financas.java`) sem Gradle, Kotlin, WebView ou bibliotecas externas
  - Versão web idêntica em arquivo único (`index.html`) com HTML, CSS e JavaScript puros e favicon SVG inline
  - Compilação direta para Debian 12+ via `Makefile` usando `aapt2`, `javac`, `d8`, `zipalign` e `apksigner` com JDK 17 e SDK baixados em `.build/`
- Navegação responsiva mobile-first e telas grandes
  - Menu hambúrguer agrupado por tipo (`Navegação`, `Ferramentas`, `Sobre`) com `Configurações` fixo na última posição
  - Barra lateral esquerda fixa em tablets e laptops mantendo o mesmo layout do menu hambúrguer
- Interface 100% personalizada no tema Monokai Pro
  - Suporte a tema `Automático`, `Claro` e `Escuro` selecionável nas Configurações
  - Componentes feitos do zero: menus suspensos, caixas de seleção, seletores de cor, data, mês e dia, modais, barras e notificações toast
  - Animações rápidas para transições de tela, abertura de menus e acionamento de botões
  - Proteção completa contra sobreposição das barras de status e navegação (`WindowInsets` e `safe-area-inset`)
- Backup em nuvem e portabilidade JSON v3
  - Backup automático nativo do Android via `BackupAgent`, `backup_rules.xml`, `data_extraction_rules.xml` e `BackupManager`
  - Exportar `.json`, copiar para área de transferência e importar arquivo ou texto com opção de `Mesclar` ou `Substituir`, disponíveis exclusivamente em Configurações
  - Uso exclusivo do Storage Access Framework no Android sem solicitar permissão de armazenamento
- Tela de boas-vindas e changelog integrado
  - Boas-vindas exibida automaticamente na primeira abertura e acessível novamente pelo menu e Configurações
  - Visualizador de `CHANGELOG.md` integrado preservando formatação de títulos, listas e sub-itens
- Módulos financeiros completos sincronizados entre Android e Web
  - Visão Geral & Lançamentos com KPIs, gráficos Donut e Fluxo Mensal interativos, filtros, paginação, agrupamento Beta e exportação PDF/CSV
  - Cartão de Crédito com ciclos independentes, compras futuras, parcelamento, projeção de 8 meses e lançamento/desfazer de fatura
  - Mensalidades com status mensal, lançamento automático para cartão ou despesas e progresso do mês
  - Lançamentos Similares (Beta) com detecção por distância Damerau-Levenshtein e mesclagem
  - Retrospectiva animada (Beta) mensal/anual com exportação em PNG e PDF
  - Lixeira completa com restauração individual, em lote e vínculo de cartões
- Erros/bugs corrigidos nesta versão: 4
  - Corrigido risco de sobreposição da interface pelas barras de status e navegação no Android 15 (edge-to-edge)
  - Corrigida perda de dados em importações parciais adicionando modo `Mesclar` além de `Substituir`
  - Corrigida consistência do favicon offline embutindo a logo SVG diretamente no `index.html`
  - Corrigida navegação em telas grandes mantendo menu fixo sem cortes de abas
