# Arquitetura e Design

## Estrutura plana de arquivos

O projeto evita pastas aninhadas e gerenciadores pesados para facilitar compilação, auditoria e hospedagem estática:

```text
.
├── .github/workflows/release-and-pages.yml  # CI/CD: Release APK + GitHub Pages
├── wiki/                                    # Documentação pronta para GitHub Wiki
├── AndroidManifest.xml                      # Manifesto Android (Java puro, API 26+)
├── CHANGELOG.md                             # Histórico unificado de versões
├── Financas.java                            # App Android completo em arquivo único
├── LICENSE                                  # The Unlicense (domínio público)
├── Makefile                                 # Pipeline JDK 17 + Android SDK 35
├── README.md                                # Resumo e início rápido
├── index.html                               # App Web completo em arquivo único
└── package.json                             # Scripts locais (dev, build, lint)
```

## Princípios de paridade Web / Android

- Toda regra financeira (cálculo de ciclos de cartão, parcelamentos, mensalidades, agrupamentos, distância Damerau-Levenshtein, normalização de JSON legado, retrospectiva e PDF) é mantida sincronizada 1:1 entre `index.html` e `Financas.java`.
- As versões (`APP_VERSION`, `AndroidManifest.xml`, `Makefile`, `package.json`) e o `CHANGELOG.md` avançam em conjunto.

## Interface 100% personalizada

- **Tema Monokai Pro**: paletas **Escuro**, **Claro** e **Automático** (seguindo preferência do sistema).
- **Sem widgets ou diálogos nativos**: não são usados `alert`/`confirm`/`prompt` no navegador nem `AlertDialog`, `ProgressBar`, `Spinner`, `DatePickerDialog`, `TimePickerDialog` ou `android.widget.Toast` no Android. Todos os modais, pickers de data/mês/dia/hora, seletores de cor, steppers numéricos, dropdowns, toasts e overlays de carregamento são construídos do zero.
- **Zero emojis**: ícones exclusivamente em **SVG inline** na Web e desenhados via **`Canvas`/`Path`** no Android.
- **Edge-to-edge seguro**: proteção contra barras de status/navegação usando `WindowInsets` / `WindowInsetsController` no Android e `env(safe-area-inset-*)` na Web.

## Desempenho e responsividade

- **Android**: operações pesadas (I/O de arquivos, importação JSON, detecção de similares, geração de PNG/PDF e retrospectiva) executam em thread separada enquanto o overlay de carregamento animado permanece visível.
- **Web**: operações bloqueantes cedem quadro (`requestAnimationFrame`) para exibir a animação de loading antes do processamento.
- **Layout responsivo**: menu hambúrguer em telas estreitas e barra lateral fixa em telas largas, mantendo a mesma ordem e estrutura de navegação.
