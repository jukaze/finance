package com.financas.app;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.Application;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.backup.BackupAgentHelper;
import android.app.backup.BackupManager;
import android.app.backup.FileBackupHelper;
import android.app.backup.SharedPreferencesBackupHelper;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.TypefaceSpan;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class Financas extends Activity {

    public static final String APP_VERSION = "3.3.0";
    public static final String PREFS_NAME = "financas_prefs";
    public static final String DATA_FILE = "financas_data.json";
    public static final String NOTIF_CHANNEL_ID = "financas_reminders";
    private static final String ACTION_REMINDER = "com.financas.app.ACTION_REMINDER";
    private static final String EXTRA_REMINDER_KIND = "kind";
    private static final String KEY_WELCOME_SEEN = "welcome_seen_v2";
    private static final int PAGE_SIZE = 15;

    private static final int REQ_EXPORT_JSON = 1001;
    private static final int REQ_IMPORT_JSON = 1002;
    private static final int REQ_EXPORT_CSV = 1003;
    private static final int REQ_EXPORT_PDF = 1004;
    private static final int REQ_EXPORT_PNG = 1005;
    private static final int REQ_POST_NOTIF = 1006;
    private static final int ALARM_REQ_INVOICE = 2001;
    private static final int ALARM_REQ_SUB = 2002;
    private static final int ALARM_REQ_MONTH = 2003;

    private static final String[] MONTH_SHORT = {"Jan", "Fev", "Mar", "Abr", "Mai", "Jun", "Jul", "Ago", "Set", "Out", "Nov", "Dez"};
    private static final String[] MONTH_LONG = {"Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho", "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"};
    private static final String[] CURRENCY_KEYS = {"R$", "$", "€", "£"};
    private static final String[] CURRENCY_LABELS = {"R$ (BRL)", "$ (USD)", "€ (EUR)", "£ (GBP)"};
    private static final String[] OTHER_PAY_METHODS = {"PIX / Conta", "Débito Automático", "Boleto", "Dinheiro / Outros"};
    private static final String[] COLOR_PALETTE = {
        "#ab9df2", "#78dce8", "#a9dc76", "#ff6188", "#fc9867", "#ffd866",
        "#7653b8", "#0e8a9c", "#4e8a26", "#d93860", "#c85e24", "#b8860b",
        "#f59e0b", "#14b8a6", "#3b82f6", "#ec4899", "#939293", "#64748b"
    };

    private static final String CHANGELOG_MD =
        "# Changelog\n\n" +
        "## 3.3.0 - 2026-12-31 - 05:29: 7 mudanças\n\n" +
        "- Novo design realista dos cartões de crédito (Web e Android)\n" +
        "  - Cartões agora replicam cartões físicos reais com proporção oficial (`1.586:1`), gradiente, brilho sutil, chip metálico opcional e símbolo de aproximação\n" +
        "  - Posições de logo, bandeira e/ou apelido customizáveis entre os 4 cantos (com troca automática para evitar sobreposição) e pré-visualização ao vivo na criação e edição\n" +
        "- Presets e 11 logos/bandeiras vetoriais\n" +
        "  - Presets com cores reais dos bancos: Nubank (logo no canto superior esquerdo e bandeira no canto inferior direito), Mercado Pago, Santander, Banco do Brasil, Caixa Econômica Federal, Bradesco, PicPay e Personalizado\n" +
        "  - 11 logos/bandeiras vetoriais offline (SVG inline na Web e `Canvas`/`Path` no Android): Nubank, Mercado Pago, Santander, Banco do Brasil, Caixa Econômica Federal, Bradesco, PicPay, Visa, Mastercard, Amex e Hiper\n" +
        "- Janela de detalhes ao tocar no cartão\n" +
        "  - Exibe o cartão no topo e abaixo todas as informações e ações (vencimento, fatura atual, próximo mês, seletor de ciclo, `Lançar Fatura`, `Editar`, `+ Compra` e itens do ciclo clicáveis)\n" +
        "- Lista unificada de Compras nos Cartões\n" +
        "  - Passa a listar compras de todos os cartões com status calculado pelo ciclo de cada cartão, busca por nome do cartão e indicador colorido do cartão ao lado de cada descrição\n" +
        "- Erros/bugs corrigidos nesta versão: 0\n" +
        "  - Melhorias visuais e funcionais sincronizadas entre Web e Android\n\n" +
        "## 3.2.0 - 2026-12-31 - 05:08: 6 mudanças\n\n" +
        "- Remoção do modo de visualização Detalhada\n" +
        "  - Removidos formulário inline, tabela e barra de filtros exclusivos do modo Detalhado (Web e Android)\n" +
        "  - Preferências antigas salvas como `detalhada` são migradas automaticamente para o modo Padrão\n" +
        "- Renomeação da visualização Simples para Padrão\n" +
        "  - Rótulo atualizado em Configurações, documentação e comentários em Web e Android\n" +
        "- Barra de pesquisa com filtros integrados em Lançamentos Recentes\n" +
        "  - Botão e janela antiga de filtragem substituídos por uma barra de pesquisa com seletores de Tipo, Categoria, De e Até integrados\n" +
        "- Menus suspensos ancorados nos seletores\n" +
        "  - Seletores customizados agora abrem lista de opções logo abaixo do próprio botão (como um select nativo do navegador), invertendo automaticamente quando falta espaço inferior e com navegação por teclado na Web\n" +
        "- Erros/bugs corrigidos nesta versão: 0\n" +
        "  - Melhorias de interface e simplificação sincronizadas entre Web e Android\n\n" +
        "## 3.1.3 - 2026-12-30 - 19:12: 3 mudanças\n\n" +
        "- Inversão das cores da logo (Web, Favicon e Android)\n" +
        "  - Fundo da logo alterado para `#19181A` na barra lateral (Web e Android), no favicon SVG e no ícone adaptativo `ic_launcher.xml`\n" +
        "  - Símbolo em primeiro plano alterado para o gradiente amarelo-coral (`#FFD866` para `#FC9867`) mantendo traço vetorial idêntico entre Web e Android\n" +
        "- Erros/bugs corrigidos nesta versão: 0\n" +
        "  - Atualização visual sincronizada em todas as plataformas\n\n" +
        "## 3.1.2 - 2026-12-29 - 14:50: 4 mudanças\n\n" +
        "- Centralização dos cartões iniciais da Retrospectiva\n" +
        "  - Cartões de Receitas, Despesas e Saldo Líquido na primeira etapa da Retrospectiva agora ficam centralizados horizontalmente e com alinhamento interno simétrico\n" +
        "- Evolução Mensal de Receitas na Retrospectiva anual (Web e Android)\n" +
        "  - Etapa anual de torres passa a exibir ambos os gráficos empilhados: Evolução Mensal de Receitas e Evolução Mensal de Despesas com maior e menor mês\n" +
        "  - Cartão anual exportável em PNG e PDF (1080×1920) agora inclui a Evolução Mensal de Receitas acima da Evolução Mensal de Despesas com linhas de referência, valores compactos e destaque de pico\n" +
        "- Erros/bugs corrigidos nesta versão: 1\n" +
        "  - Corrigido alinhamento descentrado dos 3 cartões KPI iniciais dentro da etapa introdutória da Retrospectiva na Web\n\n" +
        "## 3.1.1 - 2026-12-29 - 14:44: 4 mudanças\n\n" +
        "- Ajustes visuais no cartão da Retrospectiva (Web e Android)\n" +
        "  - Aumentada a altura do cartão exportado (1080×1600) e o espaçamento interno entre blocos para evitar elementos apertados\n" +
        "  - Gráfico anual de torres redesenhado com altura maior, linhas de referência, rótulos numéricos compactos e destaque do mês de pico para evidenciar diferenças entre meses\n" +
        "- Correção de recorte e limpeza do cartão\n" +
        "  - Faixa colorida superior estritamente recortada dentro das bordas arredondadas do cartão sem vazar para fora\n" +
        "  - Removidos os textos \"Monokai Pro\" e \"Gerado offline em Finanças\" do rodapé do cartão\n" +
        "- Erros/bugs corrigidos nesta versão: 3\n" +
        "  - Corrigida proporção das torres no gráfico anual da retrospectiva (Web e Android)\n" +
        "  - Corrigido vazamento da barra colorida superior fora dos cantos arredondados do cartão\n" +
        "  - Corrigido espaçamento apertado entre seções no cartão exportado em PNG e PDF\n\n" +
        "## 3.1.0 - 2026-12-29 - 13:52: 6 mudanças\n\n" +
        "- Nova página dedicada para Lançamentos Similares (BETA)\n" +
        "  - Substitui o antigo popup por uma página própria mantendo a detecção por similaridade existente\n" +
        "  - Suporte a modo de seleção múltipla na etapa inicial para selecionar e ignorar diversos grupos de uma só vez\n" +
        "- Fila de modificações pendentes e revisão em etapas\n" +
        "  - As unificações escolhidas vão para uma fila aguardando confirmação final, com opção de editar ou remover itens da fila\n" +
        "  - Etapa de revisão exibindo todas as modificações que serão aplicadas nos lançamentos e mantendo os itens ignorados ocultos por padrão com botão para mostrar/ocultar\n" +
        "  - Permite remover itens da lista de modificações (movendo-os para ignorados) e mover itens ignorados para modificações abrindo o popup de escolha do nome unificado\n" +
        "- Confirmação final de ação irreversível\n" +
        "  - Janela final antes de aplicar alertando que as alterações são irreversíveis com opções de cancelar ou confirmar mudanças\n" +
        "- Erros/bugs corrigidos nesta versão: 0\n" +
        "  - Melhoria completa de fluxo sincronizada entre Web e Android\n\n" +
        "## 3.0.1 - 2026-12-29 - 13:28: 4 mudanças\n\n" +
        "- Reorganização dos blocos em Configurações por assunto\n" +
        "  - Bloco \"Relatórios\" dedicado exclusivamente às exportações em PDF e CSV\n" +
        "  - Novo bloco \"Ferramentas & Análises\" reunindo Similares (BETA) e Retrospectiva (BETA)\n" +
        "  - Novo bloco \"Sobre o Aplicativo\" agrupando Boas-vindas e Changelog\n" +
        "- Erros/bugs corrigidos nesta versão: 0\n" +
        "  - Melhoria estrutural mantendo Web e Android sincronizados\n\n" +
        "## 3.0.0 - 2026-12-29 - 13:11: 9 mudanças\n\n" +
        "- Notificações e lembretes financeiros programáveis\n" +
        "  - Lembretes de faturas de cartão de crédito 1 dia antes e no dia do vencimento quando houver compras no ciclo atual\n" +
        "  - Confirmação automática ao abrir o app no dia de vencimento da fatura perguntando se ela já foi paga (com opção de marcar como paga e lançar nas despesas)\n" +
        "  - Lembrete de mensalidades ativas pendentes enviado 1 dia antes da cobrança\n" +
        "  - Resumo financeiro enviado no último dia do mês com total de receitas, despesas e saldo do período\n" +
        "- Configuração de horários e permissões nas Configurações\n" +
        "  - Card dedicado \"Notificações & Lembretes\" com interruptor geral e controles individuais para faturas, mensalidades e resumo mensal\n" +
        "  - Seletor de horário 100% personalizado no tema Monokai Pro (padrões 07:00, 09:00 e 20:00), sem usar seletores nativos do sistema\n" +
        "  - Botão de permissão (Web Notification e POST_NOTIFICATIONS no Android 13+) e botão de teste imediato\n" +
        "- Agendamento nativo no Android e fallback na Web\n" +
        "  - AlarmManager com BroadcastReceiver (`ReminderReceiver`) e reagendamento automático após reinicialização, mudança de hora ou fuso horário\n" +
        "  - Fallback visual por toast na Web quando notificações do navegador não estiverem disponíveis ou permitidas\n" +
        "- Erros/bugs corrigidos nesta versão: 0\n" +
        "  - Nenhum erro corrigido; atualização focada no novo sistema de notificações e lembretes\n\n" +
        "## 2.5.0 - 2026-12-29 - 04:46: 7 mudanças\n\n" +
        "- Novo relatório PDF visual com resumo e agrupamento de lançamentos\n" +
        "  - Cabeçalho escuro Monokai Pro com faixa amarela, período e data/hora de emissão\n" +
        "  - Cartões de resumo no topo com Receitas no Período, Despesas no Período e Saldo do Período\n" +
        "  - Opção \"Agrupar lançamentos similares\" na janela de exportação PDF (ativada por padrão para lançamentos)\n" +
        "  - Cada grupo exibe nome, categoria e valor total à direita, com sub-tabela simplificada contendo apenas Data e Valor\n" +
        "- Páginas finais com gráficos de participação por categoria\n" +
        "  - Penúltima página dedicada a Despesas por Categoria com gráfico de rosca e tabela de participação (barra, percentual, quantidade e total)\n" +
        "  - Última página dedicada a Receitas por Categoria no mesmo formato, com estado vazio claro quando não houver registros\n" +
        "- Erros/bugs corrigidos nesta versão: 1\n" +
        "  - Corrigida limitação do PDF antigo que gerava apenas texto simples sem gráficos, acentuação nativa ou paginação com total de páginas\n\n" +
        "## 2.4.0 - 2026-12-29 - 04:31: 6 mudanças\n\n" +
        "- Tela de carregamento personalizada em ações pesadas\n" +
        "  - Overlay escuro com spinner animado em SVG (Web) e Canvas/Path com ValueAnimator (Android) no centro da tela\n" +
        "  - Controle por contagem de tarefas ativas evitando fechamento prematuro em operações encadeadas\n" +
        "- Execução assíncrona em Web e Android\n" +
        "  - No Android, leitura/gravação de arquivos, importação JSON, detecção de similares e geração de PDF/PNG rodam em thread separada\n" +
        "  - Na Web, ações bloqueantes cedem quadro antes de executar para exibir o carregamento suavemente\n" +
        "- Cobertura completa de operações demoradas\n" +
        "  - Aplicado em importação/exportação/cópia JSON, mesclagem e substituição, PDF, CSV, similares, retrospectiva, lixeira e limpeza de dados\n" +
        "- Erros/bugs corrigidos nesta versão: 1\n" +
        "  - Corrigido congelamento aparente da tela durante processamento de backups, relatórios e análises sem retorno visual\n\n" +
        "## 2.3.0 - 2026-12-29 - 04:26: 8 mudanças\n\n" +
        "- Adição rápida dentro da janela de lançamentos agrupados\n" +
        "  - Novo formulário integrado que herda descrição, categoria e tipo do grupo\n" +
        "  - Permite definir data (padrão atual) e valor, atualizando o grupo imediatamente\n" +
        "- Retrospectiva aprimorada com animações suaves e cartão exportável\n" +
        "  - Transições direcionais (deslizar e fade) com entrada escalonada, barras e torres animadas e contagem progressiva dos valores\n" +
        "  - Nova etapa de destaques com maior receita, maior despesa, ticket médio, categoria líder e dia de maior gasto\n" +
        "  - Cartão visual completo reunindo todos os dados do período com prévia na tela e exportação direta em PNG e PDF idênticos\n" +
        "- Barra lateral atualizada com Ações Rápidas\n" +
        "  - Seção Sobre removida do menu lateral e substituída por 4 ações rápidas: Novo Lançamento, Exportar do Mês, Nova Compra e Nova Mensalidade\n" +
        "  - Boas-vindas e Changelog permanecem acessíveis em Configurações; novo escopo Mês Atual adicionado à exportação PDF\n" +
        "- Erros/bugs corrigidos nesta versão: 2\n" +
        "  - Corrigida exportação PDF da retrospectiva que gerava apenas texto simples em vez do cartão visual completo\n" +
        "  - Corrigida ausência de atalho direto para exportar lançamentos do mês atual no PDF\n\n" +
        "## 2.2.0 - 2026-12-29 - 03:11: 7 mudanças\n\n" +
        "- Compatibilidade completa com backups JSON v3 legados e internos\n" +
        "  - Suporte a IDs em texto (`tx-...`, `card-...`, `cc-...`, `sub-...`) convertidos para IDs numéricos preservando vínculos entre cartões, faturas, compras e mensalidades\n" +
        "  - Mapeamento automático de campos de lançamentos (`isoDate`, `description`, `isCreditInvoice`, `invoiceCardId`, `invoicePurchases`) para o formato interno\n" +
        "  - Mapeamento automático de compras no cartão (`item`, `installmentValue`, `currentInstallment`, `totalInstallments`, `finished`, `startCycle`) com cálculo de ciclo inicial e valor total\n" +
        "  - Mapeamento automático de mensalidades (`name`, `cardId`, `method`, `paid`) preservando forma de pagamento e status pago no mês\n" +
        "  - Normalização de moeda com espaços extras (ex.: `\"R$ \"` para `\"R$\"`) e itens aninhados na lixeira\n" +
        "- Mesclagem e substituição sincronizadas entre Web e Android\n" +
        "  - Mesmo normalizador de duplo esquema aplicado em `index.html` e `Financas.java` para importação por arquivo ou texto\n" +
        "- Erros/bugs corrigidos nesta versão: 5\n" +
        "  - Corrigida perda de datas e descrições ao importar lançamentos no formato legado v3\n" +
        "  - Corrigida perda de vínculos de cartão e itens detalhados em faturas importadas\n" +
        "  - Corrigido cálculo zerado de compras parceladas sem `totalAmount` ou `startMonth` explícitos\n" +
        "  - Corrigida perda da forma de pagamento e do status pago ao importar mensalidades legadas\n" +
        "  - Corrigida falha na seleção de moeda causada por espaço em branco à direita em `prefs.currency`\n\n" +
        "## 2.1.0 - 2026-12-29 - 03:05: 7 mudanças\n\n" +
        "- Remoção total de emojis e glifos de sistema\n" +
        "  - Todos os ícones da interface web substituídos por SVGs inline no estilo Monokai Pro\n" +
        "  - Todos os ícones do app Android substituídos por ícones vetoriais desenhados em `Canvas`/`Path`\n" +
        "- Correções de design e componentes 100% do zero\n" +
        "  - Corrigida estilização de campos `input`, `textarea`, `chart-wrap`, `chart-legend`, `color-dot` e classes de cor Monokai Pro\n" +
        "  - Corrigido backdrop do menu hambúrguer mobile e adicionadas barras de rolagem personalizadas\n" +
        "  - Substituídos inputs numéricos nativos por seletor stepper customizado (`-` / `+`)\n" +
        "- Erros/bugs corrigidos nesta versão: 5\n" +
        "  - Corrigidos campos de texto e número sem estilo Monokai Pro por divergência de classe CSS\n" +
        "  - Corrigido backdrop invisível ao abrir o menu hambúrguer no mobile\n" +
        "  - Corrigida altura e legenda ausentes nos gráficos web\n" +
        "  - Corrigida ausência de cores semânticas nos KPIs e valores de lista\n" +
        "  - Removidos todos os emojis e glifos nativos de botões, seletores e tela de boas-vindas\n\n" +
        "## 2.0.0 - 2026-12-29 - 02:48: 12 mudanças\n\n" +
        "- Arquitetura unificada e estrutura plana de arquivos\n" +
        "  - App Android nativo em Java puro (`Financas.java`) sem Gradle, Kotlin, WebView ou bibliotecas externas\n" +
        "  - Versão web idêntica em arquivo único (`index.html`) com HTML, CSS e JavaScript puros e favicon SVG inline\n" +
        "  - Compilação direta para Debian 12+ via `Makefile` usando `aapt2`, `javac`, `d8`, `zipalign` e `apksigner` com JDK 17 e SDK baixados em `.build/`\n" +
        "- Navegação responsiva mobile-first e telas grandes\n" +
        "  - Menu hambúrguer agrupado por tipo (`Navegação`, `Ferramentas`, `Sobre`) com `Configurações` fixo na última posição\n" +
        "  - Barra lateral esquerda fixa em tablets e laptops mantendo o mesmo layout do menu hambúrguer\n" +
        "- Interface 100% personalizada no tema Monokai Pro\n" +
        "  - Suporte a tema `Automático`, `Claro` e `Escuro` selecionável nas Configurações\n" +
        "  - Componentes feitos do zero: menus suspensos, caixas de seleção, seletores de cor, data, mês e dia, modais, barras e notificações toast\n" +
        "  - Animações rápidas para transições de tela, abertura de menus e acionamento de botões\n" +
        "  - Proteção completa contra sobreposição das barras de status e navegação (`WindowInsets` e `safe-area-inset`)\n" +
        "- Backup em nuvem e portabilidade JSON v3\n" +
        "  - Backup automático nativo do Android via `BackupAgent`, `backup_rules.xml`, `data_extraction_rules.xml` e `BackupManager`\n" +
        "  - Exportar `.json`, copiar para área de transferência e importar arquivo ou texto com opção de `Mesclar` ou `Substituir`, disponíveis exclusivamente em Configurações\n" +
        "  - Uso exclusivo do Storage Access Framework no Android sem solicitar permissão de armazenamento\n" +
        "- Tela de boas-vindas e changelog integrado\n" +
        "  - Boas-vindas exibida automaticamente na primeira abertura e acessível novamente pelo menu e Configurações\n" +
        "  - Visualizador de `CHANGELOG.md` integrado preservando formatação de títulos, listas e sub-itens\n" +
        "- Módulos financeiros completos sincronizados entre Android e Web\n" +
        "  - Visão Geral & Lançamentos com KPIs, gráficos Donut e Fluxo Mensal interativos, filtros, paginação, agrupamento Beta e exportação PDF/CSV\n" +
        "  - Cartão de Crédito com ciclos independentes, compras futuras, parcelamento, projeção de 8 meses e lançamento/desfazer de fatura\n" +
        "  - Mensalidades com status mensal, lançamento automático para cartão ou despesas e progresso do mês\n" +
        "  - Lançamentos Similares (Beta) com detecção por distância Damerau-Levenshtein e mesclagem\n" +
        "  - Retrospectiva animada (Beta) mensal/anual com exportação em PNG e PDF\n" +
        "  - Lixeira completa com restauração individual, em lote e vínculo de cartões\n" +
        "- Erros/bugs corrigidos nesta versão: 4\n" +
        "  - Corrigido risco de sobreposição da interface pelas barras de status e navegação no Android 15 (edge-to-edge)\n" +
        "  - Corrigida perda de dados em importações parciais adicionando modo `Mesclar` além de `Substituir`\n" +
        "  - Corrigida consistência do favicon offline embutindo a logo SVG diretamente no `index.html`\n" +
        "  - Corrigida navegação em telas grandes mantendo menu fixo sem cortes de abas\n";

    public static class FinancasApp extends Application {
        public FinancasApp() {}
    }

    public static class FinancasBackupAgent extends BackupAgentHelper {
        public FinancasBackupAgent() {}
        @Override
        public void onCreate() {
            addHelper("prefs", new SharedPreferencesBackupHelper(this, PREFS_NAME));
            addHelper("data", new FileBackupHelper(this, DATA_FILE));
        }
    }

    public static class ReminderReceiver extends BroadcastReceiver {
        public ReminderReceiver() {}
        @Override
        public void onReceive(Context context, Intent intent) {
            if (context == null || intent == null) return;
            String action = intent.getAction();
            JSONObject data = readStateFileStatic(context);
            if (data == null) return;
            ensureNotifChannelStatic(context);
            if (ACTION_REMINDER.equals(action)) {
                String kind = intent.getStringExtra(EXTRA_REMINDER_KIND);
                evaluateAndNotifyStatic(context, data, kind, Calendar.getInstance(), true);
                scheduleAllReminders(context, data);
            } else if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                    || Intent.ACTION_TIME_CHANGED.equals(action)
                    || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
                scheduleAllReminders(context, data);
            }
        }
    }

    // Theme palette (Monokai Pro Dark / Light)
    static class Palette {
        boolean dark;
        int bg, surface, surfaceAlt, fieldBg, text, textSoft, textMuted, border, borderStrong;
        int primary, onPrimary, primarySoft, income, incomeBg, expense, expenseBg, warning, warningBg, cyan, cyanBg, purple, purpleBg;

        static Palette of(boolean isDark) {
            Palette p = new Palette();
            p.dark = isDark;
            if (isDark) {
                p.bg = 0xFF221F22;
                p.surface = 0xFF2D2A2E;
                p.surfaceAlt = 0xFF363337;
                p.fieldBg = 0xFF19181A;
                p.text = 0xFFFCFCFA;
                p.textSoft = 0xFFC1C0C0;
                p.textMuted = 0xFF939293;
                p.border = 0xFF403E41;
                p.borderStrong = 0xFF5B595C;
                p.primary = 0xFFFFD866;
                p.onPrimary = 0xFF19181A;
                p.primarySoft = 0x26FFD866;
                p.income = 0xFFA9DC76;
                p.incomeBg = 0x26A9DC76;
                p.expense = 0xFFFF6188;
                p.expenseBg = 0x26FF6188;
                p.warning = 0xFFFC9867;
                p.warningBg = 0x26FC9867;
                p.cyan = 0xFF78DCE8;
                p.cyanBg = 0x2678DCE8;
                p.purple = 0xFFAB9DF2;
                p.purpleBg = 0x29AB9DF2;
            } else {
                p.bg = 0xFFFAF4F2;
                p.surface = 0xFFFFFFFF;
                p.surfaceAlt = 0xFFEDE7E5;
                p.fieldBg = 0xFFFCFAF9;
                p.text = 0xFF29242A;
                p.textSoft = 0xFF524D53;
                p.textMuted = 0xFF726D73;
                p.border = 0xFFE0D8D5;
                p.borderStrong = 0xFFC9C0BD;
                p.primary = 0xFF7653B8;
                p.onPrimary = 0xFFFCFCFA;
                p.primarySoft = 0x1E7653B8;
                p.income = 0xFF4E8A26;
                p.incomeBg = 0x1E4E8A26;
                p.expense = 0xFFD93860;
                p.expenseBg = 0x1ED93860;
                p.warning = 0xFFC85E24;
                p.warningBg = 0x1EC85E24;
                p.cyan = 0xFF0E8A9C;
                p.cyanBg = 0x1E0E8A9C;
                p.purple = 0xFF7653B8;
                p.purpleBg = 0x1E7653B8;
            }
            return p;
        }
    }

    // Data structures backed by JSONObject so JSON v3 round-trips cleanly
    private JSONObject state;
    private Palette pal;
    private SharedPreferences prefs;
    private BackupManager backupManager;
    private final Handler handler = new Handler(Looper.getMainLooper());

    // Navigation & UI state
    private String currentPage = "overview";
    private int txPage = 1;
    private String filterSearch = "";
    private String filterType = "all";
    private String filterCategory = "all";
    private String filterStart = "";
    private String filterEnd = "";
    private String sortKey = "date";
    private boolean sortAsc = false;
    private int selectedCardId = -1;
    private String ccFilter = "active";
    private String ccSearch = "";
    private String csvScope = "all";
    private String pdfScope = "filtered";
    private boolean pdfGroupSimilar = true;
    private String pdfTitle = "Finanças";
    private byte[] pendingPdfBytes = null;
    private byte[] pendingPngBytes = null;
    private boolean isWideLayout = false;
    private boolean drawerOpen = false;
    private int insetTop = 0, insetBottom = 0, insetLeft = 0, insetRight = 0;
    private final Set<String> sessionDismissedDueInvoices = new HashSet<>();
    private final List<DueInvoiceItem> dueInvoiceQueue = new ArrayList<>();
    private boolean dueInvoiceModalOpen = false;
    private boolean welcomeModalOpen = false;
    private String simStage = "select";
    private final List<SimGroup> simAllGroups = new ArrayList<>();
    private final Map<String, String> simQueue = new LinkedHashMap<>();
    private final Set<String> simStagedIgnored = new HashSet<>();
    private boolean simMultiMode = false;
    private final Set<String> simMultiSelected = new HashSet<>();
    private boolean simShowIgnoredInReview = false;

    // Root views
    private FrameLayout rootFrame;
    private LinearLayout shellLayout;
    private LinearLayout sidebarView;
    private View drawerBackdrop;
    private LinearLayout mainColumn;
    private TextView pageHeadingView;
    private ScrollView contentScroll;
    private LinearLayout contentContainer;
    private FrameLayout modalLayer;
    private FrameLayout loadingOverlay;
    private LinearLayout loadingCardView;
    private LoadingSpinnerView loadingSpinnerView;
    private TextView loadingTextView;
    private int loadingCount = 0;
    private LinearLayout toastView;
    private SvgIconView toastIconView;
    private TextView toastTextView;
    private Runnable toastHideRunnable;

    private interface StrCb { void on(String v); }
    private interface IntCb { void on(int v); }
    private interface BoolCb { void on(boolean v); }
    private interface VoidCb { void run(); }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        backupManager = new BackupManager(this);
        loadState();
        applyPalette();
        buildRootShell();
        setupInsets();
        updateSystemBarAppearance();
        renderCurrentPage();
        ensureNotifChannelStatic(this);
        scheduleAllReminders(this, state);
        checkScheduledNotificationsInApp();
        if (!prefs.getBoolean(KEY_WELCOME_SEEN, false)) {
            welcomeModalOpen = true;
            handler.postDelayed(new Runnable() {
                @Override public void run() { showWelcomeModal(); }
            }, 180);
        } else {
            handler.postDelayed(new Runnable() {
                @Override public void run() { promptDueInvoicesSequentially(); }
            }, 260);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (state != null) {
            checkScheduledNotificationsInApp();
            if (!welcomeModalOpen) {
                handler.postDelayed(new Runnable() {
                    @Override public void run() { promptDueInvoicesSequentially(); }
                }, 180);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_POST_NOTIF) {
            boolean granted = grantResults != null && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            showToast(granted ? "Permissão de notificações ativada" : "Permissão negada; avisos internos continuam ativos", granted ? "success" : "info");
            if (granted) scheduleAllReminders(this, state);
            if ("settings".equals(currentPage)) renderCurrentPage();
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        boolean wideNow = isScreenWide();
        applyPalette();
        updateSystemBarAppearance();
        if (wideNow != isWideLayout) {
            isWideLayout = wideNow;
            drawerOpen = false;
            buildRootShell();
            setupInsets();
        } else {
            refreshShellColors();
        }
        renderCurrentPage();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (modalLayer != null && modalLayer.getChildCount() > 0) {
            popModal();
            return;
        }
        if (!isWideLayout && drawerOpen) {
            closeDrawer();
            return;
        }
        if (!"overview".equals(currentPage)) {
            navigate("overview");
            return;
        }
        super.onBackPressed();
    }

    private boolean isScreenWide() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        float widthDp = dm.widthPixels / Math.max(1f, dm.density);
        return widthDp >= 720f;
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private void applyPalette() {
        String mode = getPrefsObj().optString("themeMode", "auto");
        boolean dark;
        if ("light".equals(mode)) dark = false;
        else if ("dark".equals(mode)) dark = true;
        else {
            int mask = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            dark = (mask == Configuration.UI_MODE_NIGHT_YES) || (mask == Configuration.UI_MODE_NIGHT_UNDEFINED);
        }
        pal = Palette.of(dark);
        try { getPrefsObj().put("theme", dark ? "dark" : "light"); } catch (JSONException ignored) {}
    }

    @SuppressWarnings("deprecation")
    private void updateSystemBarAppearance() {
        Window w = getWindow();
        if (w == null) return;
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        View decor = w.getDecorView();
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
            WindowInsetsController ctrl = w.getInsetsController();
            if (ctrl != null) {
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                ctrl.setSystemBarsAppearance(pal.dark ? 0 : mask, mask);
            }
        } else {
            int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if (!pal.dark) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            decor.setSystemUiVisibility(flags);
        }
    }

    private void setupInsets() {
        if (Build.VERSION.SDK_INT >= 30) {
            rootFrame.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                    Insets sys = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                    insetTop = sys.top;
                    insetBottom = sys.bottom;
                    insetLeft = sys.left;
                    insetRight = sys.right;
                    applyInsetsPadding();
                    return insets;
                }
            });
        } else {
            rootFrame.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                @SuppressWarnings("deprecation")
                public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                    insetTop = insets.getSystemWindowInsetTop();
                    insetBottom = insets.getSystemWindowInsetBottom();
                    insetLeft = insets.getSystemWindowInsetLeft();
                    insetRight = insets.getSystemWindowInsetRight();
                    applyInsetsPadding();
                    return insets;
                }
            });
        }
        rootFrame.requestApplyInsets();
    }

    private void applyInsetsPadding() {
        if (shellLayout != null) {
            shellLayout.setPadding(insetLeft, insetTop, insetRight, insetBottom);
        }
        if (modalLayer != null) {
            modalLayer.setPadding(insetLeft, insetTop, insetRight, insetBottom);
        }
        if (!isWideLayout && sidebarView != null) {
            sidebarView.setPadding(dp(12) + insetLeft, dp(14) + insetTop, dp(12), dp(14) + insetBottom);
        }
    }

    // =====================================================
    // PERSISTÊNCIA & BACKUP NATIVO + JSON V3
    // =====================================================
    private JSONObject makeDefaultState() {
        JSONObject root = new JSONObject();
        try {
            String ym = currentYM();
            root.put("app", "Finanças");
            root.put("version", 3);
            root.put("nextId", 3);
            JSONObject p = new JSONObject();
            p.put("themeMode", "auto");
            p.put("theme", "dark");
            p.put("currency", "R$");
            p.put("donutMode", "expense");
            p.put("viewMode", "simples");
            JSONObject mods = new JSONObject();
            mods.put("credit", true);
            mods.put("subscriptions", true);
            p.put("modules", mods);
            p.put("groupTransactionsBeta", false);
            p.put("ignoredSimilarGroups", new JSONArray());
            p.put("notifications", makeDefaultNotifPrefsStatic());
            root.put("prefs", p);
            root.put("transactions", new JSONArray());
            JSONArray cards = new JSONArray();
            JSONObject c1 = new JSONObject();
            JSONObject d1 = defaultCardDesign("Nubank", "#820AD1");
            c1.put("id", 1); c1.put("name", "Nubank"); c1.put("color", d1.optString("bg", "#820AD1")); c1.put("dueDay", 10); c1.put("cycleMonth", ym); c1.put("design", d1);
            JSONObject c2 = new JSONObject();
            JSONObject d2 = defaultCardDesign("Mercado Pago", "#009EE3");
            c2.put("id", 2); c2.put("name", "Mercado Pago"); c2.put("color", d2.optString("bg", "#009EE3")); c2.put("dueDay", 15); c2.put("cycleMonth", ym); c2.put("design", d2);
            cards.put(c1); cards.put(c2);
            root.put("creditCards", cards);
            root.put("creditPurchases", new JSONArray());
            root.put("subscriptions", new JSONArray());
            root.put("trash", new JSONArray());
        } catch (JSONException ignored) {}
        return root;
    }

    private void loadState() {
        File f = new File(getFilesDir(), DATA_FILE);
        if (f.exists()) {
            try {
                FileInputStream fis = new FileInputStream(f);
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = fis.read(buf)) > 0) bos.write(buf, 0, n);
                fis.close();
                String raw = bos.toString("UTF-8");
                state = normalizeState(new JSONObject(raw));
            } catch (Exception e) {
                state = makeDefaultState();
            }
        } else {
            state = makeDefaultState();
            saveState();
        }
        syncSelectedCard();
    }

    private void saveState() {
        try {
            state.put("app", "Finanças");
            state.put("version", 3);
            File f = new File(getFilesDir(), DATA_FILE);
            FileOutputStream fos = new FileOutputStream(f);
            fos.write(state.toString().getBytes(StandardCharsets.UTF_8));
            fos.flush();
            fos.close();
            if (backupManager != null) backupManager.dataChanged();
        } catch (Exception ignored) {}
    }

    private JSONObject normalizeState(JSONObject raw) {
        JSONObject def = makeDefaultState();
        if (raw == null) return def;
        try {
            JSONObject p = raw.optJSONObject("prefs");
            JSONObject dp = def.getJSONObject("prefs");
            if (p != null) {
                String tm = p.optString("themeMode", "");
                if (!"auto".equals(tm) && !"light".equals(tm) && !"dark".equals(tm)) {
                    String t = p.optString("theme", "auto");
                    tm = "light".equals(t) ? "light" : ("dark".equals(t) ? "dark" : "auto");
                }
                dp.put("themeMode", tm);
                String rawCur = p.optString("currency", "R$").trim();
                dp.put("currency", isValidCurrency(rawCur) ? rawCur : "R$");
                dp.put("donutMode", "income".equals(p.optString("donutMode")) ? "income" : "expense");
                String vm = p.optString("viewMode", "simples");
                dp.put("viewMode", "minima".equals(vm) ? "minima" : "simples");
                JSONObject m = p.optJSONObject("modules");
                if (m != null) {
                    dp.getJSONObject("modules").put("credit", m.optBoolean("credit", true));
                    dp.getJSONObject("modules").put("subscriptions", m.optBoolean("subscriptions", true));
                }
                dp.put("groupTransactionsBeta", p.optBoolean("groupTransactionsBeta", false));
                JSONArray ig = p.optJSONArray("ignoredSimilarGroups");
                if (ig != null) dp.put("ignoredSimilarGroups", ig);
                dp.put("notifications", normalizeNotifPrefsStatic(p.optJSONObject("notifications")));
            }

            final int[] seqId = {Math.max(1, raw.optInt("nextId", 1))};
            final Set<Integer> seenIds = new HashSet<>();

            // Cards (mapeando IDs string ou numéricos e nomes)
            Map<String, Integer> cardIdMap = new HashMap<>();
            Map<Integer, String> cardCycleMap = new HashMap<>();
            Map<String, Integer> cardNameMap = new HashMap<>();
            JSONArray rawCards = raw.optJSONArray("creditCards");
            if (rawCards == null) rawCards = def.getJSONArray("creditCards");
            JSONArray outCards = new JSONArray();
            for (int i = 0; i < rawCards.length(); i++) {
                JSONObject c = rawCards.optJSONObject(i);
                if (c == null) continue;
                String origId = c.has("id") && !c.isNull("id") ? String.valueOf(c.opt("id")) : "";
                int nid = allocNormId(c.opt("id"), seqId, seenIds);
                String name = c.optString("name", "Cartão").trim();
                if (name.isEmpty()) name = "Cartão";
                String color = c.optString("color", "");
                if (!color.matches("^#[0-9a-fA-F]{6}$")) color = "";
                int dueDay = Math.max(1, Math.min(31, c.optInt("dueDay", 10)));
                String cycle = c.optString("cycleMonth", "");
                if (!cycle.matches("^\\d{4}-\\d{2}$")) cycle = currentYM();
                if (!origId.isEmpty()) cardIdMap.put(origId, nid);
                cardIdMap.put(String.valueOf(nid), nid);
                cardCycleMap.put(nid, cycle);
                cardNameMap.put(normText(name), nid);
                JSONObject design = normalizeCardDesign(name, color, c.optJSONObject("design"));
                JSONObject nc = new JSONObject();
                nc.put("id", nid);
                nc.put("name", name);
                nc.put("color", design.optString("bg", "#820AD1"));
                nc.put("dueDay", dueDay);
                nc.put("cycleMonth", cycle);
                nc.put("design", design);
                outCards.put(nc);
            }
            def.put("creditCards", outCards);

            // Transactions
            JSONArray rawTx = raw.optJSONArray("transactions");
            JSONArray outTx = new JSONArray();
            if (rawTx != null) {
                for (int i = 0; i < rawTx.length(); i++) {
                    JSONObject t = rawTx.optJSONObject(i);
                    if (t == null) continue;
                    outTx.put(normalizeTxObj(t, seqId, seenIds, cardIdMap, cardCycleMap, cardNameMap, outCards));
                }
            }
            def.put("transactions", outTx);

            // Credit Purchases
            JSONArray rawCp = raw.optJSONArray("creditPurchases");
            JSONArray outCp = new JSONArray();
            if (rawCp != null) {
                for (int i = 0; i < rawCp.length(); i++) {
                    JSONObject cp = rawCp.optJSONObject(i);
                    if (cp == null) continue;
                    outCp.put(normalizePurchaseObj(cp, seqId, seenIds, cardIdMap, cardCycleMap, cardNameMap, outCards));
                }
            }
            def.put("creditPurchases", outCp);

            // Subscriptions
            JSONArray rawSubs = raw.optJSONArray("subscriptions");
            JSONArray outSubs = new JSONArray();
            if (rawSubs != null) {
                for (int i = 0; i < rawSubs.length(); i++) {
                    JSONObject s = rawSubs.optJSONObject(i);
                    if (s == null) continue;
                    outSubs.put(normalizeSubObj(s, seqId, seenIds, cardIdMap, cardNameMap, outCards));
                }
            }
            def.put("subscriptions", outSubs);

            // Trash
            JSONArray rawTrash = raw.optJSONArray("trash");
            JSONArray outTrash = new JSONArray();
            if (rawTrash != null) {
                for (int i = 0; i < rawTrash.length(); i++) {
                    JSONObject tr = rawTrash.optJSONObject(i);
                    if (tr == null) continue;
                    JSONObject nt = new JSONObject(tr.toString());
                    nt.put("id", allocNormId(tr.opt("id"), seqId, seenIds));
                    String kind = tr.optString("kind", tr.optString("type", "tx"));
                    nt.put("kind", kind);
                    JSONObject d = tr.optJSONObject("data");
                    if (d != null) {
                        if ("tx".equals(kind)) d = normalizeTxObj(d, seqId, seenIds, cardIdMap, cardCycleMap, cardNameMap, outCards);
                        else if ("cc".equals(kind)) d = normalizePurchaseObj(d, seqId, seenIds, cardIdMap, cardCycleMap, cardNameMap, outCards);
                        else if ("sub".equals(kind)) d = normalizeSubObj(d, seqId, seenIds, cardIdMap, cardNameMap, outCards);
                        nt.put("data", d);
                    }
                    if (!nt.has("label") || nt.optString("label").isEmpty()) {
                        nt.put("label", d != null ? d.optString("desc", d.optString("name", "Item")) : "Item");
                    }
                    outTrash.put(nt);
                }
            }
            def.put("trash", outTrash);
            def.put("nextId", seqId[0]);
        } catch (JSONException ignored) {}
        return def;
    }

    private int allocNormId(Object candidate, int[] seqId, Set<Integer> seenIds) {
        if (candidate != null && !JSONObject.NULL.equals(candidate)) {
            try {
                int n = (candidate instanceof Number) ? ((Number) candidate).intValue() : Integer.parseInt(String.valueOf(candidate).trim());
                if (n > 0 && !seenIds.contains(n)) {
                    seenIds.add(n);
                    if (n >= seqId[0]) seqId[0] = n + 1;
                    return n;
                }
            } catch (Exception ignored) {}
        }
        while (seenIds.contains(seqId[0])) seqId[0]++;
        int id = seqId[0]++;
        seenIds.add(id);
        return id;
    }

    private int resolveNormCardId(Object origCardId, String fallbackName, Map<String, Integer> cardIdMap, Map<String, Integer> cardNameMap, JSONArray outCards) {
        if (origCardId != null && !JSONObject.NULL.equals(origCardId)) {
            String key = String.valueOf(origCardId).trim();
            if (!key.isEmpty() && cardIdMap.containsKey(key)) return cardIdMap.get(key);
        }
        if (fallbackName != null && !fallbackName.trim().isEmpty()) {
            String nk = normText(fallbackName);
            if (cardNameMap.containsKey(nk)) return cardNameMap.get(nk);
        }
        return outCards.length() > 0 ? outCards.optJSONObject(0).optInt("id", 0) : 0;
    }

    private JSONObject normalizeTxObj(JSONObject t, int[] seqId, Set<Integer> seenIds,
                                      Map<String, Integer> cardIdMap, Map<Integer, String> cardCycleMap,
                                      Map<String, Integer> cardNameMap, JSONArray outCards) throws JSONException {
        JSONObject nt = new JSONObject();
        nt.put("id", allocNormId(t.opt("id"), seqId, seenIds));
        String rawDate = t.optString("date", "");
        if (rawDate.isEmpty()) rawDate = t.optString("isoDate", "");
        nt.put("date", rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$") ? rawDate : todayISO());
        String desc = t.has("desc") && !t.isNull("desc") ? t.optString("desc") : t.optString("description", "Sem descrição");
        nt.put("desc", desc);
        nt.put("category", t.optString("category", "Outros").isEmpty() ? "Outros" : t.optString("category", "Outros"));
        nt.put("type", "income".equals(t.optString("type")) ? "income" : "expense");
        nt.put("amount", Math.abs(t.optDouble("amount", 0)));
        boolean isInv = "cc_invoice".equals(t.optString("source")) || t.optBoolean("isCreditInvoice", false);
        if (isInv) nt.put("source", "cc_invoice");
        else if (!t.optString("source", "").isEmpty()) nt.put("source", t.optString("source"));

        int cid = 0;
        if (t.has("cardId") && !t.isNull("cardId") && !String.valueOf(t.opt("cardId")).isEmpty()) {
            cid = resolveNormCardId(t.opt("cardId"), t.optString("invoiceCardName", ""), cardIdMap, cardNameMap, outCards);
        } else if (t.has("invoiceCardId") && !t.isNull("invoiceCardId") && !String.valueOf(t.opt("invoiceCardId")).isEmpty()) {
            cid = resolveNormCardId(t.opt("invoiceCardId"), t.optString("invoiceCardName", ""), cardIdMap, cardNameMap, outCards);
        } else if (isInv && !t.optString("invoiceCardName", "").isEmpty()) {
            cid = resolveNormCardId(null, t.optString("invoiceCardName", ""), cardIdMap, cardNameMap, outCards);
        }
        if (cid > 0) nt.put("cardId", cid);

        String cyc = t.optString("cycleMonth", "");
        if (!cyc.matches("^\\d{4}-\\d{2}$") && isInv && cid > 0 && cardCycleMap.containsKey(cid)) {
            cyc = cardCycleMap.get(cid);
        }
        if (cyc.matches("^\\d{4}-\\d{2}$")) nt.put("cycleMonth", cyc);

        JSONArray invItems = t.optJSONArray("invoiceItems");
        JSONArray invPurch = t.optJSONArray("invoicePurchases");
        if (invItems != null) {
            JSONArray outInv = new JSONArray();
            for (int j = 0; j < invItems.length(); j++) {
                JSONObject it = invItems.optJSONObject(j);
                if (it == null) continue;
                JSONObject ni = new JSONObject();
                ni.put("desc", it.has("desc") ? it.optString("desc") : it.optString("item", "Compra"));
                ni.put("category", it.optString("category", "Outros"));
                ni.put("amount", Math.abs(it.has("amount") ? it.optDouble("amount", 0) : it.optDouble("installmentValue", 0)));
                int tot = Math.max(1, it.optInt("totalInstallments", 1));
                int cur = Math.max(1, Math.min(tot, it.optInt("currentInstallment", 1)));
                ni.put("instLabel", it.optString("instLabel", tot > 1 ? cur + "/" + tot : "À vista"));
                outInv.put(ni);
            }
            nt.put("invoiceItems", outInv);
        } else if (invPurch != null) {
            JSONArray outInv = new JSONArray();
            for (int j = 0; j < invPurch.length(); j++) {
                JSONObject it = invPurch.optJSONObject(j);
                if (it == null) continue;
                int tot = Math.max(1, it.optInt("totalInstallments", 1));
                int cur = Math.max(1, Math.min(tot, it.optInt("currentInstallment", 1)));
                JSONObject ni = new JSONObject();
                ni.put("desc", it.optString("item", it.optString("desc", "Compra")));
                ni.put("category", it.optString("category", "Outros"));
                ni.put("amount", Math.abs(it.has("installmentValue") ? it.optDouble("installmentValue", 0) : it.optDouble("amount", 0)));
                ni.put("instLabel", tot > 1 ? cur + "/" + tot : "À vista");
                outInv.put(ni);
            }
            nt.put("invoiceItems", outInv);
        }
        return nt;
    }

    private JSONObject normalizePurchaseObj(JSONObject cp, int[] seqId, Set<Integer> seenIds,
                                            Map<String, Integer> cardIdMap, Map<Integer, String> cardCycleMap,
                                            Map<String, Integer> cardNameMap, JSONArray outCards) throws JSONException {
        int cid = resolveNormCardId(cp.opt("cardId"), null, cardIdMap, cardNameMap, outCards);
        String cardCycle = cardCycleMap.containsKey(cid) ? cardCycleMap.get(cid) : currentYM();
        boolean isLegacy = cp.has("totalInstallments") || cp.has("installmentValue") || cp.has("currentInstallment") || cp.has("item");
        int installments = Math.max(1, cp.has("installments") ? cp.optInt("installments", 1) : cp.optInt("totalInstallments", 1));
        int curInst = Math.max(1, Math.min(installments, cp.optInt("currentInstallment", 1)));
        double totalAmount;
        if (cp.has("totalAmount") && !cp.isNull("totalAmount")) totalAmount = Math.abs(cp.optDouble("totalAmount", 0));
        else if (cp.has("installmentValue") && !cp.isNull("installmentValue")) totalAmount = Math.abs(cp.optDouble("installmentValue", 0)) * installments;
        else totalAmount = Math.abs(cp.optDouble("amount", 0));
        totalAmount = Math.round(totalAmount * 100.0) / 100.0;

        String sm = cp.optString("startMonth", "");
        if (!sm.matches("^\\d{4}-\\d{2}$")) sm = cp.optString("startCycle", "");
        if (!sm.matches("^\\d{4}-\\d{2}$")) sm = isLegacy ? addMonthsYM(cardCycle, -(curInst - 1)) : cardCycle;

        String date = cp.optString("date", "");
        if (!date.matches("^\\d{4}-\\d{2}-\\d{2}$")) date = sm + "-01";

        JSONObject np = new JSONObject();
        np.put("id", allocNormId(cp.opt("id"), seqId, seenIds));
        np.put("cardId", cid);
        np.put("desc", cp.has("desc") && !cp.isNull("desc") ? cp.optString("desc") : cp.optString("item", "Compra"));
        np.put("category", cp.optString("category", "Outros").isEmpty() ? "Outros" : cp.optString("category", "Outros"));
        np.put("totalAmount", totalAmount);
        np.put("installments", installments);
        np.put("startMonth", sm);
        np.put("paidInstallments", Math.max(0, cp.has("paidInstallments") ? cp.optInt("paidInstallments", 0) : (curInst - 1)));
        np.put("date", date);
        np.put("settled", cp.has("settled") ? cp.optBoolean("settled", false) : cp.optBoolean("finished", false));
        return np;
    }

    private JSONObject normalizeSubObj(JSONObject s, int[] seqId, Set<Integer> seenIds,
                                       Map<String, Integer> cardIdMap, Map<String, Integer> cardNameMap,
                                       JSONArray outCards) throws JSONException {
        String pm = s.optString("paymentMethod", "");
        if (pm.isEmpty()) {
            String rawCid = s.has("cardId") && !s.isNull("cardId") ? String.valueOf(s.opt("cardId")).trim() : "";
            String rawMethod = s.optString("method", "").trim();
            if (!rawCid.isEmpty()) {
                int mapped = resolveNormCardId(rawCid, rawMethod, cardIdMap, cardNameMap, outCards);
                pm = mapped > 0 ? "CARD:" + mapped : "PIX / Conta";
            } else if (!rawMethod.isEmpty() && cardNameMap.containsKey(normText(rawMethod))) {
                pm = "CARD:" + cardNameMap.get(normText(rawMethod));
            } else if (rawMethod.isEmpty() || "PIX".equalsIgnoreCase(rawMethod)) {
                pm = "PIX / Conta";
            } else {
                pm = rawMethod;
            }
        }
        String llm = s.optString("lastLaunchedMonth", "");
        if (!llm.matches("^\\d{4}-\\d{2}$")) llm = s.optBoolean("paid", false) ? currentYM() : "";
        JSONObject ns = new JSONObject();
        ns.put("id", allocNormId(s.opt("id"), seqId, seenIds));
        ns.put("desc", s.has("desc") && !s.isNull("desc") ? s.optString("desc") : s.optString("name", "Mensalidade"));
        ns.put("category", s.optString("category", "Assinaturas").isEmpty() ? "Assinaturas" : s.optString("category", "Assinaturas"));
        ns.put("amount", Math.abs(s.optDouble("amount", 0)));
        ns.put("dueDay", Math.max(1, Math.min(31, s.optInt("dueDay", 10))));
        ns.put("paymentMethod", pm);
        ns.put("active", s.optBoolean("active", true));
        ns.put("lastLaunchedMonth", llm);
        return ns;
    }

    private int nextId() {
        int id = state.optInt("nextId", 1);
        try { state.put("nextId", id + 1); } catch (JSONException ignored) {}
        return id;
    }

    private JSONObject getPrefsObj() {
        JSONObject p = state.optJSONObject("prefs");
        if (p == null) {
            p = new JSONObject();
            try { state.put("prefs", p); } catch (JSONException ignored) {}
        }
        return p;
    }

    private JSONObject getModulesObj() {
        JSONObject p = getPrefsObj();
        JSONObject m = p.optJSONObject("modules");
        if (m == null) {
            m = new JSONObject();
            try { m.put("credit", true); m.put("subscriptions", true); p.put("modules", m); } catch (JSONException ignored) {}
        }
        return m;
    }

    private JSONArray arr(String key) {
        JSONArray a = state.optJSONArray(key);
        if (a == null) {
            a = new JSONArray();
            try { state.put(key, a); } catch (JSONException ignored) {}
        }
        return a;
    }

    private void syncSelectedCard() {
        JSONArray cards = arr("creditCards");
        if (cards.length() == 0) { selectedCardId = -1; return; }
        for (int i = 0; i < cards.length(); i++) {
            JSONObject c = cards.optJSONObject(i);
            if (c != null && c.optInt("id") == selectedCardId) return;
        }
        selectedCardId = cards.optJSONObject(0).optInt("id", -1);
    }

    private JSONObject findById(String arrKey, int id) {
        JSONArray a = arr(arrKey);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && o.optInt("id", -1) == id) return o;
        }
        return null;
    }

    private void removeById(String arrKey, int id) {
        JSONArray a = arr(arrKey);
        JSONArray next = new JSONArray();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && o.optInt("id", -1) != id) next.put(o);
        }
        try { state.put(arrKey, next); } catch (JSONException ignored) {}
    }

    private boolean isValidCurrency(String s) {
        for (String k : CURRENCY_KEYS) if (k.equals(s)) return true;
        return false;
    }

    private String currency() { return getPrefsObj().optString("currency", "R$"); }
    private String viewMode() { return getPrefsObj().optString("viewMode", "simples"); }
    private boolean groupBeta() { return getPrefsObj().optBoolean("groupTransactionsBeta", false); }

    private String fmtMoney(double v) {
        DecimalFormatSymbols sym = new DecimalFormatSymbols(new Locale("pt", "BR"));
        sym.setGroupingSeparator('.');
        sym.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0.00", sym);
        return (v < 0 ? "-" : "") + currency() + " " + df.format(Math.abs(v));
    }

    private double parseAmount(String raw) {
        if (raw == null) return 0;
        String s = raw.trim().replaceAll("[^0-9.,-]", "");
        if (s.isEmpty()) return 0;
        if (s.contains(",") && s.contains(".")) {
            if (s.lastIndexOf(',') > s.lastIndexOf('.')) s = s.replace(".", "").replace(",", ".");
            else s = s.replace(",", "");
        } else if (s.contains(",")) {
            s = s.replace(",", ".");
        }
        try { return Math.abs(Double.parseDouble(s)); } catch (NumberFormatException e) { return 0; }
    }

    private String normText(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ");
    }

    private String todayISO() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private String currentYM() {
        return new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
    }

    private String addMonthsYM(String ym, int delta) {
        try {
            String[] p = ym.split("-");
            Calendar cal = Calendar.getInstance();
            cal.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1 + delta, 1);
            return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1);
        } catch (Exception e) { return currentYM(); }
    }

    private int diffMonthsYM(String fromYm, String toYm) {
        try {
            String[] a = fromYm.split("-");
            String[] b = toYm.split("-");
            return (Integer.parseInt(b[0]) - Integer.parseInt(a[0])) * 12 + (Integer.parseInt(b[1]) - Integer.parseInt(a[1]));
        } catch (Exception e) { return 0; }
    }

    private String formatYM(String ym) {
        if (ym == null || ym.length() < 7) return ym == null ? "" : ym;
        try {
            String[] p = ym.split("-");
            int m = Integer.parseInt(p[1]);
            return MONTH_SHORT[Math.max(0, Math.min(11, m - 1))] + "/" + p[0];
        } catch (Exception e) { return ym; }
    }

    private String formatYMLong(String ym) {
        if (ym == null || ym.length() < 7) return ym == null ? "" : ym;
        try {
            String[] p = ym.split("-");
            int m = Integer.parseInt(p[1]);
            return MONTH_LONG[Math.max(0, Math.min(11, m - 1))] + " " + p[0];
        } catch (Exception e) { return ym; }
    }

    private String formatDateBR(String iso) {
        if (iso == null || iso.length() < 10) return iso == null ? "" : iso;
        String[] p = iso.split("-");
        if (p.length != 3) return iso;
        return p[2] + "/" + p[1] + "/" + p[0];
    }

    private int parseColorSafe(String hex, int fallback) {
        try { return Color.parseColor(hex); } catch (Exception e) { return fallback; }
    }

    private String payMethodLabel(String pm) {
        if (pm != null && pm.startsWith("CARD:")) {
            try {
                int cid = Integer.parseInt(pm.substring(5));
                JSONObject c = findById("creditCards", cid);
                return c != null ? "Cartão: " + c.optString("name") : "Cartão removido";
            } catch (Exception ignored) {}
        }
        return (pm == null || pm.isEmpty()) ? "PIX / Conta" : pm;
    }

    // =====================================================
    // SHELL: HAMBURGER DRAWER / FIXED LEFT SIDEBAR
    // =====================================================
    private void buildRootShell() {
        isWideLayout = isScreenWide();
        rootFrame = new FrameLayout(this);
        rootFrame.setBackgroundColor(pal.bg);

        shellLayout = new LinearLayout(this);
        shellLayout.setOrientation(LinearLayout.HORIZONTAL);
        rootFrame.addView(shellLayout, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        sidebarView = new LinearLayout(this);
        sidebarView.setOrientation(LinearLayout.VERTICAL);
        sidebarView.setBackgroundColor(pal.surface);
        sidebarView.setPadding(dp(12), dp(14), dp(12), dp(14));

        if (isWideLayout) {
            shellLayout.addView(sidebarView, new LinearLayout.LayoutParams(dp(250), ViewGroup.LayoutParams.MATCH_PARENT));
            View div = new View(this);
            div.setBackgroundColor(pal.border);
            shellLayout.addView(div, new LinearLayout.LayoutParams(dp(1), ViewGroup.LayoutParams.MATCH_PARENT));
        }

        mainColumn = new LinearLayout(this);
        mainColumn.setOrientation(LinearLayout.VERTICAL);
        mainColumn.setBackgroundColor(pal.bg);
        shellLayout.addView(mainColumn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        // Topbar
        LinearLayout topbar = new LinearLayout(this);
        topbar.setOrientation(LinearLayout.HORIZONTAL);
        topbar.setGravity(Gravity.CENTER_VERTICAL);
        topbar.setPadding(dp(14), dp(10), dp(14), dp(10));
        topbar.setBackgroundColor(pal.bg);

        if (!isWideLayout) {
            View ham = makeIconBtn("menu", 38, 19, pal.text, pal.surfaceAlt, pal.borderStrong, new View.OnClickListener() {
                @Override public void onClick(View v) { openDrawer(); }
            });
            LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(38), dp(38));
            hlp.rightMargin = dp(10);
            topbar.addView(ham, hlp);
        }

        pageHeadingView = new TextView(this);
        pageHeadingView.setText("Visão Geral & Lançamentos");
        pageHeadingView.setTextColor(pal.text);
        pageHeadingView.setTextSize(18);
        pageHeadingView.setTypeface(Typeface.DEFAULT_BOLD);
        pageHeadingView.setSingleLine(true);
        pageHeadingView.setEllipsize(TextUtils.TruncateAt.END);
        topbar.addView(pageHeadingView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView addBtn = makeButton("+ Novo", true, new View.OnClickListener() {
            @Override public void onClick(View v) { showQuickAddModal(null); }
        });
        addBtn.setPadding(dp(14), dp(7), dp(14), dp(7));
        topbar.addView(addBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        mainColumn.addView(topbar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View topDiv = new View(this);
        topDiv.setBackgroundColor(pal.border);
        mainColumn.addView(topDiv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        contentScroll = new ScrollView(this);
        contentScroll.setFillViewport(true);
        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(dp(14), dp(14), dp(14), dp(28));
        contentScroll.addView(contentContainer, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        mainColumn.addView(contentScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        if (!isWideLayout) {
            drawerBackdrop = new View(this);
            drawerBackdrop.setBackgroundColor(0x99000000);
            drawerBackdrop.setVisibility(View.GONE);
            drawerBackdrop.setAlpha(0f);
            drawerBackdrop.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { closeDrawer(); }
            });
            rootFrame.addView(drawerBackdrop, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(dp(265), ViewGroup.LayoutParams.MATCH_PARENT);
            dlp.gravity = Gravity.START;
            sidebarView.setVisibility(View.GONE);
            sidebarView.setTranslationX(-dp(275));
            rootFrame.addView(sidebarView, dlp);
        }

        modalLayer = new FrameLayout(this);
        rootFrame.addView(modalLayer, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Custom Loading Overlay
        loadingOverlay = new FrameLayout(this);
        loadingOverlay.setBackgroundColor(0xB819181A);
        loadingOverlay.setClickable(true);
        loadingOverlay.setFocusable(true);
        loadingOverlay.setVisibility(View.GONE);
        loadingOverlay.setAlpha(0f);

        loadingCardView = new LinearLayout(this);
        loadingCardView.setOrientation(LinearLayout.VERTICAL);
        loadingCardView.setGravity(Gravity.CENTER_HORIZONTAL);
        loadingCardView.setPadding(dp(28), dp(22), dp(28), dp(22));
        loadingCardView.setBackground(roundRect(pal.surface, dp(16), pal.borderStrong, dp(1)));
        loadingCardView.setElevation(dp(12));

        loadingSpinnerView = new LoadingSpinnerView(this);
        loadingSpinnerView.setColors(pal.primary, pal.cyan, pal.borderStrong);
        LinearLayout.LayoutParams splp = new LinearLayout.LayoutParams(dp(44), dp(44));
        loadingCardView.addView(loadingSpinnerView, splp);

        loadingTextView = new TextView(this);
        loadingTextView.setText("Carregando...");
        loadingTextView.setTextColor(pal.text);
        loadingTextView.setTextSize(13.5f);
        loadingTextView.setTypeface(Typeface.DEFAULT_BOLD);
        loadingTextView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ltlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ltlp.topMargin = dp(14);
        loadingCardView.addView(loadingTextView, ltlp);

        FrameLayout.LayoutParams lclp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lclp.gravity = Gravity.CENTER;
        loadingOverlay.addView(loadingCardView, lclp);
        rootFrame.addView(loadingOverlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Top Toast Banner
        toastView = new LinearLayout(this);
        toastView.setOrientation(LinearLayout.HORIZONTAL);
        toastView.setGravity(Gravity.CENTER_VERTICAL);
        toastView.setPadding(dp(16), dp(10), dp(16), dp(10));
        toastView.setVisibility(View.GONE);
        toastIconView = new SvgIconView(this, "check", pal.income, 2.5f);
        LinearLayout.LayoutParams tilp = new LinearLayout.LayoutParams(dp(16), dp(16));
        tilp.rightMargin = dp(8);
        toastView.addView(toastIconView, tilp);
        toastTextView = new TextView(this);
        toastTextView.setTextSize(13);
        toastTextView.setTypeface(Typeface.DEFAULT_BOLD);
        toastView.addView(toastTextView);
        toastView.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hideToast(); }
        });
        FrameLayout.LayoutParams tvlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tvlp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        tvlp.topMargin = dp(16);
        rootFrame.addView(toastView, tvlp);

        setContentView(rootFrame);
        rebuildSidebarContent();
    }

    private void refreshShellColors() {
        rootFrame.setBackgroundColor(pal.bg);
        mainColumn.setBackgroundColor(pal.bg);
        sidebarView.setBackgroundColor(pal.surface);
        pageHeadingView.setTextColor(pal.text);
        if (loadingCardView != null) {
            loadingCardView.setBackground(roundRect(pal.surface, dp(16), pal.borderStrong, dp(1)));
        }
        if (loadingTextView != null) {
            loadingTextView.setTextColor(pal.text);
        }
        if (loadingSpinnerView != null) {
            loadingSpinnerView.setColors(pal.primary, pal.cyan, pal.borderStrong);
        }
        rebuildSidebarContent();
    }

    private void rebuildSidebarContent() {
        sidebarView.removeAllViews();
        sidebarView.setBackgroundColor(pal.surface);

        // Brand Header
        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.HORIZONTAL);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        brand.setPadding(dp(4), dp(2), dp(4), dp(12));

        View logo = new View(this) {
            private final Paint lp = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Path path = new Path();
            @Override protected void onDraw(Canvas c) {
                super.onDraw(c);
                int w = getWidth(), h = getHeight();
                if (w <= 0 || h <= 0) return;
                float pad = Math.min(w, h) * 0.22f;
                float inner = Math.min(w, h) - pad * 2f;
                float ox = (w - inner) / 2f, oy = (h - inner) / 2f;
                float s = inner / 24f;
                lp.setStyle(Paint.Style.STROKE);
                lp.setStrokeCap(Paint.Cap.ROUND);
                lp.setStrokeJoin(Paint.Join.ROUND);
                lp.setStrokeWidth(2.6f * s);
                lp.setShader(new LinearGradient(ox, oy, ox + inner, oy + inner, 0xFFFFD866, 0xFFFC9867, Shader.TileMode.CLAMP));
                path.reset();
                path.moveTo(ox + 12f * s, oy + 2f * s);
                path.lineTo(ox + 12f * s, oy + 22f * s);
                path.moveTo(ox + 17f * s, oy + 5f * s);
                path.lineTo(ox + 9.5f * s, oy + 5f * s);
                path.cubicTo(ox + 4.8f * s, oy + 5f * s, ox + 4.8f * s, oy + 12f * s, ox + 9.5f * s, oy + 12f * s);
                path.lineTo(ox + 14.5f * s, oy + 12f * s);
                path.cubicTo(ox + 19.2f * s, oy + 12f * s, ox + 19.2f * s, oy + 19f * s, ox + 14.5f * s, oy + 19f * s);
                path.lineTo(ox + 6f * s, oy + 19f * s);
                c.drawPath(path, lp);
                lp.setShader(null);
            }
        };
        logo.setBackground(roundRect(0xFF19181A, dp(10), pal.border, dp(1)));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(36), dp(36));
        llp.rightMargin = dp(10);
        brand.addView(logo, llp);

        LinearLayout bt = new LinearLayout(this);
        bt.setOrientation(LinearLayout.VERTICAL);
        TextView bname = new TextView(this);
        bname.setText("Finanças");
        bname.setTextColor(pal.text);
        bname.setTextSize(16);
        bname.setTypeface(Typeface.DEFAULT_BOLD);
        bt.addView(bname);
        TextView bver = new TextView(this);
        bver.setText("v" + APP_VERSION);
        bver.setTextColor(pal.textMuted);
        bver.setTextSize(11);
        bt.addView(bver);
        brand.addView(bt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (!isWideLayout) {
            View x = makeIconBtn("close", 32, 14, pal.text, pal.surfaceAlt, pal.border, new View.OnClickListener() {
                @Override public void onClick(View v) { closeDrawer(); }
            });
            brand.addView(x);
        }
        sidebarView.addView(brand);

        View bdiv = new View(this);
        bdiv.setBackgroundColor(pal.border);
        LinearLayout.LayoutParams bdlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        bdlp.bottomMargin = dp(8);
        sidebarView.addView(bdiv, bdlp);

        ScrollView menuScroll = new ScrollView(this);
        LinearLayout menuCol = new LinearLayout(this);
        menuCol.setOrientation(LinearLayout.VERTICAL);

        menuCol.addView(makeNavSectionLabel("NAVEGAÇÃO"));
        menuCol.addView(makeNavItem("Visão Geral", "grid", String.valueOf(arr("transactions").length()), "overview".equals(currentPage), false, new View.OnClickListener() {
            @Override public void onClick(View v) { navigate("overview"); }
        }));
        if (getModulesObj().optBoolean("credit", true)) {
            menuCol.addView(makeNavItem("Cartão de Crédito", "card", String.valueOf(arr("creditCards").length()), "credit".equals(currentPage), false, new View.OnClickListener() {
                @Override public void onClick(View v) { navigate("credit"); }
            }));
        }
        if (getModulesObj().optBoolean("subscriptions", true)) {
            menuCol.addView(makeNavItem("Mensalidades", "repeat", String.valueOf(countActiveSubs()), "subscriptions".equals(currentPage), false, new View.OnClickListener() {
                @Override public void onClick(View v) { navigate("subscriptions"); }
            }));
        }

        menuCol.addView(makeNavSectionLabel("FERRAMENTAS"));
        menuCol.addView(makeNavItem("Similares", "search", "BETA", "similar".equals(currentPage), true, new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); openSimilarPage(); }
        }));
        menuCol.addView(makeNavItem("Retrospectiva", "chart", "BETA", false, true, new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showRetroPickerModal(); }
        }));
        menuCol.addView(makeNavItem("Lixeira", "trash", String.valueOf(arr("trash").length()), "trash".equals(currentPage), false, new View.OnClickListener() {
            @Override public void onClick(View v) { navigate("trash"); }
        }));

        menuCol.addView(makeNavSectionLabel("AÇÕES RÁPIDAS"));
        menuCol.addView(makeNavItem("Novo Lançamento", "plus", null, false, false, new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showQuickAddModal("tx"); }
        }));
        menuCol.addView(makeNavItem("Exportar do Mês", "doc", null, false, false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                closeDrawer();
                pdfScope = "month";
                pdfTitle = "Relatório Mensal — " + formatYMLong(currentYM());
                showPdfExportModal();
            }
        }));
        if (getModulesObj().optBoolean("credit", true)) {
            menuCol.addView(makeNavItem("Nova Compra", "card", null, false, false, new View.OnClickListener() {
                @Override public void onClick(View v) { closeDrawer(); showQuickAddModal("cc"); }
            }));
        }
        if (getModulesObj().optBoolean("subscriptions", true)) {
            menuCol.addView(makeNavItem("Nova Mensalidade", "repeat", null, false, false, new View.OnClickListener() {
                @Override public void onClick(View v) { closeDrawer(); showQuickAddModal("sub"); }
            }));
        }

        menuScroll.addView(menuCol);
        sidebarView.addView(menuScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Configurações SEMPRE na última posição
        View fdiv = new View(this);
        fdiv.setBackgroundColor(pal.border);
        LinearLayout.LayoutParams fdlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        fdlp.topMargin = dp(8);
        fdlp.bottomMargin = dp(8);
        sidebarView.addView(fdiv, fdlp);
        sidebarView.addView(makeNavItem("Configurações", "settings", null, "settings".equals(currentPage), false, new View.OnClickListener() {
            @Override public void onClick(View v) { navigate("settings"); }
        }));
    }

    private TextView makeNavSectionLabel(String title) {
        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextColor(pal.textMuted);
        tv.setTextSize(10);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(dp(8), dp(12), dp(8), dp(4));
        return tv;
    }

    private View makeNavItem(String label, String iconName, String badge, boolean active, boolean isBeta, View.OnClickListener onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        row.setBackground(roundRect(active ? pal.primarySoft : Color.TRANSPARENT, dp(10), active ? pal.primary : Color.TRANSPARENT, active ? dp(1) : 0));

        SvgIconView ic = new SvgIconView(this, iconName, active ? pal.primary : pal.textMuted, 2.0f);
        LinearLayout.LayoutParams iclp = new LinearLayout.LayoutParams(dp(16), dp(16));
        iclp.rightMargin = dp(9);
        row.addView(ic, iclp);
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(active ? pal.primary : pal.textSoft);
        tv.setTextSize(13.5f);
        tv.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (badge != null) {
            TextView b = makeBadge(badge, isBeta ? pal.purpleBg : pal.surfaceAlt, isBeta ? pal.purple : pal.textMuted);
            row.addView(b);
        }
        attachPressAnim(row);
        row.setOnClickListener(onClick);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(3);
        row.setLayoutParams(lp);
        return row;
    }

    private void openDrawer() {
        if (isWideLayout || drawerOpen) return;
        drawerOpen = true;
        rebuildSidebarContent();
        drawerBackdrop.setVisibility(View.VISIBLE);
        sidebarView.setVisibility(View.VISIBLE);
        drawerBackdrop.animate().alpha(1f).setDuration(180).start();
        sidebarView.animate().translationX(0).setDuration(200).setInterpolator(new DecelerateInterpolator()).start();
    }

    private void closeDrawer() {
        if (isWideLayout || !drawerOpen) return;
        drawerOpen = false;
        drawerBackdrop.animate().alpha(0f).setDuration(160).withEndAction(new Runnable() {
            @Override public void run() { drawerBackdrop.setVisibility(View.GONE); }
        }).start();
        sidebarView.animate().translationX(-dp(275)).setDuration(180).withEndAction(new Runnable() {
            @Override public void run() { sidebarView.setVisibility(View.GONE); }
        }).start();
    }

    private void navigate(String page) {
        if ("credit".equals(page) && !getModulesObj().optBoolean("credit", true)) page = "overview";
        if ("subscriptions".equals(page) && !getModulesObj().optBoolean("subscriptions", true)) page = "overview";
        currentPage = page;
        if (!isWideLayout) closeDrawer();
        rebuildSidebarContent();
        renderCurrentPage();
        if (contentScroll != null) contentScroll.scrollTo(0, 0);
        contentContainer.setAlpha(0f);
        contentContainer.animate().alpha(1f).setDuration(160).start();
    }

    private void renderCurrentPage() {
        if (contentContainer == null) return;
        contentContainer.removeAllViews();
        switch (currentPage) {
            case "credit":
                pageHeadingView.setText("Cartão de Crédito");
                renderCreditPage();
                break;
            case "subscriptions":
                pageHeadingView.setText("Mensalidades");
                renderSubscriptionsPage();
                break;
            case "similar":
                pageHeadingView.setText("Lançamentos Similares (BETA)");
                renderSimilarPage();
                break;
            case "trash":
                pageHeadingView.setText("Lixeira");
                renderTrashPage();
                break;
            case "changelog":
                pageHeadingView.setText("Changelog");
                renderChangelogPage();
                break;
            case "settings":
                pageHeadingView.setText("Configurações");
                renderSettingsPage();
                break;
            default:
                pageHeadingView.setText("Visão Geral & Lançamentos");
                renderOverviewPage();
                break;
        }
        TextView footer = new TextView(this);
        footer.setText("Finanças v" + APP_VERSION + " · Monokai Pro · Backup automático ativo");
        footer.setTextColor(pal.textMuted);
        footer.setTextSize(11);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(16), 0, dp(6));
        contentContainer.addView(footer);
    }

    // =====================================================
    // UI COMPONENT HELPERS (100% FEITO DO ZERO)
    // =====================================================
    private GradientDrawable roundRect(int fill, int radiusPx, int strokeColor, int strokeWidth) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(radiusPx);
        if (strokeWidth > 0 && strokeColor != Color.TRANSPARENT) gd.setStroke(strokeWidth, strokeColor);
        return gd;
    }

    private void attachPressAnim(final View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent ev) {
                if (ev.getAction() == MotionEvent.ACTION_DOWN) {
                    view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80).start();
                } else if (ev.getAction() == MotionEvent.ACTION_UP || ev.getAction() == MotionEvent.ACTION_CANCEL) {
                    view.animate().scaleX(1f).scaleY(1f).setDuration(110).start();
                }
                return false;
            }
        });
    }

    private LinearLayout makeCard(int borderColor) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setBackground(roundRect(pal.surface, dp(14), borderColor == 0 ? pal.border : borderColor, dp(1)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        card.setLayoutParams(lp);
        return card;
    }

    private LinearLayout makeCard() { return makeCard(0); }

    private TextView makeTitle(String txt, float sp) {
        TextView tv = new TextView(this);
        tv.setText(txt);
        tv.setTextColor(pal.text);
        tv.setTextSize(sp);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    private TextView makeSub(String txt) {
        TextView tv = new TextView(this);
        tv.setText(txt);
        tv.setTextColor(pal.textMuted);
        tv.setTextSize(12);
        return tv;
    }

    private TextView makeBadge(String txt, int bg, int fg) {
        TextView tv = new TextView(this);
        tv.setText(txt);
        tv.setTextColor(fg);
        tv.setTextSize(10.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(dp(7), dp(2), dp(7), dp(2));
        tv.setBackground(roundRect(bg, dp(99), Color.TRANSPARENT, 0));
        return tv;
    }

    private TextView makeButton(String txt, boolean primary, View.OnClickListener listener) {
        return makeStyledButton(txt, primary ? pal.primary : pal.surfaceAlt, primary ? pal.onPrimary : pal.text, primary ? Color.TRANSPARENT : pal.borderStrong, listener);
    }

    private TextView makeStyledButton(String txt, int bg, int fg, int stroke, View.OnClickListener listener) {
        TextView b = new TextView(this);
        b.setText(txt);
        b.setTextColor(fg);
        b.setTextSize(12.5f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(12), dp(8), dp(12), dp(8));
        b.setBackground(roundRect(bg, dp(10), stroke, stroke == Color.TRANSPARENT ? 0 : dp(1)));
        attachPressAnim(b);
        b.setOnClickListener(listener);
        return b;
    }

    private LinearLayout makeKpiRow(String l1, String v1, int c1, String s1, String l2, String v2, int c2, String s2) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = dp(10);
        row.setLayoutParams(rlp);
        View k1 = makeKpiBox(l1, v1, c1, s1);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = dp(5);
        row.addView(k1, lp1);
        View k2 = makeKpiBox(l2, v2, c2, s2);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp2.leftMargin = dp(5);
        row.addView(k2, lp2);
        return row;
    }

    private View makeKpiBox(String label, String val, int color, String sub) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(11), dp(12), dp(11));
        box.setBackground(roundRect(pal.surface, dp(13), pal.border, dp(1)));
        TextView tl = new TextView(this);
        tl.setText(label.toUpperCase(Locale.ROOT));
        tl.setTextColor(pal.textMuted);
        tl.setTextSize(10);
        tl.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tl);
        TextView tv = new TextView(this);
        tv.setText(val);
        tv.setTextColor(color);
        tv.setTextSize(17);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = dp(3);
        box.addView(tv, vlp);
        TextView ts = new TextView(this);
        ts.setText(sub);
        ts.setTextColor(pal.textMuted);
        ts.setTextSize(10.5f);
        box.addView(ts);
        return box;
    }

    private LinearLayout makeFieldGroup(String label, View input) {
        LinearLayout g = new LinearLayout(this);
        g.setOrientation(LinearLayout.VERTICAL);
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(pal.textMuted);
        l.setTextSize(11);
        l.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.bottomMargin = dp(4);
        g.addView(l, llp);
        g.addView(input, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.bottomMargin = dp(10);
        g.setLayoutParams(glp);
        return g;
    }

    private EditText makeInput(String hint, String value, int inputType) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(pal.textMuted);
        et.setText(value == null ? "" : value);
        et.setTextColor(pal.text);
        et.setTextSize(13.5f);
        et.setInputType(inputType);
        et.setPadding(dp(11), dp(9), dp(11), dp(9));
        et.setBackground(roundRect(pal.fieldBg, dp(9), pal.borderStrong, dp(1)));
        et.setSingleLine((inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) == 0);
        return et;
    }

    private Drawable makeChevronDrawable(final int color, final int sizePx) {
        return new Drawable() {
            @Override public void draw(Canvas c) {
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(color);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1.8f, sizePx * 0.14f));
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);
                float w = getBounds().width(), h = getBounds().height();
                float l = getBounds().left, t = getBounds().top;
                Path path = new Path();
                path.moveTo(l + w * 0.25f, t + h * 0.38f);
                path.lineTo(l + w * 0.50f, t + h * 0.64f);
                path.lineTo(l + w * 0.75f, t + h * 0.38f);
                c.drawPath(path, p);
            }
            @Override public void setAlpha(int alpha) {}
            @Override public void setColorFilter(ColorFilter colorFilter) {}
            @Override @SuppressWarnings("deprecation") public int getOpacity() { return PixelFormat.TRANSLUCENT; }
            @Override public int getIntrinsicWidth() { return sizePx; }
            @Override public int getIntrinsicHeight() { return sizePx; }
        };
    }

    private TextView makeSelectBtn(String label, View.OnClickListener listener) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(pal.text);
        tv.setTextSize(13);
        tv.setPadding(dp(11), dp(9), dp(9), dp(9));
        tv.setBackground(roundRect(pal.fieldBg, dp(9), pal.borderStrong, dp(1)));
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setGravity(Gravity.CENTER_VERTICAL);
        tv.setCompoundDrawablePadding(dp(6));
        Drawable chev = makeChevronDrawable(pal.textMuted, dp(14));
        chev.setBounds(0, 0, dp(14), dp(14));
        tv.setCompoundDrawables(null, null, chev, null);
        attachPressAnim(tv);
        tv.setOnClickListener(listener);
        return tv;
    }

    // Custom Vector Icon View (24x24 viewBox desenhado em Canvas/Path, zero emojis/glifos)
    class SvgIconView extends View {
        String icon;
        int color;
        float strokeDp;

        SvgIconView(Context ctx, String icon, int color, float strokeDp) {
            super(ctx);
            this.icon = icon;
            this.color = color;
            this.strokeDp = strokeDp;
        }

        void setIcon(String icon, int color) {
            this.icon = icon;
            this.color = color;
            invalidate();
        }

        private float sx(float v) { return (v / 24f) * getWidth(); }
        private float sy(float v) { return (v / 24f) * getHeight(); }

        @Override
        protected void onDraw(Canvas c) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(color);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.5f, (strokeDp / 24f) * Math.min(getWidth(), getHeight())));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);

            Path path = new Path();
            if ("menu".equals(icon)) {
                c.drawLine(sx(3), sy(6), sx(21), sy(6), p);
                c.drawLine(sx(3), sy(12), sx(21), sy(12), p);
                c.drawLine(sx(3), sy(18), sx(21), sy(18), p);
            } else if ("close".equals(icon)) {
                c.drawLine(sx(6), sy(6), sx(18), sy(18), p);
                c.drawLine(sx(18), sy(6), sx(6), sy(18), p);
            } else if ("check".equals(icon)) {
                path.moveTo(sx(4.5f), sy(12.5f));
                path.lineTo(sx(9.5f), sy(17.5f));
                path.lineTo(sx(19.5f), sy(6.5f));
                c.drawPath(path, p);
            } else if ("chev_down".equals(icon)) {
                path.moveTo(sx(6), sy(9));
                path.lineTo(sx(12), sy(15));
                path.lineTo(sx(18), sy(9));
                c.drawPath(path, p);
            } else if ("chev_left".equals(icon)) {
                path.moveTo(sx(15), sy(6));
                path.lineTo(sx(9), sy(12));
                path.lineTo(sx(15), sy(18));
                c.drawPath(path, p);
            } else if ("chev_right".equals(icon)) {
                path.moveTo(sx(9), sy(6));
                path.lineTo(sx(15), sy(12));
                path.lineTo(sx(9), sy(18));
                c.drawPath(path, p);
            } else if ("arrow_up".equals(icon)) {
                c.drawLine(sx(12), sy(19), sx(12), sy(5), p);
                path.moveTo(sx(6), sy(11)); path.lineTo(sx(12), sy(5)); path.lineTo(sx(18), sy(11));
                c.drawPath(path, p);
            } else if ("arrow_down".equals(icon)) {
                c.drawLine(sx(12), sy(5), sx(12), sy(19), p);
                path.moveTo(sx(6), sy(13)); path.lineTo(sx(12), sy(19)); path.lineTo(sx(18), sy(13));
                c.drawPath(path, p);
            } else if ("plus".equals(icon)) {
                c.drawLine(sx(12), sy(5), sx(12), sy(19), p);
                c.drawLine(sx(5), sy(12), sx(19), sy(12), p);
            } else if ("minus".equals(icon)) {
                c.drawLine(sx(5), sy(12), sx(19), sy(12), p);
            } else if ("info".equals(icon)) {
                c.drawCircle(sx(12), sy(12), sx(9.5f), p);
                c.drawLine(sx(12), sy(11), sx(12), sy(16.5f), p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(sx(12), sy(7.8f), sx(1.2f), p);
            } else if ("calendar".equals(icon)) {
                c.drawRoundRect(new RectF(sx(3), sy(5), sx(21), sy(21)), sx(2.5f), sy(2.5f), p);
                c.drawLine(sx(8), sy(2.5f), sx(8), sy(6.5f), p);
                c.drawLine(sx(16), sy(2.5f), sx(16), sy(6.5f), p);
                c.drawLine(sx(3), sy(10), sx(21), sy(10), p);
            } else if ("grid".equals(icon)) {
                c.drawRoundRect(new RectF(sx(3), sy(3), sx(10.5f), sy(10.5f)), sx(1.5f), sy(1.5f), p);
                c.drawRoundRect(new RectF(sx(13.5f), sy(3), sx(21), sy(10.5f)), sx(1.5f), sy(1.5f), p);
                c.drawRoundRect(new RectF(sx(13.5f), sy(13.5f), sx(21), sy(21)), sx(1.5f), sy(1.5f), p);
                c.drawRoundRect(new RectF(sx(3), sy(13.5f), sx(10.5f), sy(21)), sx(1.5f), sy(1.5f), p);
            } else if ("card".equals(icon)) {
                c.drawRoundRect(new RectF(sx(2.5f), sy(5.5f), sx(21.5f), sy(18.5f)), sx(2), sy(2), p);
                c.drawLine(sx(2.5f), sy(10), sx(21.5f), sy(10), p);
            } else if ("chart".equals(icon)) {
                c.drawLine(sx(6), sy(20), sx(6), sy(13), p);
                c.drawLine(sx(12), sy(20), sx(12), sy(5), p);
                c.drawLine(sx(18), sy(20), sx(18), sy(9), p);
            } else if ("repeat".equals(icon)) {
                c.drawArc(new RectF(sx(3), sy(3), sx(21), sy(21)), -35, 300, false, p);
                path.moveTo(sx(16), sy(3.5f)); path.lineTo(sx(21), sy(4)); path.lineTo(sx(20), sy(9));
                c.drawPath(path, p);
            } else if ("search".equals(icon)) {
                c.drawCircle(sx(11), sy(11), sx(7), p);
                c.drawLine(sx(20), sy(20), sx(16.2f), sy(16.2f), p);
            } else if ("trash".equals(icon)) {
                c.drawLine(sx(4), sy(6.5f), sx(20), sy(6.5f), p);
                path.moveTo(sx(6.5f), sy(6.5f)); path.lineTo(sx(7.5f), sy(20)); path.lineTo(sx(16.5f), sy(20)); path.lineTo(sx(17.5f), sy(6.5f));
                c.drawPath(path, p);
                c.drawLine(sx(9.5f), sy(3.5f), sx(14.5f), sy(3.5f), p);
            } else if ("doc".equals(icon)) {
                path.moveTo(sx(6), sy(3)); path.lineTo(sx(14), sy(3)); path.lineTo(sx(19), sy(8)); path.lineTo(sx(19), sy(21)); path.lineTo(sx(6), sy(21)); path.close();
                c.drawPath(path, p);
                c.drawLine(sx(9), sy(12), sx(16), sy(12), p);
                c.drawLine(sx(9), sy(16), sx(14), sy(16), p);
            } else if ("settings".equals(icon)) {
                c.drawCircle(sx(12), sy(12), sx(3.2f), p);
                c.drawCircle(sx(12), sy(12), sx(7.8f), p);
            } else if ("sparkles".equals(icon)) {
                path.moveTo(sx(12), sy(3)); path.lineTo(sx(14.2f), sy(9.8f)); path.lineTo(sx(21), sy(12));
                path.lineTo(sx(14.2f), sy(14.2f)); path.lineTo(sx(12), sy(21)); path.lineTo(sx(9.8f), sy(14.2f));
                path.lineTo(sx(3), sy(12)); path.lineTo(sx(9.8f), sy(9.8f)); path.close();
                c.drawPath(path, p);
            } else if ("shield".equals(icon)) {
                path.moveTo(sx(12), sy(2.8f)); path.lineTo(sx(20), sy(6.2f)); path.lineTo(sx(19), sy(13.5f));
                path.lineTo(sx(12), sy(21)); path.lineTo(sx(5), sy(13.5f)); path.lineTo(sx(4), sy(6.2f)); path.close();
                c.drawPath(path, p);
                Path ck = new Path();
                ck.moveTo(sx(8.8f), sy(12.2f)); ck.lineTo(sx(11.1f), sy(14.6f)); ck.lineTo(sx(15.5f), sy(9.8f));
                c.drawPath(ck, p);
            } else if ("palette".equals(icon)) {
                c.drawCircle(sx(12), sy(12), sx(9.2f), p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(sx(8.2f), sy(10), sx(1.4f), p);
                c.drawCircle(sx(12), sy(7.3f), sx(1.4f), p);
                c.drawCircle(sx(15.8f), sy(10), sx(1.4f), p);
                c.drawCircle(sx(14.5f), sy(15.2f), sx(1.8f), p);
            } else if ("bullet".equals(icon)) {
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(sx(12), sy(12), sx(3.6f), p);
            } else if ("subbullet".equals(icon)) {
                c.drawCircle(sx(12), sy(12), sx(3.4f), p);
            } else if ("clock".equals(icon)) {
                c.drawCircle(sx(12), sy(12), sx(9), p);
                path.moveTo(sx(12), sy(7)); path.lineTo(sx(12), sy(12)); path.lineTo(sx(15.5f), sy(14));
                c.drawPath(path, p);
            } else if ("bell".equals(icon)) {
                path.moveTo(sx(18), sy(8.5f));
                path.quadTo(sx(18), sy(3.2f), sx(12), sy(3.2f));
                path.quadTo(sx(6), sy(3.2f), sx(6), sy(8.5f));
                path.lineTo(sx(6), sy(14.5f));
                path.lineTo(sx(3.8f), sy(17.5f));
                path.lineTo(sx(20.2f), sy(17.5f));
                path.lineTo(sx(18), sy(14.5f));
                path.close();
                c.drawPath(path, p);
                c.drawLine(sx(10), sy(20.3f), sx(14), sy(20.3f), p);
            }
        }
    }

    private View makeIconBtn(String icon, int boxDp, int iconDp, int fg, int bg, int stroke, View.OnClickListener listener) {
        FrameLayout box = new FrameLayout(this);
        box.setBackground(roundRect(bg, dp(9), stroke, stroke == Color.TRANSPARENT ? 0 : dp(1)));
        SvgIconView iv = new SvgIconView(this, icon, fg, 2.2f);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(iconDp), dp(iconDp));
        lp.gravity = Gravity.CENTER;
        box.addView(iv, lp);
        box.setLayoutParams(new LinearLayout.LayoutParams(dp(boxDp), dp(boxDp)));
        attachPressAnim(box);
        if (listener != null) box.setOnClickListener(listener);
        return box;
    }

    private LinearLayout makeIconLabelBtn(String icon, String label, boolean iconRight, boolean primary, View.OnClickListener listener) {
        int bg = primary ? pal.primary : pal.surfaceAlt;
        int fg = primary ? pal.onPrimary : pal.text;
        int stroke = primary ? Color.TRANSPARENT : pal.borderStrong;
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(dp(11), dp(8), dp(11), dp(8));
        row.setBackground(roundRect(bg, dp(10), stroke, stroke == Color.TRANSPARENT ? 0 : dp(1)));
        SvgIconView iv = new SvgIconView(this, icon, fg, 2.2f);
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(fg);
        tv.setTextSize(12.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(14), dp(14));
        if (iconRight) {
            ilp.leftMargin = dp(5);
            row.addView(tv);
            row.addView(iv, ilp);
        } else {
            ilp.rightMargin = dp(5);
            row.addView(iv, ilp);
            row.addView(tv);
        }
        attachPressAnim(row);
        if (listener != null) row.setOnClickListener(listener);
        return row;
    }

    private LinearLayout makeStepper(final EditText valEt) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        valEt.setGravity(Gravity.CENTER);
        valEt.setTypeface(Typeface.DEFAULT_BOLD);
        View minus = makeIconBtn("minus", 38, 14, pal.text, pal.surfaceAlt, pal.borderStrong, new View.OnClickListener() {
            @Override public void onClick(View v) {
                int cur = 1;
                try { cur = Integer.parseInt(valEt.getText().toString().trim()); } catch (Exception ignored) {}
                valEt.setText(String.valueOf(Math.max(1, cur - 1)));
            }
        });
        View plus = makeIconBtn("plus", 38, 14, pal.text, pal.surfaceAlt, pal.borderStrong, new View.OnClickListener() {
            @Override public void onClick(View v) {
                int cur = 1;
                try { cur = Integer.parseInt(valEt.getText().toString().trim()); } catch (Exception ignored) {}
                valEt.setText(String.valueOf(Math.min(120, cur + 1)));
            }
        });
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        elp.leftMargin = dp(6); elp.rightMargin = dp(6);
        row.addView(minus);
        row.addView(valEt, elp);
        row.addView(plus);
        return row;
    }

    // Custom Checkbox View (100% desenhado à mão)
    class CustomCheckView extends View {
        boolean checked;
        CustomCheckView(Context ctx, boolean initial) {
            super(ctx);
            this.checked = initial;
        }
        void setChecked(boolean c) { this.checked = c; invalidate(); }
        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight(), r = dp(6);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            if (checked) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(pal.primary);
                canvas.drawRoundRect(new RectF(1, 1, w - 1, h - 1), r, r, p);
                p.setStyle(Paint.Style.STROKE);
                p.setColor(pal.onPrimary);
                p.setStrokeWidth(dp(2.2f));
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);
                Path path = new Path();
                path.moveTo(w * 0.24f, h * 0.52f);
                path.lineTo(w * 0.43f, h * 0.72f);
                path.lineTo(w * 0.76f, h * 0.30f);
                canvas.drawPath(path, p);
            } else {
                p.setStyle(Paint.Style.FILL);
                p.setColor(pal.fieldBg);
                canvas.drawRoundRect(new RectF(1, 1, w - 1, h - 1), r, r, p);
                p.setStyle(Paint.Style.STROKE);
                p.setColor(pal.borderStrong);
                p.setStrokeWidth(dp(1.8f));
                canvas.drawRoundRect(new RectF(2, 2, w - 2, h - 2), r, r, p);
            }
        }
    }

    private View makeToggleRow(String title, String sub, final boolean initial, final BoolCb onToggle) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        row.setBackground(roundRect(pal.surfaceAlt, dp(10), pal.border, dp(1)));
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(pal.text);
        t.setTextSize(13);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        info.addView(t);
        if (sub != null && !sub.isEmpty()) {
            TextView s = new TextView(this);
            s.setText(sub);
            s.setTextColor(pal.textMuted);
            s.setTextSize(11);
            info.addView(s);
        }
        row.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final CustomCheckView chk = new CustomCheckView(this, initial);
        final boolean[] val = {initial};
        row.addView(chk, new LinearLayout.LayoutParams(dp(22), dp(22)));
        attachPressAnim(row);
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                val[0] = !val[0];
                chk.setChecked(val[0]);
                onToggle.on(val[0]);
            }
        });
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = dp(8);
        row.setLayoutParams(rlp);
        return row;
    }

    private View makeProgressBar(int pct, int fillColor, int heightDp) {
        FrameLayout track = new FrameLayout(this);
        track.setBackground(roundRect(pal.fieldBg, dp(99), pal.border, dp(1)));
        View fill = new View(this);
        fill.setBackground(roundRect(fillColor, dp(99), Color.TRANSPARENT, 0));
        track.addView(fill, new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT));
        final int clamped = Math.max(0, Math.min(100, pct));
        track.post(new Runnable() {
            @Override public void run() {
                ViewGroup.LayoutParams lp = fill.getLayoutParams();
                lp.width = Math.round(track.getWidth() * (clamped / 100f));
                fill.setLayoutParams(lp);
            }
        });
        track.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(heightDp)));
        return track;
    }

    private void addBarRow(LinearLayout parent, String label, String rightTxt, int pct, int color) {
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(pal.textSoft);
        l.setTextSize(12);
        top.addView(l, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView r = new TextView(this);
        r.setText(rightTxt);
        r.setTextColor(pal.text);
        r.setTextSize(12);
        r.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(r);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.bottomMargin = dp(4);
        parent.addView(top, tlp);
        View bar = makeProgressBar(pct, color, 8);
        LinearLayout.LayoutParams blp = (LinearLayout.LayoutParams) bar.getLayoutParams();
        blp.bottomMargin = dp(10);
        parent.addView(bar, blp);
    }

    private LinearLayout makeListItem(String title, String meta, String rightVal, int valColor, View.OnClickListener onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        row.setBackground(roundRect(pal.surfaceAlt, dp(10), pal.border, dp(1)));
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(pal.text);
        t.setTextSize(13.5f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        left.addView(t);
        if (meta != null && !meta.isEmpty()) {
            TextView m = new TextView(this);
            m.setText(meta);
            m.setTextColor(pal.textMuted);
            m.setTextSize(11);
            m.setSingleLine(true);
            m.setEllipsize(TextUtils.TruncateAt.END);
            left.addView(m);
        }
        row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (rightVal != null) {
            TextView rv = new TextView(this);
            rv.setText(rightVal);
            rv.setTextColor(valColor);
            rv.setTextSize(13);
            rv.setTypeface(Typeface.DEFAULT_BOLD);
            LinearLayout.LayoutParams rvlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rvlp.leftMargin = dp(8);
            row.addView(rv, rvlp);
        }
        if (onClick != null) {
            attachPressAnim(row);
            row.setOnClickListener(onClick);
        }
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = dp(7);
        row.setLayoutParams(rlp);
        return row;
    }

    private void showToast(String msg, String kind) {
        if (toastHideRunnable != null) handler.removeCallbacks(toastHideRunnable);
        int accent = "cancel".equals(kind) ? pal.expense : ("info".equals(kind) ? pal.cyan : pal.income);
        toastIconView.setIcon("cancel".equals(kind) ? "close" : ("info".equals(kind) ? "info" : "check"), accent);
        toastTextView.setText(msg);
        toastTextView.setTextColor(pal.text);
        toastView.setBackground(roundRect(pal.surface, dp(99), accent, dp(1.5f)));
        toastView.setElevation(dp(8));
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) toastView.getLayoutParams();
        lp.topMargin = insetTop + dp(12);
        toastView.setLayoutParams(lp);
        toastView.setVisibility(View.VISIBLE);
        toastView.setTranslationY(-dp(80));
        toastView.setAlpha(0f);
        toastView.animate().translationY(0).alpha(1f).setDuration(200).setInterpolator(new DecelerateInterpolator()).start();
        toastHideRunnable = new Runnable() {
            @Override public void run() { hideToast(); }
        };
        handler.postDelayed(toastHideRunnable, 2600);
    }

    private void showToast(String msg) { showToast(msg, "success"); }

    private void hideToast() {
        toastView.animate().translationY(-dp(80)).alpha(0f).setDuration(160).withEndAction(new Runnable() {
            @Override public void run() { toastView.setVisibility(View.GONE); }
        }).start();
    }

    class LoadingSpinnerView extends View {
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arcPaintA = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arcPaintB = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval = new RectF();
        private ValueAnimator animator;
        private float angle = 0f;

        LoadingSpinnerView(Context ctx) {
            super(ctx);
            float sw = dp(4);
            trackPaint.setStyle(Paint.Style.STROKE);
            trackPaint.setStrokeWidth(sw);
            arcPaintA.setStyle(Paint.Style.STROKE);
            arcPaintA.setStrokeWidth(sw);
            arcPaintA.setStrokeCap(Paint.Cap.ROUND);
            arcPaintB.setStyle(Paint.Style.STROKE);
            arcPaintB.setStrokeWidth(sw);
            arcPaintB.setStrokeCap(Paint.Cap.ROUND);
            setColors(0xFFAB9DF2, 0xFF78DCE8, 0xFF49483E);
        }

        void setColors(int primaryColor, int secondaryColor, int trackColor) {
            arcPaintA.setColor(primaryColor);
            arcPaintB.setColor(secondaryColor);
            trackPaint.setColor(Color.argb(90, Color.red(trackColor), Color.green(trackColor), Color.blue(trackColor)));
            invalidate();
        }

        void setSpinning(boolean active) {
            if (active) {
                if (animator == null) {
                    animator = ValueAnimator.ofFloat(0f, 360f);
                    animator.setDuration(900);
                    animator.setRepeatCount(ValueAnimator.INFINITE);
                    animator.setInterpolator(new LinearInterpolator());
                    animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                        @Override public void onAnimationUpdate(ValueAnimator va) {
                            angle = (Float) va.getAnimatedValue();
                            invalidate();
                        }
                    });
                }
                if (!animator.isStarted()) animator.start();
            } else if (animator != null) {
                animator.cancel();
            }
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float pad = dp(4);
            oval.set(pad, pad, getWidth() - pad, getHeight() - pad);
            canvas.drawArc(oval, 0, 360, false, trackPaint);
            canvas.drawArc(oval, angle - 90f, 105f, false, arcPaintA);
            canvas.drawArc(oval, angle + 90f, 80f, false, arcPaintB);
        }

        @Override protected void onDetachedFromWindow() {
            if (animator != null) animator.cancel();
            super.onDetachedFromWindow();
        }
    }

    private void showLoading(final String message) {
        Runnable r = new Runnable() {
            @Override public void run() {
                loadingCount++;
                if (loadingTextView != null) {
                    loadingTextView.setText(message != null && !message.isEmpty() ? message : "Carregando...");
                }
                if (loadingOverlay != null) {
                    loadingOverlay.animate().cancel();
                    if (loadingOverlay.getVisibility() != View.VISIBLE) {
                        loadingOverlay.setAlpha(0f);
                        loadingOverlay.setVisibility(View.VISIBLE);
                    }
                    loadingOverlay.bringToFront();
                    if (toastView != null) toastView.bringToFront();
                    loadingOverlay.animate().alpha(1f).setDuration(140).start();
                }
                if (loadingSpinnerView != null) loadingSpinnerView.setSpinning(true);
            }
        };
        if (Looper.myLooper() == Looper.getMainLooper()) r.run();
        else handler.post(r);
    }

    private void hideLoading() {
        Runnable r = new Runnable() {
            @Override public void run() {
                loadingCount = Math.max(0, loadingCount - 1);
                if (loadingCount == 0 && loadingOverlay != null) {
                    loadingOverlay.animate().cancel();
                    loadingOverlay.animate().alpha(0f).setDuration(120).withEndAction(new Runnable() {
                        @Override public void run() {
                            if (loadingCount == 0) {
                                loadingOverlay.setVisibility(View.GONE);
                                if (loadingSpinnerView != null) loadingSpinnerView.setSpinning(false);
                            }
                        }
                    }).start();
                }
            }
        };
        if (Looper.myLooper() == Looper.getMainLooper()) r.run();
        else handler.post(r);
    }

    private void runWithLoading(final String message, final Runnable bgWork, final Runnable uiDone) {
        showLoading(message);
        final long startedAt = System.currentTimeMillis();
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    if (bgWork != null) bgWork.run();
                } finally {
                    long elapsed = System.currentTimeMillis() - startedAt;
                    long wait = Math.max(0L, 90L - elapsed);
                    handler.postDelayed(new Runnable() {
                        @Override public void run() {
                            hideLoading();
                            if (uiDone != null) uiDone.run();
                        }
                    }, wait);
                }
            }
        }).start();
    }

    private void runUiWithLoading(final String message, final Runnable work) {
        showLoading(message);
        final long startedAt = System.currentTimeMillis();
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                try {
                    if (work != null) work.run();
                } finally {
                    long elapsed = System.currentTimeMillis() - startedAt;
                    long wait = Math.max(0L, 90L - elapsed);
                    handler.postDelayed(new Runnable() {
                        @Override public void run() { hideLoading(); }
                    }, wait);
                }
            }
        }, 32);
    }

    // Custom Modal Stack
    private FrameLayout showModal(String title, String subtitle, View body, View footer) {
        final FrameLayout backdrop = new FrameLayout(this);
        backdrop.setBackgroundColor(0xA6000000);
        backdrop.setClickable(true);
        backdrop.setPadding(dp(16), dp(18), dp(16), dp(18));

        LinearLayout dialog = new LinearLayout(this);
        dialog.setOrientation(LinearLayout.VERTICAL);
        dialog.setPadding(dp(16), dp(16), dp(16), dp(16));
        dialog.setBackground(roundRect(pal.surface, dp(16), pal.border, dp(1)));
        dialog.setElevation(dp(12));
        dialog.setClickable(true);

        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout ht = new LinearLayout(this);
        ht.setOrientation(LinearLayout.VERTICAL);
        ht.addView(makeTitle(title, 15.5f));
        if (subtitle != null && !subtitle.isEmpty()) ht.addView(makeSub(subtitle));
        hdr.addView(ht, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        View closeX = makeIconBtn("close", 32, 14, pal.text, pal.surfaceAlt, pal.border, new View.OnClickListener() {
            @Override public void onClick(View v) { closeModalView(backdrop); }
        });
        hdr.addView(closeX);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = dp(12);
        dialog.addView(hdr, hlp);

        ScrollView sv = new ScrollView(this);
        sv.addView(body);
        dialog.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        if (footer != null) {
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            flp.topMargin = dp(12);
            dialog.addView(footer, flp);
        }

        int maxW = Math.min(getResources().getDisplayMetrics().widthPixels - dp(32), dp(540));
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(maxW, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.gravity = Gravity.CENTER;
        backdrop.addView(dialog, dlp);
        backdrop.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeModalView(backdrop); }
        });

        modalLayer.addView(backdrop, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        backdrop.setAlpha(0f);
        dialog.setScaleX(0.95f);
        dialog.setScaleY(0.95f);
        backdrop.animate().alpha(1f).setDuration(150).start();
        dialog.animate().scaleX(1f).scaleY(1f).setDuration(170).setInterpolator(new DecelerateInterpolator()).start();
        return backdrop;
    }

    private void closeModalView(final View backdrop) {
        if (backdrop == null || backdrop.getParent() == null) return;
        backdrop.animate().alpha(0f).setDuration(130).setListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (backdrop.getParent() == modalLayer) modalLayer.removeView(backdrop);
            }
        }).start();
    }

    private void popModal() {
        int c = modalLayer.getChildCount();
        if (c > 0) closeModalView(modalLayer.getChildAt(c - 1));
    }

    private void showConfirm(String title, String message, String okText, boolean danger, final VoidCb onConfirm) {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        TextView tv = new TextView(this);
        tv.setText(message);
        tv.setTextColor(pal.textSoft);
        tv.setTextSize(13.5f);
        body.addView(tv);

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.END);
        final FrameLayout[] holder = new FrameLayout[1];
        TextView cancel = makeButton("Cancelar", false, new View.OnClickListener() {
            @Override public void onClick(View v) { closeModalView(holder[0]); }
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.rightMargin = dp(8);
        footer.addView(cancel, clp);
        TextView ok = makeStyledButton(okText, danger ? pal.expenseBg : pal.primary, danger ? pal.expense : pal.onPrimary, danger ? pal.expense : Color.TRANSPARENT, new View.OnClickListener() {
            @Override public void onClick(View v) { closeModalView(holder[0]); onConfirm.run(); }
        });
        footer.addView(ok);
        holder[0] = showModal(title, null, body, footer);
    }

    // Custom Dropdown Picker (anchored popup menu below the clicked button)
    private void showPicker(String title, final String[] values, final String[] labels, String current, final StrCb onSelect) {
        showPicker(title, values, labels, current, onSelect, null);
    }

    private void showPicker(String title, final String[] values, final String[] labels, String current, final StrCb onSelect, View anchor) {
        if (anchor == null || anchor.getWindowToken() == null) {
            LinearLayout body = new LinearLayout(this);
            body.setOrientation(LinearLayout.VERTICAL);
            final FrameLayout[] holder = new FrameLayout[1];
            for (int i = 0; i < values.length; i++) {
                final String val = values[i];
                boolean sel = val.equals(current);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(12), dp(11), dp(12), dp(11));
                row.setBackground(roundRect(sel ? pal.primarySoft : pal.surfaceAlt, dp(9), sel ? pal.primary : pal.border, dp(1)));
                TextView tv = new TextView(this);
                tv.setText(labels[i]);
                tv.setTextColor(sel ? pal.primary : pal.text);
                tv.setTextSize(13.5f);
                tv.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                if (sel) {
                    row.addView(new SvgIconView(this, "check", pal.primary, 2.5f), new LinearLayout.LayoutParams(dp(16), dp(16)));
                }
                attachPressAnim(row);
                row.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { closeModalView(holder[0]); onSelect.on(val); }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = dp(6);
                body.addView(row, lp);
            }
            holder[0] = showModal(title, null, body, null);
            return;
        }

        LinearLayout menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setPadding(dp(5), dp(5), dp(5), dp(5));

        final PopupWindow[] popHolder = new PopupWindow[1];
        for (int i = 0; i < values.length; i++) {
            final String val = values[i];
            boolean sel = val.equals(current);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(9), dp(10), dp(9));
            row.setBackground(roundRect(sel ? pal.primarySoft : Color.TRANSPARENT, dp(7), Color.TRANSPARENT, 0));
            TextView tv = new TextView(this);
            tv.setText(labels[i]);
            tv.setTextColor(sel ? pal.primary : pal.text);
            tv.setTextSize(13.5f);
            tv.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            tv.setSingleLine(true);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (sel) {
                SvgIconView chk = new SvgIconView(this, "check", pal.primary, 2.5f);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(14), dp(14));
                clp.leftMargin = dp(8);
                row.addView(chk, clp);
            }
            attachPressAnim(row);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (popHolder[0] != null) popHolder[0].dismiss();
                    onSelect.on(val);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i < values.length - 1) lp.bottomMargin = dp(2);
            menu.addView(row, lp);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.addView(menu);

        FrameLayout frame = new FrameLayout(this);
        frame.setBackground(roundRect(pal.surface, dp(10), pal.borderStrong, dp(1)));
        if (Build.VERSION.SDK_INT >= 21) frame.setElevation(dp(10));
        frame.addView(scroll);

        int[] loc = new int[2];
        anchor.getLocationOnScreen(loc);
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int screenW = dm.widthPixels;
        int screenH = dm.heightPixels;
        int margin = dp(8);
        int gap = dp(5);

        int minW = Math.max(anchor.getWidth(), dp(168));
        int maxW = screenW - margin * 2;
        frame.measure(
            View.MeasureSpec.makeMeasureSpec(maxW, View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        );
        int popW = Math.min(maxW, Math.max(minW, frame.getMeasuredWidth() + dp(12)));
        int naturalH = frame.getMeasuredHeight();
        int spaceBelow = screenH - (loc[1] + anchor.getHeight()) - gap - margin;
        int spaceAbove = loc[1] - gap - margin;
        boolean openUp = spaceBelow < Math.min(naturalH, dp(180)) && spaceAbove > spaceBelow;
        int maxH = Math.max(dp(110), Math.min(dp(260), openUp ? spaceAbove : spaceBelow));
        int popH = Math.min(naturalH, maxH);

        PopupWindow pop = new PopupWindow(frame, popW, popH, true);
        pop.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        pop.setOutsideTouchable(true);
        if (Build.VERSION.SDK_INT >= 21) pop.setElevation(dp(10));
        popHolder[0] = pop;

        int xOff = 0;
        if (loc[0] + popW > screenW - margin) {
            xOff = (screenW - margin - popW) - loc[0];
        }
        if (loc[0] + xOff < margin) {
            xOff = margin - loc[0];
        }
        int yOff = openUp ? -(anchor.getHeight() + popH + gap) : gap;
        pop.showAsDropDown(anchor, xOff, yOff);
    }

    // Custom Color Picker
    private void showColorPicker(String initialHex, final StrCb onPick) {
        final String[] chosen = {initialHex == null || initialHex.isEmpty() ? "#ab9df2" : initialHex};
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final EditText hexEt = makeInput("#ab9df2", chosen[0], InputType.TYPE_CLASS_TEXT);
        final LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        body.addView(grid);
        body.addView(makeFieldGroup("Cor Hexadecimal", hexEt));

        final Runnable paintSwatches = new Runnable() {
            @Override public void run() {
                grid.removeAllViews();
                int perRow = 6;
                for (int i = 0; i < COLOR_PALETTE.length; i += perRow) {
                    LinearLayout r = new LinearLayout(Financas.this);
                    r.setOrientation(LinearLayout.HORIZONTAL);
                    for (int j = 0; j < perRow && i + j < COLOR_PALETTE.length; j++) {
                        final String cHex = COLOR_PALETTE[i + j];
                        boolean sel = cHex.equalsIgnoreCase(chosen[0]);
                        View sw = new View(Financas.this);
                        sw.setBackground(roundRect(parseColorSafe(cHex, pal.purple), dp(8), sel ? pal.text : Color.TRANSPARENT, sel ? dp(2.5f) : 0));
                        final Runnable self = this;
                        sw.setOnClickListener(new View.OnClickListener() {
                            @Override public void onClick(View v) {
                                chosen[0] = cHex;
                                hexEt.setText(cHex);
                                self.run();
                            }
                        });
                        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, dp(34), 1f);
                        slp.setMargins(dp(3), dp(3), dp(3), dp(3));
                        r.addView(sw, slp);
                    }
                    grid.addView(r);
                }
            }
        };
        paintSwatches.run();

        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.END);
        final FrameLayout[] holder = new FrameLayout[1];
        TextView apply = makeButton("Aplicar", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                String typed = hexEt.getText().toString().trim();
                String fin = typed.matches("^#[0-9a-fA-F]{6}$") ? typed : chosen[0];
                closeModalView(holder[0]);
                onPick.on(fin);
            }
        });
        footer.addView(apply);
        holder[0] = showModal("Escolher Cor", null, body, footer);
    }

    // Custom Date Picker
    private void showDatePicker(final String currentIso, final StrCb onPick) {
        final Calendar cal = Calendar.getInstance();
        try {
            if (currentIso != null && currentIso.matches("\\d{4}-\\d{2}-\\d{2}")) {
                String[] p = currentIso.split("-");
                cal.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
            }
        } catch (Exception ignored) {}
        final int[] ym = {cal.get(Calendar.YEAR), cal.get(Calendar.MONTH)};
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        final TextView hdrLbl = makeTitle("", 14);
        hdrLbl.setGravity(Gravity.CENTER);
        final LinearLayout calBox = new LinearLayout(this);
        calBox.setOrientation(LinearLayout.VERTICAL);
        final FrameLayout[] holder = new FrameLayout[1];

        final Runnable paint = new Runnable() {
            @Override public void run() {
                hdrLbl.setText(MONTH_LONG[ym[1]] + " " + ym[0]);
                calBox.removeAllViews();
                LinearLayout dow = new LinearLayout(Financas.this);
                String[] ds = {"D", "S", "T", "Q", "Q", "S", "S"};
                for (String d : ds) {
                    TextView tv = new TextView(Financas.this);
                    tv.setText(d);
                    tv.setTextColor(pal.textMuted);
                    tv.setTextSize(11);
                    tv.setTypeface(Typeface.DEFAULT_BOLD);
                    tv.setGravity(Gravity.CENTER);
                    dow.addView(tv, new LinearLayout.LayoutParams(0, dp(26), 1f));
                }
                calBox.addView(dow);
                Calendar c2 = Calendar.getInstance();
                c2.set(ym[0], ym[1], 1);
                int first = c2.get(Calendar.DAY_OF_WEEK) - 1;
                int maxD = c2.getActualMaximum(Calendar.DAY_OF_MONTH);
                int d = 1;
                while (d <= maxD) {
                    LinearLayout row = new LinearLayout(Financas.this);
                    for (int col = 0; col < 7; col++) {
                        if ((d == 1 && col < first) || d > maxD) {
                            row.addView(new View(Financas.this), new LinearLayout.LayoutParams(0, dp(36), 1f));
                        } else {
                            final String iso = String.format(Locale.US, "%04d-%02d-%02d", ym[0], ym[1] + 1, d);
                            boolean sel = iso.equals(currentIso);
                            TextView btn = new TextView(Financas.this);
                            btn.setText(String.valueOf(d));
                            btn.setGravity(Gravity.CENTER);
                            btn.setTextSize(12.5f);
                            btn.setTextColor(sel ? pal.onPrimary : pal.text);
                            btn.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                            btn.setBackground(roundRect(sel ? pal.primary : Color.TRANSPARENT, dp(8), Color.TRANSPARENT, 0));
                            btn.setOnClickListener(new View.OnClickListener() {
                                @Override public void onClick(View v) { closeModalView(holder[0]); onPick.on(iso); }
                            });
                            row.addView(btn, new LinearLayout.LayoutParams(0, dp(36), 1f));
                            d++;
                        }
                    }
                    calBox.addView(row);
                }
            }
        };
        nav.addView(makeIconBtn("chev_left", 34, 15, pal.text, pal.surfaceAlt, pal.borderStrong, new View.OnClickListener() {
            @Override public void onClick(View v) { ym[1]--; if (ym[1] < 0) { ym[1] = 11; ym[0]--; } paint.run(); }
        }));
        nav.addView(hdrLbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        nav.addView(makeIconBtn("chev_right", 34, 15, pal.text, pal.surfaceAlt, pal.borderStrong, new View.OnClickListener() {
            @Override public void onClick(View v) { ym[1]++; if (ym[1] > 11) { ym[1] = 0; ym[0]++; } paint.run(); }
        }));
        body.addView(nav);
        body.addView(calBox);
        paint.run();

        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.END);
        TextView clr = makeButton("Limpar", false, new View.OnClickListener() {
            @Override public void onClick(View v) { closeModalView(holder[0]); onPick.on(""); }
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.rightMargin = dp(8);
        footer.addView(clr, clp);
        footer.addView(makeButton("Hoje", true, new View.OnClickListener() {
            @Override public void onClick(View v) { closeModalView(holder[0]); onPick.on(todayISO()); }
        }));
        holder[0] = showModal("Selecionar Data", null, body, footer);
    }

    // Custom Month Picker
    private void showMonthPicker(final String currentYm, final StrCb onPick) {
        int startYr = Calendar.getInstance().get(Calendar.YEAR);
        try { if (currentYm != null && currentYm.length() >= 4) startYr = Integer.parseInt(currentYm.substring(0, 4)); } catch (Exception ignored) {}
        final int[] yr = {startYr};
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        final TextView yrLbl = makeTitle(String.valueOf(yr[0]), 15);
        yrLbl.setGravity(Gravity.CENTER);
        final LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        final FrameLayout[] holder = new FrameLayout[1];

        final Runnable paint = new Runnable() {
            @Override public void run() {
                yrLbl.setText(String.valueOf(yr[0]));
                grid.removeAllViews();
                for (int r = 0; r < 4; r++) {
                    LinearLayout row = new LinearLayout(Financas.this);
                    for (int c = 0; c < 3; c++) {
                        int idx = r * 3 + c;
                        final String ym = String.format(Locale.US, "%04d-%02d", yr[0], idx + 1);
                        boolean sel = ym.equals(currentYm);
                        TextView b = makeStyledButton(MONTH_SHORT[idx], sel ? pal.primarySoft : pal.surfaceAlt, sel ? pal.primary : pal.text, sel ? pal.primary : pal.border, new View.OnClickListener() {
                            @Override public void onClick(View v) { closeModalView(holder[0]); onPick.on(ym); }
                        });
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(42), 1f);
                        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
                        row.addView(b, lp);
                    }
                    grid.addView(row);
                }
            }
        };
        nav.addView(makeIconBtn("chev_left", 34, 15, pal.text, pal.surfaceAlt, pal.borderStrong, new View.OnClickListener() { @Override public void onClick(View v) { yr[0]--; paint.run(); } }));
        nav.addView(yrLbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        nav.addView(makeIconBtn("chev_right", 34, 15, pal.text, pal.surfaceAlt, pal.borderStrong, new View.OnClickListener() { @Override public void onClick(View v) { yr[0]++; paint.run(); } }));
        body.addView(nav);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.topMargin = dp(10);
        body.addView(grid, glp);
        paint.run();
        holder[0] = showModal("Selecionar Mês", null, body, null);
    }

    // Custom Day-of-Month Picker
    private void showDayPicker(int currentDay, final IntCb onPick) {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final FrameLayout[] holder = new FrameLayout[1];
        for (int r = 0; r < 5; r++) {
            LinearLayout row = new LinearLayout(this);
            for (int c = 1; c <= 7; c++) {
                final int d = r * 7 + c;
                if (d > 31) {
                    row.addView(new View(this), new LinearLayout.LayoutParams(0, dp(38), 1f));
                    continue;
                }
                boolean sel = d == currentDay;
                TextView b = makeStyledButton(String.valueOf(d), sel ? pal.primary : pal.surfaceAlt, sel ? pal.onPrimary : pal.text, sel ? Color.TRANSPARENT : pal.border, new View.OnClickListener() {
                    @Override public void onClick(View v) { closeModalView(holder[0]); onPick.on(d); }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(38), 1f);
                lp.setMargins(dp(2), dp(2), dp(2), dp(2));
                row.addView(b, lp);
            }
            body.addView(row);
        }
        holder[0] = showModal("Dia do Vencimento", null, body, null);
    }

    // =====================================================
    // NOTIFICAÇÕES, ALARMES, SELETOR DE HORA & FATURA DO DIA
    // =====================================================
    static class DueInvoiceItem {
        JSONObject card;
        int cardId;
        String cardName;
        String cardColor;
        String ym;
        double sum;
        int count;
        List<JSONObject> items;
        String when;
        String key;
    }

    private static JSONObject makeDefaultNotifPrefsStatic() {
        JSONObject n = new JSONObject();
        try {
            n.put("enabled", true);
            n.put("invoiceEnabled", true);
            n.put("invoiceTime", "07:00");
            n.put("subEnabled", true);
            n.put("subTime", "09:00");
            n.put("monthSummaryEnabled", true);
            n.put("monthSummaryTime", "20:00");
            n.put("sentLog", new JSONObject());
            n.put("paidInvoicePrompts", new JSONObject());
        } catch (JSONException ignored) {}
        return n;
    }

    private static String normalizeHHMM(String val, String fallback) {
        String s = val == null ? "" : val.trim();
        return s.matches("^([01]\\d|2[0-3]):([0-5]\\d)$") ? s : fallback;
    }

    private static JSONObject normalizeNotifPrefsStatic(JSONObject raw) {
        JSONObject out = makeDefaultNotifPrefsStatic();
        if (raw == null) return out;
        try {
            out.put("enabled", raw.optBoolean("enabled", true));
            out.put("invoiceEnabled", raw.optBoolean("invoiceEnabled", true));
            out.put("invoiceTime", normalizeHHMM(raw.optString("invoiceTime", "07:00"), "07:00"));
            out.put("subEnabled", raw.optBoolean("subEnabled", true));
            out.put("subTime", normalizeHHMM(raw.optString("subTime", "09:00"), "09:00"));
            out.put("monthSummaryEnabled", raw.optBoolean("monthSummaryEnabled", true));
            out.put("monthSummaryTime", normalizeHHMM(raw.optString("monthSummaryTime", "20:00"), "20:00"));
            JSONObject rawSent = raw.optJSONObject("sentLog");
            if (rawSent != null) {
                JSONObject sent = new JSONObject();
                JSONArray names = rawSent.names();
                if (names != null) {
                    for (int i = 0; i < names.length(); i++) {
                        String k = names.optString(i);
                        if (rawSent.optBoolean(k, false)) sent.put(k, true);
                    }
                }
                out.put("sentLog", sent);
            }
            JSONObject rawPaid = raw.optJSONObject("paidInvoicePrompts");
            if (rawPaid != null) {
                JSONObject paid = new JSONObject();
                JSONArray names = rawPaid.names();
                if (names != null) {
                    for (int i = 0; i < names.length(); i++) {
                        String k = names.optString(i);
                        if (rawPaid.optBoolean(k, false)) paid.put(k, true);
                    }
                }
                out.put("paidInvoicePrompts", paid);
            }
        } catch (JSONException ignored) {}
        return out;
    }

    private JSONObject getNotifPrefsObj() {
        JSONObject p = getPrefsObj();
        JSONObject np = p.optJSONObject("notifications");
        JSONObject norm = normalizeNotifPrefsStatic(np);
        try { p.put("notifications", norm); } catch (JSONException ignored) {}
        return norm;
    }

    private static int daysInMonthStatic(int year, int month1to12) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.YEAR, year);
        c.set(Calendar.MONTH, month1to12 - 1);
        c.set(Calendar.DAY_OF_MONTH, 1);
        return c.getActualMaximum(Calendar.DAY_OF_MONTH);
    }

    private static int effectiveDueDayStatic(int dueDay, int year, int month1to12) {
        int safe = Math.max(1, dueDay);
        return Math.min(safe, daysInMonthStatic(year, month1to12));
    }

    private static String ymFromCalStatic(Calendar c) {
        return String.format(Locale.US, "%04d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1);
    }

    private static String hhmmFromCalStatic(Calendar c) {
        return String.format(Locale.US, "%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
    }

    private static boolean isLastDayOfMonthStatic(Calendar c) {
        return c.get(Calendar.DAY_OF_MONTH) == daysInMonthStatic(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1);
    }

    private static int diffMonthsYMStatic(String fromYm, String toYm) {
        if (fromYm == null || toYm == null || !fromYm.matches("^\\d{4}-\\d{2}$") || !toYm.matches("^\\d{4}-\\d{2}$")) return 0;
        int fy = Integer.parseInt(fromYm.substring(0, 4));
        int fm = Integer.parseInt(fromYm.substring(5, 7));
        int ty = Integer.parseInt(toYm.substring(0, 4));
        int tm = Integer.parseInt(toYm.substring(5, 7));
        return (ty - fy) * 12 + (tm - fm);
    }

    private static String addMonthsYMStatic(String ym, int delta) {
        if (ym == null || !ym.matches("^\\d{4}-\\d{2}$")) return ymFromCalStatic(Calendar.getInstance());
        int y = Integer.parseInt(ym.substring(0, 4));
        int m = Integer.parseInt(ym.substring(5, 7)) - 1 + delta;
        y += Math.floorDiv(m, 12);
        m = ((m % 12) + 12) % 12;
        return String.format(Locale.US, "%04d-%02d", y, m + 1);
    }

    private static String formatYMLongStatic(String ym) {
        if (ym == null || !ym.matches("^\\d{4}-\\d{2}$")) return "";
        int m = Integer.parseInt(ym.substring(5, 7)) - 1;
        if (m < 0 || m > 11) return ym;
        return MONTH_LONG[m] + " " + ym.substring(0, 4);
    }

    private static String fmtMoneyStatic(double val, String cur) {
        DecimalFormatSymbols sym = new DecimalFormatSymbols(new Locale("pt", "BR"));
        sym.setGroupingSeparator('.');
        sym.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0.00", sym);
        String prefix = val < -0.0001 ? "-" : "";
        return prefix + (cur == null || cur.isEmpty() ? "R$" : cur) + " " + df.format(Math.abs(val));
    }

    private static double cardInvoiceForMonthStatic(JSONObject data, int cardId, String ym, List<JSONObject> outItems) {
        double sum = 0;
        JSONArray ps = data.optJSONArray("creditPurchases");
        if (ps == null) return 0;
        for (int i = 0; i < ps.length(); i++) {
            JSONObject p = ps.optJSONObject(i);
            if (p == null || p.optInt("cardId") != cardId || p.optBoolean("settled", false)) continue;
            int off = diffMonthsYMStatic(p.optString("startMonth"), ym);
            int inst = Math.max(1, p.optInt("installments", 1));
            if (off >= 0 && off < inst) {
                double val = p.optDouble("totalAmount", 0) / inst;
                sum += val;
                if (outItems != null) {
                    try {
                        JSONObject it = new JSONObject();
                        it.put("desc", p.optString("desc"));
                        it.put("category", p.optString("category", "Outros"));
                        it.put("amount", val);
                        it.put("instLabel", inst > 1 ? (off + 1) + "/" + inst : "À vista");
                        outItems.add(it);
                    } catch (JSONException ignored) {}
                }
            }
        }
        return sum;
    }

    private static boolean isInvoiceLaunchedInTxStatic(JSONObject data, int cardId, String ym) {
        JSONArray txs = data.optJSONArray("transactions");
        if (txs == null) return false;
        for (int i = 0; i < txs.length(); i++) {
            JSONObject tx = txs.optJSONObject(i);
            if (tx == null) continue;
            boolean isInv = "cc_invoice".equals(tx.optString("source")) || tx.optBoolean("isCreditInvoice", false);
            if (!isInv) continue;
            boolean matchCard = tx.optInt("cardId", -1) == cardId || tx.optInt("invoiceCardId", -1) == cardId;
            if (!matchCard) continue;
            if (ym.equals(tx.optString("cycleMonth")) || tx.optString("date", "").startsWith(ym)) return true;
        }
        return false;
    }

    private static boolean isInvoicePaidOrLaunchedStatic(JSONObject data, JSONObject card, String ym) {
        int cardId = card.optInt("id");
        JSONObject p = data.optJSONObject("prefs");
        JSONObject np = p != null ? p.optJSONObject("notifications") : null;
        JSONObject paid = np != null ? np.optJSONObject("paidInvoicePrompts") : null;
        if (paid != null && paid.optBoolean(cardId + "|" + ym, false)) return true;
        String cycle = card.optString("cycleMonth", "");
        if (!cycle.isEmpty() && cycle.compareTo(ym) > 0) return true;
        return isInvoiceLaunchedInTxStatic(data, cardId, ym);
    }

    private static List<DueInvoiceItem> getDueInvoicesStatic(JSONObject data, Calendar ref, boolean includeTomorrow) {
        List<DueInvoiceItem> out = new ArrayList<>();
        JSONArray cards = data.optJSONArray("creditCards");
        if (cards == null) return out;
        int ty = ref.get(Calendar.YEAR), tm = ref.get(Calendar.MONTH) + 1, td = ref.get(Calendar.DAY_OF_MONTH);
        String tym = ymFromCalStatic(ref);
        Calendar next = (Calendar) ref.clone();
        next.add(Calendar.DAY_OF_MONTH, 1);
        int ny = next.get(Calendar.YEAR), nm = next.get(Calendar.MONTH) + 1, nd = next.get(Calendar.DAY_OF_MONTH);
        String nym = ymFromCalStatic(next);
        for (int i = 0; i < cards.length(); i++) {
            JSONObject card = cards.optJSONObject(i);
            if (card == null) continue;
            int cid = card.optInt("id");
            int dueDay = card.optInt("dueDay", 10);
            if (td == effectiveDueDayStatic(dueDay, ty, tm) && !isInvoicePaidOrLaunchedStatic(data, card, tym)) {
                List<JSONObject> items = new ArrayList<>();
                double sum = cardInvoiceForMonthStatic(data, cid, tym, items);
                if (sum > 0) {
                    DueInvoiceItem di = new DueInvoiceItem();
                    di.card = card; di.cardId = cid; di.cardName = card.optString("name", "Cartão");
                    di.cardColor = card.optString("color", "#ab9df2"); di.ym = tym; di.sum = sum;
                    di.count = items.size(); di.items = items; di.when = "today";
                    di.key = "inv_due:" + cid + ":" + tym;
                    out.add(di);
                }
            }
            if (includeTomorrow && nd == effectiveDueDayStatic(dueDay, ny, nm) && !isInvoicePaidOrLaunchedStatic(data, card, nym)) {
                List<JSONObject> items = new ArrayList<>();
                double sum = cardInvoiceForMonthStatic(data, cid, nym, items);
                if (sum > 0) {
                    DueInvoiceItem di = new DueInvoiceItem();
                    di.card = card; di.cardId = cid; di.cardName = card.optString("name", "Cartão");
                    di.cardColor = card.optString("color", "#ab9df2"); di.ym = nym; di.sum = sum;
                    di.count = items.size(); di.items = items; di.when = "tomorrow";
                    di.key = "inv_pre:" + cid + ":" + nym;
                    out.add(di);
                }
            }
        }
        return out;
    }

    private static List<JSONObject> getSubsDueTomorrowStatic(JSONObject data, Calendar ref, String[] outTomorrowYm) {
        List<JSONObject> out = new ArrayList<>();
        Calendar next = (Calendar) ref.clone();
        next.add(Calendar.DAY_OF_MONTH, 1);
        int ny = next.get(Calendar.YEAR), nm = next.get(Calendar.MONTH) + 1, nd = next.get(Calendar.DAY_OF_MONTH);
        String nym = ymFromCalStatic(next);
        if (outTomorrowYm != null && outTomorrowYm.length > 0) outTomorrowYm[0] = nym;
        JSONArray subs = data.optJSONArray("subscriptions");
        if (subs == null) return out;
        for (int i = 0; i < subs.length(); i++) {
            JSONObject s = subs.optJSONObject(i);
            if (s == null || !s.optBoolean("active", true)) continue;
            if (nym.equals(s.optString("lastLaunchedMonth", ""))) continue;
            if (nd == effectiveDueDayStatic(s.optInt("dueDay", 1), ny, nm)) out.add(s);
        }
        return out;
    }

    private static double[] calcMonthSummaryStatic(JSONObject data, String ym) {
        double inc = 0, exp = 0;
        JSONArray txs = data.optJSONArray("transactions");
        if (txs != null) {
            for (int i = 0; i < txs.length(); i++) {
                JSONObject t = txs.optJSONObject(i);
                if (t == null || !t.optString("date", "").startsWith(ym)) continue;
                if ("income".equals(t.optString("type"))) inc += t.optDouble("amount", 0);
                else exp += t.optDouble("amount", 0);
            }
        }
        return new double[]{inc, exp, inc - exp};
    }

    private static JSONObject readStateFileStatic(Context ctx) {
        File f = new File(ctx.getFilesDir(), DATA_FILE);
        if (!f.exists()) return null;
        try {
            FileInputStream fis = new FileInputStream(f);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = fis.read(buf)) > 0) bos.write(buf, 0, n);
            fis.close();
            return new JSONObject(bos.toString("UTF-8"));
        } catch (Exception e) {
            return null;
        }
    }

    private static void writeStateFileStatic(Context ctx, JSONObject data) {
        try {
            File f = new File(ctx.getFilesDir(), DATA_FILE);
            FileOutputStream fos = new FileOutputStream(f);
            fos.write(data.toString().getBytes(StandardCharsets.UTF_8));
            fos.flush();
            fos.close();
        } catch (Exception ignored) {}
    }

    private static void ensureNotifChannelStatic(Context ctx) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(NOTIF_CHANNEL_ID, "Lembretes Financeiros", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Avisos de faturas, mensalidades e resumo do fim do mês");
            nm.createNotificationChannel(ch);
        }
    }

    private static boolean hasPostNotifPermissionStatic(Context ctx) {
        if (Build.VERSION.SDK_INT < 33) return true;
        return ctx.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
    }

    private static boolean postSystemNotificationStatic(Context ctx, int notifId, String title, String body) {
        try {
            ensureNotifChannelStatic(ctx);
            if (!hasPostNotifPermissionStatic(ctx)) return false;
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return false;
            Intent launch = new Intent(ctx, Financas.class);
            launch.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int piFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
            PendingIntent contentPi = PendingIntent.getActivity(ctx, notifId, launch, piFlags);
            Notification.Builder b = new Notification.Builder(ctx, NOTIF_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(contentPi);
            nm.notify(notifId, b.build());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void scheduleSingleAlarmStatic(Context ctx, String kind, int reqCode, String hhmm) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(ctx, ReminderReceiver.class);
        i.setAction(ACTION_REMINDER);
        i.putExtra(EXTRA_REMINDER_KIND, kind);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getBroadcast(ctx, reqCode, i, piFlags);
        String safe = normalizeHHMM(hhmm, "09:00");
        String[] parts = safe.split(":");
        int hr = Integer.parseInt(parts[0]);
        int min = Integer.parseInt(parts[1]);
        Calendar target = Calendar.getInstance();
        long now = System.currentTimeMillis();
        target.set(Calendar.HOUR_OF_DAY, hr);
        target.set(Calendar.MINUTE, min);
        target.set(Calendar.SECOND, 0);
        target.set(Calendar.MILLISECOND, 0);
        if (target.getTimeInMillis() <= now + 1000L) {
            target.add(Calendar.DAY_OF_MONTH, 1);
        }
        try {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.getTimeInMillis(), pi);
        } catch (Throwable ignored) {}
    }

    private static void cancelSingleAlarmStatic(Context ctx, String kind, int reqCode) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(ctx, ReminderReceiver.class);
        i.setAction(ACTION_REMINDER);
        i.putExtra(EXTRA_REMINDER_KIND, kind);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getBroadcast(ctx, reqCode, i, piFlags);
        am.cancel(pi);
    }

    private static void scheduleAllReminders(Context ctx, JSONObject data) {
        if (ctx == null || data == null) return;
        JSONObject p = data.optJSONObject("prefs");
        JSONObject np = normalizeNotifPrefsStatic(p != null ? p.optJSONObject("notifications") : null);
        boolean master = np.optBoolean("enabled", true);
        if (master && np.optBoolean("invoiceEnabled", true)) {
            scheduleSingleAlarmStatic(ctx, "invoice", ALARM_REQ_INVOICE, np.optString("invoiceTime", "07:00"));
        } else {
            cancelSingleAlarmStatic(ctx, "invoice", ALARM_REQ_INVOICE);
        }
        if (master && np.optBoolean("subEnabled", true)) {
            scheduleSingleAlarmStatic(ctx, "sub", ALARM_REQ_SUB, np.optString("subTime", "09:00"));
        } else {
            cancelSingleAlarmStatic(ctx, "sub", ALARM_REQ_SUB);
        }
        if (master && np.optBoolean("monthSummaryEnabled", true)) {
            scheduleSingleAlarmStatic(ctx, "month", ALARM_REQ_MONTH, np.optString("monthSummaryTime", "20:00"));
        } else {
            cancelSingleAlarmStatic(ctx, "month", ALARM_REQ_MONTH);
        }
    }

    private static List<String[]> evaluateAndNotifyStatic(Context ctx, JSONObject data, String kindFilter, Calendar ref, boolean persistToFile) {
        List<String[]> sent = new ArrayList<>();
        if (ctx == null || data == null) return sent;
        try {
            JSONObject p = data.optJSONObject("prefs");
            if (p == null) { p = new JSONObject(); data.put("prefs", p); }
            JSONObject np = normalizeNotifPrefsStatic(p.optJSONObject("notifications"));
            p.put("notifications", np);
            if (!np.optBoolean("enabled", true)) return sent;
            JSONObject sentLog = np.optJSONObject("sentLog");
            if (sentLog == null) { sentLog = new JSONObject(); np.put("sentLog", sentLog); }
            String cur = p.optString("currency", "R$");
            String hhmm = hhmmFromCalStatic(ref);
            String tym = ymFromCalStatic(ref);
            boolean dirty = false;
            boolean checkAll = kindFilter == null || kindFilter.isEmpty();

            if ((checkAll || "invoice".equals(kindFilter)) && np.optBoolean("invoiceEnabled", true)
                    && (!checkAll || hhmm.compareTo(np.optString("invoiceTime", "07:00")) >= 0)) {
                List<DueInvoiceItem> dueList = getDueInvoicesStatic(data, ref, true);
                for (DueInvoiceItem item : dueList) {
                    if (sentLog.optBoolean(item.key, false)) continue;
                    sentLog.put(item.key, true);
                    dirty = true;
                    String title = "today".equals(item.when) ? "Fatura vence hoje: " + item.cardName : "Fatura vence amanhã: " + item.cardName;
                    String body = fmtMoneyStatic(item.sum, cur) + " (" + item.count + (item.count == 1 ? " item)" : " itens)");
                    postSystemNotificationStatic(ctx, item.key.hashCode(), title, body);
                    sent.add(new String[]{title, body});
                }
            }

            if ((checkAll || "sub".equals(kindFilter)) && np.optBoolean("subEnabled", true)
                    && (!checkAll || hhmm.compareTo(np.optString("subTime", "09:00")) >= 0)) {
                String[] tomYm = new String[1];
                List<JSONObject> subs = getSubsDueTomorrowStatic(data, ref, tomYm);
                for (JSONObject s : subs) {
                    String key = "sub_pre:" + s.optInt("id") + ":" + tomYm[0];
                    if (sentLog.optBoolean(key, false)) continue;
                    sentLog.put(key, true);
                    dirty = true;
                    String title = "Mensalidade amanhã: " + s.optString("desc", "Assinatura");
                    String body = "Cobrança de " + fmtMoneyStatic(s.optDouble("amount", 0), cur) + " prevista para amanhã";
                    postSystemNotificationStatic(ctx, key.hashCode(), title, body);
                    sent.add(new String[]{title, body});
                }
            }

            if ((checkAll || "month".equals(kindFilter)) && np.optBoolean("monthSummaryEnabled", true)
                    && isLastDayOfMonthStatic(ref)
                    && (!checkAll || hhmm.compareTo(np.optString("monthSummaryTime", "20:00")) >= 0)) {
                String key = "month_sum:" + tym;
                if (!sentLog.optBoolean(key, false)) {
                    sentLog.put(key, true);
                    dirty = true;
                    double[] sum = calcMonthSummaryStatic(data, tym);
                    String title = "Resumo de " + formatYMLongStatic(tym);
                    String body = "Receitas: " + fmtMoneyStatic(sum[0], cur) + " · Despesas: " + fmtMoneyStatic(sum[1], cur) + " · Saldo: " + fmtMoneyStatic(sum[2], cur);
                    postSystemNotificationStatic(ctx, key.hashCode(), title, body);
                    sent.add(new String[]{title, body});
                }
            }

            if (dirty && persistToFile) writeStateFileStatic(ctx, data);
        } catch (JSONException ignored) {}
        return sent;
    }

    private void checkScheduledNotificationsInApp() {
        List<String[]> sent = evaluateAndNotifyStatic(this, state, null, Calendar.getInstance(), true);
        if (sent.size() == 1) {
            showToast(sent.get(0)[0] + ": " + sent.get(0)[1], "info");
        } else if (sent.size() > 1) {
            showToast(sent.size() + " lembretes financeiros: " + sent.get(0)[0], "info");
        }
    }

    private void showTimePickerModal(String title, String currentHHMM, final StrCb onPick) {
        String safe = normalizeHHMM(currentHHMM, "09:00");
        String[] parts = safe.split(":");
        final int[] hm = {Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
        final FrameLayout[] holder = new FrameLayout[1];

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);

        LinearLayout dispCard = new LinearLayout(this);
        dispCard.setOrientation(LinearLayout.HORIZONTAL);
        dispCard.setGravity(Gravity.CENTER);
        dispCard.setPadding(dp(12), dp(14), dp(12), dp(14));
        dispCard.setBackground(roundRect(pal.surfaceAlt, dp(12), pal.border, dp(1)));

        final TextView hourTv = new TextView(this);
        hourTv.setTextSize(26);
        hourTv.setTypeface(Typeface.DEFAULT_BOLD);
        hourTv.setTextColor(pal.primary);
        hourTv.setGravity(Gravity.CENTER);
        hourTv.setPadding(dp(14), dp(6), dp(14), dp(6));
        hourTv.setBackground(roundRect(pal.fieldBg, dp(10), pal.borderStrong, dp(1)));

        final TextView minTv = new TextView(this);
        minTv.setTextSize(26);
        minTv.setTypeface(Typeface.DEFAULT_BOLD);
        minTv.setTextColor(pal.primary);
        minTv.setGravity(Gravity.CENTER);
        minTv.setPadding(dp(14), dp(6), dp(14), dp(6));
        minTv.setBackground(roundRect(pal.fieldBg, dp(10), pal.borderStrong, dp(1)));

        final Runnable refreshDisplay = new Runnable() {
            @Override public void run() {
                hourTv.setText(String.format(Locale.US, "%02d", hm[0]));
                minTv.setText(String.format(Locale.US, "%02d", hm[1]));
            }
        };
        refreshDisplay.run();

        LinearLayout hCol = new LinearLayout(this);
        hCol.setOrientation(LinearLayout.VERTICAL);
        hCol.setGravity(Gravity.CENTER_HORIZONTAL);
        hCol.addView(makeSub("HORA"));
        hCol.addView(spacer(4));
        hCol.addView(hourTv, new LinearLayout.LayoutParams(dp(78), ViewGroup.LayoutParams.WRAP_CONTENT));
        hCol.addView(spacer(6));
        LinearLayout hBtns = new LinearLayout(this);
        hBtns.addView(makeIconBtn("minus", 34, 14, pal.text, pal.surface, pal.borderStrong, new View.OnClickListener() {
            @Override public void onClick(View v) { hm[0] = (hm[0] + 23) % 24; refreshDisplay.run(); }
        }));
        hBtns.addView(wspacer(6));
        hBtns.addView(makeIconBtn("plus", 34, 14, pal.text, pal.surface, pal.borderStrong, new View.OnClickListener() {
            @Override public void onClick(View v) { hm[0] = (hm[0] + 1) % 24; refreshDisplay.run(); }
        }));
        hCol.addView(hBtns);

        TextView sep = new TextView(this);
        sep.setText(":");
        sep.setTextSize(26);
        sep.setTypeface(Typeface.DEFAULT_BOLD);
        sep.setTextColor(pal.textMuted);
        sep.setPadding(dp(12), dp(8), dp(12), 0);

        LinearLayout mCol = new LinearLayout(this);
        mCol.setOrientation(LinearLayout.VERTICAL);
        mCol.setGravity(Gravity.CENTER_HORIZONTAL);
        mCol.addView(makeSub("MINUTO"));
        mCol.addView(spacer(4));
        mCol.addView(minTv, new LinearLayout.LayoutParams(dp(78), ViewGroup.LayoutParams.WRAP_CONTENT));
        mCol.addView(spacer(6));
        LinearLayout mBtns = new LinearLayout(this);
        mBtns.addView(makeIconBtn("minus", 34, 14, pal.text, pal.surface, pal.borderStrong, new View.OnClickListener() {
            @Override public void onClick(View v) { hm[1] = (hm[1] + 59) % 60; refreshDisplay.run(); }
        }));
        mBtns.addView(wspacer(6));
        mBtns.addView(makeIconBtn("plus", 34, 14, pal.text, pal.surface, pal.borderStrong, new View.OnClickListener() {
            @Override public void onClick(View v) { hm[1] = (hm[1] + 1) % 60; refreshDisplay.run(); }
        }));
        mCol.addView(mBtns);

        dispCard.addView(hCol);
        dispCard.addView(sep);
        dispCard.addView(mCol);
        body.addView(dispCard);
        body.addView(spacer(10));

        LinearLayout presets = new LinearLayout(this);
        String[] presetVals = {"07:00", "09:00", "12:00", "20:00"};
        for (int i = 0; i < presetVals.length; i++) {
            final String pv = presetVals[i];
            TextView pb = makeButton(pv, false, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    String[] sp = pv.split(":");
                    hm[0] = Integer.parseInt(sp[0]);
                    hm[1] = Integer.parseInt(sp[1]);
                    refreshDisplay.run();
                }
            });
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < presetVals.length - 1) plp.rightMargin = dp(5);
            presets.addView(pb, plp);
        }
        body.addView(presets);

        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.END);
        TextView cancel = makeButton("Cancelar", false, new View.OnClickListener() {
            @Override public void onClick(View v) { closeModalView(holder[0]); }
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.rightMargin = dp(8);
        footer.addView(cancel, clp);
        footer.addView(makeButton("Aplicar", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                String res = String.format(Locale.US, "%02d:%02d", hm[0], hm[1]);
                closeModalView(holder[0]);
                onPick.on(res);
            }
        }));
        holder[0] = showModal(title, "Formato 24 horas (HH:MM)", body, footer);
    }

    private void promptDueInvoicesSequentially() {
        if (dueInvoiceModalOpen || welcomeModalOpen || state == null) return;
        List<DueInvoiceItem> list = getDueInvoicesStatic(state, Calendar.getInstance(), false);
        dueInvoiceQueue.clear();
        for (DueInvoiceItem item : list) {
            if (!sessionDismissedDueInvoices.contains(item.cardId + "|" + item.ym)) {
                dueInvoiceQueue.add(item);
            }
        }
        showNextDueInvoiceInQueue();
    }

    private void showNextDueInvoiceInQueue() {
        if (dueInvoiceQueue.isEmpty()) { dueInvoiceModalOpen = false; return; }
        final DueInvoiceItem item = dueInvoiceQueue.remove(0);
        dueInvoiceModalOpen = true;
        final FrameLayout[] holder = new FrameLayout[1];

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);

        LinearLayout infoCard = new LinearLayout(this);
        infoCard.setOrientation(LinearLayout.HORIZONTAL);
        infoCard.setGravity(Gravity.CENTER_VERTICAL);
        infoCard.setPadding(dp(12), dp(12), dp(12), dp(12));
        infoCard.setBackground(roundRect(pal.surfaceAlt, dp(12), pal.border, dp(1)));

        View dot = new View(this);
        dot.setBackground(roundRect(parseColorSafe(item.cardColor, pal.purple), dp(99), Color.TRANSPARENT, 0));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(14), dp(14));
        dlp.rightMargin = dp(10);
        infoCard.addView(dot, dlp);

        LinearLayout meta = new LinearLayout(this);
        meta.setOrientation(LinearLayout.VERTICAL);
        meta.addView(makeTitle(item.cardName, 14.5f));
        meta.addView(makeSub(item.count + (item.count == 1 ? " compra no vencimento de hoje" : " compras no vencimento de hoje")));
        infoCard.addView(meta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView amtTv = new TextView(this);
        amtTv.setText(fmtMoney(item.sum));
        amtTv.setTextColor(pal.expense);
        amtTv.setTextSize(15);
        amtTv.setTypeface(Typeface.DEFAULT_BOLD);
        infoCard.addView(amtTv);
        body.addView(infoCard);
        body.addView(spacer(10));

        TextView q = new TextView(this);
        q.setText("A fatura de " + item.cardName + " vence hoje. Ela já foi paga?");
        q.setTextColor(pal.textSoft);
        q.setTextSize(13.5f);
        body.addView(q);

        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.END);
        TextView laterBtn = makeButton("Ainda não", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                sessionDismissedDueInvoices.add(item.cardId + "|" + item.ym);
                dueInvoiceModalOpen = false;
                closeModalView(holder[0]);
                handler.postDelayed(new Runnable() { @Override public void run() { showNextDueInvoiceInQueue(); } }, 200);
            }
        });
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.rightMargin = dp(8);
        footer.addView(laterBtn, llp);

        footer.addView(makeButton("Sim, já foi paga", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                sessionDismissedDueInvoices.add(item.cardId + "|" + item.ym);
                try {
                    JSONObject np = getNotifPrefsObj();
                    JSONObject paid = np.optJSONObject("paidInvoicePrompts");
                    if (paid == null) { paid = new JSONObject(); np.put("paidInvoicePrompts", paid); }
                    paid.put(item.cardId + "|" + item.ym, true);
                    if (!isInvoiceLaunchedInTxStatic(state, item.cardId, item.ym)) {
                        if (item.ym.equals(item.card.optString("cycleMonth"))) {
                            launchCardInvoice(item.card);
                        } else {
                            int y = Integer.parseInt(item.ym.substring(0, 4));
                            int m = Integer.parseInt(item.ym.substring(5, 7));
                            int d = effectiveDueDayStatic(item.card.optInt("dueDay", 10), y, m);
                            JSONObject tx = new JSONObject();
                            tx.put("id", nextId());
                            tx.put("date", item.ym + "-" + String.format(Locale.US, "%02d", d));
                            tx.put("desc", "Fatura " + item.cardName + " (" + formatYM(item.ym) + ")");
                            tx.put("category", "Cartão de Crédito");
                            tx.put("type", "expense");
                            tx.put("amount", item.sum);
                            tx.put("source", "cc_invoice");
                            tx.put("cardId", item.cardId);
                            tx.put("cycleMonth", item.ym);
                            JSONArray invArr = new JSONArray();
                            for (JSONObject it : item.items) invArr.put(it);
                            tx.put("invoiceItems", invArr);
                            JSONArray nextArr = new JSONArray();
                            nextArr.put(tx);
                            JSONArray oldArr = arr("transactions");
                            for (int i = 0; i < oldArr.length(); i++) nextArr.put(oldArr.opt(i));
                            state.put("transactions", nextArr);
                            if (item.card.optString("cycleMonth", "").compareTo(item.ym) <= 0) {
                                item.card.put("cycleMonth", addMonthsYMStatic(item.ym, 1));
                            }
                            saveState();
                            rebuildSidebarContent();
                            renderCurrentPage();
                            showToast("Fatura lançada nas despesas (" + fmtMoney(item.sum) + ")");
                        }
                    } else {
                        saveState();
                        showToast("Fatura de " + item.cardName + " marcada como paga");
                    }
                } catch (JSONException ignored) {}
                dueInvoiceModalOpen = false;
                closeModalView(holder[0]);
                handler.postDelayed(new Runnable() { @Override public void run() { showNextDueInvoiceInQueue(); } }, 200);
            }
        }));
        holder[0] = showModal("Fatura vence hoje", "Ciclo " + formatYMLongStatic(item.ym), body, footer);
    }

    // =====================================================
    // PÁGINA 1: VISÃO GERAL & LANÇAMENTOS
    // =====================================================
    private List<JSONObject> getFilteredTransactions() {
        String q = normText(filterSearch);
        JSONArray src = arr("transactions");
        List<JSONObject> out = new ArrayList<>();
        for (int i = 0; i < src.length(); i++) {
            JSONObject t = src.optJSONObject(i);
            if (t == null) continue;
            if (!"all".equals(filterType) && !filterType.equals(t.optString("type"))) continue;
            if (!"all".equals(filterCategory) && !filterCategory.equals(t.optString("category"))) continue;
            String d = t.optString("date", "");
            if (!filterStart.isEmpty() && d.compareTo(filterStart) < 0) continue;
            if (!filterEnd.isEmpty() && d.compareTo(filterEnd) > 0) continue;
            if (!q.isEmpty() && !normText(t.optString("desc")).contains(q) && !normText(t.optString("category")).contains(q)) continue;
            out.add(t);
        }
        Collections.sort(out, new Comparator<JSONObject>() {
            @Override
            public int compare(JSONObject a, JSONObject b) {
                int cmp;
                if ("amount".equals(sortKey)) {
                    cmp = Double.compare(a.optDouble("amount", 0), b.optDouble("amount", 0));
                } else {
                    cmp = a.optString(sortKey, "").compareToIgnoreCase(b.optString(sortKey, ""));
                }
                if (cmp == 0) cmp = Integer.compare(b.optInt("id"), a.optInt("id"));
                return sortAsc ? cmp : -cmp;
            }
        });
        return out;
    }

    private String[] getAllCategories() {
        Set<String> set = new HashSet<>();
        JSONArray a = arr("transactions");
        for (int i = 0; i < a.length(); i++) {
            JSONObject t = a.optJSONObject(i);
            if (t != null && !t.optString("category").isEmpty()) set.add(t.optString("category"));
        }
        List<String> list = new ArrayList<>(set);
        Collections.sort(list, String.CASE_INSENSITIVE_ORDER);
        return list.toArray(new String[0]);
    }

    private void renderOverviewPage() {
        List<JSONObject> filtered = getFilteredTransactions();
        double inc = 0, exp = 0;
        int incN = 0, expN = 0;
        for (JSONObject t : filtered) {
            if ("income".equals(t.optString("type"))) { inc += t.optDouble("amount"); incN++; }
            else { exp += t.optDouble("amount"); expN++; }
        }
        double bal = inc - exp;
        int rate = inc > 0 ? Math.max(-999, (int) Math.round((bal / inc) * 100)) : 0;

        // KPIs
        contentContainer.addView(makeKpiRow(
            "Receitas", fmtMoney(inc), pal.income, incN + (incN == 1 ? " entrada" : " entradas"),
            "Despesas", fmtMoney(exp), pal.expense, expN + (expN == 1 ? " saída" : " saídas")
        ));
        contentContainer.addView(makeKpiRow(
            "Saldo", fmtMoney(bal), bal >= 0 ? pal.income : pal.expense, "Líquido do período",
            "Taxa de Economia", rate + "%", pal.cyan, filtered.size() + (filtered.size() == 1 ? " lançamento" : " lançamentos")
        ));

        // Active filter pills
        addFilterPills();

        // Charts (Padrão)
        if (!"minima".equals(viewMode())) {
            LinearLayout chartsWrap = new LinearLayout(this);
            chartsWrap.setOrientation(isWideLayout ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);

            LinearLayout donutCard = makeCard();
            LinearLayout dhdr = new LinearLayout(this);
            dhdr.setGravity(Gravity.CENTER_VERTICAL);
            final String dMode = getPrefsObj().optString("donutMode", "expense");
            dhdr.addView(makeTitle("income".equals(dMode) ? "Receitas por Categoria" : "Despesas por Categoria", 13.5f),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            dhdr.addView(makeButton("income".equals(dMode) ? "Ver Desp." : "Ver Rec.", false, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    try { getPrefsObj().put("donutMode", "income".equals(dMode) ? "expense" : "income"); } catch (JSONException ignored) {}
                    saveState();
                    renderCurrentPage();
                }
            }));
            donutCard.addView(dhdr);
            donutCard.addView(makeSub("Toque em uma fatia para filtrar"));
            DonutChartView donut = new DonutChartView(this, filtered, dMode);
            donutCard.addView(donut, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220)));

            LinearLayout monthCard = makeCard();
            monthCard.addView(makeTitle("Fluxo Mensal", 13.5f));
            monthCard.addView(makeSub("Receitas, despesas e saldo acumulado"));
            MonthlyChartView mcv = new MonthlyChartView(this);
            monthCard.addView(mcv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220)));

            if (isWideLayout) {
                LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp1.rightMargin = dp(6); lp1.bottomMargin = dp(12);
                LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp2.leftMargin = dp(6); lp2.bottomMargin = dp(12);
                chartsWrap.addView(donutCard, lp1);
                chartsWrap.addView(monthCard, lp2);
            } else {
                chartsWrap.addView(donutCard);
                chartsWrap.addView(monthCard);
            }
            contentContainer.addView(chartsWrap);
        }

        // Transactions List Card
        LinearLayout listCard = makeCard();
        LinearLayout lhdr = new LinearLayout(this);
        lhdr.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout lt = new LinearLayout(this);
        lt.setOrientation(LinearLayout.VERTICAL);
        lt.addView(makeTitle("Lançamentos Recentes", 14.5f));
        lt.addView(makeSub("Toque para editar, detalhar ou excluir"));
        lhdr.addView(lt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView pdfBtn = makeButton("PDF", false, new View.OnClickListener() {
            @Override public void onClick(View v) { showPdfExportModal(); }
        });
        lhdr.addView(pdfBtn);
        LinearLayout.LayoutParams lhlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lhlp.bottomMargin = dp(10);
        listCard.addView(lhdr, lhlp);

        // Integrated search & filter bar
        LinearLayout sfBar = new LinearLayout(this);
        sfBar.setOrientation(LinearLayout.VERTICAL);
        sfBar.setBackground(roundRect(pal.fieldBg, dp(10), pal.border, dp(1)));

        LinearLayout sRow = new LinearLayout(this);
        sRow.setOrientation(LinearLayout.HORIZONTAL);
        sRow.setGravity(Gravity.CENTER_VERTICAL);
        sRow.setPadding(dp(11), dp(2), dp(8), dp(2));

        SvgIconView searchIco = new SvgIconView(this, "search", pal.textMuted, 2.1f);
        LinearLayout.LayoutParams silp = new LinearLayout.LayoutParams(dp(15), dp(15));
        silp.rightMargin = dp(8);
        sRow.addView(searchIco, silp);

        final EditText searchEt = new EditText(this);
        searchEt.setHint("Buscar descrição ou categoria...");
        searchEt.setHintTextColor(pal.textMuted);
        searchEt.setTextColor(pal.text);
        searchEt.setTextSize(13.5f);
        searchEt.setSingleLine(true);
        searchEt.setBackground(null);
        searchEt.setPadding(0, dp(9), 0, dp(9));
        searchEt.setInputType(InputType.TYPE_CLASS_TEXT);
        searchEt.setText(filterSearch);
        searchEt.setSelection(filterSearch.length());
        sRow.addView(searchEt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final FrameLayout clearSearchBtn = new FrameLayout(this);
        clearSearchBtn.setVisibility(filterSearch.isEmpty() ? View.GONE : View.VISIBLE);
        SvgIconView clearSearchIco = new SvgIconView(this, "close", pal.textMuted, 2.3f);
        FrameLayout.LayoutParams csilp = new FrameLayout.LayoutParams(dp(12), dp(12), Gravity.CENTER);
        clearSearchBtn.addView(clearSearchIco, csilp);
        attachPressAnim(clearSearchBtn);
        clearSearchBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                filterSearch = "";
                txPage = 1;
                searchEt.setText("");
            }
        });
        sRow.addView(clearSearchBtn, new LinearLayout.LayoutParams(dp(26), dp(26)));
        sfBar.addView(sRow);

        View sfDiv = new View(this);
        sfDiv.setBackgroundColor(pal.border);
        sfBar.addView(sfDiv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chipScroll.setBackgroundColor(pal.surfaceAlt);
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER_VERTICAL);
        chipRow.setPadding(dp(8), dp(7), dp(8), dp(7));

        chipRow.addView(makeFilterChip(
            "all".equals(filterType) ? "Tipo" : ("income".equals(filterType) ? "Receitas" : "Despesas"),
            null, "chev_down", !"all".equals(filterType),
            new View.OnClickListener() {
                @Override public void onClick(View v) {
                    showPicker("Tipo", new String[]{"all", "income", "expense"}, new String[]{"Todos", "Receitas", "Despesas"}, filterType, new StrCb() {
                        @Override public void on(String val) { filterType = val; txPage = 1; renderCurrentPage(); }
                    }, v);
                }
            }
        ));
        chipRow.addView(makeFilterChip(
            "all".equals(filterCategory) ? "Categoria" : filterCategory,
            null, "chev_down", !"all".equals(filterCategory),
            new View.OnClickListener() {
                @Override public void onClick(View v) {
                    String[] cats = getAllCategories();
                    String[] vals = new String[cats.length + 1];
                    String[] lbls = new String[cats.length + 1];
                    vals[0] = "all"; lbls[0] = "Todas";
                    for (int i = 0; i < cats.length; i++) { vals[i + 1] = cats[i]; lbls[i + 1] = cats[i]; }
                    showPicker("Categoria", vals, lbls, filterCategory, new StrCb() {
                        @Override public void on(String val) { filterCategory = val; txPage = 1; renderCurrentPage(); }
                    }, v);
                }
            }
        ));
        chipRow.addView(makeFilterChip(
            filterStart.isEmpty() ? "De" : formatDateBR(filterStart),
            "calendar", null, !filterStart.isEmpty(),
            new View.OnClickListener() {
                @Override public void onClick(View v) {
                    showDatePicker(filterStart, new StrCb() {
                        @Override public void on(String iso) { filterStart = iso; txPage = 1; renderCurrentPage(); }
                    });
                }
            }
        ));
        chipRow.addView(makeFilterChip(
            filterEnd.isEmpty() ? "Até" : formatDateBR(filterEnd),
            "calendar", null, !filterEnd.isEmpty(),
            new View.OnClickListener() {
                @Override public void onClick(View v) {
                    showDatePicker(filterEnd, new StrCb() {
                        @Override public void on(String iso) { filterEnd = iso; txPage = 1; renderCurrentPage(); }
                    });
                }
            }
        ));
        if (countActiveFilters() > 0) {
            LinearLayout resetChip = new LinearLayout(this);
            resetChip.setOrientation(LinearLayout.HORIZONTAL);
            resetChip.setGravity(Gravity.CENTER_VERTICAL);
            resetChip.setPadding(dp(8), dp(5), dp(8), dp(5));
            SvgIconView ri = new SvgIconView(this, "close", pal.expense, 2.3f);
            LinearLayout.LayoutParams rilp = new LinearLayout.LayoutParams(dp(11), dp(11));
            rilp.rightMargin = dp(4);
            resetChip.addView(ri, rilp);
            TextView rt = new TextView(this);
            rt.setText("Limpar");
            rt.setTextColor(pal.expense);
            rt.setTextSize(11.5f);
            rt.setTypeface(Typeface.DEFAULT_BOLD);
            resetChip.addView(rt);
            attachPressAnim(resetChip);
            resetChip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    filterSearch = ""; filterType = "all"; filterCategory = "all"; filterStart = ""; filterEnd = ""; txPage = 1;
                    renderCurrentPage();
                }
            });
            chipRow.addView(resetChip);
        }
        chipScroll.addView(chipRow);
        sfBar.addView(chipScroll);

        LinearLayout.LayoutParams sfblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sfblp.bottomMargin = dp(10);
        listCard.addView(sfBar, sfblp);

        final LinearLayout txItemsWrap = new LinearLayout(this);
        txItemsWrap.setOrientation(LinearLayout.VERTICAL);
        populateTxItems(txItemsWrap, filtered);
        listCard.addView(txItemsWrap);

        searchEt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                filterSearch = s.toString();
                txPage = 1;
                clearSearchBtn.setVisibility(filterSearch.isEmpty() ? View.GONE : View.VISIBLE);
                populateTxItems(txItemsWrap, getFilteredTransactions());
            }
        });
        contentContainer.addView(listCard);
    }

    private View makeFilterChip(String label, String leadIcon, String trailIcon, boolean active, View.OnClickListener onClick) {
        LinearLayout chip = new LinearLayout(this);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setPadding(dp(9), dp(5), dp(8), dp(5));
        int fg = active ? pal.primary : pal.textSoft;
        chip.setBackground(roundRect(active ? pal.primarySoft : pal.fieldBg, dp(7), active ? pal.primary : pal.border, dp(1)));
        if (leadIcon != null) {
            SvgIconView li = new SvgIconView(this, leadIcon, fg, 2.0f);
            LinearLayout.LayoutParams lilp = new LinearLayout.LayoutParams(dp(12), dp(12));
            lilp.rightMargin = dp(5);
            chip.addView(li, lilp);
        }
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(fg);
        tv.setTextSize(11.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setMaxWidth(dp(120));
        chip.addView(tv);
        if (trailIcon != null) {
            SvgIconView ti = new SvgIconView(this, trailIcon, fg, 2.3f);
            LinearLayout.LayoutParams tilp = new LinearLayout.LayoutParams(dp(12), dp(12));
            tilp.leftMargin = dp(4);
            chip.addView(ti, tilp);
        }
        attachPressAnim(chip);
        chip.setOnClickListener(onClick);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(5);
        chip.setLayoutParams(lp);
        return chip;
    }

    private void populateTxItems(LinearLayout target, List<JSONObject> filtered) {
        target.removeAllViews();
        if (filtered.isEmpty()) {
            TextView emp = makeSub("Nenhum lançamento encontrado. Toque em + Novo para começar.");
            emp.setGravity(Gravity.CENTER);
            emp.setPadding(0, dp(18), 0, dp(18));
            target.addView(emp);
        } else if (groupBeta()) {
            List<TxGroup> groups = groupTransactions(filtered);
            int totalPages = Math.max(1, (int) Math.ceil(groups.size() / (double) PAGE_SIZE));
            if (txPage > totalPages) txPage = totalPages;
            int from = (txPage - 1) * PAGE_SIZE;
            int to = Math.min(groups.size(), from + PAGE_SIZE);
            for (int i = from; i < to; i++) {
                final TxGroup g = groups.get(i);
                boolean isInc = "income".equals(g.type);
                target.addView(makeListItem(
                    g.desc,
                    g.count + "x · " + formatDateBR(g.latestDate) + " · " + g.category,
                    (isInc ? "+ " : "- ") + fmtMoney(g.total),
                    isInc ? pal.income : pal.expense,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            if (g.items.size() == 1) onTxClick(g.items.get(0));
                            else showTxGroupModal(g);
                        }
                    }
                ));
            }
            addPaginationBar(target, groups.size(), totalPages);
        } else {
            int totalPages = Math.max(1, (int) Math.ceil(filtered.size() / (double) PAGE_SIZE));
            if (txPage > totalPages) txPage = totalPages;
            int from = (txPage - 1) * PAGE_SIZE;
            int to = Math.min(filtered.size(), from + PAGE_SIZE);
            for (int i = from; i < to; i++) {
                final JSONObject t = filtered.get(i);
                boolean isInc = "income".equals(t.optString("type"));
                target.addView(makeListItem(
                    t.optString("desc"),
                    formatDateBR(t.optString("date")) + " · " + t.optString("category", "Outros"),
                    (isInc ? "+ " : "- ") + fmtMoney(t.optDouble("amount")),
                    isInc ? pal.income : pal.expense,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { onTxClick(t); }
                    }
                ));
            }
            addPaginationBar(target, filtered.size(), totalPages);
        }
    }

    private int countActiveFilters() {
        int n = 0;
        if (!filterSearch.isEmpty()) n++;
        if (!"all".equals(filterType)) n++;
        if (!"all".equals(filterCategory)) n++;
        if (!filterStart.isEmpty()) n++;
        if (!filterEnd.isEmpty()) n++;
        return n;
    }

    private void addFilterPills() {
        if (countActiveFilters() == 0) return;
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        if (!filterSearch.isEmpty()) row.addView(makePill("Busca: " + filterSearch, new VoidCb() { @Override public void run() { filterSearch = ""; txPage = 1; renderCurrentPage(); } }));
        if (!"all".equals(filterType)) row.addView(makePill("income".equals(filterType) ? "Receitas" : "Despesas", new VoidCb() { @Override public void run() { filterType = "all"; txPage = 1; renderCurrentPage(); } }));
        if (!"all".equals(filterCategory)) row.addView(makePill("Cat: " + filterCategory, new VoidCb() { @Override public void run() { filterCategory = "all"; txPage = 1; renderCurrentPage(); } }));
        if (!filterStart.isEmpty()) row.addView(makePill("De: " + formatDateBR(filterStart), new VoidCb() { @Override public void run() { filterStart = ""; txPage = 1; renderCurrentPage(); } }));
        if (!filterEnd.isEmpty()) row.addView(makePill("Até: " + formatDateBR(filterEnd), new VoidCb() { @Override public void run() { filterEnd = ""; txPage = 1; renderCurrentPage(); } }));
        hsv.addView(row);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        contentContainer.addView(hsv, lp);
    }

    private View makePill(String txt, final VoidCb onRm) {
        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(10), dp(5), dp(8), dp(5));
        pill.setBackground(roundRect(pal.primarySoft, dp(99), pal.primary, dp(1)));
        TextView tv = new TextView(this);
        tv.setText(txt);
        tv.setTextColor(pal.primary);
        tv.setTextSize(11);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        pill.addView(tv);
        SvgIconView x = new SvgIconView(this, "close", pal.primary, 2.5f);
        LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(dp(12), dp(12));
        xlp.leftMargin = dp(6);
        pill.addView(x, xlp);
        attachPressAnim(pill);
        pill.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { onRm.run(); } });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(6);
        pill.setLayoutParams(lp);
        return pill;
    }

    private void addPaginationBar(LinearLayout parent, int totalItems, int totalPages) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView info = makeSub(totalPages > 1 ? "Página " + txPage + "/" + totalPages + " (" + totalItems + " itens)" : totalItems + " item(ns)");
        row.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (totalPages > 1) {
            View prev = makeIconBtn("chev_left", 34, 14, pal.text, pal.surfaceAlt, pal.borderStrong, new View.OnClickListener() {
                @Override public void onClick(View v) { if (txPage > 1) { txPage--; renderCurrentPage(); } }
            });
            prev.setEnabled(txPage > 1);
            prev.setAlpha(txPage > 1 ? 1f : 0.4f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
            lp.rightMargin = dp(6);
            row.addView(prev, lp);
            View next = makeIconBtn("chev_right", 34, 14, pal.text, pal.surfaceAlt, pal.borderStrong, new View.OnClickListener() {
                @Override public void onClick(View v) { if (txPage < totalPages) { txPage++; renderCurrentPage(); } }
            });
            next.setEnabled(txPage < totalPages);
            next.setAlpha(txPage < totalPages ? 1f : 0.4f);
            row.addView(next);
        }
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(8);
        parent.addView(row, rlp);
    }

    static class TxGroup {
        String key, desc, category, type, latestDate;
        double total;
        int count;
        List<JSONObject> items = new ArrayList<>();
    }

    private List<TxGroup> groupTransactions(List<JSONObject> list) {
        Map<String, TxGroup> map = new LinkedHashMap<>();
        for (JSONObject t : list) {
            String key = t.optString("type") + "|" + normText(t.optString("desc"));
            TxGroup g = map.get(key);
            if (g == null) {
                g = new TxGroup();
                g.key = key;
                g.desc = t.optString("desc");
                g.category = t.optString("category", "Outros");
                g.type = t.optString("type");
                g.latestDate = t.optString("date");
                map.put(key, g);
            }
            g.total += t.optDouble("amount");
            g.count++;
            g.items.add(t);
            if (t.optString("date").compareTo(g.latestDate) > 0) g.latestDate = t.optString("date");
        }
        List<TxGroup> out = new ArrayList<>(map.values());
        Collections.sort(out, new Comparator<TxGroup>() {
            @Override public int compare(TxGroup a, TxGroup b) { return b.latestDate.compareTo(a.latestDate); }
        });
        return out;
    }

    private void showTxGroupModal(final TxGroup g) {
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final FrameLayout[] holder = new FrameLayout[1];
        final TextView[] subRef = new TextView[1];
        final LinearLayout listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);

        final String[] draftDate = {todayISO()};
        final boolean isIncGroup = "income".equals(g.type);

        // Card inline para adicionar novo lançamento diretamente no grupo
        LinearLayout addBox = new LinearLayout(this);
        addBox.setOrientation(LinearLayout.VERTICAL);
        addBox.setBackground(roundRect(pal.surfaceAlt, dp(10), pal.border, dp(1)));
        addBox.setPadding(dp(11), dp(11), dp(11), dp(11));
        LinearLayout.LayoutParams ablp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ablp.bottomMargin = dp(10);

        LinearLayout addHead = new LinearLayout(this);
        addHead.setGravity(Gravity.CENTER_VERTICAL);
        TextView ahTitle = makeTitle("Adicionar neste grupo", 13f);
        addHead.addView(ahTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        String metaBadge = (g.category == null || g.category.isEmpty() ? "Outros" : g.category) + " · " + (isIncGroup ? "Receita" : "Despesa");
        addHead.addView(makeBadge(metaBadge, isIncGroup ? pal.incomeBg : pal.expenseBg, isIncGroup ? pal.income : pal.expense));
        LinearLayout.LayoutParams ahlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ahlp.bottomMargin = dp(8);
        addBox.addView(addHead, ahlp);

        final TextView dateBtn = makeSelectBtn(formatDateBR(draftDate[0]), null);
        dateBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showDatePicker(draftDate[0], new StrCb() {
                    @Override public void on(String iso) {
                        if (iso != null && !iso.isEmpty()) {
                            draftDate[0] = iso;
                            dateBtn.setText(formatDateBR(iso));
                        }
                    }
                });
            }
        });
        final EditText amtEt = makeInput("0,00", "", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.BOTTOM);
        LinearLayout.LayoutParams f1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        f1.rightMargin = dp(6);
        row.addView(makeFieldGroup("Data", dateBtn), f1);
        row.addView(makeFieldGroup("Valor", amtEt), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        addBox.addView(row);

        final Runnable paintList = new Runnable() {
            @Override public void run() {
                listBox.removeAllViews();
                List<JSONObject> items = new ArrayList<>();
                double total = 0;
                String gNorm = normText(g.desc);
                JSONArray all = arr("transactions");
                for (int i = 0; i < all.length(); i++) {
                    JSONObject t = all.optJSONObject(i);
                    if (t == null) continue;
                    if (g.type.equals(t.optString("type")) && gNorm.equals(normText(t.optString("desc")))) {
                        items.add(t);
                        total += t.optDouble("amount");
                    }
                }
                Collections.sort(items, new Comparator<JSONObject>() {
                    @Override public int compare(JSONObject a, JSONObject b) {
                        return b.optString("date").compareTo(a.optString("date"));
                    }
                });
                if (subRef[0] != null) {
                    subRef[0].setText(items.size() + " ocorrência" + (items.size() == 1 ? "" : "s") + " · Total " + fmtMoney(total));
                }
                for (final JSONObject t : items) {
                    boolean isInc = "income".equals(t.optString("type"));
                    listBox.addView(makeListItem(t.optString("desc"), formatDateBR(t.optString("date")) + " · " + t.optString("category"),
                        (isInc ? "+ " : "- ") + fmtMoney(t.optDouble("amount")), isInc ? pal.income : pal.expense, new View.OnClickListener() {
                            @Override public void onClick(View v) { closeModalView(holder[0]); onTxClick(t); }
                        }));
                }
            }
        };

        TextView addBtn = makeButton("Adicionar", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                double amt = parseAmount(amtEt.getText().toString());
                if (amt <= 0) { showToast("Informe um valor válido", "cancel"); return; }
                try {
                    JSONObject nt = new JSONObject();
                    nt.put("id", nextId());
                    nt.put("date", draftDate[0].isEmpty() ? todayISO() : draftDate[0]);
                    nt.put("desc", g.desc);
                    nt.put("category", g.category == null || g.category.isEmpty() ? "Outros" : g.category);
                    nt.put("type", g.type);
                    nt.put("amount", amt);
                    arr("transactions").put(nt);
                } catch (JSONException ignored) {}
                amtEt.setText("");
                draftDate[0] = todayISO();
                dateBtn.setText(formatDateBR(draftDate[0]));
                saveState();
                rebuildSidebarContent();
                renderCurrentPage();
                paintList.run();
                showToast("Lançamento adicionado ao grupo");
            }
        });
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnLp.topMargin = dp(8);
        addBox.addView(addBtn, btnLp);

        TextView subTv = makeSub(g.count + " ocorrências · Total " + fmtMoney(g.total));
        subRef[0] = subTv;
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.bottomMargin = dp(8);
        body.addView(subTv, subLp);
        body.addView(addBox, ablp);
        body.addView(listBox);

        paintList.run();
        holder[0] = showModal(g.desc, g.category == null || g.category.isEmpty() ? "Outros" : g.category, body, null);
    }

    private void onTxClick(final JSONObject t) {
        if ("cc_invoice".equals(t.optString("source")) && t.optJSONArray("invoiceItems") != null) {
            showInvoiceDetailModal(t);
            return;
        }
        showEditTxModal(t);
    }

    private void showInvoiceDetailModal(final JSONObject tx) {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        JSONArray items = tx.optJSONArray("invoiceItems");
        if (items != null) {
            for (int i = 0; i < items.length(); i++) {
                JSONObject it = items.optJSONObject(i);
                if (it == null) continue;
                String meta = it.optString("category", "Outros");
                if (!it.optString("instLabel").isEmpty()) meta += " · " + it.optString("instLabel");
                body.addView(makeListItem(it.optString("desc"), meta, fmtMoney(it.optDouble("amount")), pal.expense, null));
            }
        }
        final FrameLayout[] holder = new FrameLayout[1];
        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        TextView undo = makeStyledButton("Desfazer Fatura", pal.expenseBg, pal.expense, pal.expense, new View.OnClickListener() {
            @Override public void onClick(View v) {
                showConfirm("Desfazer fatura?", "Remover \"" + tx.optString("desc") + "\" e retornar o ciclo do cartão?", "Desfazer", true, new VoidCb() {
                    @Override public void run() {
                        JSONObject c = findById("creditCards", tx.optInt("cardId", -1));
                        if (c != null && !tx.optString("cycleMonth").isEmpty()) {
                            try { c.put("cycleMonth", tx.optString("cycleMonth")); } catch (JSONException ignored) {}
                        }
                        removeById("transactions", tx.optInt("id"));
                        saveState();
                        closeModalView(holder[0]);
                        rebuildSidebarContent();
                        renderCurrentPage();
                        showToast("Lançamento de fatura desfeito");
                    }
                });
            }
        });
        footer.addView(undo);
        holder[0] = showModal(tx.optString("desc"), formatDateBR(tx.optString("date")) + " · " + fmtMoney(tx.optDouble("amount")), body, footer);
    }

    private void addTransaction(String date, String desc, String cat, String type, double amount) {
        try {
            JSONObject tx = new JSONObject();
            tx.put("id", nextId());
            tx.put("date", date);
            tx.put("desc", desc);
            tx.put("category", (cat == null || cat.isEmpty()) ? "Outros" : cat);
            tx.put("type", "income".equals(type) ? "income" : "expense");
            tx.put("amount", Math.abs(amount));
            JSONArray next = new JSONArray();
            next.put(tx);
            JSONArray old = arr("transactions");
            for (int i = 0; i < old.length(); i++) next.put(old.opt(i));
            state.put("transactions", next);
            saveState();
            rebuildSidebarContent();
            renderCurrentPage();
        } catch (JSONException ignored) {}
    }

    private void showEditTxModal(final JSONObject t) {
        final String[] draftType = {t.optString("type", "expense")};
        final String[] draftDate = {t.optString("date", todayISO())};
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final EditText descEt = makeInput("Descrição", t.optString("desc"), InputType.TYPE_CLASS_TEXT);
        final EditText catEt = makeInput("Categoria", t.optString("category"), InputType.TYPE_CLASS_TEXT);
        final EditText amtEt = makeInput("0,00", String.format(Locale.US, "%.2f", t.optDouble("amount")).replace(".", ","), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final TextView typeBtn = makeSelectBtn("income".equals(draftType[0]) ? "Receita" : "Despesa", null);
        typeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPicker("Tipo", new String[]{"expense", "income"}, new String[]{"Despesa", "Receita"}, draftType[0], new StrCb() {
                    @Override public void on(String val) { draftType[0] = val; typeBtn.setText(("income".equals(val) ? "Receita" : "Despesa")); }
                }, v);
            }
        });
        final TextView dateBtn = makeSelectBtn(formatDateBR(draftDate[0]), null);
        dateBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showDatePicker(draftDate[0], new StrCb() {
                    @Override public void on(String iso) { if (!iso.isEmpty()) { draftDate[0] = iso; dateBtn.setText(formatDateBR(iso)); } }
                });
            }
        });
        body.addView(makeFieldGroup("Descrição", descEt));
        body.addView(makeFieldGroup("Tipo", typeBtn));
        body.addView(makeFieldGroup("Valor", amtEt));
        body.addView(makeFieldGroup("Categoria", catEt));
        body.addView(makeFieldGroup("Data", dateBtn));

        final FrameLayout[] holder = new FrameLayout[1];
        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        TextView del = makeStyledButton("Excluir", pal.expenseBg, pal.expense, pal.expense, new View.OnClickListener() {
            @Override public void onClick(View v) {
                showConfirm("Excluir lançamento?", "Mover \"" + t.optString("desc") + "\" para a lixeira?", "Excluir", true, new VoidCb() {
                    @Override public void run() {
                        moveToTrash("tx", t.optString("desc"), t.optDouble("amount"), t, null, null);
                        removeById("transactions", t.optInt("id"));
                        saveState(); closeModalView(holder[0]); rebuildSidebarContent(); renderCurrentPage();
                        showToast("Movido para a lixeira", "cancel");
                    }
                });
            }
        });
        footer.addView(del);
        footer.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        TextView save = makeButton("Salvar", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                String d = descEt.getText().toString().trim();
                double a = parseAmount(amtEt.getText().toString());
                if (d.isEmpty() || a <= 0) { showToast("Preencha descrição e valor válido", "cancel"); return; }
                try {
                    t.put("desc", d);
                    t.put("category", catEt.getText().toString().trim().isEmpty() ? "Outros" : catEt.getText().toString().trim());
                    t.put("type", draftType[0]);
                    t.put("date", draftDate[0]);
                    t.put("amount", a);
                } catch (JSONException ignored) {}
                saveState(); closeModalView(holder[0]); renderCurrentPage(); showToast("Lançamento atualizado");
            }
        });
        footer.addView(save);
        holder[0] = showModal("Editar Lançamento", null, body, footer);
    }

    // Interactive Donut Chart View
    class DonutChartView extends View {
        final List<String> cats = new ArrayList<>();
        final List<Double> vals = new ArrayList<>();
        final List<Float> starts = new ArrayList<>();
        final List<Float> sweeps = new ArrayList<>();
        double total = 0;
        float cx, cy, r, inner;

        DonutChartView(Context ctx, List<JSONObject> list, String mode) {
            super(ctx);
            Map<String, Double> map = new HashMap<>();
            for (JSONObject t : list) {
                if (!mode.equals(t.optString("type"))) continue;
                String k = t.optString("category", "Outros");
                map.put(k, (map.containsKey(k) ? map.get(k) : 0.0) + t.optDouble("amount"));
                total += t.optDouble("amount");
            }
            List<Map.Entry<String, Double>> entries = new ArrayList<>(map.entrySet());
            Collections.sort(entries, new Comparator<Map.Entry<String, Double>>() {
                @Override public int compare(Map.Entry<String, Double> a, Map.Entry<String, Double> b) { return Double.compare(b.getValue(), a.getValue()); }
            });
            for (Map.Entry<String, Double> e : entries) { cats.add(e.getKey()); vals.add(e.getValue()); }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            cx = w / 2f; cy = h / 2f;
            r = Math.min(w, h) * 0.39f; inner = r * 0.58f;
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            if (vals.isEmpty() || total <= 0) {
                p.setColor(pal.textMuted);
                p.setTextSize(dp(13));
                p.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("Sem dados no período", cx, cy, p);
                return;
            }
            starts.clear(); sweeps.clear();
            RectF rect = new RectF(cx - r, cy - r, cx + r, cy + r);
            float ang = -90f;
            for (int i = 0; i < vals.size(); i++) {
                float sw = (float) ((vals.get(i) / total) * 360.0);
                p.setColor(parseColorSafe(COLOR_PALETTE[i % COLOR_PALETTE.length], pal.purple));
                p.setStyle(Paint.Style.FILL);
                canvas.drawArc(rect, ang, sw, true, p);
                starts.add(ang); sweeps.add(sw);
                ang += sw;
            }
            p.setColor(pal.surface);
            canvas.drawCircle(cx, cy, inner, p);
            p.setColor(pal.text);
            p.setTextSize(dp(12));
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(fmtMoney(total), cx, cy + dp(4), p);
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            if (ev.getAction() == MotionEvent.ACTION_UP && !cats.isEmpty()) {
                float dx = ev.getX() - cx, dy = ev.getY() - cy;
                float dist = (float) Math.hypot(dx, dy);
                if (dist >= inner && dist <= r) {
                    float a = (float) Math.toDegrees(Math.atan2(dy, dx));
                    if (a < -90f) a += 360f;
                    for (int i = 0; i < starts.size(); i++) {
                        if (a >= starts.get(i) && a <= starts.get(i) + sweeps.get(i)) {
                            String chosen = cats.get(i);
                            filterCategory = chosen.equals(filterCategory) ? "all" : chosen;
                            txPage = 1;
                            renderCurrentPage();
                            return true;
                        }
                    }
                }
            }
            return true;
        }
    }

    // Monthly Bar + Balance Line Chart View
    class MonthlyChartView extends View {
        final List<String> months = new ArrayList<>();
        final List<Double> incs = new ArrayList<>();
        final List<Double> exps = new ArrayList<>();
        float slotW, padL;

        MonthlyChartView(Context ctx) {
            super(ctx);
            Map<String, double[]> map = new HashMap<>();
            JSONArray a = arr("transactions");
            for (int i = 0; i < a.length(); i++) {
                JSONObject t = a.optJSONObject(i);
                if (t == null) continue;
                String d = t.optString("date");
                if (d.length() < 7) continue;
                String ym = d.substring(0, 7);
                double[] v = map.get(ym);
                if (v == null) { v = new double[]{0, 0}; map.put(ym, v); }
                if ("income".equals(t.optString("type"))) v[0] += t.optDouble("amount");
                else v[1] += t.optDouble("amount");
            }
            List<String> keys = new ArrayList<>(map.keySet());
            Collections.sort(keys);
            if (keys.size() > 6) keys = keys.subList(keys.size() - 6, keys.size());
            for (String k : keys) {
                months.add(k);
                incs.add(map.get(k)[0]);
                exps.add(map.get(k)[1]);
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            if (months.isEmpty()) {
                p.setColor(pal.textMuted);
                p.setTextSize(dp(13));
                p.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("Sem lançamentos mensais", w / 2f, h / 2f, p);
                return;
            }
            padL = dp(12);
            float padR = dp(12), padT = dp(16), padB = dp(28);
            float plotW = w - padL - padR, plotH = h - padT - padB;
            double maxV = 10;
            for (int i = 0; i < months.size(); i++) maxV = Math.max(maxV, Math.max(incs.get(i), exps.get(i)));

            p.setColor(pal.border);
            p.setStrokeWidth(dp(1));
            for (int i = 0; i <= 3; i++) {
                float y = padT + (plotH * i) / 3f;
                canvas.drawLine(padL, y, w - padR, y, p);
            }
            slotW = plotW / months.size();
            float bw = Math.min(dp(22), slotW * 0.30f);
            float[] px = new float[months.size()];
            double[] run = new double[months.size()];
            double rSum = 0, minR = 0, maxR = 10;

            for (int i = 0; i < months.size(); i++) {
                float cx = padL + slotW * i + slotW / 2f;
                float ih = (float) ((incs.get(i) / maxV) * plotH);
                float eh = (float) ((exps.get(i) / maxV) * plotH);
                p.setStyle(Paint.Style.FILL);
                p.setColor(pal.income);
                canvas.drawRect(cx - bw - dp(1), padT + plotH - ih, cx - dp(1), padT + plotH, p);
                p.setColor(pal.expense);
                canvas.drawRect(cx + dp(1), padT + plotH - eh, cx + dp(1) + bw, padT + plotH, p);
                rSum += incs.get(i) - exps.get(i);
                px[i] = cx; run[i] = rSum;
                minR = Math.min(minR, rSum); maxR = Math.max(maxR, rSum);

                int mIdx = 0;
                try { mIdx = Math.max(0, Math.min(11, Integer.parseInt(months.get(i).substring(5, 7)) - 1)); } catch (Exception ignored) {}
                p.setColor(pal.textMuted);
                p.setTextSize(dp(10.5f));
                p.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(MONTH_SHORT[mIdx], cx, h - dp(8), p);
            }
            double span = Math.max(1, maxR - minR);
            p.setColor(pal.cyan);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(2.2f));
            Path line = new Path();
            for (int i = 0; i < months.size(); i++) {
                float py = (float) (padT + plotH - ((run[i] - minR) / span) * plotH * 0.85);
                if (i == 0) line.moveTo(px[i], py); else line.lineTo(px[i], py);
            }
            canvas.drawPath(line, p);
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            if (ev.getAction() == MotionEvent.ACTION_UP && !months.isEmpty() && slotW > 0) {
                int idx = (int) ((ev.getX() - padL) / slotW);
                if (idx >= 0 && idx < months.size()) {
                    String ym = months.get(idx);
                    try {
                        String[] parts = ym.split("-");
                        Calendar c = Calendar.getInstance();
                        c.set(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]) - 1, 1);
                        int last = c.getActualMaximum(Calendar.DAY_OF_MONTH);
                        filterStart = ym + "-01";
                        filterEnd = ym + "-" + String.format(Locale.US, "%02d", last);
                        txPage = 1;
                        renderCurrentPage();
                        showToast("Filtro: " + formatYM(ym), "info");
                    } catch (Exception ignored) {}
                }
            }
            return true;
        }
    }

    // =====================================================
    // DESIGN REALISTA DE CARTÃO, PRESETS E 11 LOGOS/BANDEIRAS
    // =====================================================
    private static final String[] CARD_CORNER_KEYS = {"tl", "tr", "bl", "br", "none"};
    private static final String[] CARD_CORNER_LABELS = {"Sup. Esquerdo", "Sup. Direito", "Inf. Esquerdo", "Inf. Direito", "Oculto"};
    private static final String[] CARD_SVG_KEYS = {"none", "nubank", "mercadopago", "santander", "bb", "caixa", "bradesco", "picpay", "visa", "mastercard", "amex", "hiper"};
    private static final String[] CARD_SVG_LABELS = {"Nenhuma", "Nubank", "Mercado Pago", "Santander", "Banco do Brasil", "Caixa Econômica Federal", "Bradesco", "PicPay", "Visa", "Mastercard", "Amex", "Hiper"};
    private static final String[] CARD_PRESET_KEYS = {"nubank", "mercadopago", "santander", "bb", "caixa", "bradesco", "picpay", "custom"};
    private static final String[] CARD_PRESET_LABELS = {"Nubank", "Mercado Pago", "Santander", "Banco do Brasil", "Caixa Econômica Federal", "Bradesco", "PicPay", "Personalizado"};
    private static final String[] CARD_PRESET_BG = {"#820AD1", "#009EE3", "#EC0000", "#FFEF38", "#005CA9", "#CC092F", "#11C76F", "#252329"};
    private static final String[] CARD_PRESET_BG2 = {"#4E078A", "#005F9E", "#9E0000", "#F5C400", "#003B70", "#8A0620", "#0A8A4B", "#141316"};
    private static final String[] CARD_PRESET_FG = {"#FCFCFA", "#FCFCFA", "#FCFCFA", "#0038A8", "#FCFCFA", "#FCFCFA", "#FCFCFA", "#FCFCFA"};
    private static final String[] CARD_PRESET_LOGO = {"nubank", "mercadopago", "santander", "bb", "caixa", "bradesco", "picpay", "none"};
    private static final String[] CARD_PRESET_BRAND = {"mastercard", "visa", "mastercard", "visa", "visa", "visa", "mastercard", "mastercard"};
    private static final String[] CARD_PRESET_LOGO_POS = {"tl", "tl", "tl", "tl", "tl", "tl", "tl", "none"};
    private static final String[] CARD_PRESET_BRAND_POS = {"br", "br", "br", "br", "br", "br", "br", "br"};
    private static final String[] CARD_PRESET_ALIAS_POS = {"none", "bl", "bl", "bl", "bl", "bl", "bl", "tl"};

    private int findCardPresetIdx(String key) {
        if (key != null) {
            for (int i = 0; i < CARD_PRESET_KEYS.length; i++) {
                if (CARD_PRESET_KEYS[i].equals(key)) return i;
            }
        }
        return CARD_PRESET_KEYS.length - 1;
    }

    private String cardPresetLabel(String key) {
        return CARD_PRESET_LABELS[findCardPresetIdx(key)];
    }

    private String cardSvgLabel(String key) {
        if (key != null) {
            for (int i = 0; i < CARD_SVG_KEYS.length; i++) {
                if (CARD_SVG_KEYS[i].equals(key)) return CARD_SVG_LABELS[i];
            }
        }
        return "Nenhuma";
    }

    private boolean isValidCardSvg(String key) {
        if (key == null) return false;
        for (String k : CARD_SVG_KEYS) if (k.equals(key)) return true;
        return false;
    }

    private boolean isValidCardCorner(String pos) {
        if (pos == null) return false;
        for (String k : CARD_CORNER_KEYS) if (k.equals(pos)) return true;
        return false;
    }

    private String cardCornerLabel(String pos) {
        if (pos != null) {
            for (int i = 0; i < CARD_CORNER_KEYS.length; i++) {
                if (CARD_CORNER_KEYS[i].equals(pos)) return CARD_CORNER_LABELS[i];
            }
        }
        return "Oculto";
    }

    private String darkenHexColor(String hex, double ratio) {
        int col = parseColorSafe(hex, Color.parseColor("#820AD1"));
        double k = Math.max(0.0, Math.min(1.0, 1.0 - ratio));
        int r = (int) Math.round(Color.red(col) * k);
        int g = (int) Math.round(Color.green(col) * k);
        int b = (int) Math.round(Color.blue(col) * k);
        return String.format(Locale.US, "#%02X%02X%02X", r, g, b);
    }

    private String contrastInkHex(String hex) {
        int col = parseColorSafe(hex, Color.parseColor("#820AD1"));
        double lum = (0.299 * Color.red(col) + 0.587 * Color.green(col) + 0.114 * Color.blue(col)) / 255.0;
        return lum > 0.62 ? "#1C1A20" : "#FCFCFA";
    }

    private String detectCardPresetKey(String name) {
        String n = normText(name == null ? "" : name);
        if (n.contains("nubank") || "nu".equals(n)) return "nubank";
        if (n.contains("mercado pago") || n.contains("mercadopago")) return "mercadopago";
        if (n.contains("santander")) return "santander";
        if (n.contains("banco do brasil") || "bb".equals(n)) return "bb";
        if (n.contains("caixa") || n.contains("cef")) return "caixa";
        if (n.contains("bradesco")) return "bradesco";
        if (n.contains("picpay") || n.contains("pic pay")) return "picpay";
        return "custom";
    }

    private JSONObject defaultCardDesign(String name, String fallbackColor) {
        String pKey = detectCardPresetKey(name);
        int idx = findCardPresetIdx(pKey);
        JSONObject d = new JSONObject();
        try {
            if (!"custom".equals(pKey)) {
                d.put("preset", CARD_PRESET_KEYS[idx]);
                d.put("bg", CARD_PRESET_BG[idx]);
                d.put("bg2", CARD_PRESET_BG2[idx]);
                d.put("textColor", CARD_PRESET_FG[idx]);
                d.put("logo", CARD_PRESET_LOGO[idx]);
                d.put("brand", CARD_PRESET_BRAND[idx]);
                d.put("alias", "");
                d.put("logoPos", CARD_PRESET_LOGO_POS[idx]);
                d.put("brandPos", CARD_PRESET_BRAND_POS[idx]);
                d.put("aliasPos", CARD_PRESET_ALIAS_POS[idx]);
                d.put("showChip", true);
            } else {
                String bg = (fallbackColor != null && fallbackColor.matches("^#[0-9a-fA-F]{6}$")) ? fallbackColor : "#252329";
                d.put("preset", "custom");
                d.put("bg", bg);
                d.put("bg2", darkenHexColor(bg, 0.36));
                d.put("textColor", contrastInkHex(bg));
                d.put("logo", "none");
                d.put("brand", "mastercard");
                d.put("alias", "");
                d.put("logoPos", "none");
                d.put("brandPos", "br");
                d.put("aliasPos", "tl");
                d.put("showChip", true);
            }
        } catch (JSONException ignored) {}
        return d;
    }

    private JSONObject normalizeCardDesign(String name, String fallbackColor, JSONObject raw) {
        JSONObject base = defaultCardDesign(name, fallbackColor);
        if (raw == null) return base;
        JSONObject out = new JSONObject();
        try {
            String pRaw = raw.optString("preset", base.optString("preset"));
            String pKey = "custom";
            for (String k : CARD_PRESET_KEYS) if (k.equals(pRaw)) { pKey = k; break; }
            String bg = raw.optString("bg", base.optString("bg"));
            if (!bg.matches("^#[0-9a-fA-F]{6}$")) bg = base.optString("bg");
            String bg2 = raw.optString("bg2", "");
            if (!bg2.matches("^#[0-9a-fA-F]{6}$")) bg2 = darkenHexColor(bg, 0.36);
            String fg = raw.optString("textColor", "");
            if (!fg.matches("^#[0-9a-fA-F]{6}$")) {
                fg = !"custom".equals(pKey) ? CARD_PRESET_FG[findCardPresetIdx(pKey)] : contrastInkHex(bg);
            }
            String logo = raw.optString("logo", base.optString("logo"));
            if (!isValidCardSvg(logo)) logo = base.optString("logo");
            String brand = raw.optString("brand", base.optString("brand"));
            if (!isValidCardSvg(brand)) brand = base.optString("brand");
            String logoPos = raw.optString("logoPos", base.optString("logoPos"));
            if (!isValidCardCorner(logoPos)) logoPos = base.optString("logoPos");
            String brandPos = raw.optString("brandPos", base.optString("brandPos"));
            if (!isValidCardCorner(brandPos)) brandPos = base.optString("brandPos");
            String aliasPos = raw.optString("aliasPos", base.optString("aliasPos"));
            if (!isValidCardCorner(aliasPos)) aliasPos = base.optString("aliasPos");
            String alias = raw.optString("alias", "").trim();
            if (alias.length() > 24) alias = alias.substring(0, 24);
            boolean showChip = raw.optBoolean("showChip", true);

            out.put("preset", pKey);
            out.put("bg", bg);
            out.put("bg2", bg2);
            out.put("textColor", fg);
            out.put("logo", logo);
            out.put("brand", brand);
            out.put("alias", alias);
            out.put("logoPos", logoPos);
            out.put("brandPos", brandPos);
            out.put("aliasPos", aliasPos);
            out.put("showChip", showChip);

            // Evita sobreposição de cantos
            Set<String> used = new HashSet<>();
            String[] slotKeys = {"logoPos", "brandPos", "aliasPos"};
            for (String sk : slotKeys) {
                String pv = out.optString(sk, "none");
                if (!"none".equals(pv)) {
                    if (used.contains(pv)) out.put(sk, "none");
                    else used.add(pv);
                }
            }
        } catch (JSONException ignored) {}
        return out;
    }

    private JSONObject copyCardDesign(JSONObject src) {
        try {
            return new JSONObject(src.toString());
        } catch (Exception e) {
            return defaultCardDesign("Cartão", "#820AD1");
        }
    }

    private void applyCardPreset(JSONObject d, String presetKey) {
        int idx = findCardPresetIdx(presetKey);
        try {
            d.put("preset", CARD_PRESET_KEYS[idx]);
            d.put("bg", CARD_PRESET_BG[idx]);
            d.put("bg2", CARD_PRESET_BG2[idx]);
            d.put("textColor", CARD_PRESET_FG[idx]);
            d.put("logo", CARD_PRESET_LOGO[idx]);
            d.put("brand", CARD_PRESET_BRAND[idx]);
            d.put("logoPos", CARD_PRESET_LOGO_POS[idx]);
            d.put("brandPos", CARD_PRESET_BRAND_POS[idx]);
            d.put("aliasPos", CARD_PRESET_ALIAS_POS[idx]);
            d.put("showChip", true);
        } catch (JSONException ignored) {}
    }

    private void setCardSlotPos(JSONObject d, String slotKey, String newPos) {
        String prev = d.optString(slotKey, "none");
        if (prev.equals(newPos)) return;
        try {
            if (!"none".equals(newPos)) {
                String[] all = {"logoPos", "brandPos", "aliasPos"};
                for (String k : all) {
                    if (!k.equals(slotKey) && newPos.equals(d.optString(k, "none"))) {
                        d.put(k, prev);
                    }
                }
            }
            d.put(slotKey, newPos);
        } catch (JSONException ignored) {}
    }

    private String findFreeCardCorner(JSONObject d, String[] preferred, String other1, String other2) {
        String o1 = d.optString(other1, "none");
        String o2 = d.optString(other2, "none");
        for (String c : preferred) {
            if (!c.equals(o1) && !c.equals(o2)) return c;
        }
        return "none";
    }

    private int safeCardAmountColor(String bgHex) {
        int bg = parseColorSafe(bgHex, pal.text);
        double bgLum = (0.299 * Color.red(bg) + 0.587 * Color.green(bg) + 0.114 * Color.blue(bg)) / 255.0;
        double uiLum = (0.299 * Color.red(pal.surface) + 0.587 * Color.green(pal.surface) + 0.114 * Color.blue(pal.surface)) / 255.0;
        boolean darkUi = uiLum < 0.45;
        if ((!darkUi && bgLum > 0.62) || (darkUi && bgLum < 0.22)) return pal.text;
        return bg;
    }

    private class CreditCardView extends View {
        private JSONObject design;
        private String cardName;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clipPath = new Path();
        private final RectF cardRect = new RectF();

        CreditCardView(Context ctx, JSONObject card) {
            super(ctx);
            this.cardName = card != null ? card.optString("name", "Cartão") : "Cartão";
            this.design = normalizeCardDesign(
                    this.cardName,
                    card != null ? card.optString("color", "") : "",
                    card != null ? card.optJSONObject("design") : null
            );
        }

        void update(JSONObject newDesign, String newName) {
            this.cardName = newName != null && !newName.trim().isEmpty() ? newName.trim() : "Cartão";
            this.design = normalizeCardDesign(this.cardName, newDesign != null ? newDesign.optString("bg", "") : "", newDesign);
            invalidate();
        }

        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int w = MeasureSpec.getSize(widthMeasureSpec);
            if (w <= 0) w = dp(300);
            int h = Math.round(w / 1.586f);
            setMeasuredDimension(w, h);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float r = dp(14);
            cardRect.set(0, 0, w, h);
            clipPath.reset();
            clipPath.addRoundRect(cardRect, r, r, Path.Direction.CW);

            int bg = parseColorSafe(design.optString("bg"), Color.parseColor("#820AD1"));
            int bg2 = parseColorSafe(design.optString("bg2"), Color.parseColor("#4E078A"));
            int fg = parseColorSafe(design.optString("textColor"), Color.parseColor("#FCFCFA"));

            canvas.save();
            canvas.clipPath(clipPath);

            // Base gradient
            paint.reset();
            paint.setAntiAlias(true);
            paint.setShader(new LinearGradient(0, 0, w, h, bg, bg2, Shader.TileMode.CLAMP));
            canvas.drawRect(cardRect, paint);

            // Subtle sheen
            paint.reset();
            paint.setAntiAlias(true);
            paint.setShader(new RadialGradient(w * 0.16f, 0f, w * 0.85f,
                    Color.argb(54, 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.CLAMP));
            canvas.drawRect(cardRect, paint);

            paint.reset();
            paint.setAntiAlias(true);
            paint.setShader(new RadialGradient(w * 0.94f, h * 0.96f, w * 0.65f,
                    Color.argb(52, 0, 0, 0), Color.argb(0, 0, 0, 0), Shader.TileMode.CLAMP));
            canvas.drawRect(cardRect, paint);
            paint.setShader(null);

            float padX = w * 0.072f;
            float padY = h * 0.088f;

            // Optional EMV chip + contactless waves
            if (design.optBoolean("showChip", true)) {
                drawEmvChip(canvas, padX, h * 0.44f, w, fg);
            }

            // Corner slots
            String logo = design.optString("logo", "none");
            String logoPos = design.optString("logoPos", "none");
            if (!"none".equals(logoPos) && !"none".equals(logo)) {
                drawBrandInCorner(canvas, logo, logoPos, w, h, padX, padY, bg, fg, false);
            }

            String brand = design.optString("brand", "none");
            String brandPos = design.optString("brandPos", "none");
            if (!"none".equals(brandPos) && !"none".equals(brand)) {
                drawBrandInCorner(canvas, brand, brandPos, w, h, padX, padY, bg, fg, true);
            }

            String aliasPos = design.optString("aliasPos", "none");
            String alias = design.optString("alias", "").trim();
            if (alias.isEmpty()) alias = cardName;
            if (!"none".equals(aliasPos) && !alias.isEmpty()) {
                drawAliasInCorner(canvas, alias.toUpperCase(Locale.ROOT), aliasPos, w, h, padX, padY, fg);
            }

            canvas.restore();

            // Hairline border
            paint.reset();
            paint.setAntiAlias(true);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, dp(1)));
            paint.setColor(Color.argb(38, 255, 255, 255));
            canvas.drawRoundRect(new RectF(0.5f, 0.5f, w - 0.5f, h - 0.5f), r, r, paint);
        }

        private void drawEmvChip(Canvas c, float x, float centerY, float cardW, int fg) {
            float cw = Math.max(dp(30), cardW * 0.135f);
            float ch = cw * 0.75f;
            float top = centerY - ch * 0.5f;
            RectF cr = new RectF(x, top, x + cw, top + ch);
            float rad = cw * 0.15f;

            paint.reset();
            paint.setAntiAlias(true);
            paint.setShader(new LinearGradient(cr.left, cr.top, cr.right, cr.bottom,
                    new int[]{Color.parseColor("#F2DFA6"), Color.parseColor("#D7B764"), Color.parseColor("#B08E3B")},
                    new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
            c.drawRoundRect(cr, rad, rad, paint);
            paint.setShader(null);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, cw * 0.032f));
            paint.setColor(Color.argb(115, 68, 50, 14));
            c.drawRoundRect(cr, rad, rad, paint);
            float lx1 = x + cw * 0.33f, lx2 = x + cw * 0.67f;
            float ly1 = top + ch * 0.33f, ly2 = top + ch * 0.67f;
            c.drawLine(x, ly1, lx1, ly1, paint);
            c.drawLine(lx2, ly1, x + cw, ly1, paint);
            c.drawLine(x, ly2, lx1, ly2, paint);
            c.drawLine(lx2, ly2, x + cw, ly2, paint);
            c.drawLine(lx1, top, lx1, top + ch, paint);
            c.drawLine(lx2, top, lx2, top + ch, paint);
            c.drawLine(lx1, centerY, lx2, centerY, paint);
            c.drawRoundRect(new RectF(lx1, ly1, lx2, ly2), cw * 0.06f, cw * 0.06f, paint);

            // Contactless arcs
            float nfcX = x + cw + cardW * 0.032f;
            paint.setColor(Color.argb(175, Color.red(fg), Color.green(fg), Color.blue(fg)));
            paint.setStrokeWidth(Math.max(1.2f, cw * 0.055f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            float[] radii = {cw * 0.14f, cw * 0.25f, cw * 0.36f};
            for (float ar : radii) {
                RectF ov = new RectF(nfcX - ar, centerY - ar, nfcX + ar, centerY + ar);
                c.drawArc(ov, -40, 80, false, paint);
            }
        }

        private void drawAliasInCorner(Canvas c, String text, String pos, float w, float h, float padX, float padY, int fg) {
            paint.reset();
            paint.setAntiAlias(true);
            paint.setColor(Color.argb(238, Color.red(fg), Color.green(fg), Color.blue(fg)));
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            float ts = Math.max(dp(11), w * 0.041f);
            paint.setTextSize(ts);
            float maxW = w * 0.56f;
            String drawTxt = text;
            while (drawTxt.length() > 3 && paint.measureText(drawTxt) > maxW) {
                drawTxt = drawTxt.substring(0, drawTxt.length() - 2) + "…";
            }
            boolean right = "tr".equals(pos) || "br".equals(pos);
            boolean bottom = "bl".equals(pos) || "br".equals(pos);
            paint.setTextAlign(right ? Paint.Align.RIGHT : Paint.Align.LEFT);
            Paint.FontMetrics fm = paint.getFontMetrics();
            float tx = right ? w - padX : padX;
            float ty = bottom ? h - padY - fm.descent : padY - fm.ascent;
            c.drawText(drawTxt, tx, ty, paint);
        }

        private void drawBrandInCorner(Canvas c, String key, String pos, float w, float h, float padX, float padY, int bg, int fg, boolean isBrand) {
            float targetH = isBrand ? Math.max(dp(24), h * 0.165f) : Math.max(dp(22), h * 0.155f);
            float vbW = 100f, vbH = 32f;
            if ("nubank".equals(key)) { vbW = 64f; vbH = 36f; }
            else if ("mercadopago".equals(key)) { vbW = 132f; vbH = 34f; }
            else if ("santander".equals(key)) { vbW = 134f; vbH = 32f; }
            else if ("bb".equals(key)) { vbW = 118f; vbH = 34f; }
            else if ("caixa".equals(key)) { vbW = 108f; vbH = 32f; }
            else if ("bradesco".equals(key)) { vbW = 128f; vbH = 32f; }
            else if ("picpay".equals(key)) { vbW = 108f; vbH = 32f; }
            else if ("visa".equals(key)) { vbW = 86f; vbH = 30f; }
            else if ("mastercard".equals(key)) { vbW = 56f; vbH = 34f; }
            else if ("amex".equals(key)) { vbW = 72f; vbH = 34f; }
            else if ("hiper".equals(key)) { vbW = 88f; vbH = 32f; }

            float s = targetH / vbH;
            float maxW = isBrand ? w * 0.34f : w * 0.48f;
            if (vbW * s > maxW) s = maxW / vbW;
            float drawW = vbW * s;
            float drawH = vbH * s;
            boolean right = "tr".equals(pos) || "br".equals(pos);
            boolean bottom = "bl".equals(pos) || "br".equals(pos);
            float ox = right ? (w - padX - drawW) : padX;
            float oy = bottom ? (h - padY - drawH) : padY;

            c.save();
            c.translate(ox, oy);
            c.scale(s, s);
            drawBrandVector(c, key, bg, fg);
            c.restore();
        }

        private void drawBrandVector(Canvas c, String key, int bg, int fg) {
            paint.reset();
            paint.setAntiAlias(true);
            if ("nubank".equals(key)) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setColor(fg);
                paint.setStrokeWidth(4.2f);
                Path p1 = new Path();
                p1.moveTo(8, 29); p1.lineTo(8, 15.5f);
                p1.cubicTo(8, 9.7f, 12.2f, 6, 17.5f, 6);
                p1.cubicTo(22.8f, 6, 27, 9.7f, 27, 15.5f);
                p1.lineTo(27, 29);
                c.drawPath(p1, paint);
                paint.setStrokeWidth(2.4f);
                paint.setAlpha(175);
                Path p1i = new Path();
                p1i.moveTo(13.5f, 29); p1i.lineTo(13.5f, 16);
                p1i.cubicTo(13.5f, 13, 15.2f, 11, 17.5f, 11);
                p1i.cubicTo(19.8f, 11, 21.5f, 13, 21.5f, 16);
                p1i.lineTo(21.5f, 29);
                c.drawPath(p1i, paint);

                paint.setAlpha(255);
                paint.setStrokeWidth(4.2f);
                Path p2 = new Path();
                p2.moveTo(35, 7); p2.lineTo(35, 20.5f);
                p2.cubicTo(35, 26.3f, 39.2f, 30, 44.5f, 30);
                p2.cubicTo(49.8f, 30, 54, 26.3f, 54, 20.5f);
                p2.lineTo(54, 7);
                c.drawPath(p2, paint);
                paint.setStrokeWidth(2.4f);
                paint.setAlpha(175);
                Path p2i = new Path();
                p2i.moveTo(40.5f, 7); p2i.lineTo(40.5f, 20);
                p2i.cubicTo(40.5f, 23, 42.2f, 25, 44.5f, 25);
                p2i.cubicTo(46.8f, 25, 48.5f, 23, 48.5f, 20);
                p2i.lineTo(48.5f, 7);
                c.drawPath(p2i, paint);
            } else if ("mercadopago".equals(key)) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2.2f);
                paint.setColor(fg);
                c.drawOval(new RectF(3, 5.5f, 37, 28.5f), paint);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeJoin(Paint.Join.ROUND);
                Path hs = new Path();
                hs.moveTo(9.5f, 18.2f);
                hs.cubicTo(12.2f, 14.5f, 16, 14, 19, 16.5f);
                hs.lineTo(21, 18.2f);
                hs.cubicTo(23.4f, 20.1f, 26.5f, 19.6f, 30.2f, 15.8f);
                c.drawPath(hs, paint);
                Path hs2 = new Path();
                hs2.moveTo(14.2f, 14.6f); hs2.lineTo(19.8f, 12); hs2.lineTo(25.4f, 15.2f);
                c.drawPath(hs2, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextSize(10.5f);
                c.drawText("mercado", 43, 15.5f, paint);
                c.drawText("pago", 43, 26.5f, paint);
            } else if ("santander".equals(key)) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(fg);
                Path fl = new Path();
                fl.moveTo(16, 4);
                fl.cubicTo(16, 7.8f, 20.5f, 9.8f, 20.5f, 14);
                fl.cubicTo(20.5f, 15.8f, 19.5f, 17.3f, 18, 18.3f);
                fl.cubicTo(19.8f, 17.2f, 21.8f, 17.8f, 22.8f, 19.3f);
                fl.cubicTo(24.8f, 22.3f, 22, 26.8f, 16, 26.8f);
                fl.cubicTo(10, 26.8f, 7.2f, 22.3f, 9.2f, 19.3f);
                fl.cubicTo(10.2f, 17.8f, 12.2f, 17.2f, 14, 18.3f);
                fl.cubicTo(12.5f, 17.3f, 11.5f, 15.8f, 11.5f, 14);
                fl.cubicTo(11.5f, 9.8f, 16, 7.8f, 16, 4);
                fl.close();
                c.drawPath(fl, paint);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextSize(17f);
                c.drawText("Santander", 31, 22, paint);
            } else if ("bb".equals(key)) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(fg);
                Path dm = new Path();
                dm.moveTo(18, 3); dm.lineTo(33, 17); dm.lineTo(18, 31); dm.lineTo(3, 17); dm.close();
                c.drawPath(dm, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(bg);
                paint.setStrokeWidth(2.4f);
                Path dm2 = new Path();
                dm2.moveTo(18, 8.5f); dm2.lineTo(26.5f, 17); dm2.lineTo(18, 25.5f); dm2.lineTo(9.5f, 17); dm2.close();
                c.drawPath(dm2, paint);
                c.drawLine(12.5f, 17, 23.5f, 17, paint);
                c.drawLine(18, 11.5f, 18, 22.5f, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(fg);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextSize(9.5f);
                c.drawText("BANCO", 39, 15.2f, paint);
                c.drawText("DO BRASIL", 39, 25.8f, paint);
            } else if ("caixa".equals(key)) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(fg);
                paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC));
                paint.setTextSize(19.5f);
                c.drawText("CAIXA", 2, 23.5f, paint);
                paint.setColor(Color.parseColor("#F39200"));
                Path xl = new Path();
                xl.moveTo(68, 8); xl.lineTo(79, 16); xl.lineTo(68, 24); xl.lineTo(74.5f, 24); xl.lineTo(85.5f, 16); xl.lineTo(74.5f, 8); xl.close();
                c.drawPath(xl, paint);
                paint.setColor(fg);
                Path xr = new Path();
                xr.moveTo(98, 8); xr.lineTo(87, 16); xr.lineTo(98, 24); xr.lineTo(91.5f, 24); xr.lineTo(80.5f, 16); xr.lineTo(91.5f, 8); xr.close();
                c.drawPath(xr, paint);
            } else if ("bradesco".equals(key)) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(fg);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeWidth(2.8f);
                Path b1 = new Path();
                b1.moveTo(4, 22.5f); b1.cubicTo(7, 11.5f, 18, 6.5f, 28, 11.5f);
                c.drawPath(b1, paint);
                paint.setStrokeWidth(2.4f);
                paint.setAlpha(225);
                Path b2 = new Path();
                b2.moveTo(8.5f, 25); b2.cubicTo(10.8f, 16.2f, 18.8f, 12.2f, 26.8f, 15.8f);
                c.drawPath(b2, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setAlpha(255);
                c.drawRoundRect(new RectF(13.8f, 18.2f, 16.2f, 26.2f), 1.2f, 1.2f, paint);
                c.drawRoundRect(new RectF(17.8f, 19.8f, 20.2f, 26.2f), 1.2f, 1.2f, paint);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextSize(17f);
                c.drawText("bradesco", 34, 22.5f, paint);
            } else if ("picpay".equals(key)) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(fg);
                paint.setStrokeWidth(2.5f);
                c.drawRoundRect(new RectF(2, 5, 23, 26), 5.5f, 5.5f, paint);
                paint.setStyle(Paint.Style.FILL);
                c.drawRoundRect(new RectF(7, 10, 16, 18), 2f, 2f, paint);
                c.drawRoundRect(new RectF(16, 6, 22, 12), 1.5f, 1.5f, paint);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextSize(18.5f);
                c.drawText("PicPay", 30, 22.5f, paint);
            } else if ("visa".equals(key)) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(fg);
                paint.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC));
                paint.setTextSize(25f);
                c.drawText("VISA", 4, 24, paint);
            } else if ("mastercard".equals(key)) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.parseColor("#EB001B"));
                c.drawCircle(21, 17, 12.5f, paint);
                paint.setColor(Color.argb(230, 247, 158, 27));
                c.drawCircle(35, 17, 12.5f, paint);
                Path mid = new Path();
                mid.addCircle(21, 17, 12.5f, Path.Direction.CW);
                c.save();
                c.clipPath(mid);
                paint.setColor(Color.parseColor("#FF5F00"));
                c.drawCircle(35, 17, 12.5f, paint);
                c.restore();
            } else if ("amex".equals(key)) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.parseColor("#006FCF"));
                c.drawRoundRect(new RectF(1.5f, 2, 70.5f, 32), 5f, 5f, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(Color.argb(170, 255, 255, 255));
                paint.setStrokeWidth(1.5f);
                c.drawRoundRect(new RectF(1.5f, 2, 70.5f, 32), 5f, 5f, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.WHITE);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(10.2f);
                c.drawText("AMEX", 36, 15.5f, paint);
                paint.setTextSize(6.2f);
                c.drawText("EXPRESS", 36, 25.5f, paint);
            } else if ("hiper".equals(key)) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.parseColor("#B31317"));
                c.drawRoundRect(new RectF(1.5f, 3, 86.5f, 29), 5f, 5f, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(Color.argb(128, 255, 255, 255));
                paint.setStrokeWidth(1.2f);
                c.drawRoundRect(new RectF(1.5f, 3, 86.5f, 29), 5f, 5f, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.WHITE);
                paint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC));
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(16f);
                c.drawText("Hiper", 44, 22.5f, paint);
            }
        }
    }

    // =====================================================
    // PÁGINA 2: CARTÃO DE CRÉDITO
    // =====================================================
    private double cardInvoiceTotal(int cardId, String ym, List<JSONObject> outItems) {
        double sum = 0;
        JSONArray ps = arr("creditPurchases");
        for (int i = 0; i < ps.length(); i++) {
            JSONObject p = ps.optJSONObject(i);
            if (p == null || p.optInt("cardId") != cardId || p.optBoolean("settled", false)) continue;
            int off = diffMonthsYM(p.optString("startMonth"), ym);
            int inst = Math.max(1, p.optInt("installments", 1));
            if (off >= 0 && off < inst) {
                double val = p.optDouble("totalAmount") / inst;
                sum += val;
                if (outItems != null) {
                    try {
                        JSONObject it = new JSONObject();
                        it.put("desc", p.optString("desc"));
                        it.put("category", p.optString("category", "Outros"));
                        it.put("amount", val);
                        it.put("instLabel", inst > 1 ? (off + 1) + "/" + inst : "À vista");
                        outItems.add(it);
                    } catch (JSONException ignored) {}
                }
            }
        }
        return sum;
    }

    private void showCardDetailModal(final JSONObject c) {
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);

        final FrameLayout[] holder = new FrameLayout[1];
        final Runnable[] paintDetail = new Runnable[1];
        paintDetail[0] = new Runnable() {
            @Override public void run() {
                body.removeAllViews();
                int cid = c.optInt("id");
                String cm = c.optString("cycleMonth", currentYM());
                JSONObject d = normalizeCardDesign(c.optString("name", "Cartão"), c.optString("color", ""), c.optJSONObject("design"));
                List<JSONObject> invItems = new ArrayList<>();
                double sum = cardInvoiceTotal(cid, cm, invItems);
                double nextSum = cardInvoiceTotal(cid, addMonthsYM(cm, 1), null);

                // Card preview on top
                CreditCardView hero = new CreditCardView(Financas.this, c);
                LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                hlp.bottomMargin = dp(14);
                body.addView(hero, hlp);

                // Summary row (amount + Venc. badge)
                LinearLayout sumRow = new LinearLayout(Financas.this);
                sumRow.setGravity(Gravity.TOP);
                LinearLayout sumLeft = new LinearLayout(Financas.this);
                sumLeft.setOrientation(LinearLayout.VERTICAL);
                TextView amtTv = new TextView(Financas.this);
                amtTv.setText(fmtMoney(sum));
                amtTv.setTextColor(safeCardAmountColor(d.optString("bg", "#820AD1")));
                amtTv.setTextSize(24);
                amtTv.setTypeface(Typeface.DEFAULT_BOLD);
                sumLeft.addView(amtTv);
                sumLeft.addView(makeSub(invItems.size() + " item(ns) · Próx: " + fmtMoney(nextSum)));
                sumRow.addView(sumLeft, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                sumRow.addView(makeBadge("Venc. " + c.optInt("dueDay", 10), pal.surfaceAlt, pal.textMuted));
                LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                srlp.bottomMargin = dp(10);
                body.addView(sumRow, srlp);

                // Cycle selector bar
                LinearLayout cyc = new LinearLayout(Financas.this);
                cyc.setGravity(Gravity.CENTER_VERTICAL);
                cyc.setPadding(dp(4), dp(4), dp(4), dp(4));
                cyc.setBackground(roundRect(pal.fieldBg, dp(8), pal.border, dp(1)));
                cyc.addView(makeIconBtn("chev_left", 32, 14, pal.text, pal.surfaceAlt, pal.borderStrong, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        try { c.put("cycleMonth", addMonthsYM(c.optString("cycleMonth"), -1)); } catch (JSONException ignored) {}
                        saveState(); renderCurrentPage(); paintDetail[0].run();
                    }
                }));
                TextView mid = new TextView(Financas.this);
                mid.setText(formatYM(cm));
                mid.setTextColor(pal.text);
                mid.setTypeface(Typeface.DEFAULT_BOLD);
                mid.setGravity(Gravity.CENTER);
                mid.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        showMonthPicker(c.optString("cycleMonth"), new StrCb() {
                            @Override public void on(String ym) {
                                try { c.put("cycleMonth", ym); } catch (JSONException ignored) {}
                                saveState(); renderCurrentPage(); paintDetail[0].run();
                            }
                        });
                    }
                });
                cyc.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                cyc.addView(makeIconBtn("chev_right", 32, 14, pal.text, pal.surfaceAlt, pal.borderStrong, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        try { c.put("cycleMonth", addMonthsYM(c.optString("cycleMonth"), 1)); } catch (JSONException ignored) {}
                        saveState(); renderCurrentPage(); paintDetail[0].run();
                    }
                }));
                LinearLayout.LayoutParams cylp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                cylp.bottomMargin = dp(10);
                body.addView(cyc, cylp);

                // Actions row
                LinearLayout btns = new LinearLayout(Financas.this);
                TextView lBtn = makeButton("Lançar Fatura", true, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        launchCardInvoice(c);
                        paintDetail[0].run();
                    }
                });
                LinearLayout.LayoutParams lb1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lb1.rightMargin = dp(8);
                btns.addView(lBtn, lb1);
                btns.addView(makeButton("Editar", false, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        closeModalView(holder[0]);
                        showEditCardModal(c);
                    }
                }));
                LinearLayout.LayoutParams btlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                btlp.bottomMargin = dp(12);
                body.addView(btns, btlp);

                // Divider + items header
                View div = new View(Financas.this);
                div.setBackgroundColor(pal.border);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
                dlp.bottomMargin = dp(10);
                body.addView(div, dlp);

                LinearLayout head = new LinearLayout(Financas.this);
                head.setGravity(Gravity.CENTER_VERTICAL);
                TextView hTitle = new TextView(Financas.this);
                hTitle.setText("ITENS DO CICLO");
                hTitle.setTextColor(pal.textMuted);
                hTitle.setTextSize(11.5f);
                hTitle.setTypeface(Typeface.DEFAULT_BOLD);
                head.addView(hTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView hCount = new TextView(Financas.this);
                hCount.setText(String.valueOf(invItems.size()));
                hCount.setTextColor(pal.textMuted);
                hCount.setTextSize(11.5f);
                hCount.setTypeface(Typeface.DEFAULT_BOLD);
                head.addView(hCount);
                LinearLayout.LayoutParams hdlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                hdlp.bottomMargin = dp(8);
                body.addView(head, hdlp);

                // Active cycle purchases
                JSONArray ps = arr("creditPurchases");
                int shown = 0;
                for (int i = 0; i < ps.length(); i++) {
                    final JSONObject p = ps.optJSONObject(i);
                    if (p == null || p.optInt("cardId") != cid || p.optBoolean("settled", false)) continue;
                    int off = diffMonthsYM(p.optString("startMonth"), cm);
                    int inst = Math.max(1, p.optInt("installments", 1));
                    if (off < 0 || off >= inst) continue;
                    shown++;
                    double val = p.optDouble("totalAmount") / inst;
                    String instLbl = inst > 1 ? (off + 1) + "/" + inst : "À vista";

                    LinearLayout row = new LinearLayout(Financas.this);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(11), dp(9), dp(11), dp(9));
                    row.setBackground(roundRect(pal.surfaceAlt, dp(10), pal.border, dp(1)));
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            closeModalView(holder[0]);
                            showEditPurchaseModal(p);
                        }
                    });
                    LinearLayout left = new LinearLayout(Financas.this);
                    left.setOrientation(LinearLayout.VERTICAL);
                    TextView pTitle = new TextView(Financas.this);
                    pTitle.setText(p.optString("desc", "Compra"));
                    pTitle.setTextColor(pal.text);
                    pTitle.setTextSize(13.5f);
                    pTitle.setTypeface(Typeface.DEFAULT_BOLD);
                    pTitle.setSingleLine(true);
                    pTitle.setEllipsize(TextUtils.TruncateAt.END);
                    left.addView(pTitle);
                    TextView pSub = new TextView(Financas.this);
                    pSub.setText(p.optString("category", "Outros") + " · " + instLbl);
                    pSub.setTextColor(pal.textMuted);
                    pSub.setTextSize(11.5f);
                    left.addView(pSub);
                    row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    TextView pVal = new TextView(Financas.this);
                    pVal.setText(fmtMoney(val));
                    pVal.setTextColor(pal.text);
                    pVal.setTextSize(13.5f);
                    pVal.setTypeface(Typeface.DEFAULT_BOLD);
                    row.addView(pVal);
                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    rlp.bottomMargin = dp(7);
                    body.addView(row, rlp);
                }
                if (shown == 0) {
                    TextView emp = makeSub("Nenhuma compra ativa neste ciclo.");
                    emp.setGravity(Gravity.CENTER);
                    emp.setPadding(dp(8), dp(14), dp(8), dp(14));
                    body.addView(emp);
                }
            }
        };
        paintDetail[0].run();

        LinearLayout footer = new LinearLayout(this);
        footer.addView(makeButton("+ Compra", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                selectedCardId = c.optInt("id");
                closeModalView(holder[0]);
                showQuickAddModal("cc");
            }
        }));
        footer.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        footer.addView(makeButton("Fechar", false, new View.OnClickListener() {
            @Override public void onClick(View v) { closeModalView(holder[0]); }
        }));

        JSONObject dInit = normalizeCardDesign(c.optString("name", "Cartão"), c.optString("color", ""), c.optJSONObject("design"));
        holder[0] = showModal(c.optString("name", "Cartão"),
                "Ciclo " + formatYM(c.optString("cycleMonth", currentYM())) + " · " + cardPresetLabel(dInit.optString("preset", "custom")),
                body, footer);
    }

    private void renderCreditPage() {
        syncSelectedCard();
        JSONArray cards = arr("creditCards");
        double totalActive = 0, totalNext = 0, totalFuture = 0;
        int totalCount = 0;
        for (int i = 0; i < cards.length(); i++) {
            JSONObject c = cards.optJSONObject(i);
            List<JSONObject> items = new ArrayList<>();
            totalActive += cardInvoiceTotal(c.optInt("id"), c.optString("cycleMonth"), items);
            totalNext += cardInvoiceTotal(c.optInt("id"), addMonthsYM(c.optString("cycleMonth"), 1), null);
            totalCount += items.size();
        }
        JSONArray ps = arr("creditPurchases");
        for (int i = 0; i < ps.length(); i++) {
            JSONObject p = ps.optJSONObject(i);
            if (p == null || p.optBoolean("settled", false)) continue;
            JSONObject c = findById("creditCards", p.optInt("cardId"));
            String ref = c != null ? c.optString("cycleMonth") : currentYM();
            int off = diffMonthsYM(p.optString("startMonth"), ref);
            int inst = Math.max(1, p.optInt("installments", 1));
            int rem = off < 0 ? inst : Math.max(0, inst - off);
            totalFuture += (p.optDouble("totalAmount") / inst) * rem;
        }

        contentContainer.addView(makeKpiRow(
            "Ciclos Ativos", fmtMoney(totalActive), pal.expense, cards.length() + " cartão(ões)",
            "Compromisso Futuro", fmtMoney(totalFuture), pal.warning, "Parcelas restantes"
        ));
        contentContainer.addView(makeKpiRow(
            "Compras Ativas", String.valueOf(totalCount), pal.cyan, "No ciclo selecionado",
            "Próximo Mês", fmtMoney(totalNext), pal.purple, "Estimativa"
        ));

        // Cards deck
        LinearLayout deckCard = makeCard();
        LinearLayout dhdr = new LinearLayout(this);
        dhdr.setGravity(Gravity.CENTER_VERTICAL);
        dhdr.addView(makeTitle("Seus Cartões", 14.5f), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView advBtn = makeButton("Avançar Todos", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                JSONArray cs = arr("creditCards");
                for (int i = 0; i < cs.length(); i++) {
                    JSONObject c = cs.optJSONObject(i);
                    try { c.put("cycleMonth", addMonthsYM(c.optString("cycleMonth"), 1)); } catch (JSONException ignored) {}
                }
                saveState(); renderCurrentPage(); showToast("Ciclos avançados em 1 mês");
            }
        });
        LinearLayout.LayoutParams avlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        avlp.rightMargin = dp(6);
        dhdr.addView(advBtn, avlp);
        dhdr.addView(makeButton("+ Cartão", true, new View.OnClickListener() {
            @Override public void onClick(View v) { showQuickAddModal("card"); }
        }));
        LinearLayout.LayoutParams dhlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dhlp.bottomMargin = dp(10);
        deckCard.addView(dhdr, dhlp);

        for (int i = 0; i < cards.length(); i++) {
            final JSONObject c = cards.optJSONObject(i);
            final int cid = c.optInt("id");
            boolean sel = cid == selectedCardId;

            FrameLayout wrap = new FrameLayout(this);
            wrap.setPadding(sel ? dp(3) : dp(1), sel ? dp(3) : dp(1), sel ? dp(3) : dp(1), sel ? dp(3) : dp(1));
            wrap.setBackground(roundRect(Color.TRANSPARENT, dp(17), sel ? pal.primary : Color.TRANSPARENT, sel ? dp(2) : 0));
            CreditCardView cv = new CreditCardView(this, c);
            wrap.addView(cv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            wrap.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    selectedCardId = cid;
                    renderCurrentPage();
                    showCardDetailModal(c);
                }
            });

            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.bottomMargin = dp(12);
            deckCard.addView(wrap, blp);
        }
        if (cards.length() == 0) {
            deckCard.addView(makeSub("Nenhum cartão cadastrado. Toque em + Cartão."));
        }
        contentContainer.addView(deckCard);

        // 8-month stacked projection chart
        if (!"minima".equals(viewMode())) {
            LinearLayout projCard = makeCard();
            projCard.addView(makeTitle("Projeção (8 Meses)", 14));
            projCard.addView(makeSub("Faturas futuras agrupadas por cartão"));
            CcProjectionView pv = new CcProjectionView(this);
            projCard.addView(pv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(200)));
            contentContainer.addView(projCard);
        }

        // Purchases list (all cards)
        LinearLayout pCard = makeCard();
        LinearLayout phdr = new LinearLayout(this);
        phdr.setGravity(Gravity.CENTER_VERTICAL);
        phdr.addView(makeTitle("Compras nos Cartões", 14),
            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView clrBtn = makeButton("Limpar Quit.", false, new View.OnClickListener() {
            @Override public void onClick(View v) { clearFinishedPurchases(); }
        });
        LinearLayout.LayoutParams cblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cblp.rightMargin = dp(6);
        phdr.addView(clrBtn, cblp);
        phdr.addView(makeButton("+ Compra", true, new View.OnClickListener() {
            @Override public void onClick(View v) { showQuickAddModal("cc"); }
        }));
        LinearLayout.LayoutParams phlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        phlp.bottomMargin = dp(10);
        pCard.addView(phdr, phlp);

        // Filter seg + search
        LinearLayout fRow = new LinearLayout(this);
        fRow.setGravity(Gravity.CENTER_VERTICAL);
        String[] fk = {"active", "future", "all"};
        String[] fl = {"Ativas", "Futuras", "Todas"};
        for (int i = 0; i < fk.length; i++) {
            final String k = fk[i];
            boolean act = k.equals(ccFilter);
            TextView b = makeStyledButton(fl[i], act ? pal.primary : pal.fieldBg, act ? pal.onPrimary : pal.textMuted, act ? Color.TRANSPARENT : pal.border, new View.OnClickListener() {
                @Override public void onClick(View v) { ccFilter = k; renderCurrentPage(); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < 2) lp.rightMargin = dp(5);
            fRow.addView(b, lp);
        }
        LinearLayout.LayoutParams frlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        frlp.bottomMargin = dp(8);
        pCard.addView(fRow, frlp);

        final EditText searchEt = makeInput("Buscar compra, categoria ou cartão...", ccSearch, InputType.TYPE_CLASS_TEXT);
        searchEt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                ccSearch = s.toString();
            }
        });
        LinearLayout sRow = new LinearLayout(this);
        sRow.addView(searchEt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        sRow.addView(makeButton("Ok", false, new View.OnClickListener() {
            @Override public void onClick(View v) { renderCurrentPage(); }
        }));
        LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        srlp.bottomMargin = dp(10);
        pCard.addView(sRow, srlp);

        int shown = 0;
        String q = normText(ccSearch);
        for (int i = 0; i < ps.length(); i++) {
            final JSONObject p = ps.optJSONObject(i);
            if (p == null) continue;
            JSONObject pCardObj = findById("creditCards", p.optInt("cardId"));
            String cardName = pCardObj != null ? pCardObj.optString("name", "Cartão") : "Cartão";
            int cardCol = pCardObj != null ? parseColorSafe(pCardObj.optString("color"), pal.purple) : pal.purple;
            String refYm = pCardObj != null ? pCardObj.optString("cycleMonth") : currentYM();
            int off = diffMonthsYM(p.optString("startMonth"), refYm);
            int inst = Math.max(1, p.optInt("installments", 1));
            boolean settled = p.optBoolean("settled", false);
            boolean active = !settled && off >= 0 && off < inst;
            boolean future = !settled && off < 0;
            boolean fin = settled || off >= inst;
            if ("active".equals(ccFilter) && !active) continue;
            if ("future".equals(ccFilter) && !future) continue;
            if (!q.isEmpty() && !normText(p.optString("desc")).contains(q) && !normText(p.optString("category")).contains(q) && !normText(cardName).contains(q)) continue;
            shown++;
            String status = active ? (inst > 1 ? (off + 1) + "/" + inst : "À vista") : (future ? "Futura (" + inst + "x)" : "Quitada");

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            row.setBackground(roundRect(pal.surfaceAlt, dp(10), pal.border, dp(1)));
            if (fin) row.setAlpha(0.65f);

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);

            LinearLayout titleRow = new LinearLayout(this) {
                @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                    int maxW = MeasureSpec.getSize(widthMeasureSpec);
                    if (maxW > 0 && getChildCount() == 2) {
                        View c1 = getChildAt(0);
                        View c2 = getChildAt(1);
                        c2.measure(MeasureSpec.makeMeasureSpec(maxW, MeasureSpec.AT_MOST), heightMeasureSpec);
                        int c2w = c2.getMeasuredWidth();
                        LinearLayout.LayoutParams lp1 = (LinearLayout.LayoutParams) c1.getLayoutParams();
                        int avail = Math.max(dp(40), maxW - c2w - lp1.rightMargin - getPaddingLeft() - getPaddingRight());
                        if (c1 instanceof TextView) ((TextView) c1).setMaxWidth(avail);
                    }
                    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
                }
            };
            titleRow.setOrientation(LinearLayout.HORIZONTAL);
            titleRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView t = new TextView(this);
            t.setText(p.optString("desc"));
            t.setTextColor(pal.text);
            t.setTextSize(13.5f);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.rightMargin = dp(7);
            titleRow.addView(t, tlp);

            LinearLayout cardTag = new LinearLayout(this);
            cardTag.setOrientation(LinearLayout.HORIZONTAL);
            cardTag.setGravity(Gravity.CENTER_VERTICAL);
            cardTag.setPadding(dp(6), dp(2), dp(6), dp(2));
            cardTag.setBackground(roundRect(pal.surface, dp(6), pal.border, dp(1)));
            View dot = new View(this);
            dot.setBackground(roundRect(cardCol, dp(99), Color.TRANSPARENT, 0));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(7), dp(7));
            dlp.rightMargin = dp(4);
            cardTag.addView(dot, dlp);
            TextView cLbl = new TextView(this);
            cLbl.setText(cardName);
            cLbl.setTextColor(pal.textMuted);
            cLbl.setTextSize(10.5f);
            cLbl.setTypeface(Typeface.DEFAULT_BOLD);
            cLbl.setSingleLine(true);
            cLbl.setEllipsize(TextUtils.TruncateAt.END);
            cLbl.setMaxWidth(dp(110));
            cardTag.addView(cLbl);
            titleRow.addView(cardTag);
            left.addView(titleRow);

            TextView m = new TextView(this);
            m.setText(p.optString("category") + " · " + status + " · " + formatYM(p.optString("startMonth")));
            m.setTextColor(pal.textMuted);
            m.setTextSize(11);
            m.setSingleLine(true);
            m.setEllipsize(TextUtils.TruncateAt.END);
            left.addView(m);

            row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView rv = new TextView(this);
            rv.setText(fmtMoney(p.optDouble("totalAmount") / inst));
            rv.setTextColor(fin ? pal.textMuted : pal.expense);
            rv.setTextSize(13);
            rv.setTypeface(Typeface.DEFAULT_BOLD);
            LinearLayout.LayoutParams rvlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rvlp.leftMargin = dp(8);
            row.addView(rv, rvlp);

            attachPressAnim(row);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showEditPurchaseModal(p); }
            });
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = dp(7);
            row.setLayoutParams(rlp);
            pCard.addView(row);
        }
        if (shown == 0) pCard.addView(makeSub("Nenhuma compra neste filtro."));
        contentContainer.addView(pCard);
    }

    private void launchCardInvoice(JSONObject c) {
        List<JSONObject> items = new ArrayList<>();
        double sum = cardInvoiceTotal(c.optInt("id"), c.optString("cycleMonth"), items);
        if (sum <= 0) { showToast("Nenhuma compra ativa neste ciclo", "cancel"); return; }
        try {
            String cm = c.optString("cycleMonth");
            int day = Math.min(28, Math.max(1, c.optInt("dueDay", 10)));
            JSONObject tx = new JSONObject();
            tx.put("id", nextId());
            tx.put("date", cm + "-" + String.format(Locale.US, "%02d", day));
            tx.put("desc", "Fatura " + c.optString("name") + " (" + formatYM(cm) + ")");
            tx.put("category", "Cartão de Crédito");
            tx.put("type", "expense");
            tx.put("amount", sum);
            tx.put("source", "cc_invoice");
            tx.put("cardId", c.optInt("id"));
            tx.put("cycleMonth", cm);
            JSONArray invArr = new JSONArray();
            for (JSONObject it : items) invArr.put(it);
            tx.put("invoiceItems", invArr);

            JSONArray next = new JSONArray();
            next.put(tx);
            JSONArray old = arr("transactions");
            for (int i = 0; i < old.length(); i++) next.put(old.opt(i));
            state.put("transactions", next);
            c.put("cycleMonth", addMonthsYM(cm, 1));
            saveState();
            rebuildSidebarContent();
            renderCurrentPage();
            showToast("Fatura lançada: " + fmtMoney(sum));
        } catch (JSONException ignored) {}
    }

    private void clearFinishedPurchases() {
        JSONArray ps = arr("creditPurchases");
        final List<JSONObject> toRm = new ArrayList<>();
        for (int i = 0; i < ps.length(); i++) {
            JSONObject p = ps.optJSONObject(i);
            if (p == null) continue;
            JSONObject c = findById("creditCards", p.optInt("cardId"));
            String ref = c != null ? c.optString("cycleMonth") : currentYM();
            int off = diffMonthsYM(p.optString("startMonth"), ref);
            if (p.optBoolean("settled", false) || off >= Math.max(1, p.optInt("installments", 1))) toRm.add(p);
        }
        if (toRm.isEmpty()) { showToast("Nenhuma compra quitada", "info"); return; }
        showConfirm("Limpar quitadas?", "Mover " + toRm.size() + " compra(s) quitada(s) para a lixeira?", "Limpar", true, new VoidCb() {
            @Override public void run() {
                for (JSONObject p : toRm) {
                    moveToTrash("cc", p.optString("desc"), p.optDouble("totalAmount"), p, null, null);
                    removeById("creditPurchases", p.optInt("id"));
                }
                saveState(); rebuildSidebarContent(); renderCurrentPage();
                showToast(toRm.size() + " movida(s) para a lixeira");
            }
        });
    }

    class CcProjectionView extends View {
        CcProjectionView(Context ctx) { super(ctx); }
        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            float padL = dp(10), padR = dp(10), padT = dp(16), padB = dp(26);
            float plotW = w - padL - padR, plotH = h - padT - padB;
            String base = currentYM();
            JSONArray cards = arr("creditCards");
            double[] totals = new double[8];
            double[][] mat = new double[8][cards.length()];
            double maxT = 10;
            for (int m = 0; m < 8; m++) {
                String ym = addMonthsYM(base, m);
                for (int c = 0; c < cards.length(); c++) {
                    double v = cardInvoiceTotal(cards.optJSONObject(c).optInt("id"), ym, null);
                    mat[m][c] = v;
                    totals[m] += v;
                }
                maxT = Math.max(maxT, totals[m]);
            }
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            float slot = plotW / 8f, bw = Math.min(dp(28), slot * 0.6f);
            for (int m = 0; m < 8; m++) {
                float cx = padL + slot * m + slot / 2f;
                float yCur = padT + plotH;
                for (int c = 0; c < cards.length(); c++) {
                    if (mat[m][c] <= 0) continue;
                    float bh = (float) ((mat[m][c] / maxT) * plotH);
                    p.setColor(parseColorSafe(cards.optJSONObject(c).optString("color"), pal.purple));
                    canvas.drawRect(cx - bw / 2f, yCur - bh, cx + bw / 2f, yCur, p);
                    yCur -= bh;
                }
                String ym = addMonthsYM(base, m);
                int mi = Math.max(0, Math.min(11, Integer.parseInt(ym.substring(5, 7)) - 1));
                p.setColor(pal.textMuted);
                p.setTextSize(dp(10));
                p.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(MONTH_SHORT[mi], cx, h - dp(8), p);
            }
        }
    }

    private void buildCardDesignEditor(LinearLayout target, final JSONObject design, final EditText nameEt, final EditText aliasEt, final TextView dueBtn, final int[] dDue, final String fallbackName, final boolean autoFillName) {
        final CreditCardView preview = new CreditCardView(this, null);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.bottomMargin = dp(10);
        target.addView(preview, plp);

        final TextView presetBtn = makeSelectBtn(cardPresetLabel(design.optString("preset", "custom")), null);
        final TextView col1Btn = makeSelectBtn(design.optString("bg", "#820AD1").toUpperCase(Locale.US), null);
        final TextView col2Btn = makeSelectBtn(design.optString("bg2", "#4E078A").toUpperCase(Locale.US), null);
        final TextView logoBtn = makeSelectBtn(cardSvgLabel(design.optString("logo", "none")), null);
        final TextView logoPosBtn = makeSelectBtn(cardCornerLabel(design.optString("logoPos", "none")), null);
        final TextView brandBtn = makeSelectBtn(cardSvgLabel(design.optString("brand", "none")), null);
        final TextView brandPosBtn = makeSelectBtn(cardCornerLabel(design.optString("brandPos", "none")), null);
        final TextView aliasPosBtn = makeSelectBtn(cardCornerLabel(design.optString("aliasPos", "none")), null);

        final Runnable sync = new Runnable() {
            @Override public void run() {
                String nm = nameEt.getText().toString().trim();
                if (nm.isEmpty()) nm = fallbackName;
                String al = aliasEt.getText().toString().trim();
                if (al.length() > 24) al = al.substring(0, 24);
                try { design.put("alias", al); } catch (JSONException ignored) {}
                preview.update(design, nm);
                presetBtn.setText(cardPresetLabel(design.optString("preset", "custom")));
                dueBtn.setText("Dia " + dDue[0]);
                col1Btn.setText(design.optString("bg", "#820AD1").toUpperCase(Locale.US));
                col2Btn.setText(design.optString("bg2", "#4E078A").toUpperCase(Locale.US));
                logoBtn.setText(cardSvgLabel(design.optString("logo", "none")));
                logoPosBtn.setText(cardCornerLabel(design.optString("logoPos", "none")));
                brandBtn.setText(cardSvgLabel(design.optString("brand", "none")));
                brandPosBtn.setText(cardCornerLabel(design.optString("brandPos", "none")));
                aliasPosBtn.setText(cardCornerLabel(design.optString("aliasPos", "none")));
            }
        };

        if (nameEt.getTag() instanceof TextWatcher) nameEt.removeTextChangedListener((TextWatcher) nameEt.getTag());
        if (aliasEt.getTag() instanceof TextWatcher) aliasEt.removeTextChangedListener((TextWatcher) aliasEt.getTag());
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { sync.run(); }
        };
        nameEt.setTag(watcher);
        aliasEt.setTag(watcher);
        nameEt.addTextChangedListener(watcher);
        aliasEt.addTextChangedListener(watcher);

        presetBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPicker("Preset de Design", CARD_PRESET_KEYS, CARD_PRESET_LABELS, design.optString("preset", "custom"), new StrCb() {
                    @Override public void on(String val) {
                        applyCardPreset(design, val);
                        if (autoFillName && nameEt.getText().toString().trim().isEmpty() && !"custom".equals(val)) {
                            nameEt.setText(cardPresetLabel(val));
                        }
                        sync.run();
                    }
                }, v);
            }
        });
        dueBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showDayPicker(dDue[0], new IntCb() {
                    @Override public void on(int d) { dDue[0] = d; sync.run(); }
                });
            }
        });
        col1Btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showColorPicker(design.optString("bg", "#820AD1"), new StrCb() {
                    @Override public void on(String hex) {
                        try {
                            design.put("preset", "custom");
                            design.put("bg", hex);
                            design.put("bg2", darkenHexColor(hex, 0.36));
                            design.put("textColor", contrastInkHex(hex));
                        } catch (JSONException ignored) {}
                        sync.run();
                    }
                });
            }
        });
        col2Btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showColorPicker(design.optString("bg2", "#4E078A"), new StrCb() {
                    @Override public void on(String hex) {
                        try { design.put("preset", "custom"); design.put("bg2", hex); } catch (JSONException ignored) {}
                        sync.run();
                    }
                });
            }
        });
        logoBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPicker("Logo", CARD_SVG_KEYS, CARD_SVG_LABELS, design.optString("logo", "none"), new StrCb() {
                    @Override public void on(String val) {
                        try {
                            design.put("logo", val);
                            if (!"none".equals(val) && "none".equals(design.optString("logoPos", "none"))) {
                                design.put("logoPos", findFreeCardCorner(design, new String[]{"tl", "tr", "bl", "br"}, "brandPos", "aliasPos"));
                            }
                        } catch (JSONException ignored) {}
                        sync.run();
                    }
                }, v);
            }
        });
        logoPosBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPicker("Posição da Logo", CARD_CORNER_KEYS, CARD_CORNER_LABELS, design.optString("logoPos", "none"), new StrCb() {
                    @Override public void on(String val) { setCardSlotPos(design, "logoPos", val); sync.run(); }
                }, v);
            }
        });
        brandBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPicker("Bandeira", CARD_SVG_KEYS, CARD_SVG_LABELS, design.optString("brand", "none"), new StrCb() {
                    @Override public void on(String val) {
                        try {
                            design.put("brand", val);
                            if (!"none".equals(val) && "none".equals(design.optString("brandPos", "none"))) {
                                design.put("brandPos", findFreeCardCorner(design, new String[]{"br", "tr", "bl", "tl"}, "logoPos", "aliasPos"));
                            }
                        } catch (JSONException ignored) {}
                        sync.run();
                    }
                }, v);
            }
        });
        brandPosBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPicker("Posição da Bandeira", CARD_CORNER_KEYS, CARD_CORNER_LABELS, design.optString("brandPos", "none"), new StrCb() {
                    @Override public void on(String val) { setCardSlotPos(design, "brandPos", val); sync.run(); }
                }, v);
            }
        });
        aliasPosBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPicker("Posição do Apelido", CARD_CORNER_KEYS, CARD_CORNER_LABELS, design.optString("aliasPos", "none"), new StrCb() {
                    @Override public void on(String val) { setCardSlotPos(design, "aliasPos", val); sync.run(); }
                }, v);
            }
        });

        if (nameEt.getParent() instanceof ViewGroup) ((ViewGroup) nameEt.getParent()).removeView(nameEt);
        if (aliasEt.getParent() instanceof ViewGroup) ((ViewGroup) aliasEt.getParent()).removeView(aliasEt);
        if (dueBtn.getParent() instanceof ViewGroup) ((ViewGroup) dueBtn.getParent()).removeView(dueBtn);
        target.addView(makeFieldGroup("Preset de Design", presetBtn));
        target.addView(makeFieldGroup("Nome do Cartão", nameEt));
        target.addView(makeFieldGroup("Dia do Vencimento", dueBtn));
        target.addView(makeFieldGroup("Cor Principal", col1Btn));
        target.addView(makeFieldGroup("Cor Secundária", col2Btn));
        target.addView(makeFieldGroup("Logo", logoBtn));
        target.addView(makeFieldGroup("Posição da Logo", logoPosBtn));
        target.addView(makeFieldGroup("Bandeira", brandBtn));
        target.addView(makeFieldGroup("Posição da Bandeira", brandPosBtn));
        target.addView(makeFieldGroup("Apelido no Cartão", aliasEt));
        target.addView(makeFieldGroup("Posição do Apelido", aliasPosBtn));
        target.addView(makeToggleRow("Chip metálico", "Mostrar chip e símbolo de aproximação", design.optBoolean("showChip", true), new BoolCb() {
            @Override public void on(boolean val) {
                try { design.put("showChip", val); } catch (JSONException ignored) {}
                sync.run();
            }
        }));
        sync.run();
    }

    private void showEditCardModal(final JSONObject c) {
        final JSONObject dDesign = copyCardDesign(normalizeCardDesign(c.optString("name", "Cartão"), c.optString("color", ""), c.optJSONObject("design")));
        final int[] dDue = {c.optInt("dueDay", 10)};
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final EditText nameEt = makeInput("Nome", c.optString("name"), InputType.TYPE_CLASS_TEXT);
        final EditText aliasEt = makeInput("Opcional", dDesign.optString("alias", ""), InputType.TYPE_CLASS_TEXT);
        final TextView dueBtn = makeSelectBtn("Dia " + dDue[0], null);
        buildCardDesignEditor(body, dDesign, nameEt, aliasEt, dueBtn, dDue, c.optString("name", "Cartão"), false);

        final FrameLayout[] holder = new FrameLayout[1];
        LinearLayout footer = new LinearLayout(this);
        footer.addView(makeStyledButton("Excluir", pal.expenseBg, pal.expense, pal.expense, new View.OnClickListener() {
            @Override public void onClick(View v) {
                showConfirm("Excluir cartão?", "Mover \"" + c.optString("name") + "\" e compras vinculadas para a lixeira?", "Excluir", true, new VoidCb() {
                    @Override public void run() {
                        int cid = c.optInt("id");
                        JSONArray linked = new JSONArray();
                        JSONArray rem = new JSONArray();
                        JSONArray ps = arr("creditPurchases");
                        for (int i = 0; i < ps.length(); i++) {
                            JSONObject p = ps.optJSONObject(i);
                            if (p != null && p.optInt("cardId") == cid) linked.put(p);
                            else if (p != null) rem.put(p);
                        }
                        JSONArray linkedSubs = new JSONArray();
                        JSONArray subs = arr("subscriptions");
                        for (int i = 0; i < subs.length(); i++) {
                            JSONObject s = subs.optJSONObject(i);
                            if (s != null && ("CARD:" + cid).equals(s.optString("paymentMethod"))) {
                                try {
                                    JSONObject lk = new JSONObject();
                                    lk.put("id", s.optInt("id")); lk.put("prev", s.optString("paymentMethod"));
                                    linkedSubs.put(lk);
                                    s.put("paymentMethod", "PIX / Conta");
                                } catch (JSONException ignored) {}
                            }
                        }
                        try { state.put("creditPurchases", rem); } catch (JSONException ignored) {}
                        moveToTrash("card", c.optString("name"), 0, c, linked, linkedSubs);
                        removeById("creditCards", cid);
                        syncSelectedCard();
                        saveState(); closeModalView(holder[0]); rebuildSidebarContent(); renderCurrentPage();
                        showToast("Cartão movido para a lixeira", "cancel");
                    }
                });
            }
        }));
        footer.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        footer.addView(makeButton("Salvar", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                String n = nameEt.getText().toString().trim();
                if (n.isEmpty()) { showToast("Informe o nome", "cancel"); return; }
                String al = aliasEt.getText().toString().trim();
                if (al.length() > 24) al = al.substring(0, 24);
                try {
                    dDesign.put("alias", al);
                    c.put("name", n);
                    c.put("dueDay", dDue[0]);
                    c.put("color", dDesign.optString("bg", "#820AD1"));
                    c.put("design", copyCardDesign(dDesign));
                } catch (JSONException ignored) {}
                saveState(); closeModalView(holder[0]); renderCurrentPage(); showToast("Cartão atualizado");
            }
        }));
        holder[0] = showModal("Editar Cartão", null, body, footer);
    }

    private void showEditPurchaseModal(final JSONObject p) {
        final int[] dCard = {p.optInt("cardId")};
        final String[] dMonth = {p.optString("startMonth", currentYM())};
        final boolean[] dSettled = {p.optBoolean("settled", false)};
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final EditText descEt = makeInput("Descrição", p.optString("desc"), InputType.TYPE_CLASS_TEXT);
        final EditText catEt = makeInput("Categoria", p.optString("category"), InputType.TYPE_CLASS_TEXT);
        final EditText amtEt = makeInput("0,00", String.format(Locale.US, "%.2f", p.optDouble("totalAmount")).replace(".", ","), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final EditText instEt = makeInput("1", String.valueOf(p.optInt("installments", 1)), InputType.TYPE_CLASS_NUMBER);
        JSONObject curC = findById("creditCards", dCard[0]);
        final TextView cBtn = makeSelectBtn(curC != null ? curC.optString("name") : "Cartão", null);
        cBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                JSONArray cs = arr("creditCards");
                String[] vals = new String[cs.length()], lbls = new String[cs.length()];
                for (int i = 0; i < cs.length(); i++) {
                    vals[i] = String.valueOf(cs.optJSONObject(i).optInt("id"));
                    lbls[i] = cs.optJSONObject(i).optString("name");
                }
                showPicker("Cartão", vals, lbls, String.valueOf(dCard[0]), new StrCb() {
                    @Override public void on(String val) {
                        dCard[0] = Integer.parseInt(val);
                        JSONObject nc = findById("creditCards", dCard[0]);
                        cBtn.setText((nc != null ? nc.optString("name") : "Cartão"));
                    }
                }, v);
            }
        });
        final TextView mBtn = makeSelectBtn(formatYM(dMonth[0]), null);
        mBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showMonthPicker(dMonth[0], new StrCb() {
                    @Override public void on(String ym) { dMonth[0] = ym; mBtn.setText(formatYM(ym)); }
                });
            }
        });
        body.addView(makeFieldGroup("Descrição", descEt));
        body.addView(makeFieldGroup("Cartão", cBtn));
        body.addView(makeFieldGroup("Valor Total", amtEt));
        body.addView(makeFieldGroup("Parcelas", makeStepper(instEt)));
        body.addView(makeFieldGroup("Categoria", catEt));
        body.addView(makeFieldGroup("Mês Inicial", mBtn));
        body.addView(makeToggleRow("Compra Quitada", "Marcar como encerrada", dSettled[0], new BoolCb() {
            @Override public void on(boolean v) { dSettled[0] = v; }
        }));

        final FrameLayout[] holder = new FrameLayout[1];
        LinearLayout footer = new LinearLayout(this);
        footer.addView(makeStyledButton("Excluir", pal.expenseBg, pal.expense, pal.expense, new View.OnClickListener() {
            @Override public void onClick(View v) {
                showConfirm("Excluir compra?", "Mover \"" + p.optString("desc") + "\" para a lixeira?", "Excluir", true, new VoidCb() {
                    @Override public void run() {
                        moveToTrash("cc", p.optString("desc"), p.optDouble("totalAmount"), p, null, null);
                        removeById("creditPurchases", p.optInt("id"));
                        saveState(); closeModalView(holder[0]); rebuildSidebarContent(); renderCurrentPage();
                        showToast("Compra movida para a lixeira", "cancel");
                    }
                });
            }
        }));
        footer.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        footer.addView(makeButton("Salvar", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                String d = descEt.getText().toString().trim();
                double a = parseAmount(amtEt.getText().toString());
                int inst = 1;
                try { inst = Math.max(1, Integer.parseInt(instEt.getText().toString().trim())); } catch (Exception ignored) {}
                if (d.isEmpty() || a <= 0) { showToast("Preencha descrição e valor", "cancel"); return; }
                try {
                    p.put("desc", d); p.put("category", catEt.getText().toString().trim().isEmpty() ? "Outros" : catEt.getText().toString().trim());
                    p.put("totalAmount", a); p.put("installments", inst);
                    p.put("cardId", dCard[0]); p.put("startMonth", dMonth[0]); p.put("settled", dSettled[0]);
                } catch (JSONException ignored) {}
                saveState(); closeModalView(holder[0]); renderCurrentPage(); showToast("Compra atualizada");
            }
        }));
        holder[0] = showModal("Editar Compra", null, body, footer);
    }

    // =====================================================
    // PÁGINA 3: MENSALIDADES
    // =====================================================
    private int countActiveSubs() {
        int n = 0;
        JSONArray a = arr("subscriptions");
        for (int i = 0; i < a.length(); i++) {
            JSONObject s = a.optJSONObject(i);
            if (s != null && s.optBoolean("active", true)) n++;
        }
        return n;
    }

    private void renderSubscriptionsPage() {
        final String ym = currentYM();
        JSONArray subs = arr("subscriptions");
        double total = 0, paid = 0;
        int activeN = 0, paidN = 0;
        Map<String, Double> catMap = new HashMap<>();
        List<JSONObject> sorted = new ArrayList<>();
        for (int i = 0; i < subs.length(); i++) {
            JSONObject s = subs.optJSONObject(i);
            if (s == null) continue;
            sorted.add(s);
            if (s.optBoolean("active", true)) {
                activeN++;
                double v = s.optDouble("amount");
                total += v;
                String cat = s.optString("category", "Assinaturas");
                catMap.put(cat, (catMap.containsKey(cat) ? catMap.get(cat) : 0.0) + v);
                if (ym.equals(s.optString("lastLaunchedMonth"))) { paid += v; paidN++; }
            }
        }
        Collections.sort(sorted, new Comparator<JSONObject>() {
            @Override public int compare(JSONObject a, JSONObject b) { return Integer.compare(a.optInt("dueDay", 10), b.optInt("dueDay", 10)); }
        });

        contentContainer.addView(makeKpiRow(
            "Total Mensal", fmtMoney(total), pal.warning, activeN + " ativa(s)",
            "Custo Anual", fmtMoney(total * 12), pal.expense, "12 meses"
        ));
        contentContainer.addView(makeKpiRow(
            "Lançadas", fmtMoney(paid), pal.income, paidN + " de " + activeN,
            "Pendentes", fmtMoney(Math.max(0, total - paid)), pal.cyan, (activeN - paidN) + " restante(s)"
        ));

        if (!"minima".equals(viewMode())) {
            LinearLayout prog = makeCard();
            LinearLayout ph = new LinearLayout(this);
            ph.setGravity(Gravity.CENTER_VERTICAL);
            ph.addView(makeTitle("Progresso — " + formatYMLong(ym), 14), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView rBtn = makeButton("Zerar Mês", false, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    showConfirm("Zerar mês?", "Todas as mensalidades voltarão para Pendente.", "Zerar", true, new VoidCb() {
                        @Override public void run() {
                            runUiWithLoading("Zerando status mensal...", new Runnable() {
                                @Override public void run() {
                                    JSONArray a = arr("subscriptions");
                                    for (int i = 0; i < a.length(); i++) {
                                        try { a.optJSONObject(i).put("lastLaunchedMonth", ""); } catch (JSONException ignored) {}
                                    }
                                    saveState(); renderCurrentPage(); showToast("Status mensal zerado");
                                }
                            });
                        }
                    });
                }
            });
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.rightMargin = dp(6);
            ph.addView(rBtn, rlp);
            ph.addView(makeButton("Lançar Todas", true, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    runUiWithLoading("Lançando mensalidades...", new Runnable() {
                        @Override public void run() {
                            int n = 0;
                            JSONArray a = arr("subscriptions");
                            for (int i = 0; i < a.length(); i++) {
                                JSONObject s = a.optJSONObject(i);
                                if (s != null && s.optBoolean("active", true) && !ym.equals(s.optString("lastLaunchedMonth"))) {
                                    launchSubscription(s, true); n++;
                                }
                            }
                            if (n == 0) { showToast("Todas já foram lançadas", "info"); return; }
                            saveState(); rebuildSidebarContent(); renderCurrentPage();
                            showToast(n + " mensalidade(s) lançada(s)");
                        }
                    });
                }
            }));
            LinearLayout.LayoutParams phlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            phlp.bottomMargin = dp(10);
            prog.addView(ph, phlp);
            int pct = activeN > 0 ? Math.round((paidN * 100f) / activeN) : 0;
            addBarRow(prog, "Lançamentos do mês", pct + "%", pct, pal.income);
            int idx = 0;
            for (Map.Entry<String, Double> e : catMap.entrySet()) {
                int cp = total > 0 ? (int) Math.round((e.getValue() / total) * 100) : 0;
                addBarRow(prog, e.getKey(), fmtMoney(e.getValue()) + " (" + cp + "%)", cp, parseColorSafe(COLOR_PALETTE[idx % COLOR_PALETTE.length], pal.purple));
                idx++;
            }
            contentContainer.addView(prog);
        }

        LinearLayout listCard = makeCard();
        LinearLayout lh = new LinearLayout(this);
        lh.setGravity(Gravity.CENTER_VERTICAL);
        lh.addView(makeTitle("Suas Mensalidades", 14.5f), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        lh.addView(makeButton("+ Mensalidade", true, new View.OnClickListener() {
            @Override public void onClick(View v) { showQuickAddModal("sub"); }
        }));
        LinearLayout.LayoutParams lhlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lhlp.bottomMargin = dp(10);
        listCard.addView(lh, lhlp);

        if (sorted.isEmpty()) listCard.addView(makeSub("Nenhuma mensalidade cadastrada."));
        for (final JSONObject s : sorted) {
            boolean act = s.optBoolean("active", true);
            boolean isPaid = ym.equals(s.optString("lastLaunchedMonth"));
            LinearLayout row = makeListItem(
                s.optString("desc"),
                "Dia " + s.optInt("dueDay", 10) + " · " + payMethodLabel(s.optString("paymentMethod")) + " · " + (!act ? "Pausada" : (isPaid ? "Lançada" : "Pendente")),
                fmtMoney(s.optDouble("amount")),
                act ? pal.warning : pal.textMuted,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { showEditSubModal(s); }
                }
            );
            if (act && !isPaid) {
                TextView lb = makeStyledButton("Lançar", pal.incomeBg, pal.income, pal.income, new View.OnClickListener() {
                    @Override public void onClick(View v) { launchSubscription(s, false); }
                });
                lb.setTextSize(11);
                lb.setPadding(dp(9), dp(5), dp(9), dp(5));
                LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                llp.leftMargin = dp(8);
                row.addView(lb, llp);
            }
            listCard.addView(row);
        }
        contentContainer.addView(listCard);
    }

    private void launchSubscription(JSONObject s, boolean silent) {
        String ym = currentYM();
        String pm = s.optString("paymentMethod", "PIX / Conta");
        try {
            if (pm.startsWith("CARD:")) {
                int cid = Integer.parseInt(pm.substring(5));
                JSONObject c = findById("creditCards", cid);
                if (c != null) {
                    JSONObject p = new JSONObject();
                    p.put("id", nextId()); p.put("cardId", cid); p.put("desc", s.optString("desc"));
                    p.put("category", s.optString("category", "Assinaturas")); p.put("totalAmount", s.optDouble("amount"));
                    p.put("installments", 1); p.put("startMonth", c.optString("cycleMonth"));
                    p.put("paidInstallments", 0); p.put("date", todayISO()); p.put("settled", false);
                    arr("creditPurchases").put(p);
                    s.put("lastLaunchedMonth", ym);
                    if (!silent) { saveState(); rebuildSidebarContent(); renderCurrentPage(); showToast("Lançada no " + c.optString("name")); }
                    return;
                }
            }
            int day = Math.min(28, Math.max(1, s.optInt("dueDay", 10)));
            s.put("lastLaunchedMonth", ym);
            if (!silent) {
                addTransaction(ym + "-" + String.format(Locale.US, "%02d", day), s.optString("desc"), s.optString("category", "Assinaturas"), "expense", s.optDouble("amount"));
                showToast("Lançada nas despesas");
            } else {
                JSONObject tx = new JSONObject();
                tx.put("id", nextId()); tx.put("date", ym + "-" + String.format(Locale.US, "%02d", day));
                tx.put("desc", s.optString("desc")); tx.put("category", s.optString("category", "Assinaturas"));
                tx.put("type", "expense"); tx.put("amount", s.optDouble("amount"));
                JSONArray next = new JSONArray();
                next.put(tx);
                JSONArray old = arr("transactions");
                for (int i = 0; i < old.length(); i++) next.put(old.opt(i));
                state.put("transactions", next);
            }
        } catch (Exception ignored) {}
    }

    private void showEditSubModal(final JSONObject s) {
        final int[] dDay = {s.optInt("dueDay", 10)};
        final String[] dPay = {s.optString("paymentMethod", "PIX / Conta")};
        final boolean[] dActive = {s.optBoolean("active", true)};
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final EditText descEt = makeInput("Serviço", s.optString("desc"), InputType.TYPE_CLASS_TEXT);
        final EditText amtEt = makeInput("0,00", String.format(Locale.US, "%.2f", s.optDouble("amount")).replace(".", ","), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final EditText catEt = makeInput("Assinaturas", s.optString("category"), InputType.TYPE_CLASS_TEXT);
        final TextView dayBtn = makeSelectBtn("Dia " + dDay[0], null);
        dayBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showDayPicker(dDay[0], new IntCb() { @Override public void on(int d) { dDay[0] = d; dayBtn.setText("Dia " + d); } }); }
        });
        final TextView payBtn = makeSelectBtn(payMethodLabel(dPay[0]), null);
        payBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String[][] opts = buildPayOptions();
                showPicker("Pagamento", opts[0], opts[1], dPay[0], new StrCb() {
                    @Override public void on(String val) { dPay[0] = val; payBtn.setText(payMethodLabel(val)); }
                }, v);
            }
        });
        body.addView(makeFieldGroup("Nome", descEt));
        body.addView(makeFieldGroup("Valor Mensal", amtEt));
        body.addView(makeFieldGroup("Dia do Vencimento", dayBtn));
        body.addView(makeFieldGroup("Categoria", catEt));
        body.addView(makeFieldGroup("Pagamento", payBtn));
        body.addView(makeToggleRow("Mensalidade Ativa", "Desative para pausar", dActive[0], new BoolCb() {
            @Override public void on(boolean v) { dActive[0] = v; }
        }));

        final FrameLayout[] holder = new FrameLayout[1];
        LinearLayout footer = new LinearLayout(this);
        footer.addView(makeStyledButton("Excluir", pal.expenseBg, pal.expense, pal.expense, new View.OnClickListener() {
            @Override public void onClick(View v) {
                showConfirm("Excluir mensalidade?", "Mover \"" + s.optString("desc") + "\" para a lixeira?", "Excluir", true, new VoidCb() {
                    @Override public void run() {
                        moveToTrash("sub", s.optString("desc"), s.optDouble("amount"), s, null, null);
                        removeById("subscriptions", s.optInt("id"));
                        saveState(); closeModalView(holder[0]); rebuildSidebarContent(); renderCurrentPage();
                        showToast("Movida para a lixeira", "cancel");
                    }
                });
            }
        }));
        footer.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        footer.addView(makeButton("Salvar", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                String d = descEt.getText().toString().trim();
                double a = parseAmount(amtEt.getText().toString());
                if (d.isEmpty() || a <= 0) { showToast("Preencha nome e valor", "cancel"); return; }
                try {
                    s.put("desc", d); s.put("amount", a); s.put("dueDay", dDay[0]);
                    s.put("category", catEt.getText().toString().trim().isEmpty() ? "Assinaturas" : catEt.getText().toString().trim());
                    s.put("paymentMethod", dPay[0]); s.put("active", dActive[0]);
                } catch (JSONException ignored) {}
                saveState(); closeModalView(holder[0]); rebuildSidebarContent(); renderCurrentPage(); showToast("Mensalidade atualizada");
            }
        }));
        holder[0] = showModal("Editar Mensalidade", null, body, footer);
    }

    private String[][] buildPayOptions() {
        JSONArray cards = arr("creditCards");
        int n = cards.length() + OTHER_PAY_METHODS.length;
        String[] vals = new String[n], lbls = new String[n];
        for (int i = 0; i < cards.length(); i++) {
            JSONObject c = cards.optJSONObject(i);
            vals[i] = "CARD:" + c.optInt("id");
            lbls[i] = "Cartão: " + c.optString("name");
        }
        for (int i = 0; i < OTHER_PAY_METHODS.length; i++) {
            vals[cards.length() + i] = OTHER_PAY_METHODS[i];
            lbls[cards.length() + i] = OTHER_PAY_METHODS[i];
        }
        return new String[][]{vals, lbls};
    }

    // =====================================================
    // QUICK ADD MODAL & WELCOME MODAL
    // =====================================================
    private void showQuickAddModal(String initialTab) {
        final String[] tab = {initialTab != null ? initialTab : ("credit".equals(currentPage) ? "cc" : ("subscriptions".equals(currentPage) ? "sub" : "tx"))};
        final String[] txType = {"expense"}, txDate = {todayISO()}, ccMonth = {currentYM()}, subPay = {"PIX / Conta"};
        final JSONObject cardDesign = defaultCardDesign("Nubank", "#820AD1");
        final int[] ccCard = {selectedCardId}, subDay = {10}, cardDue = {10};

        JSONObject selC = findById("creditCards", ccCard[0]);
        if (selC != null) ccMonth[0] = selC.optString("cycleMonth", currentYM());

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);

        final LinearLayout tabBar = new LinearLayout(this);
        final LinearLayout formBox = new LinearLayout(this);
        formBox.setOrientation(LinearLayout.VERTICAL);

        final EditText txDesc = makeInput("Ex: Mercado, Salário...", "", InputType.TYPE_CLASS_TEXT);
        final EditText txCat = makeInput("Ex: Alimentação", "", InputType.TYPE_CLASS_TEXT);
        final EditText txAmt = makeInput("0,00", "", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        final EditText ccDesc = makeInput("Ex: Notebook, Farmácia...", "", InputType.TYPE_CLASS_TEXT);
        final EditText ccCat = makeInput("Ex: Compras", "", InputType.TYPE_CLASS_TEXT);
        final EditText ccAmt = makeInput("0,00", "", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final EditText ccInst = makeInput("1", "1", InputType.TYPE_CLASS_NUMBER);

        final EditText subDesc = makeInput("Ex: Netflix, Internet...", "", InputType.TYPE_CLASS_TEXT);
        final EditText subCat = makeInput("Ex: Assinaturas", "", InputType.TYPE_CLASS_TEXT);
        final EditText subAmt = makeInput("0,00", "", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        final EditText cardName = makeInput("Ex: Nubank, Itaú...", "", InputType.TYPE_CLASS_TEXT);
        final EditText cardAlias = makeInput("Opcional", "", InputType.TYPE_CLASS_TEXT);

        final Runnable paintTab = new Runnable() {
            @Override public void run() {
                tabBar.removeAllViews();
                String[] ks = {"tx", "cc", "sub", "card"};
                String[] ls = {"Lanç.", "Cartão", "Mensal.", "Novo C."};
                final Runnable self = this;
                for (int i = 0; i < ks.length; i++) {
                    final String k = ks[i];
                    boolean act = k.equals(tab[0]);
                    TextView b = makeStyledButton(ls[i], act ? pal.primary : pal.fieldBg, act ? pal.onPrimary : pal.textMuted, act ? Color.TRANSPARENT : pal.border, new View.OnClickListener() {
                        @Override public void onClick(View v) { tab[0] = k; self.run(); }
                    });
                    b.setTextSize(11.5f);
                    b.setPadding(dp(6), dp(7), dp(6), dp(7));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    if (i < ks.length - 1) lp.rightMargin = dp(4);
                    tabBar.addView(b, lp);
                }

                formBox.removeAllViews();
                if ("tx".equals(tab[0])) {
                    final TextView typeBtn = makeSelectBtn("income".equals(txType[0]) ? "Receita" : "Despesa", null);
                    typeBtn.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            showPicker("Tipo", new String[]{"expense", "income"}, new String[]{"Despesa", "Receita"}, txType[0], new StrCb() {
                                @Override public void on(String val) { txType[0] = val; typeBtn.setText(("income".equals(val) ? "Receita" : "Despesa")); }
                            }, v);
                        }
                    });
                    final TextView dateBtn = makeSelectBtn(formatDateBR(txDate[0]), null);
                    dateBtn.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            showDatePicker(txDate[0], new StrCb() {
                                @Override public void on(String iso) { if (!iso.isEmpty()) { txDate[0] = iso; dateBtn.setText(formatDateBR(iso)); } }
                            });
                        }
                    });
                    formBox.addView(makeFieldGroup("Descrição", txDesc));
                    formBox.addView(makeFieldGroup("Tipo", typeBtn));
                    formBox.addView(makeFieldGroup("Valor", txAmt));
                    formBox.addView(makeFieldGroup("Categoria", txCat));
                    formBox.addView(makeFieldGroup("Data", dateBtn));
                } else if ("cc".equals(tab[0])) {
                    JSONObject cObj = findById("creditCards", ccCard[0]);
                    final TextView cBtn = makeSelectBtn(cObj != null ? cObj.optString("name") : "Sem cartão", null);
                    cBtn.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            JSONArray cs = arr("creditCards");
                            if (cs.length() == 0) { showToast("Crie um cartão primeiro", "cancel"); return; }
                            String[] vs = new String[cs.length()], lbls = new String[cs.length()];
                            for (int i = 0; i < cs.length(); i++) {
                                vs[i] = String.valueOf(cs.optJSONObject(i).optInt("id"));
                                lbls[i] = cs.optJSONObject(i).optString("name");
                            }
                            showPicker("Cartão", vs, lbls, String.valueOf(ccCard[0]), new StrCb() {
                                @Override public void on(String val) {
                                    ccCard[0] = Integer.parseInt(val);
                                    JSONObject nc = findById("creditCards", ccCard[0]);
                                    cBtn.setText((nc != null ? nc.optString("name") : "Cartão"));
                                }
                            }, v);
                        }
                    });
                    final TextView mBtn = makeSelectBtn(formatYM(ccMonth[0]), null);
                    mBtn.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            showMonthPicker(ccMonth[0], new StrCb() {
                                @Override public void on(String ym) { ccMonth[0] = ym; mBtn.setText(formatYM(ym)); }
                            });
                        }
                    });
                    formBox.addView(makeFieldGroup("Descrição", ccDesc));
                    formBox.addView(makeFieldGroup("Cartão", cBtn));
                    formBox.addView(makeFieldGroup("Valor Total", ccAmt));
                    formBox.addView(makeFieldGroup("Parcelas", makeStepper(ccInst)));
                    formBox.addView(makeFieldGroup("Categoria", ccCat));
                    formBox.addView(makeFieldGroup("Mês Inicial", mBtn));
                } else if ("sub".equals(tab[0])) {
                    final TextView dBtn = makeSelectBtn("Dia " + subDay[0], null);
                    dBtn.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            showDayPicker(subDay[0], new IntCb() { @Override public void on(int d) { subDay[0] = d; dBtn.setText("Dia " + d); } });
                        }
                    });
                    final TextView pBtn = makeSelectBtn(payMethodLabel(subPay[0]), null);
                    pBtn.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            String[][] opts = buildPayOptions();
                            showPicker("Pagamento", opts[0], opts[1], subPay[0], new StrCb() {
                                @Override public void on(String val) { subPay[0] = val; pBtn.setText(payMethodLabel(val)); }
                            }, v);
                        }
                    });
                    formBox.addView(makeFieldGroup("Serviço / Nome", subDesc));
                    formBox.addView(makeFieldGroup("Valor Mensal", subAmt));
                    formBox.addView(makeFieldGroup("Dia do Vencimento", dBtn));
                    formBox.addView(makeFieldGroup("Categoria", subCat));
                    formBox.addView(makeFieldGroup("Forma de Pagamento", pBtn));
                } else {
                    final TextView dBtn = makeSelectBtn("Dia " + cardDue[0], null);
                    buildCardDesignEditor(formBox, cardDesign, cardName, cardAlias, dBtn, cardDue, "Nubank", true);
                }
            }
        };

        LinearLayout.LayoutParams tblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tblp.bottomMargin = dp(12);
        body.addView(tabBar, tblp);
        body.addView(formBox);
        paintTab.run();

        final FrameLayout[] holder = new FrameLayout[1];
        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.END);
        TextView cancel = makeButton("Cancelar", false, new View.OnClickListener() {
            @Override public void onClick(View v) { closeModalView(holder[0]); }
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.rightMargin = dp(8);
        footer.addView(cancel, clp);
        footer.addView(makeButton("Salvar", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    if ("tx".equals(tab[0])) {
                        String d = txDesc.getText().toString().trim();
                        double a = parseAmount(txAmt.getText().toString());
                        if (d.isEmpty() || a <= 0) { showToast("Preencha descrição e valor", "cancel"); return; }
                        addTransaction(txDate[0], d, txCat.getText().toString().trim(), txType[0], a);
                        closeModalView(holder[0]); showToast("Lançamento adicionado");
                    } else if ("cc".equals(tab[0])) {
                        if (findById("creditCards", ccCard[0]) == null) { showToast("Crie um cartão primeiro", "cancel"); return; }
                        String d = ccDesc.getText().toString().trim();
                        double a = parseAmount(ccAmt.getText().toString());
                        int inst = 1;
                        try { inst = Math.max(1, Integer.parseInt(ccInst.getText().toString().trim())); } catch (Exception ignored) {}
                        if (d.isEmpty() || a <= 0) { showToast("Preencha descrição e valor", "cancel"); return; }
                        JSONObject p = new JSONObject();
                        p.put("id", nextId()); p.put("cardId", ccCard[0]); p.put("desc", d);
                        p.put("category", ccCat.getText().toString().trim().isEmpty() ? "Compras" : ccCat.getText().toString().trim());
                        p.put("totalAmount", a); p.put("installments", inst); p.put("startMonth", ccMonth[0]);
                        p.put("paidInstallments", 0); p.put("date", todayISO()); p.put("settled", false);
                        arr("creditPurchases").put(p);
                        saveState(); closeModalView(holder[0]); renderCurrentPage(); showToast("Compra adicionada");
                    } else if ("sub".equals(tab[0])) {
                        String d = subDesc.getText().toString().trim();
                        double a = parseAmount(subAmt.getText().toString());
                        if (d.isEmpty() || a <= 0) { showToast("Preencha nome e valor", "cancel"); return; }
                        JSONObject s = new JSONObject();
                        s.put("id", nextId()); s.put("desc", d);
                        s.put("category", subCat.getText().toString().trim().isEmpty() ? "Assinaturas" : subCat.getText().toString().trim());
                        s.put("amount", a); s.put("dueDay", subDay[0]); s.put("paymentMethod", subPay[0]);
                        s.put("active", true); s.put("lastLaunchedMonth", "");
                        arr("subscriptions").put(s);
                        saveState(); closeModalView(holder[0]); rebuildSidebarContent(); renderCurrentPage(); showToast("Mensalidade adicionada");
                    } else {
                        String n = cardName.getText().toString().trim();
                        if (n.isEmpty()) { showToast("Informe o nome do cartão", "cancel"); return; }
                        String al = cardAlias.getText().toString().trim();
                        if (al.length() > 24) al = al.substring(0, 24);
                        cardDesign.put("alias", al);
                        JSONObject c = new JSONObject();
                        int nid = nextId();
                        c.put("id", nid);
                        c.put("name", n);
                        c.put("color", cardDesign.optString("bg", "#820AD1"));
                        c.put("dueDay", cardDue[0]);
                        c.put("cycleMonth", currentYM());
                        c.put("design", copyCardDesign(cardDesign));
                        arr("creditCards").put(c); selectedCardId = nid;
                        saveState(); closeModalView(holder[0]); rebuildSidebarContent(); renderCurrentPage(); showToast("Cartão criado");
                    }
                } catch (JSONException ignored) {}
            }
        }));
        holder[0] = showModal("Novo Registro", "Lançamento, compra, mensalidade ou cartão", body, footer);
    }

    private void showWelcomeModal() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        String[][] items = {
            {"chart", "Visão Geral & Gráficos", "KPIs em tempo real, gráfico Donut e Fluxo Mensal interativos."},
            {"card", "Cartão de Crédito", "Ciclos independentes, parcelamentos, projeção de 8 meses e lançamento de fatura."},
            {"repeat", "Mensalidades", "Controle assinaturas por vencimento e lance no cartão ou nas despesas."},
            {"sparkles", "Similares & Retrospectiva (Beta)", "Mescle descrições parecidas e gere resumos animados em PNG ou PDF."},
            {"shield", "Backup em Nuvem & JSON v3", "Backup automático Android e importação/exportação com Mesclar ou Substituir em Configurações."},
            {"palette", "Tema Monokai Pro", "Automático, Claro ou Escuro com interface 100% personalizada e offline."}
        };
        int[] wColors = {pal.primary, pal.purple, pal.warning, pal.cyan, pal.income, pal.expense};
        int[] wBgs = {pal.primarySoft, pal.purpleBg, pal.warningBg, pal.cyanBg, pal.incomeBg, pal.expenseBg};
        for (int i = 0; i < items.length; i++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(11), dp(10), dp(11), dp(10));
            row.setBackground(roundRect(pal.surfaceAlt, dp(10), pal.border, dp(1)));
            FrameLayout icoBox = new FrameLayout(this);
            icoBox.setBackground(roundRect(wBgs[i], dp(9), Color.TRANSPARENT, 0));
            FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(dp(18), dp(18));
            ilp.gravity = Gravity.CENTER;
            icoBox.addView(new SvgIconView(this, items[i][0], wColors[i], 2.1f), ilp);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(34), dp(34));
            blp.rightMargin = dp(10);
            row.addView(icoBox, blp);
            LinearLayout txt = new LinearLayout(this);
            txt.setOrientation(LinearLayout.VERTICAL);
            txt.addView(makeTitle(items[i][1], 13));
            txt.addView(makeSub(items[i][2]));
            row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = dp(7);
            body.addView(row, rlp);
        }
        final FrameLayout[] holder = new FrameLayout[1];
        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.END);
        footer.addView(makeButton("Começar a usar", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.edit().putBoolean(KEY_WELCOME_SEEN, true).apply();
                welcomeModalOpen = false;
                closeModalView(holder[0]);
                handler.postDelayed(new Runnable() { @Override public void run() { promptDueInvoicesSequentially(); } }, 220);
            }
        }));
        holder[0] = showModal("Bem-vindo ao Finanças v" + APP_VERSION, "Controle financeiro offline em Java puro", body, footer);
    }

    // =====================================================
    // PÁGINA 4: LIXEIRA
    // =====================================================
    private void moveToTrash(String kind, String label, double amount, JSONObject data, JSONArray linkedPurchases, JSONArray linkedSubs) {
        try {
            JSONObject item = new JSONObject();
            item.put("id", nextId());
            item.put("kind", kind);
            item.put("label", label);
            item.put("amount", amount);
            item.put("deletedAt", todayISO());
            item.put("data", data);
            if (linkedPurchases != null) item.put("linkedPurchases", linkedPurchases);
            if (linkedSubs != null) item.put("linkedSubIds", linkedSubs);
            JSONArray next = new JSONArray();
            next.put(item);
            JSONArray old = arr("trash");
            for (int i = 0; i < old.length(); i++) next.put(old.opt(i));
            state.put("trash", next);
        } catch (JSONException ignored) {}
    }

    private void restoreTrashItem(JSONObject it) {
        String kind = it.optString("kind");
        JSONObject data = it.optJSONObject("data");
        if (data == null) return;
        try {
            if ("tx".equals(kind)) {
                JSONArray next = new JSONArray();
                next.put(data);
                JSONArray old = arr("transactions");
                for (int i = 0; i < old.length(); i++) next.put(old.opt(i));
                state.put("transactions", next);
            } else if ("cc".equals(kind)) {
                arr("creditPurchases").put(data);
            } else if ("sub".equals(kind)) {
                arr("subscriptions").put(data);
            } else if ("card".equals(kind)) {
                arr("creditCards").put(data);
                JSONArray lp = it.optJSONArray("linkedPurchases");
                if (lp != null) for (int i = 0; i < lp.length(); i++) arr("creditPurchases").put(lp.opt(i));
                JSONArray ls = it.optJSONArray("linkedSubIds");
                if (ls != null) for (int i = 0; i < ls.length(); i++) {
                    JSONObject lk = ls.optJSONObject(i);
                    JSONObject s = findById("subscriptions", lk.optInt("id"));
                    if (s != null) s.put("paymentMethod", lk.optString("prev"));
                }
            }
            removeById("trash", it.optInt("id"));
        } catch (JSONException ignored) {}
    }

    private void renderTrashPage() {
        LinearLayout card = makeCard();
        LinearLayout hdr = new LinearLayout(this);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.addView(makeTitle("Lixeira", 14.5f), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView rAll = makeStyledButton("Restaurar Tudo", pal.incomeBg, pal.income, pal.income, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (arr("trash").length() == 0) return;
                runUiWithLoading("Restaurando itens...", new Runnable() {
                    @Override public void run() {
                        JSONArray t = arr("trash");
                        List<JSONObject> copy = new ArrayList<>();
                        for (int i = 0; i < t.length(); i++) copy.add(t.optJSONObject(i));
                        for (JSONObject it : copy) restoreTrashItem(it);
                        saveState(); rebuildSidebarContent(); renderCurrentPage(); showToast("Tudo restaurado");
                    }
                });
            }
        });
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.rightMargin = dp(6);
        hdr.addView(rAll, rlp);
        hdr.addView(makeStyledButton("Esvaziar", pal.expenseBg, pal.expense, pal.expense, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (arr("trash").length() == 0) return;
                showConfirm("Esvaziar lixeira?", "Todos os itens serão apagados permanentemente.", "Esvaziar", true, new VoidCb() {
                    @Override public void run() {
                        runUiWithLoading("Esvaziando lixeira...", new Runnable() {
                            @Override public void run() {
                                try { state.put("trash", new JSONArray()); } catch (JSONException ignored) {}
                                saveState(); rebuildSidebarContent(); renderCurrentPage(); showToast("Lixeira esvaziada", "cancel");
                            }
                        });
                    }
                });
            }
        }));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = dp(10);
        card.addView(hdr, hlp);

        JSONArray t = arr("trash");
        if (t.length() == 0) {
            card.addView(makeSub("A lixeira está vazia."));
        } else {
            for (int i = 0; i < t.length(); i++) {
                final JSONObject it = t.optJSONObject(i);
                String k = it.optString("kind");
                String kl = "tx".equals(k) ? "Lançamento" : ("cc".equals(k) ? "Compra" : ("sub".equals(k) ? "Mensalidade" : "Cartão"));
                LinearLayout row = makeListItem(it.optString("label"), kl + (it.optDouble("amount") > 0 ? " · " + fmtMoney(it.optDouble("amount")) : ""), null, pal.text, null);
                TextView rb = makeStyledButton("Restaurar", pal.incomeBg, pal.income, pal.income, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        restoreTrashItem(it); saveState(); rebuildSidebarContent(); renderCurrentPage(); showToast("Item restaurado");
                    }
                });
                rb.setTextSize(11); rb.setPadding(dp(8), dp(5), dp(8), dp(5));
                LinearLayout.LayoutParams rblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rblp.rightMargin = dp(5);
                row.addView(rb, rblp);
                TextView db = makeStyledButton("Apagar", pal.expenseBg, pal.expense, pal.expense, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        showConfirm("Apagar permanentemente?", "Excluir \"" + it.optString("label") + "\"?", "Apagar", true, new VoidCb() {
                            @Override public void run() {
                                removeById("trash", it.optInt("id")); saveState(); rebuildSidebarContent(); renderCurrentPage(); showToast("Apagado", "cancel");
                            }
                        });
                    }
                });
                db.setTextSize(11); db.setPadding(dp(8), dp(5), dp(8), dp(5));
                row.addView(db);
                card.addView(row);
            }
        }
        contentContainer.addView(card);
    }

    // =====================================================
    // PÁGINA 5: CHANGELOG MARKDOWN VIEWER
    // =====================================================
    private void renderChangelogPage() {
        LinearLayout card = makeCard();
        LinearLayout hdr = new LinearLayout(this);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.addView(makeTitle("CHANGELOG.md", 15), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hdr.addView(makeBadge("v" + APP_VERSION, pal.purpleBg, pal.purple));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = dp(10);
        card.addView(hdr, hlp);

        String[] lines = CHANGELOG_MD.split("\n");
        for (String ln : lines) {
            if (ln.startsWith("# ")) {
                TextView tv = makeTitle(ln.substring(2), 18);
                tv.setPadding(0, dp(2), 0, dp(8));
                card.addView(tv);
            } else if (ln.startsWith("## ")) {
                TextView tv = new TextView(this);
                tv.setText(formatInlineCode(ln.substring(3)));
                tv.setTextColor(pal.primary);
                tv.setTextSize(13.5f);
                tv.setTypeface(Typeface.DEFAULT_BOLD);
                tv.setPadding(dp(10), dp(7), dp(10), dp(7));
                tv.setBackground(roundRect(pal.primarySoft, dp(8), pal.primary, dp(1)));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.topMargin = dp(6); lp.bottomMargin = dp(8);
                card.addView(tv, lp);
            } else if (ln.startsWith("  - ")) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.TOP);
                row.setPadding(dp(20), dp(2), 0, dp(2));
                SvgIconView dot = new SvgIconView(this, "subbullet", pal.textMuted, 2.0f);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(12), dp(12));
                dlp.topMargin = dp(3); dlp.rightMargin = dp(7);
                row.addView(dot, dlp);
                TextView tv = new TextView(this);
                tv.setText(formatInlineCode(ln.substring(4)));
                tv.setTextColor(pal.textMuted);
                tv.setTextSize(12);
                row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                card.addView(row);
            } else if (ln.startsWith("- ")) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.TOP);
                row.setPadding(dp(4), dp(5), 0, dp(2));
                SvgIconView dot = new SvgIconView(this, "bullet", pal.primary, 2.0f);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(12), dp(12));
                dlp.topMargin = dp(4); dlp.rightMargin = dp(7);
                row.addView(dot, dlp);
                TextView tv = new TextView(this);
                tv.setText(formatInlineCode(ln.substring(2)));
                tv.setTextColor(pal.textSoft);
                tv.setTextSize(12.8f);
                tv.setTypeface(Typeface.DEFAULT_BOLD);
                row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                card.addView(row);
            }
        }
        contentContainer.addView(card);
    }

    private CharSequence formatInlineCode(String s) {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        int i = 0;
        while (i < s.length()) {
            int start = s.indexOf('`', i);
            if (start < 0) { sb.append(s.substring(i)); break; }
            int end = s.indexOf('`', start + 1);
            if (end < 0) { sb.append(s.substring(i)); break; }
            sb.append(s.substring(i, start));
            int cs = sb.length();
            sb.append(s.substring(start + 1, end));
            int ce = sb.length();
            sb.setSpan(new BackgroundColorSpan(pal.fieldBg), cs, ce, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new ForegroundColorSpan(pal.cyan), cs, ce, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new TypefaceSpan("monospace"), cs, ce, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            i = end + 1;
        }
        return sb;
    }

    // =====================================================
    // PÁGINA 6: CONFIGURAÇÕES (JSON v3 EXCLUSIVO AQUI)
    // =====================================================
    private void renderSettingsPage() {
        // Aparência
        LinearLayout appCard = makeCard();
        appCard.addView(makeTitle("Aparência & Exibição", 14.5f));
        appCard.addView(makeSub("Tema Monokai Pro e densidade visual"));
        final String curTheme = getPrefsObj().optString("themeMode", "auto");
        String themeLbl = "light".equals(curTheme) ? "Claro" : ("dark".equals(curTheme) ? "Escuro" : "Automático");
        appCard.addView(spacer(10));
        appCard.addView(makeSettingRow("Tema", "Automático, claro ou escuro", makeSelectBtn(themeLbl, new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPicker("Tema Monokai Pro", new String[]{"auto", "light", "dark"}, new String[]{"Automático", "Claro", "Escuro"}, curTheme, new StrCb() {
                    @Override public void on(String val) {
                        try { getPrefsObj().put("themeMode", val); } catch (JSONException ignored) {}
                        saveState(); applyPalette(); updateSystemBarAppearance(); refreshShellColors(); renderCurrentPage();
                        showToast("Tema atualizado");
                    }
                }, v);
            }
        })));
        final String curView = viewMode();
        String viewLbl = "minima".equals(curView) ? "Mínima" : "Padrão";
        appCard.addView(makeSettingRow("Visualização", "Mínima ou Padrão", makeSelectBtn(viewLbl, new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPicker("Visualização", new String[]{"minima", "simples"}, new String[]{"Mínima", "Padrão"}, curView, new StrCb() {
                    @Override public void on(String val) {
                        try { getPrefsObj().put("viewMode", val); } catch (JSONException ignored) {}
                        saveState(); renderCurrentPage(); showToast("Visualização alterada");
                    }
                }, v);
            }
        })));
        appCard.addView(makeSettingRow("Moeda", "Símbolo monetário", makeSelectBtn(currency(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPicker("Moeda", CURRENCY_KEYS, CURRENCY_LABELS, currency(), new StrCb() {
                    @Override public void on(String val) {
                        try { getPrefsObj().put("currency", val); } catch (JSONException ignored) {}
                        saveState(); renderCurrentPage(); showToast("Moeda: " + val);
                    }
                }, v);
            }
        })));
        contentContainer.addView(appCard);

        // Módulos & Beta
        LinearLayout modCard = makeCard();
        modCard.addView(makeTitle("Módulos & Recursos Beta", 14.5f));
        modCard.addView(spacer(8));
        modCard.addView(makeToggleRow("Cartão de Crédito", "Exibir módulo no menu", getModulesObj().optBoolean("credit", true), new BoolCb() {
            @Override public void on(boolean v) { try { getModulesObj().put("credit", v); } catch (JSONException ignored) {} saveState(); rebuildSidebarContent(); }
        }));
        modCard.addView(makeToggleRow("Mensalidades", "Exibir módulo no menu", getModulesObj().optBoolean("subscriptions", true), new BoolCb() {
            @Override public void on(boolean v) { try { getModulesObj().put("subscriptions", v); } catch (JSONException ignored) {} saveState(); rebuildSidebarContent(); }
        }));
        modCard.addView(makeToggleRow("Agrupar Lançamentos (BETA)", "Agrupa registros com mesma descrição", groupBeta(), new BoolCb() {
            @Override public void on(boolean v) { try { getPrefsObj().put("groupTransactionsBeta", v); } catch (JSONException ignored) {} saveState(); }
        }));
        contentContainer.addView(modCard);

        // Notificações & Lembretes
        final JSONObject np = getNotifPrefsObj();
        final boolean notifMaster = np.optBoolean("enabled", true);
        final boolean invOn = np.optBoolean("invoiceEnabled", true);
        final boolean subOn = np.optBoolean("subEnabled", true);
        final boolean monOn = np.optBoolean("monthSummaryEnabled", true);
        final String invTime = np.optString("invoiceTime", "07:00");
        final String subTime = np.optString("subTime", "09:00");
        final String monTime = np.optString("monthSummaryTime", "20:00");

        LinearLayout notifCard = makeCard();
        LinearLayout notifHdr = new LinearLayout(this);
        notifHdr.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout notifTitleBox = new LinearLayout(this);
        notifTitleBox.setOrientation(LinearLayout.VERTICAL);
        notifTitleBox.addView(makeTitle("Notificações & Lembretes", 14.5f));
        notifTitleBox.addView(makeSub("Alertas programáveis e horário preferido"));
        notifHdr.addView(notifTitleBox, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        boolean permOk = hasPostNotifPermissionStatic(this);
        notifHdr.addView(makeBadge(permOk ? "Permitido" : "Sem permissão", permOk ? pal.incomeBg : pal.warningBg, permOk ? pal.income : pal.warning));
        notifCard.addView(notifHdr);
        notifCard.addView(spacer(10));

        notifCard.addView(makeToggleRow("Ativar Notificações", "Agenda alarmes nativos e avisos internos", notifMaster, new BoolCb() {
            @Override public void on(boolean v) {
                try { getNotifPrefsObj().put("enabled", v); } catch (JSONException ignored) {}
                saveState(); scheduleAllReminders(Financas.this, state); renderCurrentPage();
            }
        }));
        notifCard.addView(makeNotifRuleRow("Faturas de Cartão", "1 dia antes e confirmação ao abrir no vencimento", invOn, invTime, notifMaster && invOn, new BoolCb() {
            @Override public void on(boolean v) {
                try { getNotifPrefsObj().put("invoiceEnabled", v); } catch (JSONException ignored) {}
                saveState(); scheduleAllReminders(Financas.this, state); renderCurrentPage();
            }
        }, new View.OnClickListener() {
            @Override public void onClick(View v) {
                showTimePickerModal("Horário de Faturas", invTime, new StrCb() {
                    @Override public void on(String hhmm) {
                        try { getNotifPrefsObj().put("invoiceTime", hhmm); } catch (JSONException ignored) {}
                        saveState(); scheduleAllReminders(Financas.this, state); checkScheduledNotificationsInApp(); renderCurrentPage();
                        showToast("Faturas às " + hhmm);
                    }
                });
            }
        }));
        notifCard.addView(makeNotifRuleRow("Mensalidades", "1 dia antes da cobrança de assinaturas ativas", subOn, subTime, notifMaster && subOn, new BoolCb() {
            @Override public void on(boolean v) {
                try { getNotifPrefsObj().put("subEnabled", v); } catch (JSONException ignored) {}
                saveState(); scheduleAllReminders(Financas.this, state); renderCurrentPage();
            }
        }, new View.OnClickListener() {
            @Override public void onClick(View v) {
                showTimePickerModal("Horário de Mensalidades", subTime, new StrCb() {
                    @Override public void on(String hhmm) {
                        try { getNotifPrefsObj().put("subTime", hhmm); } catch (JSONException ignored) {}
                        saveState(); scheduleAllReminders(Financas.this, state); checkScheduledNotificationsInApp(); renderCurrentPage();
                        showToast("Mensalidades às " + hhmm);
                    }
                });
            }
        }));
        notifCard.addView(makeNotifRuleRow("Resumo do Fim do Mês", "Receitas, despesas e saldo no último dia do mês", monOn, monTime, notifMaster && monOn, new BoolCb() {
            @Override public void on(boolean v) {
                try { getNotifPrefsObj().put("monthSummaryEnabled", v); } catch (JSONException ignored) {}
                saveState(); scheduleAllReminders(Financas.this, state); renderCurrentPage();
            }
        }, new View.OnClickListener() {
            @Override public void onClick(View v) {
                showTimePickerModal("Horário do Resumo Mensal", monTime, new StrCb() {
                    @Override public void on(String hhmm) {
                        try { getNotifPrefsObj().put("monthSummaryTime", hhmm); } catch (JSONException ignored) {}
                        saveState(); scheduleAllReminders(Financas.this, state); checkScheduledNotificationsInApp(); renderCurrentPage();
                        showToast("Resumo mensal às " + hhmm);
                    }
                });
            }
        }));

        LinearLayout notifBtns = new LinearLayout(this);
        if (Build.VERSION.SDK_INT >= 33 && !permOk) {
            TextView permBtn = makeButton("Ativar Permissão", true, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_POST_NOTIF);
                }
            });
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            plp.rightMargin = dp(6);
            notifBtns.addView(permBtn, plp);
        }
        notifBtns.addView(makeButton("Testar notificação", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                String ym = currentYM();
                double[] sum = calcMonthSummaryStatic(state, ym);
                String title = "Finanças — Teste de lembrete";
                String body = "Saldo atual de " + formatYM(ym) + ": " + fmtMoney(sum[2]);
                boolean posted = postSystemNotificationStatic(Financas.this, 9999, title, body);
                showToast(title + ": " + body, posted ? "success" : "info");
            }
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        notifCard.addView(spacer(4));
        notifCard.addView(notifBtns);
        contentContainer.addView(notifCard);

        // Portabilidade JSON v3 (SOMENTE EM CONFIGURAÇÕES) + SAF sem permissão de armazenamento
        LinearLayout jsonCard = makeCard();
        jsonCard.addView(makeTitle("Portabilidade JSON (v3)", 14.5f));
        jsonCard.addView(makeSub("Exportar, copiar e importar (Mesclar ou Substituir) via SAF"));
        jsonCard.addView(spacer(10));
        LinearLayout jr1 = new LinearLayout(this);
        TextView bExp = makeButton("Exportar .json", true, new View.OnClickListener() {
            @Override public void onClick(View v) { startCreateDocument("application/json", "financas-backup-" + todayISO() + ".json", REQ_EXPORT_JSON); }
        });
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = dp(6);
        jr1.addView(bExp, lp1);
        jr1.addView(makeButton("Copiar JSON", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String[] jsonOut = {null};
                runWithLoading("Preparando JSON para cópia...", new Runnable() {
                    @Override public void run() { jsonOut[0] = state.toString(); }
                }, new Runnable() {
                    @Override public void run() {
                        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        if (cm != null && jsonOut[0] != null) {
                            cm.setPrimaryClip(ClipData.newPlainText("Finanças JSON v3", jsonOut[0]));
                            showToast("JSON v3 copiado");
                        }
                    }
                });
            }
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        jsonCard.addView(jr1);
        jsonCard.addView(spacer(7));
        LinearLayout jr2 = new LinearLayout(this);
        TextView bImp = makeButton("Importar .json", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/plain"});
                startActivityForResult(intent, REQ_IMPORT_JSON);
            }
        });
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp2.rightMargin = dp(6);
        jr2.addView(bImp, lp2);
        jr2.addView(makeButton("Colar JSON", false, new View.OnClickListener() {
            @Override public void onClick(View v) { showPasteJsonModal(); }
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        jsonCard.addView(jr2);
        contentContainer.addView(jsonCard);

        // Relatórios
        LinearLayout repCard = makeCard();
        repCard.addView(makeTitle("Relatórios", 14.5f));
        repCard.addView(makeSub("Exporte seus lançamentos e módulos em PDF ou CSV"));
        repCard.addView(spacer(10));
        LinearLayout csvRow = new LinearLayout(this);
        csvRow.setGravity(Gravity.CENTER_VERTICAL);
        final TextView csvBtn = makeSelectBtn(csvScopeLabel(csvScope), null);
        csvBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPicker("Escopo do CSV", new String[]{"all", "filtered", "credit", "subscriptions"},
                    new String[]{"Todos os Lançamentos", "Lançamentos Filtrados", "Compras no Cartão", "Mensalidades"}, csvScope, new StrCb() {
                        @Override public void on(String val) { csvScope = val; csvBtn.setText(csvScopeLabel(val)); }
                    }, v);
            }
        });
        LinearLayout.LayoutParams csvlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        csvlp.rightMargin = dp(6);
        csvRow.addView(csvBtn, csvlp);
        csvRow.addView(makeButton("CSV", false, new View.OnClickListener() {
            @Override public void onClick(View v) { startCreateDocument("text/csv", "financas-" + csvScope + "-" + todayISO() + ".csv", REQ_EXPORT_CSV); }
        }));
        repCard.addView(csvRow);
        repCard.addView(spacer(8));
        repCard.addView(makeButton("Exportar PDF", true, new View.OnClickListener() {
            @Override public void onClick(View v) { showPdfExportModal(); }
        }), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        contentContainer.addView(repCard);

        // Ferramentas & Análises
        LinearLayout toolsCard = makeCard();
        toolsCard.addView(makeTitle("Ferramentas & Análises", 14.5f));
        toolsCard.addView(makeSub("Recursos visuais e organização de lançamentos"));
        toolsCard.addView(spacer(10));
        LinearLayout toolsRow = new LinearLayout(this);
        TextView simB = makeButton("Similares (BETA)", false, new View.OnClickListener() {
            @Override public void onClick(View v) { openSimilarPage(); }
        });
        LinearLayout.LayoutParams tlp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp1.rightMargin = dp(6);
        toolsRow.addView(simB, tlp1);
        toolsRow.addView(makeButton("Retrospectiva (BETA)", false, new View.OnClickListener() {
            @Override public void onClick(View v) { showRetroPickerModal(); }
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        toolsCard.addView(toolsRow);
        contentContainer.addView(toolsCard);

        // Sobre o Aplicativo
        LinearLayout aboutCard = makeCard();
        aboutCard.addView(makeTitle("Sobre o Aplicativo", 14.5f));
        aboutCard.addView(makeSub("Apresentação e histórico de atualizações"));
        aboutCard.addView(spacer(10));
        LinearLayout aboutRow = new LinearLayout(this);
        TextView welB = makeButton("Boas-vindas", false, new View.OnClickListener() {
            @Override public void onClick(View v) { showWelcomeModal(); }
        });
        LinearLayout.LayoutParams alp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        alp1.rightMargin = dp(6);
        aboutRow.addView(welB, alp1);
        aboutRow.addView(makeButton("Changelog (v" + APP_VERSION + ")", false, new View.OnClickListener() {
            @Override public void onClick(View v) { navigate("changelog"); }
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        aboutCard.addView(aboutRow);
        contentContainer.addView(aboutCard);

        // Zona de Perigo
        LinearLayout dangerCard = makeCard(pal.expense);
        TextView dt = makeTitle("Zona de Perigo", 14.5f);
        dt.setTextColor(pal.expense);
        dangerCard.addView(dt);
        dangerCard.addView(spacer(8));
        dangerCard.addView(makeStyledButton("Apagar Todos os Dados", pal.expenseBg, pal.expense, pal.expense, new View.OnClickListener() {
            @Override public void onClick(View v) {
                showConfirm("Apagar tudo?", "Todos os lançamentos, cartões, mensalidades e lixeira serão removidos.", "Apagar Tudo", true, new VoidCb() {
                    @Override public void run() {
                        runUiWithLoading("Apagando todos os dados...", new Runnable() {
                            @Override public void run() {
                                state = makeDefaultState();
                                syncSelectedCard();
                                saveState(); rebuildSidebarContent(); renderCurrentPage();
                                showToast("Dados apagados", "cancel");
                            }
                        });
                    }
                });
            }
        }));
        contentContainer.addView(dangerCard);
    }

    private View spacer(int hDp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(hDp)));
        return v;
    }

    private View wspacer(int wDp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(wDp), 1));
        return v;
    }

    private View makeNotifRuleRow(String title, String sub, boolean initial, String timeHHMM, boolean timeEnabled, final BoolCb onToggle, View.OnClickListener onTimeClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        row.setBackground(roundRect(pal.surfaceAlt, dp(10), pal.border, dp(1)));

        final CustomCheckView chk = new CustomCheckView(this, initial);
        final boolean[] val = {initial};
        LinearLayout mainClick = new LinearLayout(this);
        mainClick.setOrientation(LinearLayout.HORIZONTAL);
        mainClick.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(22), dp(22));
        clp.rightMargin = dp(10);
        mainClick.addView(chk, clp);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(pal.text);
        t.setTextSize(13);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        info.addView(t);
        if (sub != null && !sub.isEmpty()) {
            TextView s = new TextView(this);
            s.setText(sub);
            s.setTextColor(pal.textMuted);
            s.setTextSize(11);
            info.addView(s);
        }
        mainClick.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        attachPressAnim(mainClick);
        mainClick.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                val[0] = !val[0];
                chk.setChecked(val[0]);
                onToggle.on(val[0]);
            }
        });
        row.addView(mainClick, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout timeBtn = makeIconLabelBtn("clock", timeHHMM, false, false, timeEnabled ? onTimeClick : null);
        timeBtn.setAlpha(timeEnabled ? 1f : 0.45f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = dp(8);
        row.addView(timeBtn, tlp);

        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = dp(8);
        row.setLayoutParams(rlp);
        return row;
    }

    private View makeSettingRow(String title, String sub, View control) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title); t.setTextColor(pal.text); t.setTextSize(13.5f); t.setTypeface(Typeface.DEFAULT_BOLD);
        info.addView(t);
        info.addView(makeSub(sub));
        row.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(control, new LinearLayout.LayoutParams(dp(145), ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        row.setLayoutParams(lp);
        return row;
    }

    private String csvScopeLabel(String sc) {
        if ("filtered".equals(sc)) return "Filtrados";
        if ("credit".equals(sc)) return "Cartão";
        if ("subscriptions".equals(sc)) return "Mensalidades";
        return "Todos os Lanç.";
    }

    private void showPasteJsonModal() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final EditText et = makeInput("{\"app\":\"Finanças\",\"version\":3,...}", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        et.setMinLines(7);
        et.setGravity(Gravity.TOP | Gravity.START);
        body.addView(makeFieldGroup("Cole o conteúdo JSON v3", et));
        final FrameLayout[] holder = new FrameLayout[1];
        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.END);
        footer.addView(makeButton("Continuar", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                String txt = et.getText().toString().trim();
                if (txt.isEmpty()) { showToast("Cole o JSON primeiro", "cancel"); return; }
                closeModalView(holder[0]);
                promptImportJsonMode(txt);
            }
        }));
        holder[0] = showModal("Colar Backup JSON", null, body, footer);
    }

    private void promptImportJsonMode(final String rawText) {
        final JSONObject[] parsedOut = {null};
        final boolean[] failed = {false};
        runWithLoading("Analisando arquivo JSON...", new Runnable() {
            @Override public void run() {
                try {
                    parsedOut[0] = normalizeState(new JSONObject(rawText));
                } catch (Exception e) {
                    failed[0] = true;
                }
            }
        }, new Runnable() {
            @Override public void run() {
                if (failed[0] || parsedOut[0] == null) {
                    showToast("JSON inválido", "cancel");
                    return;
                }
                final JSONObject incoming = parsedOut[0];
                String summary = "Encontrados " + incoming.optJSONArray("transactions").length() + " lançamentos, "
                    + incoming.optJSONArray("creditCards").length() + " cartões, "
                    + incoming.optJSONArray("creditPurchases").length() + " compras e "
                    + incoming.optJSONArray("subscriptions").length() + " mensalidades.";
                LinearLayout body = new LinearLayout(Financas.this);
                body.setOrientation(LinearLayout.VERTICAL);
                TextView tv = makeSub(summary);
                tv.setTextColor(pal.textSoft);
                tv.setPadding(0, 0, 0, dp(10));
                body.addView(tv);
                final FrameLayout[] holder = new FrameLayout[1];
                body.addView(makeListItem("Mesclar com dados atuais", "Adiciona novos registros sem apagar os existentes", "Seguro", pal.income, new View.OnClickListener() {
                    @Override public void onClick(View v) { closeModalView(holder[0]); applyImportMerge(incoming); }
                }));
                body.addView(makeListItem("Substituir tudo", "Remove dados atuais e carrega o backup", "Total", pal.expense, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        closeModalView(holder[0]);
                        runUiWithLoading("Substituindo todos os dados...", new Runnable() {
                            @Override public void run() {
                                state = incoming;
                                syncSelectedCard();
                                saveState(); applyPalette(); updateSystemBarAppearance(); refreshShellColors(); renderCurrentPage();
                                showToast("Backup substituído");
                            }
                        });
                    }
                }));
                holder[0] = showModal("Como deseja importar?", null, body, null);
            }
        });
    }

    private void applyImportMerge(final JSONObject incoming) {
        runUiWithLoading("Mesclando backup JSON...", new Runnable() {
            @Override public void run() {
                try {
                    Map<String, Integer> cardByName = new HashMap<>();
                    Map<Integer, Integer> idRemap = new HashMap<>();
                    JSONArray curCards = arr("creditCards");
                    for (int i = 0; i < curCards.length(); i++) {
                        JSONObject c = curCards.optJSONObject(i);
                        cardByName.put(normText(c.optString("name")), c.optInt("id"));
                    }
                    JSONArray inCards = incoming.optJSONArray("creditCards");
                    if (inCards != null) for (int i = 0; i < inCards.length(); i++) {
                        JSONObject c = inCards.optJSONObject(i);
                        String k = normText(c.optString("name"));
                        if (cardByName.containsKey(k)) {
                            idRemap.put(c.optInt("id"), cardByName.get(k));
                        } else {
                            int nid = nextId();
                            idRemap.put(c.optInt("id"), nid);
                            cardByName.put(k, nid);
                            c.put("id", nid);
                            curCards.put(c);
                        }
                    }
                    Set<String> txSigs = new HashSet<>();
                    JSONArray curTx = arr("transactions");
                    for (int i = 0; i < curTx.length(); i++) {
                        JSONObject t = curTx.optJSONObject(i);
                        txSigs.add(t.optString("date") + "|" + normText(t.optString("desc")) + "|" + t.optString("type") + "|" + String.format(Locale.US, "%.2f", t.optDouble("amount")));
                    }
                    int addedTx = 0;
                    JSONArray inTx = incoming.optJSONArray("transactions");
                    if (inTx != null) for (int i = 0; i < inTx.length(); i++) {
                        JSONObject t = inTx.optJSONObject(i);
                        String sig = t.optString("date") + "|" + normText(t.optString("desc")) + "|" + t.optString("type") + "|" + String.format(Locale.US, "%.2f", t.optDouble("amount"));
                        if (!txSigs.contains(sig)) {
                            txSigs.add(sig);
                            t.put("id", nextId());
                            curTx.put(t);
                            addedTx++;
                        }
                    }
                    Set<String> cpSigs = new HashSet<>();
                    JSONArray curCp = arr("creditPurchases");
                    for (int i = 0; i < curCp.length(); i++) {
                        JSONObject p = curCp.optJSONObject(i);
                        cpSigs.add(p.optInt("cardId") + "|" + normText(p.optString("desc")) + "|" + p.optString("startMonth") + "|" + String.format(Locale.US, "%.2f", p.optDouble("totalAmount")) + "|" + p.optInt("installments"));
                    }
                    int addedCp = 0;
                    JSONArray inCp = incoming.optJSONArray("creditPurchases");
                    if (inCp != null) for (int i = 0; i < inCp.length(); i++) {
                        JSONObject p = inCp.optJSONObject(i);
                        int mc = idRemap.containsKey(p.optInt("cardId")) ? idRemap.get(p.optInt("cardId")) : (curCards.length() > 0 ? curCards.optJSONObject(0).optInt("id") : 0);
                        String sig = mc + "|" + normText(p.optString("desc")) + "|" + p.optString("startMonth") + "|" + String.format(Locale.US, "%.2f", p.optDouble("totalAmount")) + "|" + p.optInt("installments");
                        if (!cpSigs.contains(sig)) {
                            cpSigs.add(sig);
                            p.put("id", nextId()); p.put("cardId", mc);
                            curCp.put(p); addedCp++;
                        }
                    }
                    Set<String> subSigs = new HashSet<>();
                    JSONArray curSubs = arr("subscriptions");
                    for (int i = 0; i < curSubs.length(); i++) {
                        JSONObject s = curSubs.optJSONObject(i);
                        subSigs.add(normText(s.optString("desc")) + "|" + s.optInt("dueDay") + "|" + String.format(Locale.US, "%.2f", s.optDouble("amount")));
                    }
                    int addedSub = 0;
                    JSONArray inSubs = incoming.optJSONArray("subscriptions");
                    if (inSubs != null) for (int i = 0; i < inSubs.length(); i++) {
                        JSONObject s = inSubs.optJSONObject(i);
                        String sig = normText(s.optString("desc")) + "|" + s.optInt("dueDay") + "|" + String.format(Locale.US, "%.2f", s.optDouble("amount"));
                        if (!subSigs.contains(sig)) {
                            subSigs.add(sig);
                            s.put("id", nextId());
                            curSubs.put(s); addedSub++;
                        }
                    }
                    saveState(); rebuildSidebarContent(); renderCurrentPage();
                    showToast("Mesclado: +" + addedTx + " lanç., +" + addedCp + " compras, +" + addedSub + " mens.");
                } catch (JSONException ignored) {}
            }
        });
    }

    // =====================================================
    // SIMILARES (BETA) — DAMERAU-LEVENSHTEIN
    // =====================================================
    private int damerau(String a, String b) {
        int m = a.length(), n = b.length();
        if (m == 0) return n;
        if (n == 0) return m;
        int[][] d = new int[m + 1][n + 1];
        for (int i = 0; i <= m; i++) d[i][0] = i;
        for (int j = 0; j <= n; j++) d[0][j] = j;
        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                d[i][j] = Math.min(Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + cost);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) {
                    d[i][j] = Math.min(d[i][j], d[i - 2][j - 2] + cost);
                }
            }
        }
        return d[m][n];
    }

    private boolean areSimilar(String a, String b) {
        String na = normText(a), nb = normText(b);
        if (na.isEmpty() || nb.isEmpty() || na.equals(nb)) return false;
        if (na.replace(" ", "").equals(nb.replace(" ", ""))) return true;
        int maxL = Math.max(na.length(), nb.length());
        if (maxL >= 4 && damerau(na, nb) <= (maxL <= 7 ? 1 : 2)) return true;
        if (maxL >= 6 && (na.contains(nb) || nb.contains(na))) return Math.min(na.length(), nb.length()) / (double) maxL >= 0.72;
        return false;
    }

    static class SimItem { String norm, label; List<Integer> ids = new ArrayList<>(); }
    static class SimGroup { String sig; int totalCount; List<SimItem> items = new ArrayList<>(); }

    private List<SimGroup> detectSimilarGroups(boolean includeIgnored) {
        Map<String, SimItem> uniq = new LinkedHashMap<>();
        JSONArray a = arr("transactions");
        for (int i = 0; i < a.length(); i++) {
            JSONObject t = a.optJSONObject(i);
            if (t == null || "cc_invoice".equals(t.optString("source"))) continue;
            String k = normText(t.optString("desc"));
            SimItem si = uniq.get(k);
            if (si == null) { si = new SimItem(); si.norm = k; si.label = t.optString("desc"); uniq.put(k, si); }
            si.ids.add(t.optInt("id"));
        }
        List<SimItem> list = new ArrayList<>(uniq.values());
        Set<Integer> used = new HashSet<>();
        Set<String> ignored = new HashSet<>();
        JSONArray ig = getPrefsObj().optJSONArray("ignoredSimilarGroups");
        if (ig != null) for (int i = 0; i < ig.length(); i++) ignored.add(ig.optString(i));
        List<SimGroup> groups = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            if (used.contains(i)) continue;
            SimGroup g = new SimGroup();
            g.items.add(list.get(i)); used.add(i);
            for (int j = i + 1; j < list.size(); j++) {
                if (used.contains(j)) continue;
                boolean match = false;
                for (SimItem x : g.items) if (areSimilar(x.label, list.get(j).label)) { match = true; break; }
                if (match) { g.items.add(list.get(j)); used.add(j); }
            }
            if (g.items.size() > 1) {
                Collections.sort(g.items, new Comparator<SimItem>() {
                    @Override public int compare(SimItem x, SimItem y) { return Integer.compare(y.ids.size(), x.ids.size()); }
                });
                List<String> keys = new ArrayList<>();
                int tot = 0;
                for (SimItem it : g.items) { keys.add(it.norm); tot += it.ids.size(); }
                Collections.sort(keys);
                g.sig = TextUtils.join("||", keys);
                g.totalCount = tot;
                if (includeIgnored || !ignored.contains(g.sig)) groups.add(g);
            }
        }
        Collections.sort(groups, new Comparator<SimGroup>() {
            @Override public int compare(SimGroup a1, SimGroup b1) { return Integer.compare(b1.totalCount, a1.totalCount); }
        });
        return groups;
    }

    private SimGroup findSimGroupBySig(String sig) {
        for (SimGroup g : simAllGroups) if (g.sig.equals(sig)) return g;
        return null;
    }

    private String joinSimLabels(SimGroup g) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < g.items.size(); i++) {
            if (i > 0) sb.append(" · ");
            sb.append(g.items.get(i).label);
        }
        return sb.toString();
    }

    private void openSimilarPage() {
        final List<SimGroup> found = new ArrayList<>();
        runWithLoading("Analisando lançamentos similares...", new Runnable() {
            @Override public void run() {
                found.addAll(detectSimilarGroups(true));
            }
        }, new Runnable() {
            @Override public void run() {
                simAllGroups.clear();
                simAllGroups.addAll(found);
                simStage = "select";
                simQueue.clear();
                simStagedIgnored.clear();
                JSONArray ig = getPrefsObj().optJSONArray("ignoredSimilarGroups");
                if (ig != null) for (int i = 0; i < ig.length(); i++) simStagedIgnored.add(ig.optString(i));
                simMultiMode = false;
                simMultiSelected.clear();
                simShowIgnoredInReview = false;
                navigate("similar");
            }
        });
    }

    private void showSimilarNamePickerModal(final SimGroup g) {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        String existing = simQueue.containsKey(g.sig) ? simQueue.get(g.sig) : g.items.get(0).label;
        final String[] chosen = {existing};
        final EditText customEt = makeInput("Nome unificado", existing, InputType.TYPE_CLASS_TEXT);
        final LinearLayout choicesCol = new LinearLayout(this);
        choicesCol.setOrientation(LinearLayout.VERTICAL);

        final Runnable[] repaint = new Runnable[1];
        repaint[0] = new Runnable() {
            @Override public void run() {
                choicesCol.removeAllViews();
                for (final SimItem it : g.items) {
                    boolean sel = chosen[0].equals(it.label);
                    LinearLayout row = new LinearLayout(Financas.this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(12), dp(10), dp(12), dp(10));
                    row.setBackground(roundRect(sel ? pal.primarySoft : pal.surfaceAlt, dp(9), sel ? pal.primary : pal.border, dp(1)));
                    TextView tv = new TextView(Financas.this);
                    tv.setText(it.label);
                    tv.setTextColor(sel ? pal.primary : pal.text);
                    tv.setTextSize(13.5f);
                    tv.setTypeface(Typeface.DEFAULT_BOLD);
                    row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    row.addView(makeBadge(it.ids.size() + "x", pal.surface, pal.textMuted));
                    attachPressAnim(row);
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            chosen[0] = it.label;
                            customEt.setText(it.label);
                            repaint[0].run();
                        }
                    });
                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    rlp.bottomMargin = dp(6);
                    choicesCol.addView(row, rlp);
                }
            }
        };
        repaint[0].run();
        body.addView(choicesCol);
        body.addView(spacer(6));
        body.addView(makeFieldGroup("Ou digite um nome personalizado", customEt));

        final FrameLayout[] holder = new FrameLayout[1];
        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.addView(makeButton("Cancelar", false, new View.OnClickListener() {
            @Override public void onClick(View v) { closeModalView(holder[0]); }
        }));
        footer.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        String actionTxt = simQueue.containsKey(g.sig) ? "Atualizar na Fila" : "Adicionar à Fila";
        footer.addView(makeButton(actionTxt, true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                String nName = customEt.getText().toString().trim();
                if (nName.isEmpty()) { showToast("Informe um nome válido", "cancel"); return; }
                simStagedIgnored.remove(g.sig);
                simMultiSelected.remove(g.sig);
                simQueue.put(g.sig, nName);
                closeModalView(holder[0]);
                renderCurrentPage();
                showToast("Adicionado à fila: \"" + nName + "\"");
            }
        }));
        holder[0] = showModal("Escolher Nome Unificado", g.items.size() + " variações · " + g.totalCount + " lançamento(s)", body, footer);
    }

    private void renderSimilarPage() {
        final List<SimGroup> activeGroups = new ArrayList<>();
        final List<SimGroup> ignoredGroups = new ArrayList<>();
        for (SimGroup g : simAllGroups) {
            if (simStagedIgnored.contains(g.sig)) ignoredGroups.add(g);
            else activeGroups.add(g);
        }

        final List<Map.Entry<String, String>> queuedEntries = new ArrayList<>();
        for (Map.Entry<String, String> e : simQueue.entrySet()) {
            if (findSimGroupBySig(e.getKey()) != null) queuedEntries.add(e);
        }

        if ("review".equals(simStage)) {
            int totalAffected = 0;
            for (Map.Entry<String, String> e : queuedEntries) {
                SimGroup g = findSimGroupBySig(e.getKey());
                if (g != null) totalAffected += g.totalCount;
            }

            LinearLayout headCard = makeCard();
            headCard.addView(makeTitle("Revisão das Modificações (BETA)", 15));
            headCard.addView(makeSub("Etapa 2 de 2 · Nenhuma mudança foi aplicada aos seus lançamentos ainda"));
            headCard.addView(spacer(8));

            LinearLayout pills = new LinearLayout(this);
            pills.setOrientation(LinearLayout.HORIZONTAL);
            pills.addView(makeBadge(queuedEntries.size() + " na fila", pal.cyanBg, pal.cyan));
            View sp1 = new View(this);
            sp1.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
            pills.addView(sp1);
            pills.addView(makeBadge(totalAffected + " lançamento(s)", pal.purpleBg, pal.purple));
            View sp2 = new View(this);
            sp2.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
            pills.addView(sp2);
            pills.addView(makeBadge(ignoredGroups.size() + " ignorado(s)", pal.surfaceAlt, pal.textMuted));
            headCard.addView(pills);
            headCard.addView(spacer(10));

            LinearLayout topBtns = new LinearLayout(this);
            topBtns.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams blp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            blp1.rightMargin = dp(6);
            topBtns.addView(makeButton("Voltar", false, new View.OnClickListener() {
                @Override public void onClick(View v) { simStage = "select"; renderCurrentPage(); }
            }), blp1);
            topBtns.addView(makeButton("Continuar", true, new View.OnClickListener() {
                @Override public void onClick(View v) { confirmSimilarFinalCommit(); }
            }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            headCard.addView(topBtns);
            headCard.addView(spacer(10));

            if (queuedEntries.isEmpty()) {
                headCard.addView(makeSub("Nenhuma modificação agendada. Volte para selecionar grupos ou mova um item ignorado abaixo."));
            } else {
                for (Map.Entry<String, String> e : queuedEntries) {
                    final SimGroup g = findSimGroupBySig(e.getKey());
                    if (g == null) continue;
                    String targetName = e.getValue();
                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(LinearLayout.VERTICAL);
                    row.setPadding(dp(12), dp(10), dp(12), dp(10));
                    row.setBackground(roundRect(pal.surfaceAlt, dp(10), pal.border, dp(1)));

                    TextView origTv = new TextView(this);
                    origTv.setText(joinSimLabels(g));
                    origTv.setTextColor(pal.textMuted);
                    origTv.setTextSize(12);
                    row.addView(origTv);

                    LinearLayout midRow = new LinearLayout(this);
                    midRow.setOrientation(LinearLayout.HORIZONTAL);
                    midRow.setGravity(Gravity.CENTER_VERTICAL);
                    LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    mlp.topMargin = dp(6);
                    mlp.bottomMargin = dp(8);
                    midRow.addView(makeBadge(targetName, pal.incomeBg, pal.income));
                    View msp = new View(this);
                    msp.setLayoutParams(new LinearLayout.LayoutParams(dp(8), 1));
                    midRow.addView(msp);
                    TextView cntTv = new TextView(this);
                    cntTv.setText(g.totalCount + " lançamento(s)");
                    cntTv.setTextColor(pal.textMuted);
                    cntTv.setTextSize(11.5f);
                    midRow.addView(cntTv);
                    row.addView(midRow, mlp);

                    LinearLayout actRow = new LinearLayout(this);
                    actRow.setOrientation(LinearLayout.HORIZONTAL);
                    LinearLayout.LayoutParams alp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    alp1.rightMargin = dp(6);
                    actRow.addView(makeButton("Alterar Nome", false, new View.OnClickListener() {
                        @Override public void onClick(View v) { showSimilarNamePickerModal(g); }
                    }), alp1);
                    actRow.addView(makeStyledButton("Remover", pal.expenseBg, pal.expense, pal.expense, new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            simQueue.remove(g.sig);
                            simStagedIgnored.add(g.sig);
                            showToast("Movido para itens ignorados", "info");
                            renderCurrentPage();
                        }
                    }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    row.addView(actRow);

                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    rlp.bottomMargin = dp(8);
                    headCard.addView(row, rlp);
                }
            }
            contentContainer.addView(headCard);

            // Ignored items card (hidden by default)
            LinearLayout igCard = makeCard();
            LinearLayout igHeader = new LinearLayout(this);
            igHeader.setOrientation(LinearLayout.HORIZONTAL);
            igHeader.setGravity(Gravity.CENTER_VERTICAL);
            igHeader.setPadding(dp(10), dp(10), dp(10), dp(10));
            igHeader.setBackground(roundRect(pal.surfaceAlt, dp(10), pal.border, dp(1)));
            TextView igTitle = makeTitle("Itens Ignorados (" + ignoredGroups.size() + ")", 13.5f);
            igHeader.addView(igTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            igHeader.addView(makeBadge(simShowIgnoredInReview ? "Ocultar" : "Mostrar", pal.surface, pal.textSoft));
            attachPressAnim(igHeader);
            igHeader.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    simShowIgnoredInReview = !simShowIgnoredInReview;
                    renderCurrentPage();
                }
            });
            igCard.addView(igHeader);

            if (simShowIgnoredInReview) {
                igCard.addView(spacer(10));
                if (ignoredGroups.isEmpty()) {
                    igCard.addView(makeSub("Nenhum grupo ignorado nesta análise."));
                } else {
                    for (final SimGroup g : ignoredGroups) {
                        LinearLayout row = new LinearLayout(this);
                        row.setOrientation(LinearLayout.VERTICAL);
                        row.setPadding(dp(12), dp(10), dp(12), dp(10));
                        row.setBackground(roundRect(pal.surfaceAlt, dp(10), pal.border, dp(1)));

                        TextView t = new TextView(this);
                        t.setText(joinSimLabels(g));
                        t.setTextColor(pal.text);
                        t.setTextSize(13);
                        t.setTypeface(Typeface.DEFAULT_BOLD);
                        row.addView(t);

                        TextView m = new TextView(this);
                        m.setText(g.items.size() + " variações · " + g.totalCount + " lançamento(s)");
                        m.setTextColor(pal.textMuted);
                        m.setTextSize(11);
                        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        mlp.topMargin = dp(2);
                        mlp.bottomMargin = dp(8);
                        row.addView(m, mlp);

                        row.addView(makeButton("Mover para Modificações", true, new View.OnClickListener() {
                            @Override public void onClick(View v) { showSimilarNamePickerModal(g); }
                        }), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        rlp.bottomMargin = dp(8);
                        igCard.addView(row, rlp);
                    }
                }
            }
            contentContainer.addView(igCard);
            return;
        }

        // Stage 1: Select & Queue
        LinearLayout topCard = makeCard();
        topCard.addView(makeTitle("Lançamentos Similares (BETA)", 15));
        topCard.addView(makeSub("Etapa 1 de 2 · Selecione grupos para unificar na fila ou ignore múltiplos itens"));
        topCard.addView(spacer(8));

        LinearLayout pills = new LinearLayout(this);
        pills.setOrientation(LinearLayout.HORIZONTAL);
        pills.addView(makeBadge(activeGroups.size() + " ativo(s)", pal.purpleBg, pal.purple));
        View psp1 = new View(this);
        psp1.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
        pills.addView(psp1);
        pills.addView(makeBadge(queuedEntries.size() + " na fila", pal.incomeBg, pal.income));
        View psp2 = new View(this);
        psp2.setLayoutParams(new LinearLayout.LayoutParams(dp(6), 1));
        pills.addView(psp2);
        pills.addView(makeBadge(ignoredGroups.size() + " ignorado(s)", pal.surfaceAlt, pal.textMuted));
        topCard.addView(pills);
        topCard.addView(spacer(10));

        LinearLayout toolRow1 = new LinearLayout(this);
        toolRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tlp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp1.rightMargin = dp(6);
        toolRow1.addView(makeButton("Atualizar", false, new View.OnClickListener() {
            @Override public void onClick(View v) { openSimilarPage(); }
        }), tlp1);
        toolRow1.addView(makeButton(simMultiMode ? "Cancelar Seleção" : "Seleção Múltipla", simMultiMode, new View.OnClickListener() {
            @Override public void onClick(View v) {
                simMultiMode = !simMultiMode;
                if (!simMultiMode) simMultiSelected.clear();
                renderCurrentPage();
            }
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        topCard.addView(toolRow1);
        topCard.addView(spacer(8));
        topCard.addView(makeButton("Continuar para Revisão", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                simStage = "review";
                simShowIgnoredInReview = false;
                renderCurrentPage();
            }
        }), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (simMultiMode) {
            topCard.addView(spacer(10));
            LinearLayout multiBar = new LinearLayout(this);
            multiBar.setOrientation(LinearLayout.VERTICAL);
            multiBar.setPadding(dp(10), dp(10), dp(10), dp(10));
            multiBar.setBackground(roundRect(pal.primarySoft, dp(10), pal.primary, dp(1)));
            TextView mInfo = makeTitle(simMultiSelected.size() + " grupo(s) selecionado(s)", 12.5f);
            multiBar.addView(mInfo);
            multiBar.addView(spacer(8));
            LinearLayout mBtns = new LinearLayout(this);
            mBtns.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams mlp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            mlp1.rightMargin = dp(6);
            boolean allSel = !activeGroups.isEmpty() && simMultiSelected.size() == activeGroups.size();
            mBtns.addView(makeButton(allSel ? "Limpar Seleção" : "Selecionar Todos", false, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (simMultiSelected.size() == activeGroups.size()) simMultiSelected.clear();
                    else for (SimGroup ag : activeGroups) simMultiSelected.add(ag.sig);
                    renderCurrentPage();
                }
            }), mlp1);
            mBtns.addView(makeStyledButton("Ignorar (" + simMultiSelected.size() + ")", pal.expenseBg, pal.expense, pal.expense, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    int cnt = simMultiSelected.size();
                    if (cnt == 0) { showToast("Selecione ao menos um grupo", "info"); return; }
                    for (String s : simMultiSelected) {
                        simStagedIgnored.add(s);
                        simQueue.remove(s);
                    }
                    simMultiSelected.clear();
                    simMultiMode = false;
                    showToast(cnt + " grupo(s) ignorado(s)", "info");
                    renderCurrentPage();
                }
            }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            multiBar.addView(mBtns);
            topCard.addView(multiBar);
        }

        topCard.addView(spacer(10));
        if (activeGroups.isEmpty()) {
            topCard.addView(makeSub(simAllGroups.isEmpty()
                ? "Nenhum grupo de lançamentos similares encontrado."
                : "Todos os grupos estão ignorados. Clique em Continuar para revisar."));
        } else {
            for (final SimGroup g : activeGroups) {
                final boolean isQueued = simQueue.containsKey(g.sig);
                final boolean isSel = simMultiSelected.contains(g.sig);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(12), dp(10), dp(12), dp(10));
                int strokeColor = (simMultiMode && isSel) ? pal.primary : pal.border;
                row.setBackground(roundRect(pal.surfaceAlt, dp(10), strokeColor, dp(1)));

                if (simMultiMode) {
                    CustomCheckView chk = new CustomCheckView(this, isSel);
                    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(22), dp(22));
                    clp.rightMargin = dp(10);
                    row.addView(chk, clp);
                }

                LinearLayout info = new LinearLayout(this);
                info.setOrientation(LinearLayout.VERTICAL);
                TextView t = new TextView(this);
                t.setText(joinSimLabels(g));
                t.setTextColor(pal.text);
                t.setTextSize(13.5f);
                t.setTypeface(Typeface.DEFAULT_BOLD);
                t.setSingleLine(true);
                t.setEllipsize(TextUtils.TruncateAt.END);
                info.addView(t);

                String meta = g.items.size() + " variações · " + g.totalCount + " lançamento(s)";
                if (isQueued) meta += " · Na fila: " + simQueue.get(g.sig);
                TextView m = new TextView(this);
                m.setText(meta);
                m.setTextColor(isQueued ? pal.income : pal.textMuted);
                m.setTextSize(11);
                info.addView(m);

                row.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                SvgIconView chev = new SvgIconView(this, "chev_right", pal.textMuted, 2.2f);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(14), dp(14));
                ilp.leftMargin = dp(8);
                row.addView(chev, ilp);

                attachPressAnim(row);
                row.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (simMultiMode) {
                            if (simMultiSelected.contains(g.sig)) simMultiSelected.remove(g.sig);
                            else simMultiSelected.add(g.sig);
                            renderCurrentPage();
                        } else {
                            showSimilarNamePickerModal(g);
                        }
                    }
                });
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = dp(7);
                topCard.addView(row, rlp);
            }
        }
        contentContainer.addView(topCard);

        // Pending Queue Card
        LinearLayout qCard = makeCard();
        qCard.addView(makeTitle("Fila de Modificações (" + queuedEntries.size() + ")", 14.5f));
        qCard.addView(makeSub("As alterações só serão aplicadas após a confirmação final"));
        qCard.addView(spacer(10));
        if (queuedEntries.isEmpty()) {
            qCard.addView(makeSub("Nenhum item na fila ainda. Toque em um grupo acima para escolher o nome unificado."));
        } else {
            for (Map.Entry<String, String> e : queuedEntries) {
                final SimGroup g = findSimGroupBySig(e.getKey());
                if (g == null) continue;
                LinearLayout qRow = new LinearLayout(this);
                qRow.setOrientation(LinearLayout.VERTICAL);
                qRow.setPadding(dp(12), dp(10), dp(12), dp(10));
                qRow.setBackground(roundRect(pal.surfaceAlt, dp(10), pal.border, dp(1)));

                LinearLayout topR = new LinearLayout(this);
                topR.setOrientation(LinearLayout.HORIZONTAL);
                topR.setGravity(Gravity.CENTER_VERTICAL);
                topR.addView(makeBadge(e.getValue(), pal.incomeBg, pal.income));
                View qsp = new View(this);
                qsp.setLayoutParams(new LinearLayout.LayoutParams(dp(8), 1));
                topR.addView(qsp);
                TextView qCnt = new TextView(this);
                qCnt.setText(g.totalCount + " lançamento(s)");
                qCnt.setTextColor(pal.textMuted);
                qCnt.setTextSize(11);
                topR.addView(qCnt);
                qRow.addView(topR);

                TextView qOrig = new TextView(this);
                qOrig.setText(joinSimLabels(g));
                qOrig.setTextColor(pal.textSoft);
                qOrig.setTextSize(12);
                LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                olp.topMargin = dp(4);
                olp.bottomMargin = dp(8);
                qRow.addView(qOrig, olp);

                LinearLayout qBtns = new LinearLayout(this);
                qBtns.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams qlp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                qlp1.rightMargin = dp(6);
                qBtns.addView(makeButton("Editar", false, new View.OnClickListener() {
                    @Override public void onClick(View v) { showSimilarNamePickerModal(g); }
                }), qlp1);
                qBtns.addView(makeStyledButton("Remover da fila", pal.expenseBg, pal.expense, pal.expense, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        simQueue.remove(g.sig);
                        showToast("Removido da fila", "info");
                        renderCurrentPage();
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                qRow.addView(qBtns);

                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = dp(8);
                qCard.addView(qRow, rlp);
            }
        }
        contentContainer.addView(qCard);
    }

    private void confirmSimilarFinalCommit() {
        final List<Map.Entry<String, String>> queuedEntries = new ArrayList<>();
        int totalTxCount = 0;
        for (Map.Entry<String, String> e : simQueue.entrySet()) {
            SimGroup g = findSimGroupBySig(e.getKey());
            if (g != null) {
                queuedEntries.add(e);
                totalTxCount += g.totalCount;
            }
        }
        Set<String> prevIgnored = new HashSet<>();
        JSONArray oldIg = getPrefsObj().optJSONArray("ignoredSimilarGroups");
        if (oldIg != null) for (int i = 0; i < oldIg.length(); i++) prevIgnored.add(oldIg.optString(i));
        boolean ignoredChanged = !prevIgnored.equals(simStagedIgnored);

        if (queuedEntries.isEmpty() && !ignoredChanged) {
            showToast("Nenhuma modificação para aplicar", "info");
            return;
        }

        String msg;
        if (!queuedEntries.isEmpty()) {
            msg = "Esta ação é irreversível! " + queuedEntries.size() + " grupo(s) serão unificados (" + totalTxCount + " lançamento(s) alterados)";
            if (!simStagedIgnored.isEmpty()) msg += " e " + simStagedIgnored.size() + " grupo(s) ficarão ignorados";
            msg += ". Deseja confirmar as mudanças?";
        } else {
            msg = "Esta ação atualizará os grupos ignorados (" + simStagedIgnored.size() + " item(ns)) de forma permanente nesta análise. Deseja confirmar?";
        }

        showConfirm("Confirmar modificações?", msg, "Confirmar Mudanças", true, new VoidCb() {
            @Override public void run() {
                final List<SimGroup> updatedGroups = new ArrayList<>();
                runWithLoading("Aplicando modificações...", new Runnable() {
                    @Override public void run() {
                        JSONArray a = arr("transactions");
                        for (Map.Entry<String, String> e : queuedEntries) {
                            SimGroup g = findSimGroupBySig(e.getKey());
                            if (g == null) continue;
                            String nName = e.getValue();
                            Set<Integer> ids = new HashSet<>();
                            for (SimItem it : g.items) ids.addAll(it.ids);
                            for (int i = 0; i < a.length(); i++) {
                                JSONObject t = a.optJSONObject(i);
                                if (t != null && ids.contains(t.optInt("id"))) {
                                    try { t.put("desc", nName); } catch (JSONException ignored) {}
                                }
                            }
                        }
                        JSONArray igArr = new JSONArray();
                        for (String s : simStagedIgnored) igArr.put(s);
                        try { getPrefsObj().put("ignoredSimilarGroups", igArr); } catch (JSONException ignored) {}
                        saveState();
                        updatedGroups.addAll(detectSimilarGroups(true));
                    }
                }, new Runnable() {
                    @Override public void run() {
                        simQueue.clear();
                        simStage = "select";
                        simMultiMode = false;
                        simMultiSelected.clear();
                        simShowIgnoredInReview = false;
                        simAllGroups.clear();
                        simAllGroups.addAll(updatedGroups);
                        rebuildSidebarContent();
                        renderCurrentPage();
                        showToast(queuedEntries.isEmpty() ? "Preferências de similares salvas!" : queuedEntries.size() + " grupo(s) unificado(s)!");
                    }
                });
            }
        });
    }

    // =====================================================
    // RETROSPECTIVA (BETA) + PNG & PDF NATIVO
    // =====================================================
    private void showRetroPickerModal() {
        final String[] mode = {"month"};
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout modeBar = new LinearLayout(this);
        final LinearLayout listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        final FrameLayout[] holder = new FrameLayout[1];

        final Runnable paint = new Runnable() {
            @Override public void run() {
                modeBar.removeAllViews();
                final Runnable self = this;
                TextView bm = makeStyledButton("Mensal", "month".equals(mode[0]) ? pal.primary : pal.fieldBg, "month".equals(mode[0]) ? pal.onPrimary : pal.textMuted, Color.TRANSPARENT, new View.OnClickListener() {
                    @Override public void onClick(View v) { mode[0] = "month"; self.run(); }
                });
                LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); lp1.rightMargin = dp(6);
                modeBar.addView(bm, lp1);
                modeBar.addView(makeStyledButton("Anual", "year".equals(mode[0]) ? pal.primary : pal.fieldBg, "year".equals(mode[0]) ? pal.onPrimary : pal.textMuted, Color.TRANSPARENT, new View.OnClickListener() {
                    @Override public void onClick(View v) { mode[0] = "year"; self.run(); }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                Set<String> keys = new HashSet<>();
                JSONArray a = arr("transactions");
                for (int i = 0; i < a.length(); i++) {
                    String d = a.optJSONObject(i).optString("date");
                    if (d.length() >= 7) keys.add("year".equals(mode[0]) ? d.substring(0, 4) : d.substring(0, 7));
                }
                keys.add("year".equals(mode[0]) ? currentYM().substring(0, 4) : currentYM());
                List<String> sorted = new ArrayList<>(keys);
                Collections.sort(sorted, Collections.reverseOrder());
                listBox.removeAllViews();
                for (final String k : sorted) {
                    listBox.addView(makeListItem("year".equals(mode[0]) ? "Ano " + k : formatYMLong(k), null, "Abrir", pal.primary, new View.OnClickListener() {
                        @Override public void onClick(View v) { closeModalView(holder[0]); showRetroStoryModal(mode[0], k); }
                    }));
                }
            }
        };
        LinearLayout.LayoutParams mblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mblp.bottomMargin = dp(10);
        body.addView(modeBar, mblp);
        body.addView(listBox);
        paint.run();
        holder[0] = showModal("Retrospectiva (BETA)", "Escolha o período", body, null);
    }

    private void addAnimatedBarRow(LinearLayout parent, String label, String rightTxt, final int pct, int color, int delayMs) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView lt = new TextView(this);
        lt.setText(label);
        lt.setTextColor(pal.text);
        lt.setTextSize(12.5f);
        lt.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(lt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView rt = new TextView(this);
        rt.setText(rightTxt);
        rt.setTextColor(pal.textSoft);
        rt.setTextSize(12);
        top.addView(rt);
        wrap.addView(top);

        final FrameLayout track = new FrameLayout(this);
        track.setBackground(roundRect(pal.surfaceAlt, dp(99), pal.border, dp(1)));
        final View fill = new View(this);
        fill.setBackground(roundRect(color, dp(99), Color.TRANSPARENT, 0));
        track.addView(fill, new FrameLayout.LayoutParams(0, dp(10)));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(10));
        tlp.topMargin = dp(4);
        wrap.addView(track, tlp);

        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wlp.bottomMargin = dp(10);
        parent.addView(wrap, wlp);

        final int clamped = Math.max(0, Math.min(100, pct));
        track.post(new Runnable() {
            @Override public void run() {
                final int tw = track.getWidth();
                if (tw <= 0 || clamped == 0) return;
                ValueAnimator va = ValueAnimator.ofInt(0, Math.round(tw * (clamped / 100f)));
                va.setStartDelay(delayMs);
                va.setDuration(560);
                va.setInterpolator(new DecelerateInterpolator(1.8f));
                va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    @Override public void onAnimationUpdate(ValueAnimator anim) {
                        ViewGroup.LayoutParams lp = fill.getLayoutParams();
                        lp.width = (int) anim.getAnimatedValue();
                        fill.setLayoutParams(lp);
                    }
                });
                va.start();
            }
        });
    }

    private LinearLayout makeRetroHlCard(String label, String val, int valColor, String sub) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(roundRect(pal.surfaceAlt, dp(10), pal.border, dp(1)));
        c.setPadding(dp(11), dp(10), dp(11), dp(10));
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(pal.textMuted);
        l.setTextSize(10);
        l.setTypeface(Typeface.DEFAULT_BOLD);
        TextView v = new TextView(this);
        v.setText(val);
        v.setTextColor(valColor);
        v.setTextSize(15);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        TextView s = new TextView(this);
        s.setText(sub);
        s.setTextColor(pal.textSoft);
        s.setTextSize(11);
        s.setSingleLine(true);
        s.setEllipsize(TextUtils.TruncateAt.END);
        c.addView(l);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = dp(2);
        c.addView(v, vlp);
        c.addView(s);
        return c;
    }

    private static class RetroStats {
        double inc, exp, bal, avgTx, peakDayVal;
        int count, rate, peakMonth, lowMonth = -1, peakIncMonth, lowIncMonth = -1;
        String peakDay = "";
        JSONObject maxInc, maxExp;
        final double[] monthlyExp = new double[12];
        final double[] monthlyInc = new double[12];
        final List<Map.Entry<String, Double>> topCats = new ArrayList<>();
    }

    private void showRetroStoryModal(final String mode, final String key) {
        final RetroStats rs = new RetroStats();
        runWithLoading("Gerando retrospectiva...", new Runnable() {
            @Override public void run() {
                Map<String, Double> cats = new HashMap<>();
                Map<String, Double> daySpend = new HashMap<>();
                JSONArray a = arr("transactions");
                for (int i = 0; i < a.length(); i++) {
                    JSONObject t = a.optJSONObject(i);
                    if (t == null) continue;
                    String d = t.optString("date");
                    boolean hit = "year".equals(mode) ? d.startsWith(key) : (d.length() >= 7 && d.substring(0, 7).equals(key));
                    if (!hit) continue;
                    rs.count++;
                    double amt = t.optDouble("amount");
                    if ("income".equals(t.optString("type"))) {
                        rs.inc += amt;
                        if (rs.maxInc == null || amt > rs.maxInc.optDouble("amount")) rs.maxInc = t;
                        try { int mi = Integer.parseInt(d.substring(5, 7)) - 1; if (mi >= 0 && mi < 12) rs.monthlyInc[mi] += amt; } catch (Exception ignored) {}
                    } else {
                        rs.exp += amt;
                        if (rs.maxExp == null || amt > rs.maxExp.optDouble("amount")) rs.maxExp = t;
                        String cat = t.optString("category", "Outros");
                        if (cat.isEmpty()) cat = "Outros";
                        cats.put(cat, (cats.containsKey(cat) ? cats.get(cat) : 0.0) + amt);
                        daySpend.put(d, (daySpend.containsKey(d) ? daySpend.get(d) : 0.0) + amt);
                        try { int mi = Integer.parseInt(d.substring(5, 7)) - 1; if (mi >= 0 && mi < 12) rs.monthlyExp[mi] += amt; } catch (Exception ignored) {}
                    }
                }
                for (Map.Entry<String, Double> e : daySpend.entrySet()) {
                    if (e.getValue() > rs.peakDayVal) { rs.peakDayVal = e.getValue(); rs.peakDay = e.getKey(); }
                }
                for (int m = 1; m < 12; m++) {
                    if (rs.monthlyExp[m] > rs.monthlyExp[rs.peakMonth]) rs.peakMonth = m;
                    if (rs.monthlyInc[m] > rs.monthlyInc[rs.peakIncMonth]) rs.peakIncMonth = m;
                }
                for (int m = 0; m < 12; m++) {
                    if (rs.monthlyExp[m] > 0 || rs.monthlyInc[m] > 0) {
                        if (rs.lowMonth < 0 || rs.monthlyExp[m] < rs.monthlyExp[rs.lowMonth]) rs.lowMonth = m;
                        if (rs.lowIncMonth < 0 || rs.monthlyInc[m] < rs.monthlyInc[rs.lowIncMonth]) rs.lowIncMonth = m;
                    }
                }
                rs.bal = rs.inc - rs.exp;
                rs.avgTx = rs.count > 0 ? (rs.inc + rs.exp) / rs.count : 0;
                rs.rate = rs.inc > 0 ? (int) Math.round((rs.bal / rs.inc) * 100) : 0;
                rs.topCats.addAll(cats.entrySet());
                Collections.sort(rs.topCats, new Comparator<Map.Entry<String, Double>>() {
                    @Override public int compare(Map.Entry<String, Double> x, Map.Entry<String, Double> y) { return Double.compare(y.getValue(), x.getValue()); }
                });
            }
        }, new Runnable() {
            @Override public void run() {
                openRetroStoryModalReady(mode, key, rs);
            }
        });
    }

    private void openRetroStoryModalReady(final String mode, final String key, final RetroStats rs) {
        final double fInc = rs.inc, fExp = rs.exp, fBal = rs.bal;
        final double fAvgTx = rs.avgTx;
        final int fRate = rs.rate;
        final int fCount = rs.count;
        final String fPeakDay = rs.peakDay;
        final double fPeakDayVal = rs.peakDayVal;
        final JSONObject fMaxInc = rs.maxInc;
        final JSONObject fMaxExp = rs.maxExp;
        final int fPeakMonth = rs.peakMonth;
        final int fLowMonth = rs.lowMonth;
        final int fPeakIncMonth = rs.peakIncMonth;
        final int fLowIncMonth = rs.lowIncMonth;
        final double[] monthlyExp = rs.monthlyExp;
        final double[] monthlyInc = rs.monthlyInc;
        final List<Map.Entry<String, Double>> topCats = rs.topCats;
        final String label = "year".equals(mode) ? "Retrospectiva " + key : formatYMLong(key);
        final String[] stages = "year".equals(mode)
            ? new String[]{"intro", "highlights", "categories", "bars", "months", "summary"}
            : new String[]{"intro", "highlights", "categories", "bars", "summary"};
        final int[] cur = {0};
        final int[] dir = {1};

        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout dotsRow = new LinearLayout(this);
        dotsRow.setGravity(Gravity.CENTER_VERTICAL);
        final LinearLayout stageBox = new LinearLayout(this);
        stageBox.setOrientation(LinearLayout.VERTICAL);
        stageBox.setPadding(0, dp(12), 0, dp(10));
        body.addView(dotsRow);
        body.addView(stageBox);

        final TextView prevBtn = makeButton("Anterior", false, null);
        final TextView nextBtn = makeButton("Próximo", true, null);
        final FrameLayout[] holder = new FrameLayout[1];

        final Runnable paint = new Runnable() {
            @Override public void run() {
                dotsRow.removeAllViews();
                for (int i = 0; i < stages.length; i++) {
                    final int idx = i;
                    View dot = new View(Financas.this);
                    int col = i == cur[0] ? pal.primary : (i < cur[0] ? pal.income : pal.borderStrong);
                    dot.setBackground(roundRect(col, dp(99), Color.TRANSPARENT, 0));
                    LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, dp(5), 1f);
                    if (i < stages.length - 1) dlp.rightMargin = dp(5);
                    dotsRow.addView(dot, dlp);
                    dot.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            dir[0] = idx >= cur[0] ? 1 : -1;
                            cur[0] = idx;
                            run();
                        }
                    });
                }
                stageBox.animate().cancel();
                stageBox.removeAllViews();
                stageBox.setAlpha(0f);
                stageBox.setTranslationX(dp(dir[0] >= 0 ? 26 : -26));
                stageBox.animate()
                    .alpha(1f)
                    .translationX(0f)
                    .setDuration(260)
                    .setInterpolator(new DecelerateInterpolator(1.7f))
                    .start();

                String st = stages[cur[0]];
                if ("intro".equals(st)) {
                    stageBox.addView(makeBadge("RESUMO DO PERÍODO", pal.purpleBg, pal.purple));
                    stageBox.addView(spacer(6));
                    stageBox.addView(makeTitle(label, 21));
                    stageBox.addView(makeSub(fCount + " lançamento" + (fCount == 1 ? "" : "s") + " analisado" + (fCount == 1 ? "" : "s")));
                    stageBox.addView(spacer(12));
                    stageBox.addView(makeKpiRow("Receitas", fmtMoney(fInc), pal.income, "Entradas", "Despesas", fmtMoney(fExp), pal.expense, "Saídas"));
                    stageBox.addView(spacer(8));
                    stageBox.addView(makeKpiRow("Saldo Líquido", fmtMoney(fBal), fBal >= 0 ? pal.cyan : pal.warning, "Resultado", "Economia", fRate + "%", pal.purple, "Taxa estimada"));
                } else if ("highlights".equals(st)) {
                    stageBox.addView(makeTitle("Destaques do Período", 16));
                    stageBox.addView(spacer(10));
                    LinearLayout r1 = new LinearLayout(Financas.this);
                    LinearLayout.LayoutParams hlp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    hlp1.rightMargin = dp(6);
                    r1.addView(makeRetroHlCard("MAIOR RECEITA", fMaxInc != null ? fmtMoney(fMaxInc.optDouble("amount")) : "-", pal.income, fMaxInc != null ? fMaxInc.optString("desc") : "Sem receitas"), hlp1);
                    r1.addView(makeRetroHlCard("MAIOR DESPESA", fMaxExp != null ? fmtMoney(fMaxExp.optDouble("amount")) : "-", pal.expense, fMaxExp != null ? fMaxExp.optString("desc") : "Sem despesas"), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    stageBox.addView(r1);
                    stageBox.addView(spacer(8));
                    LinearLayout r2 = new LinearLayout(Financas.this);
                    LinearLayout.LayoutParams hlp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    hlp2.rightMargin = dp(6);
                    r2.addView(makeRetroHlCard("TICKET MÉDIO", fmtMoney(fAvgTx), pal.cyan, fCount + " registros"), hlp2);
                    r2.addView(makeRetroHlCard("DIA DE PICO", fPeakDay.isEmpty() ? "-" : formatDateBR(fPeakDay), pal.warning, fPeakDay.isEmpty() ? "Sem gastos" : fmtMoney(fPeakDayVal)), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    stageBox.addView(r2);
                } else if ("categories".equals(st)) {
                    stageBox.addView(makeTitle("Top Categorias de Despesa", 16));
                    stageBox.addView(spacer(8));
                    if (topCats.isEmpty()) stageBox.addView(makeSub("Sem despesas no período."));
                    for (int i = 0; i < Math.min(5, topCats.size()); i++) {
                        Map.Entry<String, Double> e = topCats.get(i);
                        int pct = fExp > 0 ? (int) Math.round((e.getValue() / fExp) * 100) : 0;
                        addAnimatedBarRow(stageBox, (i + 1) + ". " + e.getKey(), fmtMoney(e.getValue()) + " (" + pct + "%)", pct, parseColorSafe(COLOR_PALETTE[i % COLOR_PALETTE.length], pal.purple), i * 60);
                    }
                } else if ("bars".equals(st)) {
                    stageBox.addView(makeTitle("Receitas vs Despesas", 16));
                    stageBox.addView(spacer(10));
                    double mx = Math.max(10, Math.max(fInc, fExp));
                    addAnimatedBarRow(stageBox, "Receitas", fmtMoney(fInc), (int) Math.round((fInc / mx) * 100), pal.income, 40);
                    addAnimatedBarRow(stageBox, "Despesas", fmtMoney(fExp), (int) Math.round((fExp / mx) * 100), pal.expense, 120);
                    stageBox.addView(spacer(4));
                    TextView balTv = makeTitle("Saldo: " + fmtMoney(fBal) + "  ·  Economia: " + fRate + "%", 14.5f);
                    balTv.setTextColor(fBal >= 0 ? pal.income : pal.expense);
                    stageBox.addView(balTv);
                } else if ("months".equals(st)) {
                    stageBox.addView(makeTitle("Evolução Mensal de Receitas (" + key + ")", 15.5f));
                    stageBox.addView(spacer(6));
                    double mxInc = 10;
                    for (double v : monthlyInc) mxInc = Math.max(mxInc, v);
                    for (int m = 0; m < 12; m++) {
                        int pct = (int) Math.round((monthlyInc[m] / mxInc) * 100);
                        int barCol = monthlyInc[m] <= 0 ? Color.argb(40, 255, 255, 255)
                            : ((m == fPeakIncMonth) ? pal.income : Color.argb(158, 169, 220, 118));
                        addAnimatedBarRow(stageBox, MONTH_SHORT[m], fmtMoney(monthlyInc[m]), pct, barCol, m * 20);
                    }
                    String sumIncStr = "Maior mês: " + (monthlyInc[fPeakIncMonth] > 0 ? MONTH_SHORT[fPeakIncMonth] + " (" + fmtMoney(monthlyInc[fPeakIncMonth]) + ")" : "—");
                    if (fLowIncMonth >= 0) sumIncStr += "  ·  Menor: " + MONTH_SHORT[fLowIncMonth] + " (" + fmtMoney(monthlyInc[fLowIncMonth]) + ")";
                    stageBox.addView(makeSub(sumIncStr));

                    stageBox.addView(spacer(14));
                    stageBox.addView(makeTitle("Evolução Mensal de Despesas (" + key + ")", 15.5f));
                    stageBox.addView(spacer(6));
                    double mxExp = 10;
                    for (double v : monthlyExp) mxExp = Math.max(mxExp, v);
                    for (int m = 0; m < 12; m++) {
                        int pct = (int) Math.round((monthlyExp[m] / mxExp) * 100);
                        int barCol = monthlyExp[m] <= 0 ? Color.argb(40, 255, 255, 255)
                            : ((m == fPeakMonth) ? pal.expense : pal.warning);
                        addAnimatedBarRow(stageBox, MONTH_SHORT[m], fmtMoney(monthlyExp[m]), pct, barCol, 120 + m * 20);
                    }
                    String sumExpStr = "Maior mês: " + (monthlyExp[fPeakMonth] > 0 ? MONTH_SHORT[fPeakMonth] + " (" + fmtMoney(monthlyExp[fPeakMonth]) + ")" : "—");
                    if (fLowMonth >= 0) sumExpStr += "  ·  Menor: " + MONTH_SHORT[fLowMonth] + " (" + fmtMoney(monthlyExp[fLowMonth]) + ")";
                    stageBox.addView(makeSub(sumExpStr));
                } else {
                    stageBox.addView(makeBadge("CARTÃO COMPLETO", pal.incomeBg, pal.income));
                    stageBox.addView(spacer(6));
                    stageBox.addView(makeTitle("Tudo reunido e pronto para exportar", 15.5f));
                    stageBox.addView(makeSub("PNG e PDF exportam exatamente este cartão"));
                    stageBox.addView(spacer(8));

                    final ImageView preview = new ImageView(Financas.this);
                    preview.setAdjustViewBounds(true);
                    preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    preview.setBackground(roundRect(pal.surfaceAlt, dp(14), pal.borderStrong, dp(1)));
                    preview.setPadding(dp(2), dp(2), dp(2), dp(2));
                    LinearLayout.LayoutParams imgLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    imgLp.bottomMargin = dp(10);
                    stageBox.addView(preview, imgLp);

                    final Bitmap[] previewBmp = {null};
                    runWithLoading("Renderizando cartão...", new Runnable() {
                        @Override public void run() {
                            previewBmp[0] = buildRetroCardBitmap(mode, label, fCount, fInc, fExp, fBal, fRate, fAvgTx, fMaxInc, fMaxExp, fPeakDay, fPeakDayVal, topCats, monthlyInc, monthlyExp);
                        }
                    }, new Runnable() {
                        @Override public void run() {
                            if (previewBmp[0] != null) preview.setImageBitmap(previewBmp[0]);
                        }
                    });

                    LinearLayout expRow = new LinearLayout(Financas.this);
                    TextView pngB = makeButton("Baixar PNG", true, new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            final byte[][] out = {null};
                            runWithLoading("Gerando imagem PNG...", new Runnable() {
                                @Override public void run() {
                                    Bitmap bmp = buildRetroCardBitmap(mode, label, fCount, fInc, fExp, fBal, fRate, fAvgTx, fMaxInc, fMaxExp, fPeakDay, fPeakDayVal, topCats, monthlyInc, monthlyExp);
                                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                                    bmp.compress(Bitmap.CompressFormat.PNG, 95, bos);
                                    bmp.recycle();
                                    out[0] = bos.toByteArray();
                                }
                            }, new Runnable() {
                                @Override public void run() {
                                    if (out[0] != null) {
                                        pendingPngBytes = out[0];
                                        startCreateDocument("image/png", "retrospectiva-" + key + ".png", REQ_EXPORT_PNG);
                                    } else {
                                        showToast("Erro ao gerar PNG", "cancel");
                                    }
                                }
                            });
                        }
                    });
                    LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    elp.rightMargin = dp(6);
                    expRow.addView(pngB, elp);
                    expRow.addView(makeButton("Baixar PDF", false, new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            final byte[][] out = {null};
                            runWithLoading("Gerando PDF do cartão...", new Runnable() {
                                @Override public void run() {
                                    Bitmap bmp = buildRetroCardBitmap(mode, label, fCount, fInc, fExp, fBal, fRate, fAvgTx, fMaxInc, fMaxExp, fPeakDay, fPeakDayVal, topCats, monthlyInc, monthlyExp);
                                    out[0] = buildRetroCardPdf(bmp);
                                    bmp.recycle();
                                }
                            }, new Runnable() {
                                @Override public void run() {
                                    if (out[0] != null) {
                                        pendingPdfBytes = out[0];
                                        startCreateDocument("application/pdf", "retrospectiva-" + key + ".pdf", REQ_EXPORT_PDF);
                                    } else {
                                        showToast("Erro ao gerar PDF", "cancel");
                                    }
                                }
                            });
                        }
                    }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    stageBox.addView(expRow);
                }

                // Entrada escalonada suave nos filhos
                for (int i = 0; i < stageBox.getChildCount(); i++) {
                    View ch = stageBox.getChildAt(i);
                    ch.setAlpha(0f);
                    ch.setTranslationY(dp(10));
                    ch.animate().alpha(1f).translationY(0f).setStartDelay(i * 35L).setDuration(260)
                        .setInterpolator(new DecelerateInterpolator(1.6f)).start();
                }

                prevBtn.setEnabled(cur[0] > 0);
                prevBtn.setAlpha(cur[0] > 0 ? 1f : 0.4f);
                nextBtn.setText(cur[0] >= stages.length - 1 ? "Concluir" : "Próximo");
            }
        };

        prevBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (cur[0] > 0) { dir[0] = -1; cur[0]--; paint.run(); } }
        });
        nextBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (cur[0] < stages.length - 1) { dir[0] = 1; cur[0]++; paint.run(); }
                else closeModalView(holder[0]);
            }
        });
        LinearLayout footer = new LinearLayout(this);
        footer.addView(prevBtn);
        footer.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        footer.addView(nextBtn);
        paint.run();
        holder[0] = showModal(label, "Retrospectiva animada", body, footer);
    }

    private String fmtCompactChartVal(double v) {
        double n = Math.abs(v);
        if (n <= 0) return "";
        if (n >= 1000000.0) {
            String s = String.format(Locale.US, "%.1f", n / 1000000.0).replace('.', ',');
            if (s.endsWith(",0")) s = s.substring(0, s.length() - 2);
            return s + "M";
        }
        if (n >= 10000.0) return Math.round(n / 1000.0) + "k";
        if (n >= 1000.0) {
            String s = String.format(Locale.US, "%.1f", n / 1000.0).replace('.', ',');
            if (s.endsWith(",0")) s = s.substring(0, s.length() - 2);
            return s + "k";
        }
        return String.valueOf(Math.round(n));
    }

    private void drawRetroAnnualTowerChart(Canvas c, Paint p, int W, String title, double[] values,
                                             float chartY, float baseY, int peakColor, int activeColor) {
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setColor(0xFFFCFCFA); p.setTextSize(26);
        p.setTextAlign(Paint.Align.LEFT);
        c.drawText(title, 96, chartY, p);
        double realMax = 0;
        int peakIdx = -1;
        for (int m = 0; m < 12; m++) {
            if (values[m] > realMax) { realMax = values[m]; peakIdx = m; }
        }
        if (realMax > 0 && peakIdx >= 0) {
            p.setTextAlign(Paint.Align.RIGHT);
            p.setColor(peakColor); p.setTextSize(20);
            c.drawText("Pico: " + MONTH_SHORT[peakIdx] + " (" + fmtMoney(realMax) + ")", W - 96, chartY, p);
            p.setTextAlign(Paint.Align.LEFT);
        }

        float plotTop = chartY + 48;
        float maxH = Math.max(140, baseY - plotTop);
        float colW = (W - 192) / 12f;

        float[] ratios = {0f, 0.5f, 1f};
        for (float ratio : ratios) {
            float gy = Math.round(baseY - maxH * ratio);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(ratio == 0f ? 0x29FFFFFF : 0x0FFFFFFF);
            p.setStrokeWidth(ratio == 0f ? 1.5f : 1f);
            c.drawLine(96, gy, W - 96, gy, p);
        }
        p.setStyle(Paint.Style.FILL);

        p.setTextAlign(Paint.Align.CENTER);
        for (int m = 0; m < 12; m++) {
            float bx = 96 + m * colW + 10;
            float bw = colW - 20;
            boolean isZero = values[m] <= 0 || realMax <= 0;
            boolean isPeak = !isZero && values[m] == realMax;
            float bh = isZero ? 4f : Math.max(10f, Math.round((values[m] / realMax) * maxH));
            float rad = isZero ? 2f : 7f;
            p.setColor(isZero ? 0x1FFFFFFF : (isPeak ? peakColor : activeColor));
            c.drawRoundRect(new RectF(bx, baseY - bh, bx + bw, baseY), rad, rad, p);
            if (!isZero) {
                p.setTypeface(isPeak ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                p.setColor(isPeak ? 0xFFFCFCFA : 0xFFC1C0C0);
                p.setTextSize(15);
                c.drawText(fmtCompactChartVal(values[m]), bx + bw / 2f, baseY - bh - 9, p);
            }
            p.setTypeface(isPeak ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            p.setColor(isPeak ? peakColor : 0xFF939293);
            p.setTextSize(18);
            c.drawText(MONTH_SHORT[m], bx + bw / 2f, baseY + 28, p);
        }
        p.setTypeface(Typeface.DEFAULT);
        p.setTextAlign(Paint.Align.LEFT);
    }

    private Bitmap buildRetroCardBitmap(String mode, String label, int count, double inc, double exp, double bal, int rate,
                                        double avgTx, JSONObject maxInc, JSONObject maxExp, String peakDay, double peakDayVal,
                                        List<Map.Entry<String, Double>> topCats, double[] monthlyInc, double[] monthlyExp) {
        boolean isYear = "year".equals(mode);
        int W = 1080, H = isYear ? 1920 : 1600;
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Fundo gradiente Monokai Pro
        p.setShader(new LinearGradient(0, 0, W, H, 0xFF1D1B1E, 0xFF272429, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(new RadialGradient(140, 140, 380, 0x2EAB9DF2, 0x00AB9DF2, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(new RadialGradient(940, H - 180, 440, 0x2678DCE8, 0x0078DCE8, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        p.setShader(null);

        // Cartão principal
        p.setColor(0xFF2D2A2E);
        c.drawRoundRect(new RectF(48, 48, W - 48, H - 48), 36, 36, p);

        // Barra gradiente superior estritamente recortada dentro dos cantos do cartão
        Path clipCard = new Path();
        clipCard.addRoundRect(new RectF(48, 48, W - 48, H - 48), 36, 36, Path.Direction.CW);
        c.save();
        c.clipPath(clipCard);
        p.setShader(new LinearGradient(48, 0, W - 48, 0,
            new int[]{0xFFFFD866, 0xFFFC9867, 0xFFFF6188, 0xFFAB9DF2, 0xFF78DCE8},
            new float[]{0f, 0.28f, 0.55f, 0.78f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(48, 48, W - 48, 60, p);
        p.setShader(null);
        c.restore();

        // Borda do cartão sobre a faixa superior recortada
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        p.setColor(0x18FFFFFF);
        c.drawRoundRect(new RectF(48, 48, W - 48, H - 48), 36, 36, p);
        p.setStyle(Paint.Style.FILL);

        // Cabeçalho
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setColor(0xFFFFD866); p.setTextSize(24);
        c.drawText("FINANÇAS  ·  RETROSPECTIVA", 96, 124, p);
        p.setColor(0xFFFCFCFA); p.setTextSize(54);
        c.drawText(label, 96, 192, p);
        p.setTypeface(Typeface.DEFAULT);
        p.setColor(0xFF939293); p.setTextSize(24);
        c.drawText(count + " lançamentos analisados  ·  " + ("year".equals(mode) ? "Resumo Anual" : "Resumo Mensal"), 96, 236, p);

        // Grid KPI 2x2
        String[] kLbl = {"RECEITAS", "DESPESAS", "SALDO LÍQUIDO", "ECONOMIA"};
        String[] kVal = {fmtMoney(inc), fmtMoney(exp), fmtMoney(bal), rate + "%"};
        int[] kCol = {0xFFA9DC76, 0xFFFF6188, bal >= 0 ? 0xFF78DCE8 : 0xFFFC9867, 0xFFAB9DF2};
        int[] kBg = {0x1AA9DC76, 0x1AFF6188, bal >= 0 ? 0x1A78DCE8 : 0x1AFC9867, 0x1AAB9DF2};
        float kx = 96, ky = 282, kw = 432, kh = 132, gap = 24;
        for (int i = 0; i < 4; i++) {
            float cx = kx + (i % 2) * (kw + gap);
            float cy = ky + (i / 2) * (kh + 22);
            p.setColor(kBg[i]);
            c.drawRoundRect(new RectF(cx, cy, cx + kw, cy + kh), 20, 20, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f); p.setColor(0x14FFFFFF);
            c.drawRoundRect(new RectF(cx, cy, cx + kw, cy + kh), 20, 20, p);
            p.setStyle(Paint.Style.FILL);
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setColor(0xFFC1C0C0); p.setTextSize(20);
            c.drawText(kLbl[i], cx + 28, cy + 44, p);
            p.setColor(kCol[i]); p.setTextSize(40);
            c.drawText(kVal[i], cx + 28, cy + 98, p);
        }

        // Faixa de destaques
        float hy = 602;
        p.setColor(0xFF363338);
        c.drawRoundRect(new RectF(96, hy, W - 96, hy + 150), 20, 20, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f); p.setColor(0x12FFFFFF);
        c.drawRoundRect(new RectF(96, hy, W - 96, hy + 150), 20, 20, p);
        p.setStyle(Paint.Style.FILL);
        String[] hLbl = {"TICKET MÉDIO", "MAIOR DESPESA", "MAIOR RECEITA", "DIA DE PICO"};
        String[] hVal = {
            fmtMoney(avgTx),
            maxExp != null ? fmtMoney(maxExp.optDouble("amount")) : "—",
            maxInc != null ? fmtMoney(maxInc.optDouble("amount")) : "—",
            peakDay.isEmpty() ? "—" : (formatDateBR(peakDay).length() >= 5 ? formatDateBR(peakDay).substring(0, 5) : formatDateBR(peakDay))
        };
        String[] hSub = {
            count + " registros",
            maxExp != null ? trunc(maxExp.optString("desc"), 18) : "Sem saídas",
            maxInc != null ? trunc(maxInc.optString("desc"), 18) : "Sem entradas",
            peakDay.isEmpty() ? "Sem gastos" : fmtMoney(peakDayVal)
        };
        float hw = (W - 192) / 4f;
        for (int i = 0; i < 4; i++) {
            float hx = 96 + i * hw + 22;
            if (i > 0) {
                p.setColor(0x14FFFFFF); p.setStrokeWidth(1.5f);
                c.drawLine(96 + i * hw, hy + 26, 96 + i * hw, hy + 124, p);
            }
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setColor(0xFF939293); p.setTextSize(16); c.drawText(hLbl[i], hx, hy + 46, p);
            p.setColor(0xFFFCFCFA); p.setTextSize(26); c.drawText(hVal[i], hx, hy + 88, p);
            p.setTypeface(Typeface.DEFAULT);
            p.setColor(0xFFC1C0C0); p.setTextSize(18); c.drawText(hSub[i], hx, hy + 120, p);
        }

        // Top Categorias
        float curY = 812;
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setColor(0xFFFCFCFA); p.setTextSize(28);
        c.drawText("Top Categorias de Despesa", 96, curY, p);
        curY += 36;
        if (topCats.isEmpty()) {
            p.setTypeface(Typeface.DEFAULT);
            p.setColor(0xFF939293); p.setTextSize(24);
            c.drawText("Nenhuma despesa registrada neste período.", 96, curY + 38, p);
            curY += 100;
        } else {
            float barMaxW = W - 192;
            for (int i = 0; i < Math.min(5, topCats.size()); i++) {
                Map.Entry<String, Double> e = topCats.get(i);
                int pct = exp > 0 ? (int) Math.round((e.getValue() / exp) * 100) : 0;
                int col = parseColorSafe(COLOR_PALETTE[i % COLOR_PALETTE.length], 0xFFAB9DF2);
                p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(23);
                p.setColor(0xFFFCFCFA); p.setTextAlign(Paint.Align.LEFT);
                c.drawText((i + 1) + ". " + trunc(e.getKey(), 28), 96, curY + 22, p);
                p.setColor(col); p.setTextAlign(Paint.Align.RIGHT);
                c.drawText(fmtMoney(e.getValue()) + "  (" + pct + "%)", W - 96, curY + 22, p);
                p.setTextAlign(Paint.Align.LEFT);
                p.setColor(0x14FFFFFF);
                c.drawRoundRect(new RectF(96, curY + 36, W - 96, curY + 52), 8, 8, p);
                if (pct > 0) {
                    p.setColor(col);
                    float fw = Math.max(18, barMaxW * (pct / 100f));
                    c.drawRoundRect(new RectF(96, curY + 36, 96 + fw, curY + 52), 8, 8, p);
                }
                curY += 74;
            }
        }

        // Gráfico final (anual = torres 12 meses de receitas e despesas; mensal = barras comparativas)
        if (isYear) {
            float incChartY = Math.max(curY + 38, 1254);
            float incBaseY = incChartY + 226;
            drawRetroAnnualTowerChart(c, p, W, "Evolução Mensal de Receitas", monthlyInc, incChartY, incBaseY, 0xFFA9DC76, 0x9EA9DC76);

            float expChartY = incBaseY + 98;
            float expBaseY = H - 114;
            drawRetroAnnualTowerChart(c, p, W, "Evolução Mensal de Despesas", monthlyExp, expChartY, expBaseY, 0xFFFF6188, 0xFFFC9867);
        } else {
            float barY = Math.max(curY + 46, 1286);
            p.setTypeface(Typeface.DEFAULT_BOLD); p.setColor(0xFFFCFCFA); p.setTextSize(26);
            c.drawText("Comparativo Receitas vs Despesas", 96, barY, p);
            double maxV = Math.max(10, Math.max(inc, exp));
            float barW = W - 192;
            p.setColor(0x14FFFFFF);
            c.drawRoundRect(new RectF(96, barY + 32, W - 96, barY + 62), 15, 15, p);
            if (inc > 0) {
                p.setColor(0xFFA9DC76);
                c.drawRoundRect(new RectF(96, barY + 32, 96 + Math.max(24, (float) ((barW * inc) / maxV)), barY + 62), 15, 15, p);
            }
            p.setColor(0x14FFFFFF);
            c.drawRoundRect(new RectF(96, barY + 82, W - 96, barY + 112), 15, 15, p);
            if (exp > 0) {
                p.setColor(0xFFFF6188);
                c.drawRoundRect(new RectF(96, barY + 82, 96 + Math.max(24, (float) ((barW * exp) / maxV)), barY + 112), 15, 15, p);
            }
            p.setTypeface(Typeface.DEFAULT_BOLD); p.setColor(0xFFC1C0C0); p.setTextSize(20);
            c.drawText("Receitas (" + fmtMoney(inc) + ")", 96, barY + 148, p);
            p.setTextAlign(Paint.Align.RIGHT);
            c.drawText("Despesas (" + fmtMoney(exp) + ")", W - 96, barY + 148, p);
            p.setTypeface(Typeface.DEFAULT);
            p.setTextAlign(Paint.Align.LEFT);
        }

        return bmp;
    }

    private String trunc(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max - 1) + "..." : s;
    }

    private byte[] buildRetroCardPdf(Bitmap bmp) {
        PdfDocument doc = new PdfDocument();
        int pageW = 595;
        int pageH = Math.round(pageW * (bmp.getHeight() / (float) bmp.getWidth()));
        PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(pageW, pageH, 1).create();
        PdfDocument.Page page = doc.startPage(info);
        Canvas c = page.getCanvas();
        c.drawBitmap(bmp, new Rect(0, 0, bmp.getWidth(), bmp.getHeight()), new RectF(0, 0, pageW, pageH), new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
        doc.finishPage(page);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try { doc.writeTo(bos); } catch (IOException ignored) {}
        doc.close();
        return bos.toByteArray();
    }

    // =====================================================
    // PDF EXPORT (NATIVO android.graphics.pdf.PdfDocument)
    // =====================================================
    private interface PdfDraw { void draw(Canvas c, Paint p); }

    private static class PdfCatStat {
        String cat;
        double total;
        int count;
        PdfCatStat(String cat) { this.cat = cat; }
    }

    private static class PdfTxGroup {
        String desc, category;
        double total;
        List<JSONObject> items = new ArrayList<>();
        PdfTxGroup(String desc, String category) { this.desc = desc; this.category = category; }
    }

    private void showPdfExportModal() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        final TextView scopeBtn = makeSelectBtn(pdfScopeLabel(pdfScope), null);
        final View groupToggle = makeToggleRow(
            "Agrupar lançamentos similares",
            "Mostra nome e categoria no topo com apenas Data e Valor abaixo",
            pdfGroupSimilar,
            new BoolCb() {
                @Override public void on(boolean v) { pdfGroupSimilar = v; }
            }
        );
        final Runnable syncGroupVis = new Runnable() {
            @Override public void run() {
                boolean isTx = "filtered".equals(pdfScope) || "month".equals(pdfScope) || "all".equals(pdfScope);
                groupToggle.setVisibility(isTx ? View.VISIBLE : View.GONE);
            }
        };
        scopeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPicker("Escopo do PDF", new String[]{"filtered", "month", "all", "credit", "subscriptions"},
                    new String[]{"Lançamentos Filtrados", "Lançamentos do Mês Atual", "Todos os Lançamentos", "Compras no Cartão", "Mensalidades"}, pdfScope, new StrCb() {
                        @Override public void on(String val) {
                            pdfScope = val;
                            scopeBtn.setText(pdfScopeLabel(val));
                            syncGroupVis.run();
                        }
                    }, v);
            }
        });
        final EditText titleEt = makeInput("Título", pdfTitle, InputType.TYPE_CLASS_TEXT);
        body.addView(makeFieldGroup("Escopo", scopeBtn));
        body.addView(makeFieldGroup("Título do Relatório", titleEt));
        body.addView(groupToggle);
        syncGroupVis.run();
        final FrameLayout[] holder = new FrameLayout[1];
        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.END);
        footer.addView(makeButton("Baixar PDF", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String chosenTitle = titleEt.getText().toString().trim().isEmpty() ? "Finanças" : titleEt.getText().toString().trim();
                final String chosenScope = pdfScope;
                final boolean chosenGrouped = pdfGroupSimilar;
                pdfTitle = chosenTitle;
                closeModalView(holder[0]);
                final byte[][] out = {null};
                runWithLoading("Gerando relatório PDF...", new Runnable() {
                    @Override public void run() {
                        List<JSONObject> txSrc = new ArrayList<>();
                        if ("filtered".equals(chosenScope)) {
                            txSrc = getFilteredTransactions();
                        } else if ("month".equals(chosenScope)) {
                            String ym = currentYM();
                            JSONArray a = arr("transactions");
                            for (int i = 0; i < a.length(); i++) {
                                JSONObject t = a.optJSONObject(i);
                                if (t != null && t.optString("date").startsWith(ym)) txSrc.add(t);
                            }
                        } else if ("all".equals(chosenScope)) {
                            JSONArray a = arr("transactions");
                            for (int i = 0; i < a.length(); i++) {
                                JSONObject t = a.optJSONObject(i);
                                if (t != null) txSrc.add(t);
                            }
                        }
                        out[0] = buildVisualNativePdf(chosenTitle, chosenScope, chosenGrouped, txSrc);
                    }
                }, new Runnable() {
                    @Override public void run() {
                        if (out[0] != null) {
                            pendingPdfBytes = out[0];
                            boolean isTx = "filtered".equals(chosenScope) || "month".equals(chosenScope) || "all".equals(chosenScope);
                            String suffix = isTx && chosenGrouped ? "_agrupado" : "";
                            startCreateDocument("application/pdf", "financas_" + chosenScope + suffix + "_" + todayISO() + ".pdf", REQ_EXPORT_PDF);
                        } else {
                            showToast("Erro ao gerar PDF", "cancel");
                        }
                    }
                });
            }
        }));
        holder[0] = showModal("Exportar Relatório PDF", "Salvo via Storage Access Framework", body, footer);
    }

    private String pdfScopeLabel(String sc) {
        if ("month".equals(sc)) return "Lançamentos do Mês Atual";
        if ("all".equals(sc)) return "Todos os Lançamentos";
        if ("credit".equals(sc)) return "Compras no Cartão";
        if ("subscriptions".equals(sc)) return "Mensalidades";
        return "Lançamentos Filtrados";
    }

    private String pdfNowLabel() {
        return new SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", Locale.US).format(new Date());
    }

    private String pdfPeriodLabel(String scope, List<JSONObject> src) {
        if ("month".equals(scope)) return "Mês atual (" + formatYMLong(currentYM()) + ")";
        if ("filtered".equals(scope)) {
            if (!filterStart.isEmpty() && !filterEnd.isEmpty()) {
                return "Período personalizado (" + formatDateBR(filterStart) + " a " + formatDateBR(filterEnd) + ")";
            }
            if (!filterStart.isEmpty()) return "A partir de " + formatDateBR(filterStart);
            if (!filterEnd.isEmpty()) return "Até " + formatDateBR(filterEnd);
        }
        if (src != null && !src.isEmpty()) {
            String minD = src.get(0).optString("date");
            String maxD = minD;
            for (JSONObject t : src) {
                String d = t.optString("date");
                if (d.compareTo(minD) < 0) minD = d;
                if (d.compareTo(maxD) > 0) maxD = d;
            }
            if (!minD.isEmpty() && !maxD.isEmpty()) {
                return ("all".equals(scope) ? "Todos os lançamentos" : "Período filtrado") + " (" + formatDateBR(minD) + " a " + formatDateBR(maxD) + ")";
            }
        }
        return "all".equals(scope) ? "Todos os lançamentos" : "Lançamentos filtrados";
    }

    private String pdfFitText(Paint p, String str, float maxW) {
        String s = str == null ? "" : str;
        if (p.measureText(s) <= maxW) return s;
        while (s.length() > 1 && p.measureText(s + "...") > maxW) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "...";
    }

    private void pdfDrawTextVC(Canvas c, Paint p, String text, float x, float cy) {
        Paint.FontMetrics fm = p.getFontMetrics();
        float base = cy - (fm.ascent + fm.descent) / 2f;
        c.drawText(text, x, base, p);
    }

    private void addPdfHeroHeader(List<PdfDraw> ops, final String mainTitle, final String subtitle, final String periodText, final String countText, final String issued, final int pageW, final float ml, final float mr) {
        ops.add(new PdfDraw() {
            @Override public void draw(Canvas c, Paint p) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF2D2A2E); c.drawRect(0, 0, pageW, 74, p);
                p.setColor(0xFFFFD866); c.drawRect(0, 74, pageW, 77.5f, p);
                p.setTextAlign(Paint.Align.LEFT);
                p.setColor(0xFFFFFFFF); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(20);
                pdfDrawTextVC(c, p, pdfFitText(p, mainTitle, 340), ml, 27);
                p.setColor(0xFFD4D2D5); p.setTypeface(Typeface.DEFAULT); p.setTextSize(10);
                pdfDrawTextVC(c, p, pdfFitText(p, subtitle, 340), ml, 46);
                p.setColor(0xFFFFD866); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(8.5f);
                pdfDrawTextVC(c, p, pdfFitText(p, periodText, 340), ml, 61);
                p.setTextAlign(Paint.Align.RIGHT);
                p.setColor(0xFFE6E4E7); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(8.5f);
                pdfDrawTextVC(c, p, countText, pageW - mr, 44);
                p.setColor(0xFFB8B6B9); p.setTypeface(Typeface.DEFAULT); p.setTextSize(8);
                pdfDrawTextVC(c, p, "Emitido em " + issued, pageW - mr, 60);
            }
        });
    }

    private void addPdfCompactHeader(List<PdfDraw> ops, final String leftTitle, final String rightLabel, final int pageW, final float ml, final float mr) {
        ops.add(new PdfDraw() {
            @Override public void draw(Canvas c, Paint p) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF2D2A2E); c.drawRect(0, 0, pageW, 44, p);
                p.setColor(0xFFFFD866); c.drawRect(0, 44, pageW, 47, p);
                p.setTextAlign(Paint.Align.LEFT);
                p.setColor(0xFFFFFFFF); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(12);
                pdfDrawTextVC(c, p, pdfFitText(p, leftTitle, 320), ml, 22);
                p.setTextAlign(Paint.Align.RIGHT);
                p.setColor(0xFFFFD866); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(8.5f);
                pdfDrawTextVC(c, p, pdfFitText(p, rightLabel, 210), pageW - mr, 22);
            }
        });
    }

    private void addPdfAccentBar(List<PdfDraw> ops, final float y, final float ml, final float cw, final int bg, final int accent,
                                 final String leftText, final String catText, final String countText, final String totalText, final int totalCol) {
        ops.add(new PdfDraw() {
            @Override public void draw(Canvas c, Paint p) {
                float h = 23f;
                p.setStyle(Paint.Style.FILL); p.setColor(bg); c.drawRect(ml, y, ml + cw, y + h, p);
                p.setColor(accent); c.drawRect(ml, y, ml + 3.5f, y + h, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.6f); p.setColor(0xFFE5E3E6); c.drawRect(ml, y, ml + cw, y + h, p);
                p.setStyle(Paint.Style.FILL);
                p.setTextAlign(Paint.Align.LEFT);
                p.setColor(0xFF2D2A2E); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(9.5f);
                float maxLeft = (catText != null && !catText.isEmpty()) ? 235f : 320f;
                String lt = pdfFitText(p, leftText, maxLeft);
                pdfDrawTextVC(c, p, lt, ml + 11, y + h / 2f);
                if (catText != null && !catText.isEmpty()) {
                    float lx = ml + 11 + p.measureText(lt) + 8;
                    p.setColor(0xFF6E6C6F); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(8);
                    pdfDrawTextVC(c, p, pdfFitText(p, "• " + catText, Math.max(40, ml + 350 - lx)), lx, y + h / 2f);
                }
                p.setTextAlign(Paint.Align.RIGHT);
                p.setColor(totalCol); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(9.5f);
                pdfDrawTextVC(c, p, totalText, ml + cw - 10, y + h / 2f);
                float tw = p.measureText(totalText);
                p.setColor(0xFF6E6C6F); p.setTypeface(Typeface.DEFAULT); p.setTextSize(7.8f);
                pdfDrawTextVC(c, p, countText, ml + cw - 20 - tw, y + h / 2f);
            }
        });
    }

    private void addPdfTableHeader(List<PdfDraw> ops, final float y, final float ml, final float cw, final String[] labels, final float[] xs, final float[] ws, final boolean[] rightAlign) {
        ops.add(new PdfDraw() {
            @Override public void draw(Canvas c, Paint p) {
                float h = 18f;
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF2D2A2E); c.drawRect(ml, y, ml + cw, y + h, p);
                p.setColor(0xFFFFFFFF); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(7.2f);
                for (int i = 0; i < labels.length; i++) {
                    p.setTextAlign(rightAlign[i] ? Paint.Align.RIGHT : Paint.Align.LEFT);
                    float tx = rightAlign[i] ? (xs[i] + ws[i] - 8) : (xs[i] + 8);
                    pdfDrawTextVC(c, p, labels[i], tx, y + h / 2f);
                }
            }
        });
    }

    private void addPdfTableRow(List<PdfDraw> ops, final float y, final float h, final int idx, final float ml, final float cw,
                                final float[] xs, final float[] ws, final boolean[] rightAlign, final String[] vals, final int[] colors, final boolean[] bolds) {
        ops.add(new PdfDraw() {
            @Override public void draw(Canvas c, Paint p) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(idx % 2 == 1 ? 0xFFFAF9FA : 0xFFFFFFFF);
                c.drawRect(ml, y, ml + cw, y + h, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.5f); p.setColor(0xFFE5E3E6);
                c.drawLine(ml, y + h, ml + cw, y + h, p);
                p.setStyle(Paint.Style.FILL); p.setTextSize(8.2f);
                for (int i = 0; i < vals.length; i++) {
                    p.setColor(colors != null && colors[i] != 0 ? colors[i] : 0xFF2D2A2E);
                    p.setTypeface(bolds != null && bolds[i] ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                    p.setTextAlign(rightAlign[i] ? Paint.Align.RIGHT : Paint.Align.LEFT);
                    float tx = rightAlign[i] ? (xs[i] + ws[i] - 8) : (xs[i] + 8);
                    pdfDrawTextVC(c, p, pdfFitText(p, vals[i], ws[i] - 16), tx, y + h / 2f);
                }
            }
        });
    }

    private byte[] buildVisualNativePdf(final String title, final String scope, final boolean grouped, final List<JSONObject> txList) {
        final int PAGE_W = 595, PAGE_H = 842;
        final float ML = 36f, MR = 36f, CW = PAGE_W - ML - MR;
        final float FOOTER_Y = PAGE_H - 38f;
        final float MAX_Y = FOOTER_Y - 12f;
        final int[] PDF_COLORS = {
            0xFFFFD866, 0xFFA9DC76, 0xFFFF6188, 0xFF78DCE8, 0xFFAB9DF2, 0xFFFC9867,
            0xFF7653B8, 0xFF0E8A9C, 0xFF4E8A26, 0xFFD93860, 0xFFF59E0B, 0xFF14B8A6
        };
        final int GREEN = 0xFF2E9E47, RED = 0xFFC72C52, PURPLE = 0xFFAB9DF2;
        final int PURPLE_BG = 0xFFEFEAF7, RED_BG = 0xFFFBECEF, GREEN_BG = 0xFFEDF6E8;
        final String issued = pdfNowLabel();

        final List<List<PdfDraw>> pages = new ArrayList<>();
        List<PdfDraw> firstOps = new ArrayList<>();
        pages.add(firstOps);
        final List<List<PdfDraw>> curHolder = new ArrayList<>();
        curHolder.add(firstOps);
        final float[] y = {0f};

        // Non-transaction scopes (Credit / Subscriptions)
        if ("credit".equals(scope) || "subscriptions".equals(scope)) {
            final boolean isCredit = "credit".equals(scope);
            final String periodLabel = isCredit ? "Compras no cartão de crédito" : "Mensalidades cadastradas";
            JSONArray srcArr = isCredit ? arr("creditPurchases") : arr("subscriptions");
            List<JSONObject> src = new ArrayList<>();
            double total = 0;
            for (int i = 0; i < srcArr.length(); i++) {
                JSONObject o = srcArr.optJSONObject(i);
                if (o != null) { src.add(o); total += isCredit ? o.optDouble("totalAmount") : o.optDouble("amount"); }
            }
            addPdfHeroHeader(curHolder.get(0), title, isCredit ? "Relatório de Cartão de Crédito" : "Relatório de Mensalidades", periodLabel, src.size() + " registro(s)", issued, PAGE_W, ML, MR);
            y[0] = 92f;
            final String[] labels = isCredit ? new String[]{"CARTÃO", "DESCRIÇÃO", "CATEGORIA", "PARC.", "TOTAL"} : new String[]{"VENC.", "DESCRIÇÃO", "PAGAMENTO", "STATUS", "VALOR"};
            final float[] xs = isCredit ? new float[]{ML, ML + 96, ML + 281, ML + 381, ML + 435} : new float[]{ML, ML + 52, ML + 237, ML + 339, ML + 435};
            final float[] ws = isCredit ? new float[]{96, 185, 100, 54, 88} : new float[]{52, 185, 102, 96, 88};
            final boolean[] ra = {false, false, false, isCredit, true};
            addPdfTableHeader(curHolder.get(0), y[0], ML, CW, labels, xs, ws, ra);
            y[0] += 18f;
            for (int i = 0; i < src.size(); i++) {
                if (y[0] + 18f > MAX_Y) {
                    List<PdfDraw> np = new ArrayList<>(); pages.add(np); curHolder.set(0, np);
                    addPdfCompactHeader(np, "Finanças — " + (isCredit ? "Cartão de Crédito" : "Mensalidades"), periodLabel, PAGE_W, ML, MR);
                    y[0] = 64f;
                    addPdfTableHeader(np, y[0], ML, CW, labels, xs, ws, ra);
                    y[0] += 18f;
                }
                JSONObject it = src.get(i);
                if (isCredit) {
                    JSONObject card = findById("creditCards", it.optInt("cardId"));
                    addPdfTableRow(curHolder.get(0), y[0], 18f, i, ML, CW, xs, ws, ra,
                        new String[]{card != null ? card.optString("name") : "Cartão", it.optString("desc"), it.optString("category", "Outros"), it.optInt("installments", 1) + "x", fmtMoney(it.optDouble("totalAmount"))},
                        new int[]{0, 0, 0, 0, RED}, new boolean[]{false, false, false, false, true});
                } else {
                    addPdfTableRow(curHolder.get(0), y[0], 18f, i, ML, CW, xs, ws, ra,
                        new String[]{"Dia " + it.optInt("dueDay", 1), it.optString("desc"), payMethodLabel(it.optString("paymentMethod")), it.optBoolean("active", true) ? "Ativa" : "Pausada", fmtMoney(it.optDouble("amount"))},
                        new int[]{0, 0, 0, 0, RED}, new boolean[]{false, false, false, false, true});
                }
                y[0] += 18f;
            }
            if (src.isEmpty()) {
                final float ey = y[0];
                curHolder.get(0).add(new PdfDraw() {
                    @Override public void draw(Canvas c, Paint p) {
                        p.setStyle(Paint.Style.FILL); p.setColor(0xFFF7F6F7); c.drawRect(ML, ey, ML + CW, ey + 38, p);
                        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.8f); p.setColor(0xFFE0DCE0); c.drawRect(ML, ey, ML + CW, ey + 38, p);
                        p.setStyle(Paint.Style.FILL); p.setColor(0xFF6E6C6F); p.setTextSize(9); p.setTypeface(Typeface.DEFAULT); p.setTextAlign(Paint.Align.LEFT);
                        pdfDrawTextVC(c, p, "Nenhum registro encontrado.", ML + 12, ey + 19);
                    }
                });
                y[0] += 44f;
            }
            y[0] += 8f;
            if (y[0] + 26f > MAX_Y) {
                List<PdfDraw> np = new ArrayList<>(); pages.add(np); curHolder.set(0, np);
                addPdfCompactHeader(np, "Finanças — Total", periodLabel, PAGE_W, ML, MR);
                y[0] = 64f;
            }
            final float ty = y[0];
            final String totLabel = "Total (" + src.size() + " registro" + (src.size() == 1 ? "" : "s") + ")";
            final String totVal = fmtMoney(total);
            curHolder.get(0).add(new PdfDraw() {
                @Override public void draw(Canvas c, Paint p) {
                    p.setStyle(Paint.Style.FILL); p.setColor(0xFFF7F6F7); c.drawRect(ML, ty, ML + CW, ty + 26, p);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.8f); p.setColor(0xFFE0DCE0); c.drawRect(ML, ty, ML + CW, ty + 26, p);
                    p.setStyle(Paint.Style.FILL); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(9.2f);
                    p.setColor(0xFF2D2A2E); p.setTextAlign(Paint.Align.LEFT); pdfDrawTextVC(c, p, totLabel, ML + 12, ty + 13);
                    p.setColor(RED); p.setTextAlign(Paint.Align.RIGHT); pdfDrawTextVC(c, p, totVal, ML + CW - 12, ty + 13);
                }
            });
            return renderPdfPages(pages, PAGE_W, PAGE_H, ML, MR, FOOTER_Y, issued);
        }

        // Transaction Scopes (filtered / month / all)
        double totalInc = 0, totalExp = 0;
        List<JSONObject> incList = new ArrayList<>(), expList = new ArrayList<>();
        Map<String, PdfCatStat> expCatMap = new HashMap<>(), incCatMap = new HashMap<>();
        for (JSONObject t : txList) {
            double amt = t.optDouble("amount");
            String cat = t.optString("category", "Outros");
            if (cat.isEmpty()) cat = "Outros";
            if ("income".equals(t.optString("type"))) {
                totalInc += amt; incList.add(t);
                PdfCatStat cs = incCatMap.get(cat);
                if (cs == null) { cs = new PdfCatStat(cat); incCatMap.put(cat, cs); }
                cs.total += amt; cs.count++;
            } else {
                totalExp += amt; expList.add(t);
                PdfCatStat cs = expCatMap.get(cat);
                if (cs == null) { cs = new PdfCatStat(cat); expCatMap.put(cat, cs); }
                cs.total += amt; cs.count++;
            }
        }
        final double bal = totalInc - totalExp;
        final String periodLabel = pdfPeriodLabel(scope, txList);
        final String contHeader = "Finanças — Lançamentos" + (grouped ? " (Agrupado)" : "");

        addPdfHeroHeader(curHolder.get(0), title, "Relatório de Lançamentos • " + (grouped ? "Agrupado por descrição" : "Lista detalhada"), periodLabel, txList.size() + " lançamento(s)", issued, PAGE_W, ML, MR);
        y[0] = 92f;

        // 3 KPI Summary Cards
        final float ky = y[0], kGap = 10f, kW = (CW - kGap * 2f) / 3f, kH = 54f;
        final String kInc = fmtMoney(totalInc), kExp = fmtMoney(totalExp);
        final String kBal = bal < 0 ? "-" + fmtMoney(Math.abs(bal)) : fmtMoney(bal);
        final int kBalCol = bal >= 0 ? GREEN : RED;
        curHolder.get(0).add(new PdfDraw() {
            @Override public void draw(Canvas c, Paint p) {
                String[] lbls = {"RECEITAS NO PERÍODO", "DESPESAS NO PERÍODO", "SALDO DO PERÍODO"};
                String[] vals = {kInc, kExp, kBal};
                int[] cols = {GREEN, RED, kBalCol};
                for (int i = 0; i < 3; i++) {
                    float kx = ML + i * (kW + kGap);
                    p.setStyle(Paint.Style.FILL); p.setColor(0xFFF7F6F7); c.drawRect(kx, ky, kx + kW, ky + kH, p);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.8f); p.setColor(0xFFE0DCE0); c.drawRect(kx, ky, kx + kW, ky + kH, p);
                    p.setStyle(Paint.Style.FILL); p.setColor(cols[i]); c.drawRect(kx, ky, kx + kW, ky + 3, p);
                    p.setTextAlign(Paint.Align.LEFT);
                    p.setColor(0xFF6E6C6F); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(7.2f);
                    pdfDrawTextVC(c, p, lbls[i], kx + 12, ky + 18);
                    p.setColor(cols[i]); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(14.5f);
                    pdfDrawTextVC(c, p, pdfFitText(p, vals[i], kW - 24), kx + 12, ky + 39);
                }
            }
        });
        y[0] += kH + 18f;

        if (txList.isEmpty()) {
            final float ey = y[0];
            curHolder.get(0).add(new PdfDraw() {
                @Override public void draw(Canvas c, Paint p) {
                    p.setStyle(Paint.Style.FILL); p.setColor(0xFFF7F6F7); c.drawRect(ML, ey, ML + CW, ey + 42, p);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.8f); p.setColor(0xFFE0DCE0); c.drawRect(ML, ey, ML + CW, ey + 42, p);
                    p.setStyle(Paint.Style.FILL); p.setColor(0xFF6E6C6F); p.setTextSize(9); p.setTypeface(Typeface.DEFAULT); p.setTextAlign(Paint.Align.LEFT);
                    pdfDrawTextVC(c, p, "Nenhum lançamento encontrado no período selecionado.", ML + 14, ey + 21);
                }
            });
            y[0] += 50f;
        } else if (grouped) {
            for (int sec = 0; sec < 2; sec++) {
                boolean isInc = (sec == 0);
                List<JSONObject> items = isInc ? incList : expList;
                if (items.isEmpty()) continue;
                String secLabel = isInc ? "Receitas" : "Despesas";
                int secBg = isInc ? GREEN_BG : RED_BG;
                int secAcc = isInc ? GREEN : RED;
                double secTotal = 0;
                Map<String, PdfTxGroup> gMap = new LinkedHashMap<>();
                for (JSONObject t : items) {
                    secTotal += t.optDouble("amount");
                    String k = normText(t.optString("desc"));
                    PdfTxGroup g = gMap.get(k);
                    if (g == null) {
                        String cat = t.optString("category", "Outros");
                        g = new PdfTxGroup(t.optString("desc"), cat.isEmpty() ? "Outros" : cat);
                        gMap.put(k, g);
                    }
                    g.total += t.optDouble("amount");
                    g.items.add(t);
                }
                if (y[0] + 84f > MAX_Y) {
                    List<PdfDraw> np = new ArrayList<>(); pages.add(np); curHolder.set(0, np);
                    addPdfCompactHeader(np, contHeader, periodLabel, PAGE_W, ML, MR);
                    y[0] = 64f;
                }
                addPdfAccentBar(curHolder.get(0), y[0], ML, CW, secBg, secAcc, secLabel, "",
                    items.size() + " lançamento" + (items.size() == 1 ? "" : "s"),
                    (isInc ? "+" : "-") + fmtMoney(Math.abs(secTotal)), secAcc);
                y[0] += 31f;

                List<PdfTxGroup> repeated = new ArrayList<>();
                List<JSONObject> singles = new ArrayList<>();
                for (PdfTxGroup g : gMap.values()) {
                    if (g.items.size() >= 2) {
                        Collections.sort(g.items, new Comparator<JSONObject>() {
                            @Override public int compare(JSONObject a, JSONObject b) {
                                int cmp = b.optString("date").compareTo(a.optString("date"));
                                return cmp != 0 ? cmp : Integer.compare(b.optInt("id"), a.optInt("id"));
                            }
                        });
                        repeated.add(g);
                    } else {
                        singles.add(g.items.get(0));
                    }
                }
                Collections.sort(repeated, new Comparator<PdfTxGroup>() {
                    @Override public int compare(PdfTxGroup a, PdfTxGroup b) {
                        int cmp = Double.compare(b.total, a.total);
                        return cmp != 0 ? cmp : a.desc.compareToIgnoreCase(b.desc);
                    }
                });
                Collections.sort(singles, new Comparator<JSONObject>() {
                    @Override public int compare(JSONObject a, JSONObject b) {
                        int cmp = b.optString("date").compareTo(a.optString("date"));
                        return cmp != 0 ? cmp : Integer.compare(b.optInt("id"), a.optInt("id"));
                    }
                });

                String[] gLbls = {"DATA", "VALOR"};
                float[] gXs = {ML, ML + CW - 160f};
                float[] gWs = {CW - 160f, 160f};
                boolean[] gRa = {false, true};
                for (PdfTxGroup g : repeated) {
                    if (y[0] + 66f > MAX_Y) {
                        List<PdfDraw> np = new ArrayList<>(); pages.add(np); curHolder.set(0, np);
                        addPdfCompactHeader(np, contHeader, periodLabel, PAGE_W, ML, MR);
                        y[0] = 64f;
                    }
                    String gCount = g.items.size() + " lançamentos";
                    String gTot = (isInc ? "+" : "-") + fmtMoney(Math.abs(g.total));
                    addPdfAccentBar(curHolder.get(0), y[0], ML, CW, PURPLE_BG, PURPLE, g.desc, g.category, gCount, gTot, secAcc);
                    y[0] += 23f;
                    addPdfTableHeader(curHolder.get(0), y[0], ML, CW, gLbls, gXs, gWs, gRa);
                    y[0] += 18f;
                    for (int i = 0; i < g.items.size(); i++) {
                        if (y[0] + 17f > MAX_Y) {
                            List<PdfDraw> np = new ArrayList<>(); pages.add(np); curHolder.set(0, np);
                            addPdfCompactHeader(np, contHeader, periodLabel, PAGE_W, ML, MR);
                            y[0] = 64f;
                            addPdfAccentBar(np, y[0], ML, CW, PURPLE_BG, PURPLE, g.desc + " (cont.)", g.category, gCount, gTot, secAcc);
                            y[0] += 23f;
                            addPdfTableHeader(np, y[0], ML, CW, gLbls, gXs, gWs, gRa);
                            y[0] += 18f;
                        }
                        JSONObject it = g.items.get(i);
                        addPdfTableRow(curHolder.get(0), y[0], 17f, i, ML, CW, gXs, gWs, gRa,
                            new String[]{formatDateBR(it.optString("date")), (isInc ? "+" : "-") + fmtMoney(Math.abs(it.optDouble("amount")))},
                            new int[]{0, secAcc}, new boolean[]{false, true});
                        y[0] += 17f;
                    }
                    y[0] += 10f;
                }

                if (!singles.isEmpty()) {
                    double sTot = 0;
                    for (JSONObject it : singles) sTot += it.optDouble("amount");
                    String[] sLbls = {"DATA", "DESCRIÇÃO", "CATEGORIA", "VALOR"};
                    float[] sXs = {ML, ML + 72, ML + 310, ML + 428};
                    float[] sWs = {72, 238, 118, 95};
                    boolean[] sRa = {false, false, false, true};
                    if (y[0] + 66f > MAX_Y) {
                        List<PdfDraw> np = new ArrayList<>(); pages.add(np); curHolder.set(0, np);
                        addPdfCompactHeader(np, contHeader, periodLabel, PAGE_W, ML, MR);
                        y[0] = 64f;
                    }
                    addPdfAccentBar(curHolder.get(0), y[0], ML, CW, PURPLE_BG, PURPLE,
                        secLabel + " • Outros Lançamentos (Únicos)", "",
                        singles.size() + " lançamento" + (singles.size() == 1 ? "" : "s"),
                        (isInc ? "+" : "-") + fmtMoney(Math.abs(sTot)), secAcc);
                    y[0] += 23f;
                    addPdfTableHeader(curHolder.get(0), y[0], ML, CW, sLbls, sXs, sWs, sRa);
                    y[0] += 18f;
                    for (int i = 0; i < singles.size(); i++) {
                        if (y[0] + 17.5f > MAX_Y) {
                            List<PdfDraw> np = new ArrayList<>(); pages.add(np); curHolder.set(0, np);
                            addPdfCompactHeader(np, contHeader, periodLabel, PAGE_W, ML, MR);
                            y[0] = 64f;
                            addPdfTableHeader(np, y[0], ML, CW, sLbls, sXs, sWs, sRa);
                            y[0] += 18f;
                        }
                        JSONObject it = singles.get(i);
                        addPdfTableRow(curHolder.get(0), y[0], 17.5f, i, ML, CW, sXs, sWs, sRa,
                            new String[]{formatDateBR(it.optString("date")), it.optString("desc"), it.optString("category", "Outros"), (isInc ? "+" : "-") + fmtMoney(Math.abs(it.optDouble("amount")))},
                            new int[]{0, 0, 0, secAcc}, new boolean[]{false, false, false, true});
                        y[0] += 17.5f;
                    }
                    y[0] += 12f;
                }
            }
        } else {
            List<JSONObject> sorted = new ArrayList<>(txList);
            Collections.sort(sorted, new Comparator<JSONObject>() {
                @Override public int compare(JSONObject a, JSONObject b) {
                    int cmp = b.optString("date").compareTo(a.optString("date"));
                    return cmp != 0 ? cmp : Integer.compare(b.optInt("id"), a.optInt("id"));
                }
            });
            String[] dLbls = {"DATA", "DESCRIÇÃO", "CATEGORIA", "TIPO", "VALOR"};
            float[] dXs = {ML, ML + 68, ML + 264, ML + 372, ML + 432};
            float[] dWs = {68, 196, 108, 60, 91};
            boolean[] dRa = {false, false, false, false, true};
            addPdfTableHeader(curHolder.get(0), y[0], ML, CW, dLbls, dXs, dWs, dRa);
            y[0] += 18f;
            for (int i = 0; i < sorted.size(); i++) {
                if (y[0] + 17.5f > MAX_Y) {
                    List<PdfDraw> np = new ArrayList<>(); pages.add(np); curHolder.set(0, np);
                    addPdfCompactHeader(np, contHeader, periodLabel, PAGE_W, ML, MR);
                    y[0] = 64f;
                    addPdfTableHeader(np, y[0], ML, CW, dLbls, dXs, dWs, dRa);
                    y[0] += 18f;
                }
                JSONObject it = sorted.get(i);
                boolean isInc = "income".equals(it.optString("type"));
                int tc = isInc ? GREEN : RED;
                addPdfTableRow(curHolder.get(0), y[0], 17.5f, i, ML, CW, dXs, dWs, dRa,
                    new String[]{formatDateBR(it.optString("date")), it.optString("desc"), it.optString("category", "Outros"), isInc ? "Receita" : "Despesa", (isInc ? "+" : "-") + fmtMoney(Math.abs(it.optDouble("amount")))},
                    new int[]{0, 0, 0, tc, tc}, new boolean[]{false, false, false, true, true});
                y[0] += 17.5f;
            }
            y[0] += 10f;
        }

        // Total líquido strip
        if (y[0] + 32f > MAX_Y) {
            List<PdfDraw> np = new ArrayList<>(); pages.add(np); curHolder.set(0, np);
            addPdfCompactHeader(np, contHeader, periodLabel, PAGE_W, ML, MR);
            y[0] = 64f;
        }
        final float tly = y[0];
        final String tlLeft = "Total líquido (" + txList.size() + " lançamento" + (txList.size() == 1 ? "" : "s") + ")";
        curHolder.get(0).add(new PdfDraw() {
            @Override public void draw(Canvas c, Paint p) {
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFF7F6F7); c.drawRect(ML, tly, ML + CW, tly + 26, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.8f); p.setColor(0xFFE0DCE0); c.drawRect(ML, tly, ML + CW, tly + 26, p);
                p.setStyle(Paint.Style.FILL); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(9);
                p.setColor(0xFF2D2A2E); p.setTextAlign(Paint.Align.LEFT); pdfDrawTextVC(c, p, tlLeft, ML + 12, tly + 13);
                p.setColor(kBalCol); p.setTextAlign(Paint.Align.RIGHT); pdfDrawTextVC(c, p, kBal, ML + CW - 12, tly + 13);
            }
        });

        // Two final chart pages: Despesas, then Receitas
        for (int cp = 0; cp < 2; cp++) {
            final boolean isInc = (cp == 1);
            final int accent = isInc ? GREEN : RED;
            final String kindTitle = isInc ? "Receitas" : "Despesas";
            final String kindEmpty = isInc ? "Nenhuma receita registrada no período selecionado." : "Nenhuma despesa registrada no período selecionado.";
            final double totalVal = isInc ? totalInc : totalExp;
            final List<PdfCatStat> cats = new ArrayList<>((isInc ? incCatMap : expCatMap).values());
            Collections.sort(cats, new Comparator<PdfCatStat>() {
                @Override public int compare(PdfCatStat a, PdfCatStat b) { return Double.compare(b.total, a.total); }
            });

            List<PdfDraw> chartOps = new ArrayList<>();
            pages.add(chartOps);
            addPdfCompactHeader(chartOps, "Finanças — " + kindTitle + " por Categoria", periodLabel, PAGE_W, ML, MR);
            float cy = 64f;

            if (cats.isEmpty() || totalVal <= 0) {
                final float ecy = cy;
                chartOps.add(new PdfDraw() {
                    @Override public void draw(Canvas c, Paint p) {
                        p.setStyle(Paint.Style.FILL); p.setColor(0xFFF7F6F7); c.drawRect(ML, ecy, ML + CW, ecy + 62, p);
                        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.8f); p.setColor(0xFFE0DCE0); c.drawRect(ML, ecy, ML + CW, ecy + 62, p);
                        p.setStyle(Paint.Style.FILL); p.setColor(accent); c.drawRect(ML, ecy, ML + CW, ecy + 3, p);
                        p.setTextAlign(Paint.Align.LEFT); p.setColor(0xFF2D2A2E); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(12);
                        pdfDrawTextVC(c, p, kindTitle + " por Categoria", ML + 16, ecy + 23);
                        p.setColor(0xFF6E6C6F); p.setTypeface(Typeface.DEFAULT); p.setTextSize(9);
                        pdfDrawTextVC(c, p, kindEmpty, ML + 16, ecy + 43);
                    }
                });
                continue;
            }

            final float cardTop = cy, cardH = 228f;
            chartOps.add(new PdfDraw() {
                @Override public void draw(Canvas c, Paint p) {
                    p.setStyle(Paint.Style.FILL); p.setColor(0xFFF7F6F7); c.drawRect(ML, cardTop, ML + CW, cardTop + cardH, p);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.8f); p.setColor(0xFFE0DCE0); c.drawRect(ML, cardTop, ML + CW, cardTop + cardH, p);
                    p.setStyle(Paint.Style.FILL); p.setColor(accent); c.drawRect(ML, cardTop, ML + CW, cardTop + 3, p);

                    p.setTextAlign(Paint.Align.LEFT); p.setColor(0xFF2D2A2E); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(12);
                    pdfDrawTextVC(c, p, "Distribuição de " + kindTitle + " por Categoria", ML + 16, cardTop + 22);
                    p.setTextAlign(Paint.Align.RIGHT); p.setColor(0xFF6E6C6F); p.setTypeface(Typeface.DEFAULT); p.setTextSize(8.5f);
                    pdfDrawTextVC(c, p, cats.size() + " categoria(s) • Total: " + fmtMoney(totalVal), ML + CW - 16, cardTop + 22);

                    // Vector Donut
                    float dCx = ML + 112f, dCy = cardTop + 128f, dR = 63.5f, dThick = 25f;
                    RectF oval = new RectF(dCx - dR, dCy - dR, dCx + dR, dCy + dR);
                    float startA = -90f;
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(dThick);
                    p.setStrokeCap(Paint.Cap.BUTT);
                    for (int i = 0; i < cats.size(); i++) {
                        float sweep = (float) ((cats.get(i).total / totalVal) * 360.0);
                        p.setColor(PDF_COLORS[i % PDF_COLORS.length]);
                        c.drawArc(oval, startA, sweep, false, p);
                        startA += sweep;
                    }
                    // Subtle white separator lines between slices
                    if (cats.size() > 1) {
                        p.setColor(0xFFFFFFFF);
                        p.setStrokeWidth(1.6f);
                        float sepA = -90f;
                        for (int i = 0; i < cats.size(); i++) {
                            double rad = Math.toRadians(sepA);
                            float cos = (float) Math.cos(rad), sin = (float) Math.sin(rad);
                            c.drawLine(dCx + cos * (dR - dThick / 2f - 1), dCy + sin * (dR - dThick / 2f - 1),
                                       dCx + cos * (dR + dThick / 2f + 1), dCy + sin * (dR + dThick / 2f + 1), p);
                            sepA += (float) ((cats.get(i).total / totalVal) * 360.0);
                        }
                    }
                    // Inner white circle
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0xFFFFFFFF);
                    c.drawCircle(dCx, dCy, dR - dThick / 2f, p);
                    p.setTextAlign(Paint.Align.CENTER);
                    p.setColor(0xFF6E6C6F); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(7.2f);
                    pdfDrawTextVC(c, p, "TOTAL " + kindTitle.toUpperCase(Locale.US), dCx, dCy - 9);
                    p.setColor(accent); p.setTextSize(12);
                    pdfDrawTextVC(c, p, pdfFitText(p, fmtMoney(totalVal), (dR - dThick / 2f) * 1.8f), dCx, dCy + 8);

                    // Legend
                    float legX = ML + 218f, legW = CW - 234f;
                    int maxLeg = Math.min(10, cats.size());
                    float legStep = maxLeg > 7 ? 15.5f : 19f;
                    float ly = cardTop + 54f;
                    for (int i = 0; i < maxLeg; i++) {
                        PdfCatStat st = cats.get(i);
                        String pct = String.format(Locale.US, "%.1f", (st.total / totalVal) * 100.0);
                        p.setColor(PDF_COLORS[i % PDF_COLORS.length]);
                        c.drawRect(legX, ly - 4.5f, legX + 9, ly + 4.5f, p);
                        p.setTextAlign(Paint.Align.LEFT);
                        p.setColor(0xFF2D2A2E); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(8.5f);
                        pdfDrawTextVC(c, p, pdfFitText(p, st.cat + " (" + pct + "%)", legW - 86), legX + 14, ly);
                        p.setTextAlign(Paint.Align.RIGHT);
                        pdfDrawTextVC(c, p, fmtMoney(st.total), legX + legW, ly);
                        ly += legStep;
                    }
                    if (cats.size() > maxLeg) {
                        p.setTextAlign(Paint.Align.LEFT);
                        p.setColor(0xFF6E6C6F); p.setTypeface(Typeface.DEFAULT); p.setTextSize(7.5f);
                        pdfDrawTextVC(c, p, "+" + (cats.size() - maxLeg) + " categoria(s) na tabela abaixo", legX + 14, ly);
                    }
                }
            });

            cy += cardH + 18f;
            String[] pLbls = {"CATEGORIA", "PARTICIPAÇÃO", "QTD", "TOTAL"};
            float[] pXs = {ML, ML + 186, ML + 391, ML + 433};
            float[] pWs = {186, 205, 42, 90};
            boolean[] pRa = {false, false, true, true};
            addPdfTableHeader(chartOps, cy, ML, CW, pLbls, pXs, pWs, pRa);
            cy += 18f;
            for (int i = 0; i < cats.size(); i++) {
                if (cy + 22f > MAX_Y) {
                    chartOps = new ArrayList<>();
                    pages.add(chartOps);
                    addPdfCompactHeader(chartOps, "Finanças — " + kindTitle + " por Categoria", periodLabel, PAGE_W, ML, MR);
                    cy = 64f;
                    addPdfTableHeader(chartOps, cy, ML, CW, pLbls, pXs, pWs, pRa);
                    cy += 18f;
                }
                final PdfCatStat st = cats.get(i);
                final int rowIdx = i;
                final float ry = cy;
                final int rowCol = PDF_COLORS[i % PDF_COLORS.length];
                final double pctNum = (st.total / totalVal) * 100.0;
                final String pctStr = String.format(Locale.US, "%.1f%%", pctNum);
                chartOps.add(new PdfDraw() {
                    @Override public void draw(Canvas c, Paint p) {
                        float rowH = 22f;
                        p.setStyle(Paint.Style.FILL);
                        p.setColor(rowIdx % 2 == 1 ? 0xFFFAF9FA : 0xFFFFFFFF);
                        c.drawRect(ML, ry, ML + CW, ry + rowH, p);
                        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.5f); p.setColor(0xFFE5E3E6);
                        c.drawLine(ML, ry + rowH, ML + CW, ry + rowH, p);
                        p.setStyle(Paint.Style.FILL);
                        p.setColor(rowCol); c.drawRect(ML + 8, ry + 6.5f, ML + 17, ry + 15.5f, p);
                        p.setTextAlign(Paint.Align.LEFT); p.setColor(0xFF2D2A2E); p.setTypeface(Typeface.DEFAULT); p.setTextSize(8.5f);
                        pdfDrawTextVC(c, p, pdfFitText(p, st.cat, 158), ML + 22, ry + rowH / 2f);
                        float barX = ML + 194f, barW = 148f, barH = 7f, by = ry + (rowH - barH) / 2f;
                        p.setColor(0xFFEAE8EC); c.drawRect(barX, by, barX + barW, by + barH, p);
                        p.setColor(rowCol); c.drawRect(barX, by, barX + Math.max(2f, (float) ((barW * pctNum) / 100.0)), by + barH, p);
                        p.setTextAlign(Paint.Align.RIGHT); p.setColor(0xFF6E6C6F); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(8);
                        pdfDrawTextVC(c, p, pctStr, ML + 383, ry + rowH / 2f);
                        p.setTypeface(Typeface.DEFAULT); p.setTextSize(8.3f);
                        pdfDrawTextVC(c, p, String.valueOf(st.count), ML + 425, ry + rowH / 2f);
                        p.setColor(accent); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(8.5f);
                        pdfDrawTextVC(c, p, fmtMoney(st.total), ML + CW - 8, ry + rowH / 2f);
                    }
                });
                cy += 22f;
            }
        }

        return renderPdfPages(pages, PAGE_W, PAGE_H, ML, MR, FOOTER_Y, issued);
    }

    private byte[] renderPdfPages(List<List<PdfDraw>> pages, int pageW, int pageH, float ml, float mr, float footerY, String issued) {
        PdfDocument doc = new PdfDocument();
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int totalPages = pages.size();
        for (int pg = 0; pg < totalPages; pg++) {
            PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(pageW, pageH, pg + 1).create();
            PdfDocument.Page page = doc.startPage(info);
            Canvas c = page.getCanvas();
            c.drawColor(0xFFFFFFFF);
            for (PdfDraw op : pages.get(pg)) op.draw(c, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.8f); p.setColor(0xFFE5E3E6);
            c.drawLine(ml, footerY, pageW - mr, footerY, p);
            p.setStyle(Paint.Style.FILL); p.setColor(0xFF6E6C6F); p.setTypeface(Typeface.DEFAULT); p.setTextSize(8);
            p.setTextAlign(Paint.Align.LEFT);
            pdfDrawTextVC(c, p, "Finanças • Gerado em " + issued, ml, footerY + 14);
            p.setTextAlign(Paint.Align.RIGHT);
            pdfDrawTextVC(c, p, "Página " + (pg + 1) + " de " + totalPages, pageW - mr, footerY + 14);
            doc.finishPage(page);
        }
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try { doc.writeTo(bos); } catch (IOException ignored) {}
        doc.close();
        return bos.toByteArray();
    }

    private byte[] buildCsvBytes(String scope) {
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        if ("all".equals(scope) || "filtered".equals(scope)) {
            sb.append("Data;Descrição;Categoria;Tipo;Valor\r\n");
            List<JSONObject> src;
            if ("filtered".equals(scope)) src = getFilteredTransactions();
            else {
                src = new ArrayList<>();
                JSONArray a = arr("transactions");
                for (int i = 0; i < a.length(); i++) src.add(a.optJSONObject(i));
            }
            for (JSONObject t : src) {
                sb.append(csvCell(formatDateBR(t.optString("date")))).append(';')
                  .append(csvCell(t.optString("desc"))).append(';')
                  .append(csvCell(t.optString("category"))).append(';')
                  .append(csvCell("income".equals(t.optString("type")) ? "Receita" : "Despesa")).append(';')
                  .append(csvCell(String.format(Locale.US, "%.2f", t.optDouble("amount")).replace(".", ","))).append("\r\n");
            }
        } else if ("credit".equals(scope)) {
            sb.append("Cartão;Descrição;Categoria;Início;Parcelas;Total\r\n");
            JSONArray ps = arr("creditPurchases");
            for (int i = 0; i < ps.length(); i++) {
                JSONObject p = ps.optJSONObject(i);
                JSONObject c = findById("creditCards", p.optInt("cardId"));
                sb.append(csvCell(c != null ? c.optString("name") : "Cartão")).append(';')
                  .append(csvCell(p.optString("desc"))).append(';')
                  .append(csvCell(p.optString("category"))).append(';')
                  .append(csvCell(formatYM(p.optString("startMonth")))).append(';')
                  .append(p.optInt("installments")).append(';')
                  .append(csvCell(String.format(Locale.US, "%.2f", p.optDouble("totalAmount")).replace(".", ","))).append("\r\n");
            }
        } else {
            sb.append("Descrição;Categoria;Vencimento;Pagamento;Valor;Status\r\n");
            JSONArray ss = arr("subscriptions");
            for (int i = 0; i < ss.length(); i++) {
                JSONObject s = ss.optJSONObject(i);
                sb.append(csvCell(s.optString("desc"))).append(';')
                  .append(csvCell(s.optString("category"))).append(';')
                  .append(csvCell("Dia " + s.optInt("dueDay"))).append(';')
                  .append(csvCell(payMethodLabel(s.optString("paymentMethod")))).append(';')
                  .append(csvCell(String.format(Locale.US, "%.2f", s.optDouble("amount")).replace(".", ","))).append(';')
                  .append(csvCell(s.optBoolean("active", true) ? "Ativa" : "Pausada")).append("\r\n");
            }
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String csvCell(String s) {
        return "\"" + (s == null ? "" : s.replace("\"", "\"\"")) + "\"";
    }

    private void startCreateDocument(String mime, String filename, int reqCode) {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(mime);
        intent.putExtra(Intent.EXTRA_TITLE, filename);
        startActivityForResult(intent, reqCode);
    }

    @Override
    protected void onActivityResult(final int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        if (requestCode == REQ_EXPORT_JSON) {
            final boolean[] ok = {false};
            runWithLoading("Exportando backup JSON...", new Runnable() {
                @Override public void run() {
                    try {
                        writeUriBytes(uri, state.toString().getBytes(StandardCharsets.UTF_8));
                        ok[0] = true;
                    } catch (Exception ignored) {}
                }
            }, new Runnable() {
                @Override public void run() {
                    showToast(ok[0] ? "Backup JSON v3 exportado" : "Erro ao exportar arquivo", ok[0] ? "success" : "cancel");
                }
            });
        } else if (requestCode == REQ_IMPORT_JSON) {
            final String[] rawOut = {null};
            runWithLoading("Lendo arquivo JSON...", new Runnable() {
                @Override public void run() {
                    try {
                        rawOut[0] = readUriString(uri);
                    } catch (Exception ignored) {}
                }
            }, new Runnable() {
                @Override public void run() {
                    if (rawOut[0] != null) promptImportJsonMode(rawOut[0]);
                    else showToast("Erro ao ler arquivo", "cancel");
                }
            });
        } else if (requestCode == REQ_EXPORT_CSV) {
            final String scopeSnap = csvScope;
            final boolean[] ok = {false};
            runWithLoading("Exportando planilha CSV...", new Runnable() {
                @Override public void run() {
                    try {
                        writeUriBytes(uri, buildCsvBytes(scopeSnap));
                        ok[0] = true;
                    } catch (Exception ignored) {}
                }
            }, new Runnable() {
                @Override public void run() {
                    showToast(ok[0] ? "CSV exportado" : "Erro ao exportar CSV", ok[0] ? "success" : "cancel");
                }
            });
        } else if (requestCode == REQ_EXPORT_PDF && pendingPdfBytes != null) {
            final byte[] pdfData = pendingPdfBytes;
            pendingPdfBytes = null;
            final boolean[] ok = {false};
            runWithLoading("Salvando arquivo PDF...", new Runnable() {
                @Override public void run() {
                    try {
                        writeUriBytes(uri, pdfData);
                        ok[0] = true;
                    } catch (Exception ignored) {}
                }
            }, new Runnable() {
                @Override public void run() {
                    showToast(ok[0] ? "PDF exportado" : "Erro ao salvar PDF", ok[0] ? "success" : "cancel");
                }
            });
        } else if (requestCode == REQ_EXPORT_PNG && pendingPngBytes != null) {
            final byte[] pngData = pendingPngBytes;
            pendingPngBytes = null;
            final boolean[] ok = {false};
            runWithLoading("Salvando imagem PNG...", new Runnable() {
                @Override public void run() {
                    try {
                        writeUriBytes(uri, pngData);
                        ok[0] = true;
                    } catch (Exception ignored) {}
                }
            }, new Runnable() {
                @Override public void run() {
                    showToast(ok[0] ? "PNG exportado" : "Erro ao salvar PNG", ok[0] ? "success" : "cancel");
                }
            });
        }
    }

    private void writeUriBytes(Uri uri, byte[] bytes) throws IOException {
        OutputStream os = getContentResolver().openOutputStream(uri);
        if (os == null) throw new IOException("OutputStream nulo");
        os.write(bytes);
        os.flush();
        os.close();
    }

    private String readUriString(Uri uri) throws IOException {
        InputStream is = getContentResolver().openInputStream(uri);
        if (is == null) throw new IOException("InputStream nulo");
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
        is.close();
        return bos.toString("UTF-8");
    }
}
