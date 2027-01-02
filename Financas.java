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

    public static final String APP_VERSION = "3.4.0";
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
        "## 3.4.0 - 2027-01-02 - 04:41: 5 mudanças\n\n" +
        "- Armazenamento Web migrado para **IndexedDB** com transição segura\n" +
        "  - Persistência da versão Web substituída de `localStorage` para **IndexedDB** (`financas_db_v1`) com fila de gravação sequencial e fallback automático caso o navegador restrinja o banco\n" +
        "  - Migração automática sem perda de dados: detecta e importa registros legados (`financas_data_v3` e `financas_welcome_seen_v2`), valida a integridade da gravação em round-trip antes de registrar a migração e preserva a cópia legada até limpeza explícita pelo usuário\n" +
        "- Ajuste de escala das bandeiras Visa e Mastercard (Web e Android)\n" +
        "  - Reduzido em 20% o tamanho da logo/bandeira **Visa** e ajustado o enquadramento e a escala da **Mastercard** para equivalência visual entre as duas bandeiras\n" +
        "- Atualização da documentação (`README.md` e Wiki) com os detalhes do armazenamento em IndexedDB\n" +
        "- Erros/bugs corrigidos nesta versão: 0\n" +
        "  - Versão e changelog sincronizados entre Web, Android e documentação\n\n" +
        "## 3.3.4 - 2026-12-31 - 06:29: 3 mudanças\n\n" +
        "- Edição de categoria nos grupos de lançamentos (Web e Android)\n" +
        "  - Formulário rápido \"Adicionar neste grupo\" passa a contar com campo editável de **Categoria** (pré-preenchido conforme o tipo selecionado e atualizado em tempo real)\n" +
        "  - Adicionado controle **Categoria do grupo** na janela do grupo para modificar e aplicar uma nova categoria a todos os lançamentos do grupo de uma só vez\n" +
        "- Erros/bugs corrigidos nesta versão: 0\n" +
        "  - Melhoria funcional sincronizada entre Web, Android e documentação\n\n" +
        "## 3.3.3 - 2026-12-31 - 06:19: 4 mudanças\n\n" +
        "- Grupos de lançamentos agora unificam despesas e receitas (Web e Android)\n" +
        "  - Agrupamento de Lançamentos (BETA) passa a agrupar registros pela descrição independente do tipo, reunindo receitas e despesas no mesmo grupo com contagem separada e saldo líquido calculado automaticamente\n" +
        "  - Janela do grupo passa a listar todas as receitas e despesas daquela descrição com totais separados de entradas, saídas e saldo do grupo\n" +
        "  - Formulário rápido \"Adicionar neste grupo\" ganha seletor de Tipo (`Despesa` ou `Receita`) com categoria e badge atualizados conforme o tipo escolhido\n" +
        "- Erros/bugs corrigidos nesta versão: 0\n" +
        "  - Melhoria funcional sincronizada entre Web, Android e documentação\n\n" +
        "## 3.3.2 - 2026-12-31 - 06:11: 3 mudanças\n\n" +
        "- Vetorização completa das 9 logos e bandeiras dos cartões (Web e Android)\n" +
        "  - Todas as logos e bandeiras enviadas (Nubank, Mercado Pago, Santander, Banco do Brasil, Caixa Econômica Federal, Bradesco, PicPay, Visa e Amex) convertidas em vetores puros (`SVG` inline na Web e `Canvas`/`Path` nativos no Android com preenchimento `EVEN_ODD` e cache em memória)\n" +
        "  - Removidas as imagens rasterizadas dos cartões e da etapa `drawable-nodpi/` do APK, garantindo nitidez em qualquer escala e adaptação automática ao contraste do cartão\n" +
        "- Erros/bugs corrigidos nesta versão: 0\n" +
        "  - Melhoria visual e estrutural sincronizada entre Web e Android\n\n" +
        "## 3.3.1 - 2026-12-31 - 05:59: 3 mudanças\n\n" +
        "- Substituição de logos e bandeiras de cartões\n" +
        "  - Identidades visuais de Nubank, Santander, Banco do Brasil, Caixa Econômica Federal, Bradesco, PicPay, Visa e Amex atualizadas conforme os modelos oficiais enviados\n" +
        "- Reordenamento e filtro por ciclo atual em Compras nos Cartões\n" +
        "  - Seção **Compras nos Cartões** movida para cima da seção de Projeção / Categorias da Fatura na aba Cartão de Crédito\n" +
        "  - Aba **Ativas** passa a exibir apenas compras com parcela ativa no ciclo do mês atual; demais compras não quitadas de ciclos futuros/outros meses passam a ser listadas na aba **Futuras**\n" +
        "- Erros/bugs corrigidos nesta versão: 0\n" +
        "  - Refinamentos visuais e de navegação de ciclo sincronizados entre Web e Android\n\n" +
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
                boolean isMixed = g.incomeCount > 0 && g.expenseCount > 0;
                double net = g.total;
                int valCol = net > 0.004 ? pal.income : (net < -0.004 ? pal.expense : pal.textMuted);
                String valPrefix = net > 0.004 ? "+ " : (net < -0.004 ? "- " : "");
                String meta = isMixed
                    ? g.count + "x (" + g.incomeCount + " rec · " + g.expenseCount + " desp) · " + formatDateBR(g.latestDate) + " · " + g.category
                    : g.count + "x · " + formatDateBR(g.latestDate) + " · " + g.category;
                target.addView(makeListItem(
                    g.desc,
                    meta,
                    valPrefix + fmtMoney(Math.abs(net)),
                    valCol,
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
        String key, desc, category, defaultType, incomeCat, expenseCat, latestDate;
        double total, incomeTotal, expenseTotal;
        int count, incomeCount, expenseCount;
        List<JSONObject> items = new ArrayList<>();
    }

    private List<TxGroup> groupTransactions(List<JSONObject> list) {
        Map<String, TxGroup> map = new LinkedHashMap<>();
        for (JSONObject t : list) {
            String key = normText(t.optString("desc"));
            TxGroup g = map.get(key);
            if (g == null) {
                g = new TxGroup();
                g.key = key;
                g.desc = t.optString("desc");
                String c = t.optString("category", "Outros");
                g.category = c.isEmpty() ? "Outros" : c;
                g.defaultType = "income".equals(t.optString("type")) ? "income" : "expense";
                g.incomeCat = "";
                g.expenseCat = "";
                g.latestDate = t.optString("date");
                map.put(key, g);
            }
            double amt = t.optDouble("amount");
            boolean isInc = "income".equals(t.optString("type"));
            String cat = t.optString("category", "Outros");
            if (isInc) {
                g.incomeTotal += amt;
                g.incomeCount++;
                if (g.incomeCat.isEmpty() && !cat.isEmpty()) g.incomeCat = cat;
            } else {
                g.expenseTotal += amt;
                g.expenseCount++;
                if (g.expenseCat.isEmpty() && !cat.isEmpty()) g.expenseCat = cat;
            }
            g.total = g.incomeTotal - g.expenseTotal;
            g.count++;
            g.items.add(t);
            String d = t.optString("date");
            if (d.compareTo(g.latestDate) > 0) {
                g.latestDate = d;
                if (!t.optString("desc").isEmpty()) g.desc = t.optString("desc");
                if (!cat.isEmpty()) g.category = cat;
                g.defaultType = isInc ? "income" : "expense";
            }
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

        final String[] baseCat = {(g.category == null || g.category.isEmpty()) ? "Outros" : g.category};
        final String[] incCat = {(g.incomeCat == null || g.incomeCat.isEmpty()) ? baseCat[0] : g.incomeCat};
        final String[] expCat = {(g.expenseCat == null || g.expenseCat.isEmpty()) ? baseCat[0] : g.expenseCat};
        final String[] draftDate = {todayISO()};
        final String[] draftType = {(g.defaultType != null && !g.defaultType.isEmpty()) ? g.defaultType : (g.expenseCount >= g.incomeCount ? "expense" : "income")};
        final boolean[] catManuallyEdited = {false};
        final boolean[] suppressCatWatch = {false};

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
        final TextView metaBadgeView = makeBadge("", pal.expenseBg, pal.expense);
        addHead.addView(metaBadgeView);
        LinearLayout.LayoutParams ahlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ahlp.bottomMargin = dp(8);
        addBox.addView(addHead, ahlp);

        final TextView typeBtn = makeSelectBtn("income".equals(draftType[0]) ? "Receita" : "Despesa", null);
        final EditText addCatEt = makeInput("Ex: Alimentação", "income".equals(draftType[0]) ? incCat[0] : expCat[0], InputType.TYPE_CLASS_TEXT);
        final Runnable syncAddBadge = new Runnable() {
            @Override public void run() {
                boolean isInc = "income".equals(draftType[0]);
                String defCat = isInc ? incCat[0] : expCat[0];
                if (!catManuallyEdited[0]) {
                    suppressCatWatch[0] = true;
                    addCatEt.setText(defCat);
                    addCatEt.setSelection(addCatEt.getText().length());
                    suppressCatWatch[0] = false;
                }
                String typed = addCatEt.getText().toString().trim();
                String c = typed.isEmpty() ? defCat : typed;
                typeBtn.setText(isInc ? "Receita" : "Despesa");
                metaBadgeView.setText(c + " · " + (isInc ? "Receita" : "Despesa"));
                metaBadgeView.setTextColor(isInc ? pal.income : pal.expense);
                metaBadgeView.setBackground(roundRect(isInc ? pal.incomeBg : pal.expenseBg, dp(99), 0, 0));
            }
        };
        addCatEt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                if (suppressCatWatch[0]) return;
                catManuallyEdited[0] = true;
                syncAddBadge.run();
            }
        });
        typeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showPicker("Tipo", new String[]{"expense", "income"}, new String[]{"Despesa", "Receita"}, draftType[0], new StrCb() {
                    @Override public void on(String val) { draftType[0] = val; syncAddBadge.run(); }
                }, v);
            }
        });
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

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setGravity(Gravity.BOTTOM);
        LinearLayout.LayoutParams f1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        f1.rightMargin = dp(6);
        row1.addView(makeFieldGroup("Tipo", typeBtn), f1);
        row1.addView(makeFieldGroup("Categoria", addCatEt), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        addBox.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setGravity(Gravity.BOTTOM);
        LinearLayout.LayoutParams f2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        f2.rightMargin = dp(6);
        row2.addView(makeFieldGroup("Data", dateBtn), f2);
        row2.addView(makeFieldGroup("Valor", amtEt), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams r2Lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        r2Lp.topMargin = dp(6);
        addBox.addView(row2, r2Lp);

        // Card inline para alterar categoria de todos os lançamentos do grupo
        LinearLayout catBox = new LinearLayout(this);
        catBox.setOrientation(LinearLayout.VERTICAL);
        catBox.setBackground(roundRect(pal.surfaceAlt, dp(10), pal.border, dp(1)));
        catBox.setPadding(dp(11), dp(11), dp(11), dp(11));
        LinearLayout.LayoutParams cblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cblp.bottomMargin = dp(10);

        LinearLayout catHead = new LinearLayout(this);
        catHead.setGravity(Gravity.CENTER_VERTICAL);
        catHead.addView(makeTitle("Categoria do grupo", 13f), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        catHead.addView(makeSub("Aplica a todos os itens"));
        LinearLayout.LayoutParams chlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chlp.bottomMargin = dp(8);
        catBox.addView(catHead, chlp);

        final EditText bulkCatEt = makeInput("Ex: Alimentação", baseCat[0], InputType.TYPE_CLASS_TEXT);
        LinearLayout catRow = new LinearLayout(this);
        catRow.setOrientation(LinearLayout.HORIZONTAL);
        catRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams bceLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        bceLp.rightMargin = dp(6);
        catRow.addView(bulkCatEt, bceLp);

        final Runnable paintList = new Runnable() {
            @Override public void run() {
                listBox.removeAllViews();
                List<JSONObject> items = new ArrayList<>();
                double incTotal = 0, expTotal = 0;
                int incCount = 0, expCount = 0;
                String gNorm = normText(g.desc);
                JSONArray all = arr("transactions");
                for (int i = 0; i < all.length(); i++) {
                    JSONObject t = all.optJSONObject(i);
                    if (t == null) continue;
                    if (gNorm.equals(normText(t.optString("desc")))) {
                        items.add(t);
                        if ("income".equals(t.optString("type"))) {
                            incTotal += t.optDouble("amount");
                            incCount++;
                        } else {
                            expTotal += t.optDouble("amount");
                            expCount++;
                        }
                    }
                }
                Collections.sort(items, new Comparator<JSONObject>() {
                    @Override public int compare(JSONObject a, JSONObject b) {
                        int cmp = b.optString("date").compareTo(a.optString("date"));
                        return cmp != 0 ? cmp : Integer.compare(b.optInt("id"), a.optInt("id"));
                    }
                });
                if (subRef[0] != null) {
                    if (incCount > 0 && expCount > 0) {
                        double net = incTotal - expTotal;
                        String sign = net > 0.004 ? "+" : (net < -0.004 ? "-" : "");
                        subRef[0].setText(items.size() + " ocorrências (" + incCount + " rec · " + expCount + " desp) · +" + fmtMoney(incTotal) + " / -" + fmtMoney(expTotal) + " · Saldo: " + sign + fmtMoney(Math.abs(net)));
                    } else if (incCount > 0) {
                        subRef[0].setText(items.size() + " ocorrência" + (items.size() == 1 ? "" : "s") + " · Receitas: +" + fmtMoney(incTotal));
                    } else {
                        subRef[0].setText(items.size() + " ocorrência" + (items.size() == 1 ? "" : "s") + " · Despesas: -" + fmtMoney(expTotal));
                    }
                }
                for (final JSONObject t : items) {
                    boolean isInc = "income".equals(t.optString("type"));
                    String cat = t.optString("category", "Outros");
                    if (cat.isEmpty()) cat = "Outros";
                    listBox.addView(makeListItem(t.optString("desc"), formatDateBR(t.optString("date")) + " · " + cat + " · " + (isInc ? "Receita" : "Despesa"),
                        (isInc ? "+ " : "- ") + fmtMoney(t.optDouble("amount")), isInc ? pal.income : pal.expense, new View.OnClickListener() {
                            @Override public void onClick(View v) { closeModalView(holder[0]); onTxClick(t); }
                        }));
                }
            }
        };

        TextView bulkCatBtn = makeButton("Aplicar", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                String newCat = bulkCatEt.getText().toString().trim();
                if (newCat.isEmpty()) { showToast("Informe uma categoria válida", "cancel"); return; }
                String gNorm = normText(g.desc);
                int changed = 0, totalInGroup = 0;
                JSONArray all = arr("transactions");
                for (int i = 0; i < all.length(); i++) {
                    JSONObject t = all.optJSONObject(i);
                    if (t == null) continue;
                    if (gNorm.equals(normText(t.optString("desc")))) {
                        totalInGroup++;
                        String cur = t.optString("category", "Outros");
                        if (!newCat.equals(cur)) changed++;
                        try { t.put("category", newCat); } catch (JSONException ignored) {}
                    }
                }
                baseCat[0] = newCat;
                incCat[0] = newCat;
                expCat[0] = newCat;
                catManuallyEdited[0] = false;
                syncAddBadge.run();
                saveState();
                rebuildSidebarContent();
                renderCurrentPage();
                paintList.run();
                showToast(changed > 0 ? "Categoria atualizada em " + changed + " lançamento(s)" : "Categoria \"" + newCat + "\" aplicada aos " + totalInGroup + " lançamento(s)");
            }
        });
        catRow.addView(bulkCatBtn);
        catBox.addView(catRow);

        TextView addBtn = makeButton("Adicionar", true, new View.OnClickListener() {
            @Override public void onClick(View v) {
                double amt = parseAmount(amtEt.getText().toString());
                if (amt <= 0) { showToast("Informe um valor válido", "cancel"); return; }
                String typedCat = addCatEt.getText().toString().trim();
                String chosenCat = !typedCat.isEmpty() ? typedCat : ("income".equals(draftType[0]) ? incCat[0] : expCat[0]);
                if ("income".equals(draftType[0])) incCat[0] = chosenCat;
                else expCat[0] = chosenCat;
                baseCat[0] = chosenCat;
                try {
                    JSONObject nt = new JSONObject();
                    nt.put("id", nextId());
                    nt.put("date", draftDate[0].isEmpty() ? todayISO() : draftDate[0]);
                    nt.put("desc", g.desc);
                    nt.put("category", chosenCat);
                    nt.put("type", draftType[0]);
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
        syncAddBadge.run();

        TextView subTv = makeSub("");
        subRef[0] = subTv;
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.bottomMargin = dp(8);
        body.addView(subTv, subLp);
        body.addView(addBox, ablp);
        body.addView(catBox, cblp);
        body.addView(listBox);

        paintList.run();
        holder[0] = showModal(g.desc, null, body, null);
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

    private static final String VEC_NUBANK = "M18.09 0.1C18.2 0.03 18.73 0 19.7 0C20.66 0 21.2 0.03 21.31 0.1C21.41 0.16 21.58 0.2 21.8 0.2C22.02 0.2 22.44 0.3 23.08 0.49C23.71 0.69 24.29 0.93 24.82 1.21C25.34 1.5 25.77 1.76 26.1 2C26.43 2.24 26.84 2.62 27.35 3.15C27.85 3.67 28.31 4.26 28.72 4.92C29.14 5.57 29.48 6.21 29.74 6.82C30.01 7.43 30.27 8.33 30.53 9.51C30.79 10.69 30.96 11.78 31.02 12.79C31.09 13.79 31.11 17.75 31.09 24.66L31.06 35.02L22.59 34.95L22.52 24.3C22.48 17.19 22.42 13.41 22.36 12.95C22.29 12.49 22.16 11.9 21.96 11.18C21.77 10.46 21.5 9.76 21.17 9.08C20.85 8.4 20.57 7.91 20.35 7.61C20.13 7.3 19.8 6.91 19.34 6.43C18.88 5.95 18.52 5.61 18.25 5.41C17.99 5.21 17.62 4.98 17.14 4.72C16.65 4.46 16.13 4.23 15.56 4.03C14.99 3.84 14.24 3.68 13.3 3.57L11.88 3.41L11.92 3.28C11.94 3.19 12.06 3.05 12.28 2.85C12.5 2.66 12.88 2.36 13.43 1.97C13.97 1.57 14.63 1.21 15.4 0.89C16.16 0.56 16.78 0.36 17.23 0.3C17.69 0.23 17.98 0.16 18.09 0.1ZM33.94 0.79L42.28 0.79L42.41 0.92L42.45 10.43C42.47 16.77 42.49 20.32 42.51 21.08C42.53 21.85 42.58 22.45 42.64 22.89C42.71 23.32 42.84 23.9 43.04 24.62C43.23 25.34 43.46 25.99 43.73 26.56C43.99 27.13 44.3 27.66 44.65 28.16C45 28.67 45.37 29.11 45.76 29.51C46.16 29.9 46.65 30.3 47.24 30.69C47.83 31.08 48.17 31.28 48.26 31.28C48.35 31.28 48.59 31.38 48.98 31.57C49.37 31.77 49.84 31.93 50.39 32.07C50.94 32.2 51.53 32.3 52.16 32.36L53.12 32.46L52.89 32.75C52.73 32.95 52.49 33.18 52.16 33.44C51.84 33.7 51.32 34.03 50.62 34.43C49.92 34.82 49.38 35.08 49.01 35.21C48.64 35.34 48.12 35.48 47.44 35.61C46.76 35.74 46.04 35.8 45.27 35.8C44.5 35.8 43.77 35.74 43.07 35.61C42.37 35.48 41.85 35.34 41.49 35.21C41.14 35.08 40.72 34.89 40.21 34.62C39.71 34.36 39.28 34.1 38.93 33.84C38.58 33.57 38.15 33.17 37.62 32.62C37.1 32.08 36.6 31.42 36.14 30.66C35.68 29.89 35.36 29.27 35.16 28.79C34.96 28.31 34.77 27.68 34.57 26.92C34.37 26.15 34.21 25.07 34.08 23.67C33.94 22.27 33.89 18.11 33.91 11.18ZM56.53 0.79L65 0.85L65 21.7L64.93 21.77C64.89 21.81 64.82 22.19 64.74 22.89C64.65 23.58 64.47 24.31 64.21 25.05C63.95 25.79 63.59 26.51 63.13 27.21C62.67 27.91 62.24 28.47 61.85 28.89C61.45 29.3 60.96 29.73 60.37 30.16C59.78 30.6 59.2 30.96 58.63 31.25C58.06 31.53 57.44 31.77 56.76 31.97C56.08 32.16 55.37 32.3 54.63 32.36L53.51 32.46L53.44 32.13L54 31.48C54.37 31.04 54.72 30.49 55.05 29.84C55.38 29.18 55.64 28.5 55.84 27.8C56.04 27.1 56.17 26.52 56.23 26.07C56.3 25.61 56.33 21.32 56.33 13.21L56.33 1.05ZM9.45 3.57C10.11 3.46 10.64 3.41 11.03 3.41L11.62 3.41L11.03 4.2C10.64 4.72 10.34 5.16 10.14 5.51C9.95 5.86 9.72 6.39 9.45 7.11C9.19 7.84 8.99 8.57 8.86 9.31C8.73 10.05 8.67 14.48 8.67 22.59L8.67 34.75L8.54 35.02L0.13 35.02L0 14.1L0.07 14.03C0.11 13.99 0.14 13.78 0.16 13.41C0.19 13.04 0.26 12.57 0.39 12C0.53 11.43 0.66 10.97 0.79 10.62C0.92 10.27 1.15 9.8 1.48 9.21C1.81 8.62 2.13 8.12 2.46 7.7C2.79 7.29 3.16 6.89 3.58 6.49C3.99 6.1 4.63 5.64 5.48 5.11C6.34 4.59 7.05 4.23 7.62 4.03C8.19 3.84 8.8 3.68 9.45 3.57Z";
    private static final String VEC_MERCADOPAGO = "M20.8 0.5C21.87 0.39 23.11 0.33 24.51 0.33C25.92 0.33 27.18 0.39 28.29 0.5C29.39 0.61 30.56 0.8 31.78 1.06C33 1.31 34.07 1.59 35 1.89C35.92 2.19 36.99 2.61 38.21 3.17C39.43 3.72 40.47 4.28 41.32 4.83C42.17 5.39 42.98 6.02 43.76 6.72C44.54 7.43 45.18 8.11 45.7 8.78C46.22 9.44 46.64 10.09 46.98 10.72C47.31 11.35 47.61 12.13 47.86 13.06C48.12 13.98 48.25 15.13 48.25 16.5C48.25 17.87 48.18 18.91 48.03 19.61C47.88 20.31 47.64 21.07 47.31 21.89C46.98 22.7 46.5 23.57 45.87 24.5C45.24 25.43 44.65 26.13 44.09 26.61C43.54 27.09 43.24 27.39 43.21 27.5C43.17 27.61 42.74 27.96 41.93 28.56C41.12 29.15 39.99 29.8 38.55 30.5C37.1 31.2 35.5 31.8 33.72 32.28C31.95 32.76 30.06 33.09 28.06 33.28C26.07 33.46 24.02 33.5 21.91 33.39C19.8 33.28 17.84 33.02 16.03 32.61C14.22 32.2 12.55 31.67 11.04 31C9.52 30.33 8.19 29.59 7.04 28.78C5.9 27.96 4.99 27.2 4.33 26.5C3.66 25.8 3.16 25.2 2.83 24.72C2.5 24.24 2.16 23.67 1.83 23C1.5 22.33 1.22 21.65 1 20.94C0.78 20.24 0.63 19.06 0.55 17.39C0.48 15.72 0.59 14.35 0.89 13.28C1.18 12.2 1.65 11.17 2.27 10.17C2.9 9.17 3.46 8.41 3.94 7.89C4.42 7.37 4.97 6.85 5.6 6.33C6.23 5.81 7.28 5.13 8.76 4.28C10.24 3.43 11.79 2.72 13.42 2.17C15.05 1.61 16.42 1.22 17.53 1C18.64 0.78 19.73 0.61 20.8 0.5ZM118.69 0.5C118.98 0.39 119.32 0.35 119.69 0.39L120.24 0.44L120.24 5.56C120.24 8.96 120.15 10.96 119.96 11.56C119.78 12.15 119.5 12.65 119.13 13.06C118.76 13.46 118.36 13.78 117.91 14C117.47 14.22 116.8 14.37 115.92 14.44C115.03 14.52 114.27 14.48 113.64 14.33C113.01 14.19 112.48 13.96 112.03 13.67C111.59 13.37 111.2 12.91 110.87 12.28C110.54 11.65 110.33 10.83 110.26 9.83C110.18 8.83 110.24 7.96 110.43 7.22C110.61 6.48 110.89 5.85 111.26 5.33C111.63 4.81 112.11 4.41 112.7 4.11C113.29 3.81 113.92 3.67 114.58 3.67C115.25 3.67 115.75 3.74 116.08 3.89C116.42 4.04 116.73 4.24 117.03 4.5L117.47 4.89L117.47 3.28C117.47 2.2 117.6 1.5 117.86 1.17C118.12 0.83 118.39 0.61 118.69 0.5ZM25.18 1.39C23.04 1.35 21.09 1.46 19.36 1.72C17.62 1.98 16.18 2.28 15.03 2.61C13.88 2.94 12.68 3.39 11.43 3.94C10.17 4.5 9.21 4.98 8.54 5.39C7.88 5.8 7.39 6.11 7.1 6.33C6.8 6.56 6.64 6.72 6.6 6.83L6.54 7L7.88 7.5C8.76 7.83 9.84 8.17 11.09 8.5C12.35 8.83 13.38 9.02 14.2 9.06C15.01 9.09 15.83 9.02 16.64 8.83L17.86 8.56L15.42 11.33L15.47 11.72C15.51 11.98 15.62 12.2 15.81 12.39C15.99 12.57 16.36 12.76 16.92 12.94C17.47 13.13 18.03 13.2 18.58 13.17C19.13 13.13 19.58 13.04 19.91 12.89C20.24 12.74 20.82 12.33 21.63 11.67C22.44 11 23.05 10.56 23.46 10.33C23.87 10.11 24.18 9.96 24.4 9.89C24.63 9.81 24.99 9.81 25.51 9.89C26.03 9.96 26.55 10.17 27.07 10.5C27.58 10.83 29.27 12.22 32.11 14.67C34.96 17.11 36.46 18.44 36.61 18.67C36.75 18.89 36.83 19.15 36.83 19.44L36.83 19.89L36.38 20.22C36.09 20.44 35.75 20.56 35.38 20.56L34.83 20.56L31.06 17.11L30.5 17L30.28 17.22L30.39 17.78L33.72 21L33.83 22.11L33.33 22.56C33 22.85 32.65 23 32.28 23L31.72 23L30.56 21.83C29.78 21.06 29.21 20.57 28.84 20.39L28.29 20.11L28.06 20.67L30.62 23.44L30.62 24.22L30.28 24.5C30.06 24.69 29.75 24.78 29.34 24.78L28.73 24.78L27.62 23.67C26.88 22.93 26.4 22.54 26.18 22.5L25.85 22.44L25.62 22.67L25.68 22.89C25.72 23.04 26.07 23.46 26.73 24.17L27.73 25.22L27.4 25.44C27.18 25.59 26.92 25.67 26.62 25.67C26.33 25.67 25.99 25.59 25.62 25.44L25.07 25.22L25.12 24.28C25.16 23.65 25.09 23.15 24.9 22.78C24.72 22.41 24.42 22.07 24.02 21.78C23.61 21.48 23.26 21.31 22.96 21.28L22.52 21.22L22.18 20.22C21.96 19.56 21.69 19.11 21.35 18.89C21.02 18.67 20.72 18.52 20.47 18.44C20.21 18.37 19.87 18.35 19.47 18.39L18.86 18.44L18.58 18.06C18.39 17.8 18.19 17.61 17.97 17.5C17.75 17.39 17.36 17.31 16.81 17.28C16.25 17.24 15.79 17.28 15.42 17.39L14.86 17.56L14.59 17.28C14.4 17.09 14.16 16.96 13.87 16.89C13.57 16.81 13.22 16.81 12.81 16.89C12.41 16.96 12.09 17.07 11.87 17.22L11.54 17.44L9.76 16.56C8.58 15.96 6.93 15.39 4.83 14.83L1.66 14L1.55 14.44C1.48 14.74 1.44 15.33 1.44 16.22C1.44 17.11 1.48 17.74 1.55 18.11C1.63 18.48 1.89 19.17 2.33 20.17C2.77 21.17 3.29 22.04 3.88 22.78C4.47 23.52 5.32 24.33 6.43 25.22C7.54 26.11 8.8 26.91 10.21 27.61C11.61 28.31 13.05 28.89 14.53 29.33C16.01 29.78 17.51 30.11 19.02 30.33C20.54 30.56 22.28 30.67 24.24 30.67C26.2 30.67 28.16 30.5 30.12 30.17C32.08 29.83 33.61 29.48 34.72 29.11C35.83 28.74 36.83 28.35 37.71 27.94C38.6 27.54 39.69 26.89 40.99 26C42.28 25.11 43.21 24.39 43.76 23.83C44.31 23.28 44.92 22.46 45.59 21.39C46.26 20.31 46.7 19.41 46.92 18.67C47.14 17.93 47.27 17.24 47.31 16.61C47.35 15.98 47.33 15.41 47.25 14.89L47.14 14.11L46.37 14.22C45.85 14.3 45.02 14.5 43.87 14.83C42.72 15.17 41.26 15.67 39.49 16.33L36.83 17.33L32.83 13.83C30.17 11.5 28.56 10.13 28.01 9.72C27.45 9.31 27.01 9.04 26.68 8.89C26.34 8.74 25.94 8.65 25.46 8.61C24.98 8.57 24.5 8.63 24.02 8.78C23.53 8.93 22.79 9.39 21.8 10.17C20.8 10.94 20.1 11.44 19.69 11.67C19.28 11.89 18.88 12.02 18.47 12.06C18.06 12.09 17.66 12.04 17.25 11.89L16.64 11.67L17.97 10L18.19 10L18.19 9.78L19.25 8.78C19.95 8.11 20.5 7.65 20.91 7.39C21.32 7.13 21.87 6.89 22.57 6.67C23.28 6.44 24.14 6.33 25.18 6.33C26.22 6.33 27.12 6.44 27.9 6.67C28.67 6.89 29.56 7.22 30.56 7.67C31.56 8.11 32.46 8.41 33.28 8.56C34.09 8.7 35.18 8.74 36.55 8.67C37.92 8.59 39.14 8.39 40.21 8.06C41.28 7.72 41.95 7.46 42.21 7.28L42.59 7L41.76 6.33C41.21 5.89 40.58 5.46 39.88 5.06C39.17 4.65 37.95 4.11 36.22 3.44C34.48 2.78 32.74 2.28 31 1.94C29.27 1.61 27.32 1.43 25.18 1.39ZM59.01 3.67C59.38 3.59 59.84 3.57 60.4 3.61C60.95 3.65 61.42 3.76 61.78 3.94C62.15 4.13 62.43 4.33 62.62 4.56L62.89 4.89L63.06 4.89C63.17 4.89 63.43 4.72 63.84 4.39C64.24 4.06 64.67 3.83 65.11 3.72C65.56 3.61 66.06 3.57 66.61 3.61C67.16 3.65 67.68 3.78 68.16 4C68.64 4.22 69.05 4.52 69.38 4.89C69.72 5.26 69.97 5.69 70.16 6.17C70.34 6.65 70.46 8.11 70.49 10.56L70.55 14.22L67.89 14.22L67.89 7.22L67.61 6.83C67.42 6.57 67.11 6.39 66.67 6.28C66.22 6.17 65.82 6.19 65.45 6.33C65.08 6.48 64.8 6.72 64.61 7.06L64.34 7.56L64.34 14.22L61.78 14.33L61.78 7.44L61.01 6.33L60.45 6.22C60.08 6.15 59.73 6.17 59.4 6.28C59.07 6.39 58.83 6.52 58.68 6.67C58.53 6.81 58.4 7.04 58.29 7.33C58.18 7.63 58.14 8.85 58.18 11L58.24 14.22L55.68 14.33L55.63 11.06C55.59 8.87 55.63 7.52 55.74 7C55.85 6.48 56 6.06 56.18 5.72C56.37 5.39 56.61 5.07 56.9 4.78C57.2 4.48 57.53 4.24 57.9 4.06C58.27 3.87 58.64 3.74 59.01 3.67ZM103.88 3.61C104.21 3.57 104.75 3.57 105.49 3.61C106.23 3.65 106.91 3.8 107.54 4.06C108.17 4.31 108.58 4.56 108.76 4.78C108.95 5 109.09 5.26 109.21 5.56C109.32 5.85 109.37 6.91 109.37 8.72L109.37 11.44L109.04 12.22C108.82 12.74 108.52 13.15 108.15 13.44C107.78 13.74 107.3 13.98 106.71 14.17C106.12 14.35 105.4 14.46 104.55 14.5C103.7 14.54 102.96 14.46 102.33 14.28C101.7 14.09 101.24 13.83 100.94 13.5C100.65 13.17 100.44 12.81 100.33 12.44C100.22 12.07 100.2 11.57 100.28 10.94C100.35 10.31 100.55 9.8 100.89 9.39C101.22 8.98 101.53 8.7 101.83 8.56C102.12 8.41 102.92 8.22 104.21 8C105.51 7.78 106.21 7.63 106.32 7.56C106.43 7.48 106.52 7.31 106.6 7.06L106.71 6.67L106.27 6L105.38 5.89C104.79 5.81 104.38 5.81 104.16 5.89C103.94 5.96 103.75 6.07 103.6 6.22C103.46 6.37 103.34 6.57 103.27 6.83L103.16 7.22L100.61 7.22L100.55 7.11C100.52 7.04 100.53 6.81 100.61 6.44C100.68 6.07 100.9 5.63 101.27 5.11C101.64 4.59 102.09 4.22 102.61 4C103.12 3.78 103.55 3.65 103.88 3.61ZM124.57 3.72C125.01 3.61 125.58 3.56 126.29 3.56C126.99 3.56 127.64 3.65 128.23 3.83C128.82 4.02 129.34 4.31 129.78 4.72C130.23 5.13 130.59 5.63 130.89 6.22C131.19 6.81 131.37 7.56 131.45 8.44C131.52 9.33 131.46 10.13 131.28 10.83C131.09 11.54 130.84 12.13 130.5 12.61C130.17 13.09 129.71 13.5 129.12 13.83C128.52 14.17 127.77 14.37 126.84 14.44C125.92 14.52 125.16 14.48 124.57 14.33C123.98 14.19 123.46 13.94 123.02 13.61C122.57 13.28 122.15 12.72 121.74 11.94C121.33 11.17 121.11 10.3 121.07 9.33C121.04 8.37 121.15 7.54 121.41 6.83C121.67 6.13 121.98 5.56 122.35 5.11C122.72 4.67 123.07 4.35 123.4 4.17C123.74 3.98 124.12 3.83 124.57 3.72ZM74.87 3.83C75.24 3.72 75.84 3.67 76.65 3.67C77.46 3.67 78.16 3.78 78.76 4C79.35 4.22 79.83 4.5 80.2 4.83C80.57 5.17 80.88 5.59 81.14 6.11C81.4 6.63 81.57 7.04 81.64 7.33C81.71 7.63 81.75 8.11 81.75 8.78L81.75 9.78L74.32 9.89L74.49 10.61C74.6 11.09 74.76 11.44 74.98 11.67C75.21 11.89 75.48 12.06 75.82 12.17C76.15 12.28 76.56 12.31 77.04 12.28C77.52 12.24 77.91 12.09 78.2 11.83C78.5 11.57 79.13 11.44 80.09 11.44L81.53 11.44L81.31 12.06C81.16 12.46 80.92 12.83 80.59 13.17C80.25 13.5 79.87 13.78 79.42 14C78.98 14.22 78.61 14.37 78.31 14.44C78.02 14.52 77.52 14.56 76.82 14.56C76.11 14.56 75.59 14.52 75.26 14.44C74.93 14.37 74.45 14.15 73.82 13.78C73.19 13.41 72.69 12.91 72.32 12.28C71.95 11.65 71.73 11.19 71.66 10.89C71.58 10.59 71.55 10.02 71.55 9.17C71.55 8.31 71.6 7.67 71.71 7.22C71.82 6.78 72.06 6.28 72.43 5.72C72.8 5.17 73.21 4.74 73.65 4.44C74.1 4.15 74.5 3.94 74.87 3.83ZM86.58 3.83C86.98 3.72 87.5 3.69 88.13 3.72L89.07 3.78L89.07 6.33L88.02 6.44C87.32 6.52 86.84 6.65 86.58 6.83C86.32 7.02 86.13 7.22 86.02 7.44L85.86 7.78L85.74 14.33L82.97 14.33L82.97 11.33C82.97 9.33 83.01 8.11 83.08 7.67C83.16 7.22 83.29 6.8 83.47 6.39C83.66 5.98 83.91 5.59 84.25 5.22C84.58 4.85 84.95 4.56 85.36 4.33C85.76 4.11 86.17 3.94 86.58 3.83ZM92.12 4.17C92.83 3.83 93.64 3.67 94.56 3.67C95.49 3.67 96.19 3.74 96.67 3.89C97.15 4.04 97.61 4.3 98.06 4.67C98.5 5.04 98.8 5.37 98.94 5.67C99.09 5.96 99.2 6.35 99.28 6.83L99.39 7.56L96.5 7.56L95.95 6.33L95.34 6.11C94.93 5.96 94.51 5.94 94.06 6.06C93.62 6.17 93.31 6.31 93.12 6.5C92.94 6.69 92.79 6.91 92.68 7.17C92.57 7.43 92.51 8.09 92.51 9.17C92.51 10.24 92.57 10.89 92.68 11.11C92.79 11.33 92.97 11.56 93.23 11.78C93.49 12 93.9 12.13 94.45 12.17C95.01 12.2 95.36 12.19 95.51 12.11C95.65 12.04 95.8 11.93 95.95 11.78C96.1 11.63 96.23 11.37 96.34 11L96.5 10.44L99.39 10.44L99.28 11.06C99.2 11.46 99.04 11.89 98.78 12.33C98.52 12.78 98.3 13.09 98.11 13.28C97.93 13.46 97.59 13.69 97.11 13.94C96.63 14.2 95.93 14.37 95.01 14.44C94.08 14.52 93.29 14.46 92.62 14.28C91.96 14.09 91.42 13.81 91.01 13.44C90.61 13.07 90.26 12.57 89.96 11.94C89.66 11.31 89.5 10.5 89.46 9.5C89.42 8.5 89.48 7.72 89.63 7.17C89.77 6.61 90.05 6.06 90.46 5.5C90.87 4.94 91.42 4.5 92.12 4.17ZM76.65 5.89C76.28 5.89 75.89 6 75.48 6.22C75.08 6.44 74.8 6.7 74.65 7C74.5 7.3 74.43 7.54 74.43 7.72L74.43 8L78.87 8L78.87 7.67C78.87 7.44 78.76 7.17 78.53 6.83C78.31 6.5 78.04 6.26 77.7 6.11C77.37 5.96 77.02 5.89 76.65 5.89ZM126.23 5.89C125.79 5.89 125.42 5.96 125.12 6.11C124.83 6.26 124.59 6.46 124.4 6.72C124.22 6.98 124.07 7.33 123.96 7.78C123.85 8.22 123.81 8.74 123.85 9.33C123.88 9.93 123.94 10.35 124.01 10.61C124.09 10.87 124.27 11.17 124.57 11.5C124.86 11.83 125.1 12.04 125.29 12.11C125.47 12.19 125.79 12.22 126.23 12.22C126.68 12.22 127.03 12.17 127.29 12.06C127.54 11.94 127.8 11.7 128.06 11.33C128.32 10.96 128.49 10.65 128.56 10.39C128.64 10.13 128.67 9.69 128.67 9.06C128.67 8.43 128.62 7.93 128.51 7.56C128.39 7.19 128.23 6.87 128.01 6.61C127.78 6.35 127.54 6.17 127.29 6.06C127.03 5.94 126.68 5.89 126.23 5.89ZM115.19 6C114.86 6 114.6 6.04 114.42 6.11C114.23 6.19 113.97 6.44 113.64 6.89C113.31 7.33 113.12 8.02 113.09 8.94C113.05 9.87 113.11 10.52 113.25 10.89C113.4 11.26 113.57 11.54 113.75 11.72C113.94 11.91 114.27 12.06 114.75 12.17C115.23 12.28 115.64 12.28 115.97 12.17C116.3 12.06 116.62 11.8 116.91 11.39C117.21 10.98 117.38 10.33 117.41 9.44C117.45 8.56 117.39 7.91 117.25 7.5C117.1 7.09 116.93 6.8 116.75 6.61C116.56 6.43 116.34 6.28 116.08 6.17C115.82 6.06 115.53 6 115.19 6ZM106.49 9.33C106.34 9.33 106.15 9.39 105.93 9.5C105.71 9.61 105.27 9.72 104.6 9.83L103.6 10L102.94 10.89L103.16 12.11L103.66 12.33C103.99 12.48 104.44 12.48 104.99 12.33C105.54 12.19 105.91 12.02 106.1 11.83C106.28 11.65 106.43 11.35 106.54 10.94C106.65 10.54 106.71 10.17 106.71 9.83L106.71 9.33L106.49 9.33ZM12.37 18.17C12.63 17.98 12.92 17.89 13.26 17.89C13.59 17.89 13.83 17.93 13.98 18C14.12 18.07 14.27 18.2 14.42 18.39C14.57 18.57 14.66 18.78 14.7 19L14.75 19.33L15.2 18.89C15.49 18.59 15.86 18.41 16.31 18.33C16.75 18.26 17.14 18.3 17.47 18.44L17.97 18.67L18.41 19.89L18.97 19.61C19.34 19.43 19.74 19.39 20.19 19.5C20.63 19.61 20.95 19.8 21.13 20.06L21.41 20.44L21.19 22.33L21.96 22.28C22.48 22.24 22.85 22.26 23.07 22.33C23.29 22.41 23.5 22.54 23.68 22.72C23.87 22.91 24.02 23.13 24.13 23.39C24.24 23.65 24.26 23.98 24.18 24.39C24.11 24.8 23.9 25.15 23.57 25.44C23.24 25.74 22.83 25.89 22.35 25.89C21.87 25.89 21.5 25.8 21.24 25.61C20.98 25.43 20.76 25.09 20.58 24.61L20.3 23.89L19.97 24.11C19.74 24.26 19.45 24.33 19.08 24.33C18.71 24.33 18.38 24.22 18.08 24C17.78 23.78 17.6 23.48 17.53 23.11L17.42 22.56L17.03 22.72C16.77 22.83 16.42 22.85 15.97 22.78C15.53 22.7 15.18 22.52 14.92 22.22C14.66 21.93 14.51 21.54 14.48 21.06L14.42 20.33L12.98 20.78L11.98 20.22L11.87 19.61C11.79 19.2 11.79 18.91 11.87 18.72C11.94 18.54 12.11 18.35 12.37 18.17ZM79.53 18.67C80.27 18.44 81.01 18.35 81.75 18.39C82.49 18.43 83.08 18.54 83.53 18.72C83.97 18.91 84.39 19.17 84.8 19.5C85.21 19.83 85.54 20.3 85.8 20.89L86.19 21.78L86.24 25.44C86.28 27.89 86.26 29.31 86.19 29.72C86.11 30.13 85.97 30.56 85.74 31C85.52 31.44 85.28 31.81 85.02 32.11C84.76 32.41 84.32 32.7 83.69 33C83.06 33.3 82.34 33.44 81.53 33.44C80.72 33.44 80.07 33.37 79.59 33.22C79.11 33.07 78.63 32.8 78.15 32.39C77.67 31.98 77.31 31.56 77.09 31.11C76.87 30.67 76.76 30.39 76.76 30.28L76.76 30.11L79.64 30.11L79.75 30.33C79.83 30.48 79.98 30.63 80.2 30.78C80.42 30.93 80.75 31.02 81.2 31.06C81.64 31.09 81.95 31.07 82.14 31C82.32 30.93 82.58 30.69 82.92 30.28C83.25 29.87 83.43 29.39 83.47 28.83L83.53 28L82.97 28.5C82.6 28.83 82.19 29.06 81.75 29.17C81.31 29.28 80.88 29.31 80.48 29.28C80.07 29.24 79.68 29.15 79.31 29C78.94 28.85 78.53 28.57 78.09 28.17C77.65 27.76 77.28 27.22 76.98 26.56C76.69 25.89 76.54 24.98 76.54 23.83C76.54 22.69 76.65 21.81 76.87 21.22C77.09 20.63 77.41 20.11 77.81 19.67C78.22 19.22 78.79 18.89 79.53 18.67ZM90.46 18.72C91.16 18.46 91.85 18.33 92.51 18.33C93.18 18.33 93.84 18.44 94.51 18.67C95.17 18.89 95.69 19.17 96.06 19.5C96.43 19.83 96.8 20.39 97.17 21.17C97.54 21.94 97.74 22.69 97.78 23.39C97.82 24.09 97.76 24.78 97.61 25.44C97.47 26.11 97.17 26.76 96.73 27.39C96.28 28.02 95.88 28.44 95.51 28.67C95.14 28.89 94.75 29.06 94.34 29.17C93.93 29.28 93.32 29.33 92.51 29.33C91.7 29.33 90.99 29.22 90.4 29C89.81 28.78 89.33 28.5 88.96 28.17C88.59 27.83 88.24 27.31 87.91 26.61C87.57 25.91 87.39 25.09 87.35 24.17C87.32 23.24 87.43 22.41 87.69 21.67C87.94 20.93 88.3 20.31 88.74 19.83C89.18 19.35 89.76 18.98 90.46 18.72ZM58.9 18.61C59.34 18.5 59.99 18.44 60.84 18.44C61.69 18.44 62.25 18.48 62.51 18.56C62.76 18.63 63.19 18.91 63.78 19.39C64.37 19.87 64.8 20.37 65.06 20.89C65.32 21.41 65.48 21.85 65.56 22.22C65.63 22.59 65.63 23.31 65.56 24.39C65.48 25.46 65.28 26.33 64.95 27C64.61 27.67 64.24 28.17 63.84 28.5C63.43 28.83 63.06 29.06 62.73 29.17C62.39 29.28 61.95 29.33 61.4 29.33C60.84 29.33 60.44 29.3 60.18 29.22C59.92 29.15 59.66 29.04 59.4 28.89C59.14 28.74 58.92 28.56 58.73 28.33L58.46 28L58.24 32L57.74 32.33C57.4 32.56 56.98 32.67 56.46 32.67L55.68 32.67L55.63 27.72C55.59 24.43 55.63 22.5 55.74 21.94C55.85 21.39 56 20.94 56.18 20.61C56.37 20.28 56.59 19.98 56.85 19.72C57.11 19.46 57.4 19.24 57.74 19.06C58.07 18.87 58.46 18.72 58.9 18.61ZM69.49 18.61C69.97 18.5 70.51 18.44 71.1 18.44C71.69 18.44 72.38 18.56 73.15 18.78C73.93 19 74.45 19.24 74.71 19.5C74.97 19.76 75.17 20.11 75.32 20.56C75.47 21 75.54 22 75.54 23.56C75.54 25.11 75.48 26.11 75.37 26.56C75.26 27 74.98 27.46 74.54 27.94C74.1 28.43 73.56 28.78 72.93 29C72.3 29.22 71.64 29.35 70.94 29.39C70.23 29.43 69.57 29.39 68.94 29.28C68.31 29.17 67.79 28.94 67.39 28.61C66.98 28.28 66.7 27.91 66.55 27.5C66.41 27.09 66.37 26.54 66.44 25.83C66.52 25.13 66.7 24.59 67 24.22C67.29 23.85 67.7 23.56 68.22 23.33C68.74 23.11 69.48 22.94 70.44 22.83C71.4 22.72 72.03 22.57 72.32 22.39L72.77 22.11L72.66 21.11L72.27 20.89C72.01 20.74 71.64 20.67 71.16 20.67C70.68 20.67 70.34 20.7 70.16 20.78C69.97 20.85 69.77 21.09 69.55 21.5L69.22 22.11L66.67 22L66.72 21.5C66.76 21.17 66.89 20.78 67.11 20.33C67.33 19.89 67.66 19.52 68.11 19.22C68.55 18.93 69.01 18.72 69.49 18.61ZM92.57 20.67C92.16 20.67 91.83 20.72 91.57 20.83C91.31 20.94 91.05 21.15 90.79 21.44C90.53 21.74 90.35 22.11 90.24 22.56C90.13 23 90.09 23.56 90.13 24.22C90.16 24.89 90.33 25.46 90.63 25.94C90.92 26.43 91.18 26.72 91.4 26.83C91.62 26.94 91.99 27 92.51 27C93.03 27 93.4 26.94 93.62 26.83C93.84 26.72 94.08 26.48 94.34 26.11C94.6 25.74 94.77 25.39 94.84 25.06C94.91 24.72 94.93 24.22 94.9 23.56C94.86 22.89 94.71 22.31 94.45 21.83C94.19 21.35 93.92 21.04 93.62 20.89C93.32 20.74 92.97 20.67 92.57 20.67ZM60.56 20.78C60.19 20.78 59.92 20.81 59.73 20.89C59.55 20.96 59.31 21.2 59.01 21.61C58.72 22.02 58.53 22.44 58.46 22.89C58.38 23.33 58.36 23.81 58.4 24.33C58.44 24.85 58.53 25.28 58.68 25.61C58.83 25.94 58.99 26.2 59.18 26.39C59.36 26.57 59.58 26.72 59.84 26.83C60.1 26.94 60.38 27 60.68 27C60.97 27 61.25 26.94 61.51 26.83C61.77 26.72 62.03 26.48 62.28 26.11C62.54 25.74 62.71 25.15 62.78 24.33C62.86 23.52 62.86 22.96 62.78 22.67C62.71 22.37 62.54 22.04 62.28 21.67C62.03 21.3 61.77 21.06 61.51 20.94C61.25 20.83 60.93 20.78 60.56 20.78ZM81.36 20.78C80.88 20.78 80.57 20.81 80.42 20.89C80.27 20.96 80.07 21.17 79.81 21.5C79.55 21.83 79.38 22.13 79.31 22.39C79.24 22.65 79.2 23.19 79.2 24C79.2 24.81 79.33 25.46 79.59 25.94C79.85 26.43 80.11 26.72 80.36 26.83C80.62 26.94 80.94 27 81.31 27C81.68 27 82.01 26.93 82.31 26.78C82.6 26.63 82.82 26.46 82.97 26.28C83.12 26.09 83.25 25.81 83.36 25.44C83.47 25.07 83.53 24.56 83.53 23.89C83.53 23.22 83.45 22.69 83.3 22.28C83.16 21.87 82.99 21.56 82.81 21.33C82.62 21.11 82.45 20.96 82.31 20.89C82.16 20.81 81.84 20.78 81.36 20.78ZM72.54 24.11L72.43 24.33L69.55 25L69.33 25.33C69.18 25.56 69.12 25.87 69.16 26.28L69.22 26.89L69.49 27.11C69.68 27.26 70.01 27.33 70.49 27.33C70.97 27.33 71.4 27.22 71.77 27C72.14 26.78 72.4 26.5 72.54 26.17C72.69 25.83 72.77 25.41 72.77 24.89L72.77 24.11Z";
    private static final String VEC_SANTANDER = "M13.42 0L13.47 0.77C13.51 1.28 13.64 1.83 13.86 2.41C14.08 3 14.37 3.56 14.74 4.11C15.11 4.66 15.58 5.28 16.17 5.97C16.76 6.67 17.23 7.32 17.6 7.95C17.97 8.57 18.2 9.04 18.31 9.37C18.43 9.7 18.46 10.12 18.43 10.63L18.37 11.4L20.08 11.89C21.21 12.22 22.22 12.64 23.1 13.15C23.98 13.66 24.6 14.1 24.97 14.47C25.34 14.83 25.63 15.21 25.85 15.62C26.07 16.02 26.18 16.6 26.18 17.37C26.18 18.14 26.02 18.79 25.69 19.34C25.36 19.89 24.9 20.4 24.31 20.88C23.72 21.35 23.06 21.77 22.33 22.14C21.6 22.5 20.81 22.81 19.96 23.07C19.12 23.32 18.08 23.54 16.83 23.73C15.58 23.91 14.36 24 13.14 24C11.94 24 10.89 23.95 10.01 23.84C9.13 23.73 8.23 23.56 7.31 23.34C6.4 23.12 5.45 22.79 4.46 22.36C3.47 21.92 2.62 21.41 1.93 20.82C1.23 20.24 0.75 19.71 0.49 19.23C0.24 18.76 0.09 18.26 0.06 17.75C0.02 17.24 0.11 16.73 0.33 16.22C0.55 15.71 0.97 15.16 1.59 14.58C2.22 13.99 2.99 13.46 3.91 12.99C4.82 12.51 5.72 12.15 6.6 11.89L7.92 11.51L7.92 11.73C7.92 11.87 8.08 12.22 8.41 12.77C8.74 13.32 9.2 13.94 9.79 14.63C10.38 15.32 10.96 16.09 11.55 16.93C12.14 17.77 12.5 18.36 12.65 18.68C12.8 19.01 12.87 19.34 12.87 19.67L12.87 20.16L13.42 19.84L13.7 19.07C13.88 18.56 13.97 18.14 13.97 17.81C13.97 17.48 13.92 17.1 13.8 16.66C13.7 16.22 13.46 15.67 13.09 15.01C12.72 14.36 12.12 13.5 11.28 12.44C10.43 11.38 9.88 10.52 9.62 9.86C9.37 9.21 9.26 8.47 9.29 7.67C9.33 6.87 9.42 6.3 9.57 5.97C9.72 5.64 9.9 5.37 10.12 5.15L10.45 4.82L10.56 5.81C10.63 6.47 10.78 7.03 11 7.51C11.22 7.98 11.53 8.46 11.94 8.93L12.54 9.64L12.54 9.86L12.98 10.19L12.98 10.41L13.75 11.23C14.26 11.78 14.7 12.37 15.07 12.99C15.44 13.61 15.64 14.23 15.68 14.85L15.73 15.78L16.06 15.56C16.28 15.42 16.46 15.18 16.61 14.85C16.76 14.52 16.85 14.05 16.89 13.42C16.92 12.8 16.89 12.29 16.77 11.89C16.66 11.49 16.43 10.98 16.06 10.36C15.69 9.74 15.44 9.37 15.29 9.26L15.07 9.1L15.07 8.88L14.13 7.73C13.51 6.96 13.07 6.32 12.81 5.81C12.56 5.3 12.39 4.89 12.32 4.6C12.25 4.31 12.19 3.95 12.16 3.51C12.12 3.07 12.14 2.65 12.21 2.25C12.28 1.84 12.38 1.52 12.48 1.26C12.6 1 12.78 0.73 13.04 0.44ZM108.08 5.26C109.21 4.75 109.89 4.49 110.11 4.49L110.44 4.49L110.44 12.44C110.44 17.74 110.48 20.47 110.55 20.66C110.62 20.84 110.71 20.97 110.82 21.04L110.99 21.15L112.31 20.93L112.31 21.59L109.23 22.79L108.68 22.47L108.24 21.26L107.58 21.81C107.14 22.17 106.77 22.41 106.48 22.52C106.19 22.63 105.78 22.7 105.27 22.74C104.76 22.78 104.28 22.74 103.84 22.63C103.4 22.52 103 22.36 102.63 22.14C102.26 21.92 101.93 21.66 101.64 21.37C101.35 21.08 101.11 20.77 100.93 20.44C100.74 20.11 100.58 19.62 100.43 18.96C100.28 18.3 100.23 17.72 100.27 17.21C100.3 16.69 100.38 16.26 100.49 15.89C100.6 15.53 100.78 15.12 101.03 14.68C101.29 14.25 101.58 13.86 101.91 13.53C102.24 13.21 102.65 12.91 103.12 12.66C103.6 12.4 104.21 12.22 104.94 12.11C105.67 12 106.39 12.02 107.09 12.16L108.13 12.38L108.13 6.68L107.91 6.47L107.41 6.47C107.08 6.47 106.83 6.5 106.65 6.58L106.37 6.68L106.37 6.03L108.08 5.26ZM36.47 6.08C37.09 5.97 37.73 5.94 38.39 5.97C39.05 6.01 39.82 6.14 40.7 6.36L42.02 6.68L41.91 10.74L41.36 10.63L41.2 9.92C41.09 9.44 40.85 8.95 40.48 8.44C40.11 7.93 39.77 7.58 39.44 7.4C39.1 7.21 38.76 7.09 38.39 7.01C38.02 6.94 37.64 6.92 37.23 6.96C36.83 7 36.5 7.07 36.25 7.18C35.99 7.29 35.7 7.54 35.36 7.95C35.03 8.35 34.85 8.77 34.81 9.21C34.78 9.64 34.8 9.99 34.87 10.25C34.94 10.5 35.14 10.81 35.47 11.18C35.8 11.54 36.59 12.04 37.84 12.66C39.09 13.28 39.88 13.7 40.2 13.92C40.54 14.14 40.88 14.43 41.25 14.79C41.62 15.16 41.93 15.62 42.19 16.16C42.44 16.71 42.57 17.3 42.57 17.92C42.57 18.54 42.44 19.18 42.19 19.84C41.93 20.49 41.63 20.99 41.3 21.32C40.98 21.64 40.65 21.9 40.31 22.08C39.98 22.26 39.4 22.45 38.55 22.63C37.71 22.81 36.78 22.87 35.75 22.79C34.72 22.72 33.92 22.59 33.33 22.41L32.45 22.14L32.45 17.75L33.11 17.75L33.22 18.41C33.29 18.85 33.48 19.31 33.77 19.78C34.06 20.26 34.36 20.62 34.65 20.88C34.94 21.13 35.31 21.35 35.75 21.53C36.19 21.72 36.67 21.81 37.18 21.81C37.69 21.81 38.19 21.72 38.67 21.53C39.14 21.35 39.51 21.13 39.77 20.88C40.02 20.62 40.2 20.35 40.31 20.05C40.42 19.76 40.48 19.4 40.48 18.96C40.48 18.52 40.37 18.1 40.15 17.7C39.93 17.3 39.6 16.93 39.16 16.6C38.72 16.27 37.84 15.78 36.52 15.12C35.2 14.47 34.32 13.92 33.88 13.48C33.44 13.04 33.11 12.57 32.89 12.05C32.67 11.54 32.56 11.01 32.56 10.47C32.56 9.92 32.62 9.46 32.73 9.1C32.84 8.73 32.98 8.4 33.16 8.11C33.35 7.82 33.55 7.56 33.77 7.34C33.99 7.12 34.34 6.89 34.81 6.63C35.29 6.37 35.84 6.19 36.47 6.08ZM71.61 9.42L72.05 9.42L72.05 12.38L75.68 12.38L75.24 13.48L72.05 13.48L72.16 20.05L72.49 20.49C72.71 20.79 72.91 20.97 73.09 21.04C73.28 21.11 73.5 21.15 73.75 21.15C74.01 21.15 74.3 21.08 74.63 20.93C74.96 20.79 75.17 20.71 75.24 20.71L75.35 20.71L75.57 21.15L75.35 21.48L75.13 21.53C74.98 21.57 74.73 21.74 74.36 22.03C73.99 22.32 73.7 22.5 73.48 22.58C73.26 22.65 72.88 22.65 72.33 22.58C71.78 22.5 71.3 22.3 70.9 21.97C70.49 21.64 70.23 21.35 70.12 21.1C70.02 20.84 69.92 20.47 69.85 20C69.78 19.53 69.74 18.3 69.74 16.33L69.74 13.37L68.09 13.37L68.09 12.82L68.69 12.55C69.1 12.37 69.58 12.02 70.12 11.51C70.67 11 71.06 10.52 71.28 10.08ZM49 12C49.34 11.96 49.72 11.98 50.16 12.05C50.6 12.13 50.93 12.22 51.15 12.33C51.37 12.44 51.61 12.62 51.86 12.88C52.12 13.13 52.34 13.5 52.52 13.97C52.71 14.45 52.8 15.69 52.8 17.7L52.8 20.71L53.24 21.15L54.56 20.93L54.56 21.59L53.02 22.19C51.99 22.59 51.44 22.79 51.37 22.79L51.26 22.79L51.04 22.52C50.89 22.34 50.78 22.1 50.71 21.81L50.6 21.37L49.83 21.86C49.32 22.19 48.91 22.41 48.62 22.52C48.33 22.63 47.89 22.68 47.3 22.68C46.71 22.68 46.31 22.63 46.09 22.52C45.87 22.41 45.63 22.19 45.38 21.86C45.12 21.53 44.95 21.11 44.88 20.6C44.81 20.09 44.83 19.69 44.94 19.4C45.05 19.11 45.21 18.85 45.43 18.63C45.65 18.41 45.96 18.19 46.36 17.97C46.77 17.75 47.56 17.44 48.73 17.04L50.49 16.44L50.49 15.62C50.49 15.07 50.44 14.63 50.33 14.3C50.22 13.97 50.07 13.72 49.89 13.53C49.7 13.35 49.52 13.22 49.34 13.15C49.15 13.08 48.9 13.06 48.56 13.1C48.23 13.13 48 13.19 47.85 13.26C47.7 13.33 47.52 13.5 47.3 13.75L46.97 14.14L46.97 14.68C46.97 15.05 47.01 15.29 47.08 15.4L47.19 15.56L45.54 16.22L45.38 15.73C45.27 15.4 45.23 15.07 45.27 14.74C45.3 14.41 45.48 14.06 45.81 13.7C46.15 13.33 46.42 13.08 46.64 12.93C46.86 12.79 47.23 12.6 47.74 12.38C48.25 12.16 48.67 12.04 49 12ZM56.98 12.66C58.08 12.18 58.7 11.96 58.85 12L59.07 12.05L59.07 13.59L59.84 12.99C60.35 12.58 60.76 12.33 61.05 12.22C61.34 12.11 61.8 12.05 62.42 12.05C63.05 12.05 63.62 12.2 64.13 12.49C64.64 12.79 65.01 13.11 65.23 13.48C65.45 13.84 65.6 14.16 65.67 14.41C65.74 14.67 65.78 15.85 65.78 17.97L65.78 21.15L66.11 21.7L67.32 21.92L67.32 22.58L61.93 22.58L61.93 21.92L62.92 21.81L63.47 21.26L63.47 14.9L63.3 14.52C63.2 14.26 62.98 14.03 62.64 13.81C62.31 13.59 61.88 13.5 61.33 13.53C60.77 13.57 60.26 13.75 59.78 14.08L59.07 14.58L59.07 21.04L59.51 21.7L60.61 21.92L60.72 22.47L55.33 22.58L55.33 21.92L56.32 21.81L56.76 21.37L56.76 14.25L56.43 13.92L56.1 13.92C55.88 13.92 55.7 13.95 55.55 14.03L55.33 14.14L55.33 13.37L56.98 12.66ZM80.8 12C81.12 11.96 81.51 11.98 81.95 12.05C82.39 12.13 82.72 12.22 82.94 12.33C83.16 12.44 83.44 12.68 83.77 13.04C84.09 13.41 84.32 13.75 84.43 14.08C84.54 14.41 84.59 15.58 84.59 17.59L84.59 20.6L85.03 21.15L86.35 20.93L86.35 21.59L83.27 22.79L83.1 22.74C82.99 22.7 82.89 22.61 82.78 22.47C82.67 22.32 82.57 22.1 82.5 21.81L82.39 21.37L81.73 21.81C81.29 22.1 80.89 22.32 80.52 22.47C80.15 22.61 79.68 22.68 79.09 22.68C78.5 22.68 78.1 22.63 77.88 22.52C77.66 22.41 77.42 22.19 77.16 21.86C76.91 21.53 76.74 21.22 76.67 20.93C76.6 20.64 76.6 20.27 76.67 19.84C76.74 19.4 76.96 19 77.33 18.63L77.88 18.08L82.28 16.44L82.28 15.62C82.28 15.07 82.23 14.63 82.12 14.3C82.01 13.97 81.86 13.72 81.68 13.53C81.49 13.35 81.31 13.22 81.12 13.15C80.94 13.08 80.68 13.06 80.35 13.1C80.02 13.13 79.79 13.19 79.64 13.26C79.49 13.33 79.31 13.5 79.09 13.75L78.76 14.14L78.76 14.68C78.76 15.05 78.8 15.29 78.87 15.4L78.98 15.56L77.44 16.22L77.22 15.73C77.07 15.4 77.02 15.09 77.06 14.79C77.09 14.5 77.15 14.28 77.22 14.14C77.29 13.99 77.57 13.72 78.05 13.32C78.52 12.91 79.02 12.6 79.53 12.38C80.04 12.16 80.47 12.04 80.8 12ZM88.77 12.66C89.87 12.18 90.49 11.96 90.64 12L90.86 12.05L90.86 13.59L91.08 13.59L91.58 13.1C91.91 12.77 92.38 12.49 93 12.27C93.63 12.05 94.2 11.98 94.71 12.05C95.22 12.13 95.7 12.31 96.14 12.6C96.58 12.89 96.93 13.33 97.19 13.92L97.57 14.79L97.57 21.15L98.12 21.81L99.11 21.92L99.11 22.58L93.72 22.58L93.72 21.92L94.71 21.81L95.26 21.26L95.26 14.9L95.09 14.52C94.98 14.26 94.77 14.03 94.44 13.81C94.11 13.59 93.67 13.5 93.12 13.53C92.57 13.57 92.05 13.75 91.58 14.08L90.86 14.58L90.97 21.37L91.25 21.59C91.43 21.74 91.67 21.83 91.96 21.86L92.4 21.92L92.51 22.58L87.12 22.58L87.12 21.92L88.11 21.81L88.66 21.04L88.66 14.58L88.22 13.92L87.89 13.92C87.67 13.92 87.49 13.95 87.34 14.03L87.12 14.14L87.12 13.37L88.77 12.66ZM117.81 12C118.1 11.96 118.47 11.96 118.91 12C119.35 12.04 119.83 12.16 120.34 12.38C120.85 12.6 121.27 12.88 121.6 13.21C121.93 13.53 122.21 13.97 122.43 14.52C122.65 15.07 122.76 15.54 122.76 15.95L122.76 16.55L115.72 16.55L115.72 17.26C115.72 17.74 115.77 18.16 115.88 18.52C115.99 18.89 116.12 19.2 116.27 19.45C116.42 19.71 116.64 19.98 116.93 20.27C117.22 20.57 117.59 20.8 118.03 20.99C118.47 21.17 118.98 21.26 119.57 21.26C120.16 21.26 120.58 21.22 120.84 21.15C121.09 21.08 121.44 20.91 121.88 20.66L122.54 20.27L122.54 21.15L122.27 21.42C122.08 21.61 121.79 21.81 121.38 22.03C120.98 22.25 120.49 22.43 119.9 22.58C119.31 22.72 118.63 22.76 117.86 22.68C117.09 22.61 116.45 22.45 115.94 22.19C115.43 21.94 114.99 21.61 114.62 21.21C114.25 20.8 113.94 20.24 113.69 19.51C113.43 18.78 113.32 18.01 113.35 17.21C113.39 16.4 113.48 15.8 113.63 15.4C113.78 15 113.96 14.63 114.18 14.3C114.4 13.97 114.75 13.61 115.22 13.21C115.7 12.8 116.18 12.51 116.66 12.33C117.13 12.15 117.52 12.04 117.81 12ZM125.73 12.71C126.83 12.2 127.47 11.96 127.66 12L127.93 12.05L127.93 14.03L128.2 13.59C128.39 13.3 128.72 12.97 129.19 12.6C129.67 12.24 130.17 12.04 130.68 12C131.19 11.96 131.54 11.98 131.72 12.05L132 12.16L132 14.68L131.56 14.68L131.5 14.47C131.47 14.32 131.34 14.16 131.12 13.97L130.79 13.7L130.19 13.7C129.78 13.7 129.43 13.77 129.14 13.92C128.85 14.06 128.59 14.28 128.37 14.58L128.04 15.01L128.04 21.26L128.59 21.81L129.91 21.92L130.02 22.47L124.19 22.58L124.08 22.03L125.18 21.81L125.73 21.04L125.73 14.58L125.29 13.92L124.96 13.92C124.74 13.92 124.56 13.95 124.41 14.03L124.19 14.14L124.08 13.48L125.73 12.71ZM106.48 13.04C106.04 12.97 105.55 13.02 105 13.21C104.45 13.39 104.01 13.66 103.68 14.03C103.35 14.39 103.11 14.81 102.96 15.29C102.81 15.76 102.74 16.38 102.74 17.15C102.74 17.92 102.85 18.59 103.07 19.18C103.29 19.76 103.53 20.18 103.78 20.44C104.04 20.69 104.32 20.89 104.61 21.04C104.9 21.19 105.23 21.28 105.6 21.32C105.97 21.35 106.32 21.33 106.65 21.26C106.98 21.19 107.3 21.02 107.63 20.77L108.13 20.38L108.13 14.03L107.85 13.7C107.67 13.48 107.51 13.33 107.36 13.26C107.21 13.19 106.92 13.11 106.48 13.04ZM118.53 12.99C118.2 12.95 117.83 13 117.43 13.15C117.02 13.3 116.75 13.44 116.6 13.59C116.45 13.74 116.29 13.99 116.1 14.36C115.92 14.72 115.81 15.01 115.78 15.23L115.72 15.56L120.34 15.56L120.34 15.12C120.34 14.83 120.27 14.52 120.12 14.19C119.97 13.86 119.75 13.59 119.46 13.37C119.17 13.15 118.86 13.02 118.53 12.99ZM50.38 17.21C50.31 17.21 49.85 17.39 49.01 17.75C48.16 18.12 47.65 18.39 47.47 18.58C47.28 18.76 47.15 18.94 47.08 19.12C47.01 19.31 46.97 19.53 46.97 19.78C46.97 20.04 47.01 20.26 47.08 20.44C47.15 20.62 47.28 20.8 47.47 20.99L47.74 21.26L48.34 21.32C48.75 21.35 49.21 21.24 49.72 20.99L50.49 20.6L50.49 17.21L50.38 17.21ZM82.17 17.21C82.1 17.21 81.67 17.37 80.91 17.7C80.14 18.03 79.62 18.3 79.37 18.52L78.98 18.85L78.87 19.45C78.8 19.85 78.8 20.16 78.87 20.38C78.94 20.6 79.07 20.8 79.25 20.99L79.53 21.26L80.13 21.32C80.54 21.35 81 21.24 81.51 20.99L82.28 20.6L82.28 17.21L82.17 17.21Z";
    private static final String VEC_BB = "M16.89 0L17.14 0.09C17.31 0.14 19.28 1.45 23.03 4.02C26.79 6.58 29.45 8.36 31 9.37C32.55 10.37 33.39 10.93 33.52 11.02L33.72 11.16L33.72 11.33L24 17.83C17.52 22.15 14.25 24.36 14.2 24.43L14.11 24.55L13.66 24.66L10.43 22.38L26.52 11.56L26.52 11.39L16.66 4.73L16.43 4.73L11.84 7.86L15.41 10.25L7.14 15.95L0.28 11.45L0.17 11.22L4.36 8.46C7.16 6.62 9.8 4.84 12.3 3.13C14.79 1.42 16.18 0.47 16.46 0.28ZM33.89 0.11L34 4.67L33.91 4.76C33.86 4.81 33.28 5.19 32.19 5.89L30.54 6.95L27.2 4.67L27.26 4.5L27.71 4.19C28.01 3.98 28.22 3.85 28.33 3.82C28.45 3.78 29.4 3.15 31.19 1.94ZM20.12 9.23L23.52 11.5L15.53 16.89C10.2 20.47 7.52 22.29 7.48 22.32L7.42 22.38L7.48 22.55L17.34 29.22L22.1 26.03L18.53 23.69L26.86 18L33.83 22.67L25.92 27.96C20.66 31.49 17.86 33.36 17.54 33.57L17.06 33.89L16.77 33.89L8.67 28.45C3.27 24.82 0.51 22.95 0.4 22.84L0.23 22.67ZM3.4 27.17L3.63 27.17L6.91 29.5L0.11 34L0 29.5Z";
    private static final String VEC_CAIXA_0 = "M11.32 0.22C12.3 0.07 13.84 0 15.91 0L19.03 0L19.03 6.75L16.95 6.75C15.57 6.75 14.57 6.79 13.95 6.86C13.33 6.93 12.83 7.02 12.47 7.13C12.1 7.24 11.61 7.48 10.99 7.84C10.37 8.2 9.88 8.6 9.52 9.04C9.15 9.47 8.88 9.91 8.7 10.34C8.51 10.78 8.39 11.16 8.31 11.49C8.24 11.81 8.22 12.52 8.26 13.61C8.29 14.7 8.48 15.6 8.8 16.33C9.13 17.06 9.48 17.6 9.84 17.96C10.21 18.33 10.54 18.6 10.83 18.78C11.12 18.96 11.52 19.14 12.03 19.32C12.54 19.51 13.03 19.63 13.51 19.71C13.98 19.78 15.04 19.81 16.68 19.81L19.14 19.81L19.14 26.56L15.31 26.51C12.76 26.47 11.05 26.36 10.17 26.18C9.3 26 8.44 25.75 7.6 25.42C6.76 25.09 5.96 24.68 5.2 24.17C4.43 23.66 3.77 23.12 3.23 22.54C2.68 21.96 2.19 21.28 1.75 20.52C1.31 19.76 0.97 18.98 0.71 18.18C0.46 17.38 0.27 16.62 0.16 15.9C0.05 15.17 0.02 14.14 0.05 12.79C0.09 11.45 0.24 10.27 0.49 9.25C0.75 8.24 1.09 7.31 1.53 6.48C1.97 5.64 2.57 4.83 3.34 4.03C4.1 3.23 4.92 2.58 5.8 2.07C6.67 1.56 7.57 1.16 8.48 0.87C9.39 0.58 10.34 0.36 11.32 0.22ZM23.73 0L29.31 0C33.03 0 35.2 0.04 35.82 0.11C36.44 0.18 37.15 0.33 37.95 0.54C38.76 0.76 39.38 0.98 39.81 1.2C40.25 1.42 40.71 1.71 41.18 2.07C41.65 2.43 42.02 2.76 42.27 3.05C42.53 3.34 42.84 3.81 43.2 4.46C43.57 5.12 43.84 5.73 44.02 6.31C44.21 6.9 44.35 7.55 44.46 8.27C44.57 9 44.62 12.23 44.62 17.96L44.62 26.56L42.44 26.56C40.98 26.56 40.07 26.51 39.7 26.4C39.34 26.29 38.9 26.02 38.39 25.58C37.88 25.15 37.55 24.75 37.41 24.39L37.19 23.84L36.97 23.84L36.26 24.55C35.78 25.02 35.26 25.42 34.67 25.75C34.09 26.07 33.29 26.36 32.27 26.62C31.24 26.87 30.32 27 29.48 27C28.64 27 27.76 26.89 26.85 26.67C25.94 26.46 25.19 26.18 24.61 25.86C24.03 25.53 23.55 25.19 23.19 24.82C22.82 24.46 22.49 24.02 22.2 23.52C21.91 23.01 21.69 22.52 21.55 22.05C21.4 21.57 21.31 20.79 21.27 19.71C21.24 18.62 21.31 17.71 21.49 16.98C21.67 16.26 21.95 15.59 22.31 14.97C22.68 14.35 23.19 13.75 23.84 13.17C24.5 12.59 25.07 12.18 25.54 11.92C26.01 11.67 26.56 11.43 27.18 11.21C27.8 11 28.86 10.78 30.35 10.56C31.85 10.34 33.29 10.23 34.67 10.23L36.75 10.23L36.7 9.74C36.66 9.42 36.55 9.07 36.37 8.71C36.18 8.35 35.97 8.06 35.71 7.84C35.46 7.62 35.15 7.44 34.78 7.29C34.42 7.15 33.76 7.02 32.81 6.91C31.86 6.8 30.11 6.75 27.56 6.75L23.73 6.75ZM48.45 0L56.55 0L56.55 26.56L48.45 26.56ZM59.94 0L61.3 0C62.22 0 63 0.13 63.66 0.38C64.31 0.64 66.06 1.96 68.91 4.35L73.17 7.95L66.94 13.17L66.39 13.17L65.84 12.52L65.62 12.52L59.94 7.62ZM91.11 0L96.63 0C100.32 0 102.58 0.05 103.41 0.16C104.25 0.27 104.98 0.42 105.6 0.6C106.22 0.78 106.75 0.98 107.19 1.2C107.62 1.42 108.19 1.83 108.88 2.45C109.58 3.07 110.07 3.61 110.36 4.08C110.65 4.55 110.91 5.08 111.12 5.66C111.34 6.24 111.54 7.08 111.73 8.17C111.91 9.25 112 12.59 112 18.18L112 26.56L109.81 26.56C108.35 26.56 107.44 26.51 107.08 26.4C106.71 26.29 106.35 26.11 105.98 25.86C105.62 25.6 105.33 25.33 105.11 25.04C104.89 24.75 104.74 24.48 104.67 24.22L104.56 23.84L104.34 23.84L103.47 24.66C102.89 25.2 102.3 25.62 101.72 25.91C101.14 26.2 100.39 26.46 99.48 26.67C98.57 26.89 97.69 27 96.85 27C96.01 27 95.14 26.89 94.23 26.67C93.32 26.46 92.57 26.18 91.98 25.86C91.4 25.53 90.93 25.19 90.56 24.82C90.2 24.46 89.82 23.88 89.41 23.08C89.01 22.28 88.78 21.7 88.7 21.34C88.63 20.98 88.59 20.32 88.59 19.38C88.59 18.44 88.68 17.62 88.87 16.93C89.05 16.24 89.3 15.6 89.63 15.02C89.96 14.44 90.53 13.81 91.33 13.12C92.13 12.43 93.02 11.89 94.01 11.49C94.99 11.09 96.21 10.78 97.67 10.56C99.13 10.34 100.57 10.23 101.99 10.23L104.12 10.23L104.07 9.74C104.03 9.42 103.92 9.07 103.74 8.71C103.56 8.35 103.34 8.06 103.09 7.84C102.83 7.62 102.52 7.44 102.16 7.29C101.79 7.15 101.14 7.02 100.19 6.91C99.24 6.8 97.49 6.75 94.94 6.75L91.11 6.75ZM73.17 7.95L86.41 18.94L86.41 26.56L84.98 26.56C84.04 26.56 83.31 26.47 82.8 26.29C82.29 26.11 80.55 24.8 77.6 22.37L73.17 18.73ZM34.84 15.57C33.49 15.57 32.48 15.64 31.83 15.79C31.17 15.93 30.7 16.08 30.41 16.22C30.11 16.37 29.86 16.55 29.64 16.77C29.42 16.98 29.26 17.22 29.15 17.47C29.04 17.73 28.98 18.09 28.98 18.56C28.98 19.03 29.06 19.42 29.2 19.71C29.35 20 29.51 20.21 29.7 20.36C29.88 20.5 30.19 20.65 30.62 20.79C31.06 20.94 31.65 20.99 32.38 20.96C33.1 20.92 33.72 20.79 34.23 20.58C34.74 20.36 35.2 20.05 35.6 19.65C36 19.25 36.29 18.82 36.48 18.34C36.66 17.87 36.77 17.29 36.8 16.6L36.86 15.57L34.84 15.57ZM102.1 15.57C100.75 15.57 99.75 15.64 99.09 15.79C98.44 15.93 97.96 16.08 97.67 16.22C97.38 16.37 97.12 16.55 96.91 16.77C96.69 16.98 96.52 17.22 96.41 17.47C96.3 17.73 96.25 18.09 96.25 18.56C96.25 19.03 96.32 19.42 96.47 19.71C96.61 20 96.78 20.21 96.96 20.36C97.14 20.5 97.45 20.65 97.89 20.79C98.33 20.94 98.91 20.99 99.64 20.96C100.37 20.92 100.99 20.79 101.5 20.58C102.01 20.36 102.47 20.05 102.87 19.65C103.27 19.25 103.56 18.82 103.74 18.34C103.92 17.87 104.03 17.29 104.07 16.6L104.12 15.57L102.1 15.57Z";
    private static final String VEC_CAIXA_1 = "M83.23 0.11C83.53 0.04 84.13 0.02 85.04 0.05L86.41 0.11L86.41 7.73L79.62 13.28L73.17 7.84L77.22 4.46C79.92 2.21 81.52 0.94 82.03 0.65C82.54 0.36 82.94 0.18 83.23 0.11ZM73.06 7.95L73.17 18.73L68.74 22.37C65.79 24.8 64.06 26.11 63.55 26.29C63.04 26.47 62.31 26.56 61.36 26.56L59.94 26.56L59.94 18.94Z";
    private static final String VEC_BRADESCO = "M16.1 0.44C16.72 0.34 17.53 0.3 18.52 0.32C19.51 0.34 20.29 0.41 20.85 0.52C21.42 0.64 21.97 0.8 22.52 0.99C23.06 1.19 23.65 1.46 24.3 1.81C24.94 2.16 25.58 2.59 26.22 3.09C26.86 3.6 27.41 4.08 27.85 4.55C28.3 5.02 28.54 5.29 28.58 5.37C28.62 5.44 28.63 5.56 28.61 5.72L28.58 5.95L28.44 6.07C28.34 6.14 28.23 6.18 28.12 6.18C28 6.18 27.58 5.94 26.86 5.45C26.14 4.97 25.46 4.59 24.82 4.32C24.18 4.04 23.68 3.86 23.33 3.76C22.98 3.66 22.51 3.57 21.9 3.47C21.3 3.37 20.6 3.32 19.8 3.32C19.01 3.32 18.21 3.4 17.41 3.56C16.62 3.71 15.81 3.97 14.99 4.32C14.18 4.67 13.46 5.07 12.83 5.54C12.21 6.01 11.63 6.52 11.08 7.09L10.27 7.93L12.75 7.67C14.4 7.49 15.83 7.42 17.03 7.44C18.24 7.46 19.37 7.53 20.42 7.67C21.47 7.81 22.41 7.97 23.25 8.16C24.08 8.36 24.93 8.6 25.78 8.89C26.64 9.19 27.46 9.51 28.23 9.86C29.01 10.21 29.82 10.64 30.65 11.17C31.49 11.69 32.23 12.26 32.87 12.86C33.51 13.46 33.95 13.93 34.18 14.26C34.42 14.59 34.6 14.96 34.74 15.37C34.87 15.78 34.93 16.22 34.91 16.71C34.89 17.19 34.81 17.66 34.65 18.11C34.49 18.56 34.27 18.99 33.98 19.42C33.69 19.85 33.32 20.29 32.87 20.73C32.42 21.18 31.87 21.64 31.21 22.1C30.55 22.57 29.63 23.07 28.47 23.62C27.3 24.16 26.43 24.53 25.84 24.73C25.26 24.92 24.84 24.99 24.59 24.93L24.21 24.84L24.21 24.61C24.21 24.46 24.27 24.31 24.38 24.17L24.56 23.97L26.54 23.18C27.86 22.66 28.66 22.31 28.93 22.13C29.21 21.96 29.48 21.73 29.75 21.46C30.02 21.19 30.26 20.86 30.45 20.47C30.64 20.08 30.78 19.6 30.86 19.01C30.94 18.43 30.95 17.95 30.89 17.58C30.83 17.21 30.74 16.89 30.62 16.62C30.51 16.35 30.26 15.98 29.87 15.51C29.48 15.05 28.92 14.57 28.2 14.08C27.48 13.6 26.88 13.24 26.4 13.01C25.91 12.77 25.32 12.53 24.62 12.28C23.92 12.02 22.79 11.72 21.23 11.37C19.68 11.02 18.17 10.78 16.71 10.64C15.25 10.51 14.16 10.44 13.42 10.44C12.68 10.44 11.74 10.48 10.62 10.56C9.49 10.63 8.88 10.69 8.78 10.73C8.68 10.77 8.59 10.84 8.52 10.93C8.44 11.03 8.28 11.47 8.05 12.25C7.82 13.02 7.68 13.59 7.64 13.94C7.6 14.29 7.6 14.91 7.64 15.8C7.68 16.7 7.77 17.45 7.9 18.05C8.04 18.65 8.22 19.23 8.43 19.77C8.64 20.31 8.94 20.9 9.33 21.52C9.72 22.14 10.18 22.74 10.7 23.33C11.23 23.91 11.49 24.32 11.49 24.55L11.49 24.9L11.32 25.08L11.08 25.08C10.93 25.08 10.6 24.9 10.09 24.55C9.59 24.2 9.1 23.8 8.63 23.36C8.17 22.91 7.77 22.48 7.44 22.07C7.11 21.67 6.73 21.1 6.3 20.38C5.87 19.66 5.55 19.02 5.34 18.46C5.12 17.89 4.94 17.25 4.78 16.53C4.63 15.81 4.53 15.21 4.49 14.73C4.45 14.24 4.45 13.55 4.49 12.66L4.55 11.31L3.53 11.52C2.85 11.65 2.23 11.81 1.66 11.98C1.1 12.16 0.74 12.24 0.58 12.22C0.43 12.2 0.3 12.15 0.2 12.07L0.06 11.96L0.06 11.49L0.53 11.17C0.84 10.95 1.65 10.58 2.97 10.03L4.96 9.21L5.13 9.04C5.25 8.92 5.42 8.6 5.66 8.08C5.89 7.55 6.18 7.02 6.53 6.47C6.88 5.93 7.35 5.34 7.93 4.69C8.52 4.05 9.01 3.57 9.42 3.24C9.83 2.91 10.24 2.61 10.65 2.36C11.05 2.11 11.59 1.84 12.25 1.55C12.91 1.25 13.56 1.02 14.2 0.85C14.85 0.67 15.48 0.53 16.1 0.44ZM19.45 22.6C20.33 22.11 20.83 21.87 20.97 21.87L21.18 21.87L21.35 22.04L21.35 27.5C21.35 31.13 21.33 33 21.29 33.1C21.25 33.19 21.18 33.27 21.09 33.33C20.99 33.39 20.44 33.42 19.43 33.42L17.91 33.42L17.91 23.68L18.02 23.5C18.1 23.39 18.58 23.08 19.45 22.6ZM15.72 24.79C16.32 24.44 16.66 24.26 16.74 24.26L16.86 24.26L16.86 33.65L14.88 33.71L14.58 33.24L14.58 25.72L14.7 25.51C14.78 25.38 15.12 25.14 15.72 24.79Z";
    private static final String VEC_PICPAY = "M25.33 0.96C25.71 0.94 27.26 0.93 29.98 0.93C32.7 0.93 34.22 0.96 34.52 1.01L34.98 1.09L35.01 6.1C35.02 9.44 35.01 11.17 34.98 11.3L34.93 11.49L25.04 11.54L24.66 11.38L24.61 1.26L24.77 0.98L25.33 0.96ZM30.33 2.79C28.52 2.79 27.42 2.8 27.03 2.82L26.44 2.84L26.49 3.15C26.53 3.35 26.53 3.5 26.49 3.61C26.45 3.72 26.44 4.36 26.44 5.52L26.44 7.28L26.6 7.44L26.6 7.6L26.44 7.71L26.44 8.18C26.44 8.49 26.45 8.67 26.49 8.72L26.54 8.81L26.44 9.46L33.15 9.52L33.26 9.35L33.21 2.95L33.04 2.79L30.33 2.79ZM28.32 4.32L31.43 4.32L31.54 4.43L31.59 4.9C31.63 5.21 31.64 5.79 31.62 6.65L31.59 7.93L30.06 7.99C29.04 8.02 28.46 8.02 28.32 7.99L28.1 7.93L28.1 6.32C28.1 5.24 28.14 4.64 28.21 4.51ZM10.34 6.15C12.19 6.14 13.56 6.18 14.45 6.29C15.35 6.4 15.85 6.5 15.96 6.59L16.12 6.73L16.6 6.73L16.79 6.86C16.92 6.96 17.04 7.01 17.17 7.03C17.29 7.05 17.65 7.25 18.24 7.63C18.83 8.01 19.3 8.39 19.64 8.75C19.98 9.12 20.16 9.34 20.18 9.41L20.2 9.52L20.42 9.63L20.47 9.9L20.69 10.06L20.74 10.26C20.78 10.38 20.83 10.48 20.9 10.56L21.01 10.67L21.01 10.99L21.14 11.19C21.23 11.31 21.29 11.49 21.3 11.71C21.32 11.92 21.38 12.11 21.47 12.25L21.6 12.47L21.57 12.91C21.56 13.2 21.57 13.47 21.63 13.73C21.68 13.99 21.69 14.45 21.65 15.12C21.62 15.8 21.59 16.23 21.57 16.41C21.56 16.59 21.51 16.73 21.44 16.82C21.37 16.91 21.32 17.08 21.3 17.34C21.29 17.6 21.24 17.77 21.17 17.86C21.1 17.95 21.05 18.08 21.04 18.24L21.01 18.49L20.87 18.57C20.79 18.63 20.64 18.86 20.44 19.28C20.25 19.7 19.95 20.12 19.56 20.54C19.16 20.96 18.88 21.24 18.7 21.39C18.52 21.53 18.38 21.62 18.27 21.63L18.11 21.66L18.05 21.77C18.02 21.84 17.94 21.92 17.81 21.99C17.69 22.06 17.54 22.12 17.38 22.15C17.22 22.19 17.1 22.25 17.03 22.32L16.93 22.43L16.74 22.45C16.61 22.47 16.49 22.53 16.36 22.62L16.17 22.76L15.93 22.76C15.77 22.76 15.6 22.8 15.42 22.89C15.24 22.98 14.88 23.04 14.35 23.06L13.54 23.08L13.38 23.25L7.63 23.3L7.52 29.81L7.25 29.92L2.53 29.87L2.36 29.59L2.36 10.72L2.58 10.5L7.41 10.61L7.41 6.29L7.58 6.18L10.34 6.15ZM11.47 10.69C9.99 10.68 8.96 10.68 8.41 10.72L7.58 10.78L7.58 11.08C7.58 11.28 7.59 11.41 7.63 11.46L7.68 11.54L7.63 11.71C7.59 11.82 7.58 13 7.58 15.26L7.58 18.65L7.68 18.76L10.13 18.76C11.76 18.76 12.89 18.69 13.51 18.54C14.14 18.4 14.62 18.22 14.96 18C15.3 17.78 15.6 17.5 15.85 17.15C16.1 16.8 16.25 16.5 16.31 16.25C16.36 15.99 16.42 15.81 16.5 15.7C16.57 15.59 16.6 15.23 16.6 14.63C16.6 14.03 16.57 13.67 16.5 13.54C16.42 13.41 16.37 13.25 16.33 13.05C16.3 12.85 16.2 12.61 16.04 12.34C15.88 12.06 15.67 11.82 15.42 11.62C15.17 11.42 14.97 11.3 14.83 11.27C14.69 11.23 14.58 11.18 14.51 11.1L14.4 10.99L13.92 10.94L13.7 10.72L11.47 10.69Z";
    private static final String VEC_VISA = "M46.36 0.11C46.93 0.04 47.58 0 48.32 0C49.06 0 49.65 0.02 50.1 0.07C50.54 0.12 51.1 0.22 51.76 0.37C52.43 0.52 52.96 0.67 53.35 0.82L53.95 1.04L52.91 5.94L51.61 5.5C50.75 5.2 49.85 5.02 48.91 4.94C47.98 4.87 47.29 4.87 46.84 4.94C46.4 5.02 46.04 5.11 45.77 5.24C45.5 5.36 45.26 5.51 45.07 5.68C44.87 5.86 44.72 6.04 44.62 6.24C44.52 6.44 44.49 6.69 44.51 6.98L44.55 7.43L44.88 7.84C45.1 8.11 46.02 8.71 47.62 9.62C49.22 10.54 50.3 11.24 50.84 11.74C51.38 12.24 51.74 12.61 51.91 12.85C52.08 13.1 52.22 13.33 52.32 13.52C52.42 13.72 52.53 14.06 52.65 14.53C52.77 15 52.84 15.52 52.84 16.09C52.84 16.66 52.75 17.28 52.58 17.94C52.4 18.61 52.16 19.22 51.84 19.76C51.52 20.31 51.07 20.84 50.5 21.36C49.94 21.88 49.41 22.28 48.91 22.55C48.42 22.82 47.78 23.08 46.99 23.33C46.2 23.58 45.45 23.75 44.73 23.85C44.02 23.95 43.28 24 42.51 24C41.75 24 40.84 23.93 39.77 23.78C38.71 23.63 37.81 23.44 37.07 23.22C36.33 23 35.94 22.87 35.89 22.85L35.82 22.81L35.82 22.66C35.82 22.56 35.99 21.71 36.33 20.1L36.85 17.68L37.67 18.06C38.21 18.3 38.78 18.51 39.37 18.69C39.96 18.86 40.56 18.98 41.18 19.06C41.8 19.13 42.32 19.17 42.73 19.17C43.15 19.17 43.65 19.11 44.21 18.98C44.78 18.86 45.2 18.72 45.47 18.58C45.74 18.43 45.98 18.23 46.18 17.98C46.37 17.73 46.5 17.52 46.55 17.35C46.6 17.18 46.61 16.97 46.58 16.72C46.56 16.47 46.52 16.28 46.47 16.16C46.42 16.04 46.31 15.88 46.14 15.68C45.97 15.48 45.68 15.24 45.29 14.97C44.89 14.7 44.35 14.4 43.66 14.08C42.97 13.76 42.4 13.46 41.96 13.19C41.51 12.92 41.16 12.66 40.88 12.41C40.61 12.16 40.28 11.85 39.89 11.48C39.49 11.11 39.15 10.63 38.85 10.03C38.55 9.44 38.38 9.02 38.33 8.77C38.28 8.52 38.26 8.16 38.26 7.69C38.26 7.22 38.31 6.75 38.41 6.28C38.5 5.81 38.64 5.37 38.81 4.98C38.99 4.58 39.23 4.16 39.55 3.72C39.87 3.27 40.18 2.91 40.48 2.64C40.77 2.37 41.08 2.12 41.4 1.89C41.72 1.67 42.14 1.44 42.66 1.19C43.18 0.94 43.78 0.72 44.47 0.52C45.16 0.32 45.79 0.19 46.36 0.11ZM0.15 0.45L5.51 0.45C9.09 0.45 11.01 0.5 11.29 0.59C11.56 0.69 11.82 0.84 12.06 1.04C12.31 1.24 12.54 1.57 12.76 2.04C12.99 2.51 13.5 4.98 14.32 9.44L15.54 16.12L15.72 15.83C15.85 15.63 15.92 15.46 15.95 15.31C15.97 15.16 16.18 14.63 16.58 13.71C16.97 12.79 17.18 12.26 17.2 12.11C17.23 11.96 17.44 11.43 17.83 10.51C18.23 9.6 18.44 9.07 18.46 8.92C18.49 8.77 18.7 8.24 19.09 7.32C19.49 6.4 20.03 5.03 20.72 3.2L21.76 0.45L28.05 0.45L18.43 23.63L12.06 23.63L9.73 14.45C8.18 8.33 7.31 5.04 7.14 4.57C6.97 4.1 6.75 3.74 6.47 3.49C6.2 3.24 5.77 2.98 5.18 2.71C4.59 2.44 3.82 2.15 2.89 1.86C1.95 1.56 1.23 1.36 0.74 1.26L0 1.11ZM30.64 0.45L36.63 0.45L36.59 0.71C36.57 0.88 35.75 4.73 34.15 12.26L31.75 23.55L25.75 23.63ZM63.49 0.45L69.19 0.45L74 23.63L68.45 23.63L67.71 20.14L60.09 20.14L58.83 23.63L52.54 23.63L56.98 12.93C59.94 5.8 61.47 2.13 61.57 1.93C61.67 1.73 61.8 1.54 61.97 1.34C62.15 1.14 62.44 0.94 62.86 0.74ZM64.9 6.76L61.79 15.38L66.75 15.38Z";
    private static final String VEC_AMEX = "M1.31 12.03L3.7 12.03L4.41 13.68L4.45 12.03L7.36 12.03L7.41 12.15C7.44 12.23 7.51 12.43 7.62 12.76L7.78 13.25L8.2 12.03L21.23 12.03L21.23 12.64L21.38 12.52C21.47 12.45 21.58 12.38 21.7 12.31C21.83 12.25 21.97 12.2 22.12 12.17C22.28 12.14 22.4 12.12 22.48 12.1C22.55 12.09 23.37 12.07 24.91 12.05L27.23 12.03L27.94 13.68L27.98 12.03L30.42 12.03L31.03 12.97L31.08 12.03L33.52 12.03L33.52 17.67L31.03 17.67L31.01 17.58C30.99 17.51 30.97 17.46 30.94 17.41C30.91 17.37 30.88 17.32 30.84 17.27C30.81 17.22 30.77 17.16 30.73 17.08C30.68 17.01 30.62 16.93 30.56 16.85L30.47 16.73L30.42 17.67L26.86 17.67L26.53 16.78L25.59 16.78L25.22 17.67L23.81 17.67C22.88 17.67 22.34 17.66 22.22 17.62C22.09 17.59 21.94 17.53 21.75 17.44C21.56 17.34 21.44 17.26 21.38 17.2L21.28 17.11L21.23 17.67L17.53 17.67L17.32 17.41C17.18 17.24 17.08 17.11 17.02 17.04L16.92 16.92L16.88 17.67L3.33 17.67L2.95 16.78L2.02 16.78L1.69 17.67L0 17.67L0 15.09L0.07 14.99C0.12 14.93 0.16 14.84 0.21 14.73C0.26 14.62 0.3 14.51 0.35 14.4C0.4 14.3 0.45 14.19 0.49 14.08C0.54 13.97 0.59 13.86 0.63 13.75C0.68 13.64 0.73 13.53 0.77 13.42C0.82 13.31 0.87 13.2 0.91 13.09C0.96 12.98 1.01 12.87 1.05 12.76C1.1 12.65 1.16 12.5 1.22 12.31ZM1.83 12.74L1.71 12.97C1.63 13.13 1.56 13.28 1.5 13.42C1.44 13.56 1.38 13.68 1.34 13.79C1.29 13.9 1.24 14.01 1.2 14.12C1.15 14.23 1.1 14.34 1.05 14.45C1.01 14.56 0.96 14.67 0.91 14.78C0.87 14.89 0.82 15 0.77 15.11C0.73 15.22 0.68 15.33 0.63 15.44C0.59 15.55 0.54 15.66 0.49 15.77C0.45 15.88 0.4 15.99 0.35 16.1C0.3 16.21 0.26 16.32 0.21 16.43C0.16 16.54 0.12 16.65 0.09 16.78L0.05 16.97L1.17 16.97L1.5 16.12L3.47 16.12L3.8 16.97L4.97 16.97L4.95 16.83C4.93 16.73 4.9 16.65 4.85 16.59C4.8 16.53 4.76 16.44 4.71 16.33C4.66 16.22 4.62 16.11 4.57 16C4.52 15.89 4.48 15.78 4.43 15.67C4.38 15.56 4.34 15.45 4.29 15.34C4.24 15.23 4.2 15.13 4.15 15.02C4.1 14.91 4.02 14.73 3.91 14.48C3.8 14.22 3.73 14.04 3.68 13.93C3.63 13.83 3.59 13.72 3.54 13.61C3.49 13.5 3.45 13.39 3.4 13.28C3.35 13.17 3.31 13.06 3.28 12.95L3.23 12.78ZM5.16 12.74L5.16 16.97L6.19 16.97L6.19 13.91L6.28 14.08C6.34 14.19 6.39 14.31 6.42 14.45C6.45 14.59 6.51 14.77 6.59 14.99C6.66 15.21 6.8 15.6 7.01 16.14L7.31 16.97L8.25 16.92L8.46 16.28C8.6 15.86 8.7 15.56 8.77 15.39C8.83 15.22 8.9 15.02 8.98 14.8C9.05 14.58 9.12 14.39 9.19 14.22L9.28 13.96L9.38 16.97L10.41 16.97L10.41 12.74L8.72 12.74L7.83 15.42L7.76 15.25C7.71 15.14 7.55 14.69 7.27 13.91L6.84 12.74ZM11.16 12.74L11.16 16.97L14.58 16.97L14.58 16.03L12.19 16.03L12.19 15.27L14.53 15.27L14.48 14.38L12.19 14.38L12.19 13.68L14.58 13.68L14.58 12.74ZM15.19 12.74L15.19 16.92L16.22 16.97L16.22 15.51L16.73 15.46L16.78 15.56C16.81 15.62 16.87 15.68 16.95 15.74C17.02 15.81 17.11 15.89 17.2 16C17.3 16.11 17.38 16.21 17.46 16.31C17.54 16.4 17.62 16.5 17.7 16.59C17.77 16.68 17.84 16.77 17.88 16.85L17.95 16.97L19.22 16.97L19.17 16.87C19.14 16.81 19.06 16.72 18.94 16.61C18.81 16.5 18.68 16.37 18.54 16.21C18.4 16.06 18.26 15.89 18.12 15.72L17.91 15.46L18.07 15.39C18.18 15.34 18.27 15.31 18.33 15.27C18.39 15.24 18.44 15.2 18.47 15.16C18.5 15.11 18.59 15.01 18.73 14.85C18.87 14.69 18.95 14.51 18.98 14.31C19.02 14.11 18.99 13.89 18.91 13.65C18.84 13.42 18.74 13.25 18.63 13.14C18.52 13.03 18.37 12.93 18.16 12.85C17.96 12.78 17.41 12.74 16.52 12.74ZM19.45 12.74L19.45 16.97L20.48 16.97L20.53 12.74ZM23.48 12.74C22.95 12.74 22.55 12.78 22.29 12.88C22.02 12.97 21.8 13.11 21.61 13.3C21.42 13.49 21.28 13.72 21.19 14.01C21.09 14.29 21.05 14.57 21.05 14.85C21.05 15.13 21.09 15.42 21.19 15.7C21.28 15.98 21.41 16.21 21.59 16.4C21.76 16.59 21.94 16.72 22.12 16.8C22.31 16.88 22.52 16.93 22.73 16.94L23.06 16.97L23.48 16.17L23.11 16.07C22.86 16.01 22.66 15.92 22.5 15.79C22.34 15.67 22.24 15.55 22.2 15.44C22.15 15.33 22.12 15.14 22.12 14.87C22.12 14.61 22.15 14.42 22.2 14.31C22.24 14.2 22.29 14.13 22.34 14.1C22.38 14.07 22.45 14.01 22.55 13.91L22.69 13.77L24.28 13.72L24.28 12.74L23.48 12.74ZM25.36 12.74L23.58 16.97L24.75 16.97L25.08 16.12L27.05 16.12L27.38 16.97L28.55 16.97L26.77 12.74ZM28.69 12.74L28.69 16.92L29.72 16.97L29.72 14.29L29.81 14.4C29.88 14.48 29.97 14.6 30.09 14.76C30.22 14.91 30.29 15.02 30.3 15.09C30.32 15.15 30.34 15.2 30.38 15.25C30.41 15.3 30.48 15.4 30.61 15.56C30.73 15.71 30.8 15.82 30.82 15.89C30.84 15.95 30.86 16 30.89 16.05C30.92 16.1 30.95 16.14 30.98 16.19C31.02 16.24 31.05 16.28 31.08 16.33C31.11 16.38 31.15 16.44 31.2 16.52C31.24 16.6 31.3 16.69 31.38 16.8L31.5 16.97L32.77 16.97L32.81 12.74L31.73 12.74L31.73 15.32L31.55 15.09C31.42 14.93 31.35 14.82 31.34 14.76C31.32 14.69 31.25 14.58 31.12 14.43C31 14.27 30.93 14.16 30.91 14.1C30.9 14.04 30.88 13.98 30.84 13.93C30.81 13.89 30.78 13.84 30.75 13.79C30.72 13.75 30.69 13.7 30.66 13.65C30.62 13.61 30.59 13.56 30.56 13.51C30.53 13.46 30.49 13.4 30.45 13.32C30.4 13.25 30.36 13.18 30.33 13.14C30.3 13.09 30.24 13.01 30.16 12.9L30.05 12.74ZM16.27 13.68L16.95 13.68C17.4 13.68 17.67 13.71 17.77 13.77L17.91 13.86L17.95 14.29L17.91 14.36C17.88 14.4 17.81 14.45 17.72 14.5C17.62 14.55 17.36 14.57 16.92 14.57L16.27 14.57ZM2.48 13.72L3.09 15.18L1.92 15.18L1.97 15.06C2 14.98 2.03 14.91 2.06 14.83C2.09 14.75 2.13 14.66 2.18 14.55C2.23 14.44 2.27 14.34 2.3 14.26C2.33 14.19 2.37 14.08 2.41 13.93ZM26.02 13.72L26.06 13.82C26.09 13.88 26.12 13.95 26.16 14.03C26.19 14.11 26.22 14.19 26.25 14.26C26.28 14.34 26.35 14.51 26.46 14.78L26.62 15.18L25.45 15.18ZM6.98 19.41L12.94 19.41L13.01 19.48C13.05 19.53 13.1 19.58 13.15 19.64C13.2 19.71 13.24 19.77 13.29 19.83C13.34 19.9 13.39 19.97 13.45 20.04L13.55 20.16L13.73 20.11L13.83 20C13.89 19.92 13.98 19.8 14.09 19.64L14.25 19.41L35.95 19.41L35.95 20.11L34.83 20.11C34.08 20.11 33.61 20.13 33.42 20.16C33.23 20.19 33.09 20.23 32.98 20.28C32.87 20.33 32.8 20.37 32.77 20.42C32.73 20.47 32.68 20.51 32.6 20.56L32.48 20.63L32.37 20.89C32.29 21.06 32.25 21.25 32.25 21.45C32.25 21.66 32.27 21.81 32.3 21.92C32.33 22.03 32.38 22.14 32.44 22.23C32.5 22.32 32.57 22.4 32.65 22.46C32.73 22.53 32.83 22.58 32.95 22.63C33.08 22.68 33.38 22.7 33.84 22.7C34.31 22.7 34.59 22.72 34.69 22.75L34.83 22.79L34.88 22.86C34.91 22.91 34.92 22.99 34.92 23.1L34.92 23.26L34.78 23.36C34.69 23.42 34.27 23.45 33.52 23.45L32.39 23.45L32.39 24.34L33.68 24.34C34.54 24.34 35.06 24.31 35.25 24.23C35.44 24.15 35.57 24.07 35.65 23.99C35.73 23.91 35.78 23.83 35.81 23.73L35.86 23.59L35.95 24.72L35.77 24.81C35.64 24.88 35.51 24.93 35.37 24.98C35.23 25.03 35.12 25.05 35.04 25.05C34.96 25.05 32.88 25.06 28.8 25.07L22.69 25.1L22.62 25.03C22.57 24.98 22.51 24.91 22.43 24.81C22.35 24.72 22.28 24.63 22.22 24.56C22.16 24.48 22.1 24.41 22.05 24.34L21.98 24.25L21.98 25.1L19.59 25.1L19.59 23.59L19.5 23.64C19.44 23.67 19.33 23.69 19.17 23.71C19.02 23.73 18.74 23.74 18.35 23.76L17.77 23.78L17.77 25.1L14.2 25.1L14.04 24.91C13.93 24.78 13.85 24.69 13.8 24.63C13.76 24.56 13.71 24.5 13.66 24.44L13.59 24.34L13.48 24.39C13.4 24.42 13.34 24.47 13.29 24.53C13.24 24.6 13.16 24.7 13.05 24.86L12.89 25.1L6.98 25.1ZM7.73 20.11L7.69 24.34L11.11 24.34L11.11 23.45L8.77 23.45L8.77 22.7L11.06 22.7L11.06 21.81L8.77 21.81L8.77 21.05L11.11 21.05L11.11 20.11ZM11.25 20.11L12.94 22.23L12.87 22.37C12.82 22.46 12.77 22.54 12.7 22.58C12.64 22.63 12.58 22.69 12.52 22.77C12.45 22.85 12.39 22.93 12.33 23.01C12.27 23.08 12.2 23.16 12.14 23.24C12.08 23.32 12.01 23.4 11.93 23.5C11.85 23.59 11.78 23.68 11.72 23.76C11.66 23.84 11.59 23.91 11.53 23.99C11.47 24.07 11.41 24.15 11.37 24.23L11.3 24.34L12.61 24.34L12.7 24.23C12.77 24.15 12.82 24.08 12.87 24.02C12.91 23.95 12.96 23.89 13.01 23.83C13.05 23.77 13.1 23.7 13.15 23.64C13.2 23.58 13.24 23.51 13.29 23.45C13.34 23.39 13.38 23.31 13.43 23.22L13.5 23.08L13.57 23.15C13.62 23.19 13.7 23.27 13.8 23.38C13.91 23.49 13.99 23.58 14.04 23.64C14.09 23.7 14.13 23.77 14.18 23.83C14.23 23.89 14.27 23.95 14.32 24.02C14.37 24.08 14.41 24.15 14.46 24.23L14.53 24.34L15.84 24.34L14.2 22.28L14.27 22.14C14.32 22.04 14.45 21.89 14.65 21.67C14.85 21.45 14.98 21.3 15.05 21.22C15.11 21.14 15.23 20.98 15.42 20.75C15.61 20.51 15.73 20.35 15.77 20.26L15.84 20.11L14.62 20.11L14.46 20.3C14.35 20.43 14.27 20.52 14.23 20.58C14.18 20.65 14.12 20.72 14.06 20.8C14 20.87 13.95 20.95 13.9 21.01C13.85 21.07 13.8 21.14 13.73 21.22L13.64 21.34L13.45 21.34L13.36 21.22C13.3 21.14 13.24 21.07 13.2 21.01C13.15 20.95 13.1 20.88 13.05 20.82C13.01 20.76 12.95 20.69 12.89 20.61C12.83 20.53 12.77 20.46 12.73 20.4C12.68 20.33 12.64 20.27 12.61 20.21L12.56 20.11ZM16.03 20.11L15.98 24.34L17.06 24.34L17.06 23.03L17.74 23.03C18.2 23.03 18.47 23.02 18.56 23.01C18.66 22.99 18.77 22.96 18.91 22.91C19.05 22.86 19.15 22.83 19.2 22.79C19.24 22.76 19.31 22.71 19.41 22.63C19.5 22.55 19.56 22.49 19.59 22.44C19.62 22.39 19.66 22.32 19.71 22.23C19.76 22.14 19.79 21.95 19.8 21.67C19.82 21.38 19.79 21.15 19.71 20.96C19.63 20.77 19.52 20.62 19.38 20.49C19.24 20.37 19.11 20.28 18.98 20.23C18.86 20.19 18.34 20.15 17.41 20.14ZM20.34 20.11L20.3 24.34L21.33 24.34L21.38 22.93L21.8 22.84L23.06 24.34L24.33 24.34L24.19 24.2C24.09 24.11 23.98 23.98 23.84 23.83C23.7 23.67 23.56 23.52 23.44 23.38C23.31 23.24 23.2 23.11 23.11 23.01L22.97 22.84L23.3 22.7C23.52 22.61 23.67 22.51 23.77 22.42C23.86 22.32 23.93 22.23 23.98 22.14C24.02 22.04 24.06 21.89 24.09 21.69C24.12 21.49 24.12 21.31 24.09 21.17C24.06 21.03 24.02 20.92 23.95 20.84C23.89 20.77 23.83 20.68 23.77 20.58C23.7 20.49 23.65 20.43 23.6 20.4C23.55 20.37 23.48 20.33 23.39 20.28C23.3 20.23 23.17 20.2 23.02 20.19C22.86 20.17 22.38 20.15 21.56 20.14ZM24.61 20.11L24.56 24.34L27.98 24.34L27.98 23.45L25.64 23.45L25.64 22.7L27.94 22.7L27.94 21.81L25.64 21.81L25.64 21.05L27.98 21.05L27.98 20.11ZM30.96 20.11C30.23 20.11 29.8 20.12 29.67 20.14C29.55 20.15 29.43 20.18 29.32 20.21C29.21 20.24 29.11 20.28 29.02 20.33C28.92 20.37 28.82 20.45 28.71 20.56C28.6 20.67 28.52 20.82 28.45 21.01C28.39 21.2 28.36 21.35 28.36 21.48C28.36 21.6 28.38 21.73 28.41 21.85C28.44 21.98 28.52 22.12 28.64 22.28C28.77 22.43 28.88 22.54 28.97 22.58C29.06 22.63 29.4 22.67 29.98 22.7C30.55 22.73 30.88 22.77 30.94 22.82L31.03 22.89L31.08 23.17L30.89 23.4L28.5 23.45L28.5 24.34L29.79 24.34C30.65 24.34 31.16 24.31 31.34 24.25C31.51 24.19 31.65 24.1 31.76 23.99C31.87 23.88 31.95 23.78 31.99 23.69C32.04 23.59 32.07 23.4 32.09 23.12C32.1 22.84 32.09 22.64 32.04 22.51C31.99 22.39 31.94 22.28 31.88 22.21C31.81 22.13 31.76 22.07 31.71 22.04C31.66 22.01 31.59 21.97 31.5 21.92C31.41 21.88 31.32 21.85 31.24 21.85C31.16 21.85 30.88 21.85 30.4 21.83L29.67 21.81L29.39 21.52L29.44 21.24L29.58 21.1L29.67 21.1C29.73 21.1 30.08 21.09 30.7 21.08L31.64 21.05L32.06 20.11L30.96 20.11ZM35.91 20.21L35.95 22.46L35.88 22.37C35.84 22.31 35.77 22.23 35.67 22.14C35.58 22.04 35.48 21.97 35.37 21.92C35.26 21.88 34.93 21.85 34.38 21.83C33.84 21.81 33.52 21.78 33.45 21.74L33.33 21.67L33.28 21.29L33.47 21.1L35.53 21.05ZM21.38 21.05L22.69 21.05L23.02 21.29L23.06 21.67L22.78 21.95L21.38 21.95ZM17.06 21.1L17.77 21.1C18.23 21.1 18.5 21.12 18.56 21.15C18.62 21.18 18.67 21.22 18.7 21.27C18.73 21.31 18.75 21.37 18.75 21.43C18.75 21.49 18.75 21.57 18.75 21.67L18.75 21.81L18.47 22.04L17.06 22.04Z";

    private final Map<String, Path> svgPathCache = new HashMap<>();

    private Path getParsedSvgPath(String key, String d) {
        Path cached = svgPathCache.get(key);
        if (cached != null) return cached;
        Path p = new Path();
        p.setFillType(Path.FillType.EVEN_ODD);
        int len = d.length();
        int i = 0;
        char cmd = 0;
        float[] nums = new float[6];
        int nCount = 0;
        int needed = 0;
        while (i < len) {
            char ch = d.charAt(i);
            if (ch == ' ' || ch == ',' || ch == '\t' || ch == '\n' || ch == '\r') {
                i++;
                continue;
            }
            if ((ch >= 'A' && ch <= 'Z') || (ch >= 'a' && ch <= 'z')) {
                cmd = ch;
                i++;
                if (cmd == 'Z' || cmd == 'z') {
                    p.close();
                    needed = 0;
                } else if (cmd == 'M' || cmd == 'L') {
                    needed = 2;
                } else if (cmd == 'C') {
                    needed = 6;
                } else {
                    needed = 0;
                }
                nCount = 0;
                continue;
            }
            int start = i;
            if (ch == '-' || ch == '+') i++;
            while (i < len) {
                char c2 = d.charAt(i);
                if ((c2 >= '0' && c2 <= '9') || c2 == '.') i++;
                else break;
            }
            if (i > start) {
                nums[nCount++] = Float.parseFloat(d.substring(start, i));
                if (nCount == needed) {
                    if (cmd == 'M') {
                        p.moveTo(nums[0], nums[1]);
                        cmd = 'L';
                    } else if (cmd == 'L') {
                        p.lineTo(nums[0], nums[1]);
                    } else if (cmd == 'C') {
                        p.cubicTo(nums[0], nums[1], nums[2], nums[3], nums[4], nums[5]);
                    }
                    nCount = 0;
                }
            } else {
                i++;
            }
        }
        svgPathCache.put(key, p);
        return p;
    }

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
            if ("nubank".equals(key)) { vbW = 65f; vbH = 36f; }
            else if ("mercadopago".equals(key)) { vbW = 132f; vbH = 34f; }
            else if ("santander".equals(key)) { vbW = 132f; vbH = 24f; }
            else if ("bb".equals(key)) { vbW = 34f; vbH = 34f; }
            else if ("caixa".equals(key)) { vbW = 112f; vbH = 27f; }
            else if ("bradesco".equals(key)) { vbW = 35f; vbH = 34f; }
            else if ("picpay".equals(key)) { vbW = 36f; vbH = 32f; }
            else if ("visa".equals(key)) { vbW = 74f; vbH = 24f; targetH *= 0.80f; }
            else if ("mastercard".equals(key)) { vbW = 39f; vbH = 25f; targetH *= 1.10f; }
            else if ("amex".equals(key)) { vbW = 36f; vbH = 36f; }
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
            paint.setStyle(Paint.Style.FILL);
            if ("nubank".equals(key)) {
                paint.setColor(fg);
                c.drawPath(getParsedSvgPath("nubank", VEC_NUBANK), paint);
            } else if ("mercadopago".equals(key)) {
                paint.setColor(fg);
                c.drawPath(getParsedSvgPath("mercadopago", VEC_MERCADOPAGO), paint);
            } else if ("santander".equals(key)) {
                paint.setColor(fg);
                c.drawPath(getParsedSvgPath("santander", VEC_SANTANDER), paint);
            } else if ("bb".equals(key)) {
                paint.setColor(fg);
                c.drawPath(getParsedSvgPath("bb", VEC_BB), paint);
            } else if ("caixa".equals(key)) {
                paint.setColor(fg);
                c.drawPath(getParsedSvgPath("caixa_0", VEC_CAIXA_0), paint);
                paint.setColor(Color.parseColor("#FF7A00"));
                c.drawPath(getParsedSvgPath("caixa_1", VEC_CAIXA_1), paint);
            } else if ("bradesco".equals(key)) {
                paint.setColor(fg);
                c.drawPath(getParsedSvgPath("bradesco", VEC_BRADESCO), paint);
            } else if ("picpay".equals(key)) {
                paint.setColor(fg);
                c.drawPath(getParsedSvgPath("picpay", VEC_PICPAY), paint);
            } else if ("visa".equals(key)) {
                paint.setColor(fg);
                c.drawPath(getParsedSvgPath("visa", VEC_VISA), paint);
            } else if ("mastercard".equals(key)) {
                c.save();
                c.translate(-8.5f, -4.5f);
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
                c.restore();
            } else if ("amex".equals(key)) {
                paint.setColor(Color.parseColor("#006FCF"));
                c.drawRoundRect(new RectF(0f, 0f, 36f, 36f), 5f, 5f, paint);
                paint.setColor(Color.WHITE);
                c.drawPath(getParsedSvgPath("amex", VEC_AMEX), paint);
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
        String curYm = currentYM();
        for (int i = 0; i < ps.length(); i++) {
            final JSONObject p = ps.optJSONObject(i);
            if (p == null) continue;
            JSONObject pCardObj = findById("creditCards", p.optInt("cardId"));
            String cardName = pCardObj != null ? pCardObj.optString("name", "Cartão") : "Cartão";
            int cardCol = pCardObj != null ? parseColorSafe(pCardObj.optString("color"), pal.purple) : pal.purple;
            String refYm = pCardObj != null ? pCardObj.optString("cycleMonth") : curYm;
            int offRef = diffMonthsYM(p.optString("startMonth"), refYm);
            int offCur = diffMonthsYM(p.optString("startMonth"), curYm);
            int inst = Math.max(1, p.optInt("installments", 1));
            boolean settled = p.optBoolean("settled", false);
            boolean fin = settled || offRef >= inst;
            boolean active = !settled && curYm.equals(refYm) && offCur >= 0 && offCur < inst;
            boolean future = !fin && !active;
            if ("active".equals(ccFilter) && !active) continue;
            if ("future".equals(ccFilter) && !future) continue;
            if (!q.isEmpty() && !normText(p.optString("desc")).contains(q) && !normText(p.optString("category")).contains(q) && !normText(cardName).contains(q)) continue;
            shown++;
            String status = active ? (inst > 1 ? (offCur + 1) + "/" + inst : "À vista") : (future ? "Futura (" + inst + "x)" : "Quitada");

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

        // 8-month stacked projection chart
        if (!"minima".equals(viewMode())) {
            LinearLayout projCard = makeCard();
            projCard.addView(makeTitle("Projeção (8 Meses)", 14));
            projCard.addView(makeSub("Faturas futuras agrupadas por cartão"));
            CcProjectionView pv = new CcProjectionView(this);
            projCard.addView(pv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(200)));
            contentContainer.addView(projCard);
        }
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
        modCard.addView(makeToggleRow("Agrupar Lançamentos (BETA)", "Agrupa receitas e despesas com mesma descrição", groupBeta(), new BoolCb() {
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
