# Tessera Launcher

> Launcher Android moderna e ultra-minimalista desenvolvida em **Kotlin** e **Jetpack Compose**, combinando estética monocromática minimalista com a navegação vertical rápida e ergonômica

---

## ✨ Características Principais

- **Design System Monocromático:**
  - Fundo preto AMOLED (`#000000`) com suporte a wallpaper translúcido (`windowShowWallpaper`).
  - Superfícies em `#141414` com bordas sutis de `1.dp` em `#262626`.
  - Tipografia geométrica estrita off-white (`#ECECEC`) e elementos secundários em `#757575`.
  - Cantos arredondados generosos (`26.dp` para a cápsula e `18.dp` para cartões de widgets).
  - Ícones monocromáticos processados via GPU com `ColorMatrix` no Compose.

- **Lupa Flutuante com Animação Estilo Gemini:**
  - Na tela inicial, exibe apenas a elegante Lupa flutuante (Tessera FAB).
  - Ao ser clicada, suas bordas executam uma animação fluida de brilho perimétrico em gradiente (estilo Gemini glow) enquanto se expande para a barra completa e revela os widgets.

- **Suporte a Widgets Nativos do Android (`AppWidgetHost`):**
  - Área central 100% limpa por padrão (sem relógio fixo intrusivo).
  - Suporte completo a hospedar widgets de qualquer aplicativo instalado no Android (relógios de terceiros, notas, previsão do tempo) com remoção via clique longo.

- **Painel de Widgets Modular & Personalizável:**
  - ⚡ **Bateria & Sinais:** Nível percentual, indicador de carregamento e barra de progresso.
  - 📅 **Data & Google Agenda:** Exibe data atual e sincroniza compromissos reais via `CalendarContract`, com toque abrindo o aplicativo de calendário escolhido.
  - 🎵 **Mídia Real do Sistema:** Conectado ao `NotificationListenerService` e `MediaSessionManager`, exibindo título e artista em reprodução no Android (Spotify, YouTube Music, etc.) com controles reais de Play/Pause, faixa seguinte e anterior.
  - 🔄 **Reordenação e Ativação/Desativação:** Organize e personalize a ordem dos mini-cards diretamente no menu de configurações.

- **Menu de Configurações da Launcher:**
  - Definição do player de música e aplicativo de calendário padrão.
  - Gerenciamento de permissões do sistema (Acesso a Notificações e Calendário com botão de 1 clique).
  - Alternância entre fundo Preto Puro AMOLED e modo Translúcido.
  - Adição de novos widgets nativos do sistema.

- **Navegação Vertical Ágil (Niagara Style):**
  - Gesto de *swipe-up* em qualquer ponto da tela para abrir a gaveta de aplicativos.
  - Indexador vertical A–Z na borda direita com busca $O(1)$ pré-computada para rolagem instantânea sem jank.

- **Arquitetura Reativa & Resiliente:**
  - `AppRepository` assíncrono com Coroutines (`Dispatchers.IO`) e escuta reativa a instalações/desinstalações de apps via `BroadcastReceiver`.
  - `MainViewModel` gerenciando `StateFlow` unificado com estados obrigatórios de UI: *Loading* (shimmer skeleton), *Empty* e *Error*.
  - `BackHandler` estrito de launcher que nunca encerra o aplicativo indevidamente.

---

## 🛠️ Tecnologias & Bibliotecas

- **Linguagem:** Kotlin 2.3+
- **UI Toolkit:** Jetpack Compose (BOM 2026.03.01)
- **Material Design:** Material 3 + Material Icons Extended
- **Arquitetura:** MVVM / Unidirectional Data Flow (StateFlow + Coroutines)
- **Widgets:** Android `AppWidgetHost` & `AppWidgetManager`
- **Compilador:** AGP 9.0+ & Gradle 9.1
- **Target SDK:** Android 16 (API 36) | **Min SDK:** Android 8.0 (API 26)

---

## 📲 Download & Instalação do APK

Você pode obter o APK compilado pronto para instalação no seu Android:
- 🚀 **APK Release (Otimizado):** [`apk/tessera-launcher-release.apk`](apk/tessera-launcher-release.apk)
- 📦 **APK Debug:** [`apk/tessera-launcher-debug.apk`](apk/tessera-launcher-debug.apk)
- 🏷️ **Página de Releases:** [Baixar na Release v4.5.0](https://github.com/beyonder96/tessera-launcher/releases/tag/v4.5.0)

### 🆕 Novidades na v4.5.0
- 🎤 **Letras Animadas estilo Apple Music no Modo StandBy:**
  - Painel de letras sincronizadas (`.lrc`) lado a lado com o player em paisagem (`42%`/`58%`) e alternância fluida via botão `LETRAS` em retrato, com fundo ambiente vivo derivado da capa do álbum.
  - Foco com física de mola na linha ativa, desfoque/opacidade progressivos (Android 12+ com fallback em versões anteriores), scroll centralizado, pulso em pausas instrumentais, toque em qualquer verso para pular (`seek`) e cache local em memória/disco via LRCLIB.
- 🎵 **Correção do Player na Central e no Stand fora do carregador (Issue #7):**
  - Reconexão automática do `NotificationListenerService` (`requestRebind`), fallback via `Notification.EXTRA_MEDIA_SESSION` para ROMs com economia de bateria agressiva, atualização sob demanda ao abrir a Central/StandBy e correção do cache de capa ao trocar de faixa.
  - Aviso acionável no card de música quando o serviço é pausado pela otimização de bateria.
- 💰 **Diagnóstico e Proteção Anti-Travamento no Bridge de Finanças:**
  - Pré-validação do `ContentProvider`, watchdog de 4,5s para eliminar o travamento eterno em *"Sincronizando..."*, fallback para `FINANCE_PULSE_URI`, botão de tentar novamente e máscara local no ícone do olho nos cards do ecossistema Tessera Core.

### 🆕 Novidades na v4.4.1
- 🕰️ **Redesign Completo dos Relógios PRO da Home:**
  - **Monolith**, **Outline**, **Flip**, **Arco do Dia**, **Analog Halo**, **Palavras** e **Nothing Dot-Matrix** redesenhados com proporções compactas, autoajuste responsivo sem quebras, leitura em dupla camada e fallback seguro de horário.
  - Ajuste de posicionamento na Tela Inicial para harmonizar relógios PRO mais altos com a moldura de fotos.
- 🔍 **Redesign das Barras de Pesquisa PRO:**
  - **Linha Minimal**, **Vidro Flutuante**, **Dot Matrix**, **Editorial Mono** e **Neon Edge** atualizadas com geometrias próprias, contraste corrigido no modo claro/monocromático, textura de pontos reais, lente óptica e halo luminoso.

### 🆕 Novidades na v4.4.0
- 🏦 **Compatibilidade Total com Apps de Banco:**
  - Serviço de Acessibilidade (`TesseraAccessibilityService`) removido definitivamente do launcher, eliminando bloqueios antifraude em aplicativos bancários. O bloqueio de tela por dois toques continua normalmente via Administrador do Dispositivo.
- 🎙️ **Assistente de Voz Tessera (Exclusivo Master):**
  - Novo painel flutuante Liquid Glass / Journal com Edge Aura, onda de áudio reativa, transcrição ao vivo, entrada alternativa por teclado e alternância instantânea entre resposta falada (TTS PT-BR) e modo silencioso.
  - Acionamento por botão no dock, gesto configurável e palavra de ativação `"Tessera"` restrita exclusivamente à Tela Inicial ativa.
  - Roteamento híbrido offline-first (`VoiceIntentRouter` para apps, busca semântica incluindo bancos, lanterna, som, mídia, Foco Zen, StandBy, tema, notas, timers/alarmes, clima, agenda, tempo de tela, cálculos/moedas e Tessera Core) com fallback para Groq/Gemini e contagem regressiva cancelável de **2s** para ações sensíveis.

### 🆕 Novidades na v4.3.11
- 🌐 **Mensagens de Rede & Fluxo de Restauração:**
  - Erros de DNS/rede (`UnknownHostException`, timeout, SSL) agora são exibidos de forma clara em português no modal de licença e no onboarding.
  - Feedback da restauração exibido diretamente junto ao botão **Restaurar Licença / Confirmar Código**.
  - Removido disparo automático de e-mail OTP na inicialização do app (evitando consumo de cooldown de 60s antes da solicitação do usuário).

### 🆕 Novidades na v4.3.10
- 🔐 **Restauração de Licença por E-mail & Código OTP:**
  - Novo campo dedicado no modal do Tessera Pro para informar o código de 6 dígitos recebido por e-mail (além de botão de reenvio e suporte ao formato `email codigo`).
  - Correção na validação do `restorePurchaseByEmail` e diferenciação visual entre mensagens informativas e erros de restauração.
  - Reconciliação automática de pagamentos pendentes no Mercado Pago e suporte ao envio transacional via Brevo/Resend no backend.

### 🆕 Novidades na v4.3.9
- ☁️ **Backup Automático no Google Drive:**
  - Novo backup automático e criptografado na pasta privada do app (`appDataFolder`) no Google Drive, com sincronização periódica a cada 24h, envio automático após alterações de configuração e opção de backup/restauração manual em *Extras*.
- ⚡ **Comandos Rápidos Exclusivos Master:**
  - Gerenciamento de comandos rápidos e prefixos `@` (`@calc`, `@wa`, `@call`, `@gasto`, etc.) movidos exclusivamente para o acesso Master, mantendo cálculos e conversões naturais disponíveis para todos.
- 🧑‍💻 **Desenvolvedor (Master) & Sobre mim:**
  - Especificações técnicas e ferramentas de depuração agora são exclusivas para acesso Master; demais usuários visualizam apenas a tela **Sobre mim**.

### 🆕 Novidades na v4.3.8
- ✨ **Novos Modal Sheets Premium:**
  - Menu de contexto do app (`AppContextMenu`), opções da Moldura de Foto (`PhotoWidget`) e modal de atualização agora usam modal sheets elegantes com tipografia editorial e suporte completo aos modos claro, escuro e AMOLED.
- 🧩 **Widgets na Central:**
  - Controles dedicados para aumentar e diminuir a altura de widgets de terceiros (como Gmail) na Central com atualização real de layout via `AppWidgetManager`.
- ⏱️ **Modo Foco & Bem-Estar Digital:**
  - Cálculo de tempo de tela alinhado ao Bem-Estar Digital (rastreamento preciso de transições intra-app, bloqueio de tela e fusão de intervalos).
- 📁 **Pastas & Gaveta de Apps:**
  - Renomeação inline de pastas diretamente na gaveta e ícones de pastas seguindo o formato, tema e badges da gaveta.
  - Card da IA na gaveta agora é limpo automaticamente ao fechar a gaveta ou limpar a busca, e modelos Gemini atualizados para `gemini-3.5-flash-lite` com fallback automático.
- 🛠️ **Correções de UX:**
  - Corrigido o acionamento acidental do preview da barra de pesquisa ao retornar para a Home, e texto inicial do player de música na Central ajustado para "Conectar Música".

### 🆕 Novidades na v4.3.7
- 🔍 **Barra de Pesquisa (Free & Pro + Preview):**
  - 6 estilos gratuitos (`Split Pill`, `Pill`, `Split Rounded`, `Rounded`, `Split Square`, `Square`) e 5 novos estilos Pro (`Linha Minimal`, `Vidro Flutuante`, `Dot Matrix`, `Editorial Mono`, `Neon Edge`).
  - Galeria com preview ao vivo nas Configurações e modo preview direto na Home ao pressionar e segurar a barra de pesquisa.
- 📁 **Correção e Melhoria de Pastas:**
  - Pastas agora exibem todos os aplicativos corretamente na busca e no modal, além de aparecerem em uma faixa dedicada no topo da gaveta de apps.
  - Suporte ao modo claro e proteção contra auto-launch sobre pastas correspondentes.
- ⚙️ **Atalhos de Configurações na Busca:**
  - Nova opção em *Busca → Atalhos de Configurações* para habilitar ou desabilitar recomendações de telas de configurações, e limpeza correta ao fechar a busca.

### 🆕 Novidades na v4.3.6
- ✨ **Springy Input no Onboarding (120Hz):**
  - Novo campo de e-mail nativo em Jetpack Compose com física de molas 1D: cada letra inserida ou colada entra com quique e rotação em cascata, caracteres apagados flutuam ao sair e o cursor se estica conforme a velocidade de deslocamento.
  - Disponível no Ato 5 logo abaixo do botão do Google para vincular o e-mail de novos usuários (com confirmação em pílula verde animada e pré-preenchimento automático no checkout) e também na restauração de assinatura por e-mail/OTP.

### 🆕 Novidades na v4.3.5
- 🕒 **Novos Relógios da Tela Inicial (Free & Pro):**
  - Estilos gratuitos: Nenhum, Cupertino Minimal, Editorial Elegance e Inline Glance — agora acessíveis a todos.
  - 6 novos relógios exclusivos Pro: **Analog Halo**, **Palavras** (hora por extenso), **Monolith**, **Arco do Dia**, **Flip** e **Outline**. O Nothing Dot-Matrix também passou a ser Pro.
- 🖼️ **Galeria com Preview ao Vivo:** a tela de Personalização exibe cada relógio em tempo real com as tags `FREE` e `PRO`.
- 👆 **Modo Preview na Home:** segure o relógio para deslizar entre todos os estilos, ver as tags e aplicar ou desbloquear com Pro ali mesmo.
- 🔒 **Assinatura expirada:** se o plano Pro acabar, a Home volta ao Cupertino Minimal sem perder sua escolha; ao renovar, o relógio retorna automaticamente.

### 🆕 Novidades na v4.3.4
- 🔐 **Sincronização da Chave Pública ECDSA P-256:**
  - Atualizada a chave pública de licenciamento em `LicenseManager.kt` e `scripts/generate_license.py` para alinhar com a chave de produção e chaves Master (`TESS-MSTR-...`).

### 🆕 Novidades na v4.3.3
- ⚡ **Gaveta de Apps Instantânea:**
  - Nova curva de mola responsiva (`springDrawer`), eliminação de recomposições por frame com `derivedStateOf` e abertura mais ágil da lista de aplicativos e teclado.
- 🔒 **Correção após Bloquear/Desbloquear a Tela:**
  - Corrigido o bug em que os aplicativos desapareciam da gaveta após bloquear e desbloquear o aparelho com a gaveta aberta.
- 🔍 **Busca sem Sobreposição:**
  - Corrigida a colisão visual de itens na lista de resultados durante a digitação rápida na busca de aplicativos.
- 🎨 **Consistência Visual na Central:**
  - Padronizado o tom neutro escuro e o acabamento de bordas dos cards da Central (Controles Rápidos, Anéis de Telemetria e Apps Sugeridos) com o card Pulso Financeiro.

### 🆕 Novidades na v4.3.2
- 🔄 **Atualizações Integradas no Próprio App:**
  - Novo fluxo completo de atualização dentro do Tessera Launcher: download direto do APK com barra de progresso em tempo real, validação de redirecionamentos HTTPS, verificação de integridade **SHA-256**, solicitação guiada da permissão de instalação e abertura imediata do instalador via `FileProvider` — sem sair para o navegador.
- ✨ **StandBy Pro — Troca Animada de Cards & Visual Limpo:**
  - Os cards do **Dashboard StandBy** (Clima, Agenda, Mídia e Bateria) agora trocam fisicamente de lugar com o card do topo com física de mola, profundidade 3D, aura radial colorida e reflexo diagonal na chegada.
  - Removidos os pontos indicadores laterais e a tela de Relógio Pastel + Música, deixando a navegação do StandBy mais limpa e direta.
- 🛡️ **Estabilidade da Lista de Apps:**
  - Uso de `uniqueKey` nas listas `LazyColumn` para evitar crashes por chaves duplicadas com múltiplos perfis/apps.

### 🆕 Novidades na v4.3.1
- 🧭 **Correção Crítica da Tela Inicial & Gestos (Primeiro Uso):**
  - Corrigido o bug que cancelava o `pointerInput` no meio do arraste quando a gaveta ou painel lateral passavam de `1%`, evitando o travamento visual da gaveta semitransparente e o sumiço do relógio/gestos na Home.
  - Toque na lupa inicial agora abre diretamente a busca junto à lista de apps (sem tela preta vazia) e retorna ao repouso com transição suave ao pressionar o botão Início do sistema.
  - Ao concluir o Onboarding (Ato 5), a Home inicia sempre limpa, centralizada e com todos os gestos (↑, →, ↓, ←, dois dedos e 2× toque) responsivos em 120Hz.

### 🆕 Novidades na v4.3.0
- 🔐 **Entrar com o Google no Primeiro Acesso (1 Toque):**
  - Integração nativa via AndroidX Credential Manager no Ato 5 do Onboarding e na tela de Licença, preenchendo seu nome e restaurando automaticamente assinaturas Pro vinculadas ao seu e-mail.
- ⚡ **Gestos Sem Fricção & Permissões Limpas (Zero-Permission-First):**
  - Novos gestos padrão que funcionam na hora sem exigir Acessibilidade (Busca rápida, Modo StandBy Pro, Lanterna e Hub de Notificações Tessera).
  - Novo bloqueio de tela em 1 toque via **Administrador do Dispositivo** (`TesseraDeviceAdminReceiver`), evitando o bloqueio de Configurações Restritas do Android 13–16; Acessibilidade removida do Onboarding e mantida como *Modo Avançado Opcional* (sem a flag `canPerformGestures`).
- 🕰️ **Correções na Home & Central de Telemetria:**
  - Corrigida a exibição padrão do **Relógio Editorial da Tela Inicial** na primeira instalação (`CUPERTINO_MINIMAL` / fallback `MINIMAL`).
  - **Widget de Foto na Tela Inicial** agora é opcional e vem **desativado por padrão**, com controle direto em *Personalização*.
  - Correção da contagem precisa de **Tempo de Tela (hoje via `UsageEvents`)** e atualização imediata de **Memória RAM** na Central de Widgets.

### 🆕 Novidades na v4.2.0
- 🔐 **Segurança & Licenciamento Assimétrico (Acesso Aberto):**
  - Validação offline e de tokens com assinatura assimétrica **ECDSA P-256** (`X.509` embutida) e armazenamento protegido em `SecureVaultPreferences`.
  - Correção do suporte a **Work Profile** e **Apps Ocultos** preservando `UserHandle` e histórico em background.
- ⚡ **Fluidez 120Hz & Navegação 1:1:**
  - Gestos contínuos 1:1 com `VelocityTracker` na gaveta de aplicativos e no painel lateral (`leftScreenMode = "widgets"` padrão para descoberta imediata), com suporte nativo a `PredictiveBackHandler`.
  - Busca instantânea com normalização de acentos e tolerância a 1 erro de digitação (Damerau-Levenshtein), mantendo segurança contra *auto-launch* acidental.
  - Otimizações de consumo zero em repouso, cache assíncrono de ícones e `Safe Mode` preventivo para widgets nativos após crashes.
- 💬 **Canais Oficiais de Feedback & Diagnóstico:**
  - Envio direto de diagnóstico e relato de bugs via **GitHub Issues** e **WhatsApp** na tela de Transparência e no Modo de Segurança, além do auto-atualizador integrado via GitHub Releases.

### 🆕 Novidades na v4.1.3
- ✨ **Dashboard StandBy com Expansão Suave:** os cards (Clima, Agenda, Mídia e Bateria) se alternam expandindo lenta e suavemente para uma versão detalhada (sensação/umidade, próximo evento, controles e progresso de mídia, estado da bateria).
- 🔕 **Sem Banners do Sistema no StandBy:** enquanto o modo StandBy está aberto, os banners (heads-up) de notificação do sistema são ocultados, mantendo o alerta próprio do Tessera. Requer a permissão "Acesso a Não Perturbe" (nova linha em Permissões); opção para desativar nas configurações rápidas do StandBy.

### 🆕 Novidades na v4.1.2
- 🕰️ **StandBy Pro — Cores por Swipe Vertical & Indicadores Sincronizados:**
  - **Swipe Vertical para Cores do Relógio:** Deslizar para cima ou para baixo nas telas de **Relógio Condensado**, **Relógio Pastel** e **Porta-Retratos** alterna as cores/paletas do relógio com transição animada suave e feedback háptico.
  - **Bolinhas Laterais Sincronizadas:** Os indicadores discretos na borda direita passam a acompanhar automaticamente a cor ativa do relógio em tempo real.
- ✨ **Dashboard StandBy com Destaque Rotativo:**
  - Os 4 cards rápidos (**Clima**, **Agenda**, **Mídia** e **Bateria**) agora alternam automaticamente em intervalos curtos (~4 segundos), trazendo sempre um novo card em destaque para o topo com borda iluminada, gradiente sutil e transição vertical fluida.

### 🆕 Novidades na v4.1.1
- 🎬 **Onboarding Flagship em 5 Atos & Guia Animado de Permissões:**
  - **Fluxo Expandido para 5 Atos:** Novo **Ato 4 (Permissões & Padrão)** com animação demonstrativa para definir o Tessera como Lançador Padrão, explicação clara do papel de cada permissão e guia visual interativo para **Configurações Restritas do Android 13+** (`PermissionGuideComponents`), além de **Ato 5 (Assinatura & Modo Teste)** com auto-validação de conta/chave e detecção de reinstalação.
  - **Tema Automático (Dia/Noite):** Novo modo `AUTO` que alterna automaticamente entre **Claro (Journal)** durante o dia e **AMOLED** à noite, com preview ao vivo no Onboarding e na tela de Personalização.
  - **Micro-tag Contextual `TESTE` / `PRO`:** Indicador sutil nos itens Pro das Configurações, Pastas, Comandos, Gestos, Personalização, Apps Ocultos, Tela Lateral e Menu de Contexto — exibindo `TESTE` durante o trial de 72h, `PRO` no modo gratuito e ocultando-se automaticamente para assinantes ativos.
- 💎 **Experiência de Agradecimento Estilo Apple para Assinantes Tessera Pro:**
  - **Tela Dedicada para Assinantes (`LicenseScreen`):** Usuários com plano ativo (Mensal, Semestral, Anual, Vitalício, Cortesia ou Master) agora veem uma vitrine editorial de agradecimento em estética Liquid Glass / Cupertino com saudação personalizada, resumo da licença, privilégios Bento desbloqueados e gerenciamento discreto.
  - **Banner Premium nas Configurações (`AppleProSettingsBanner`):** O card de assinatura em Configurações agora se transforma em um banner comemorativo exclusivo para assinantes Pro, mantendo a badge `TESTE` com contador de tempo restante para usuários no período de avaliação.

### 🆕 Novidades na v4.1.0
- 🕰️ **Reformulação Completa do Modo StandBy Pro (6 Telas via Swipe Horizontal):**
  - **Interface 100% Limpa e Imersiva:** Sem barras fixas no topo ou rodapé, navegação fluida por swipe horizontal (`HorizontalPager`) com indicadores discretos na borda direita, saída por gesto/botão Voltar ou duplo toque, suporte automático a **Paisagem** e **Retrato** e proteção OLED Anti Burn-in.
  - **Tela 1 — Relógio Gigante Condensado:** Dígitos vetoriais alongados estilo cápsula em creme quente, data (`DOM. 22`) e pílula minimalista de clima.
  - **Tela 2 — Dashboard Inteligente:** Card atmosférico índigo com saudação contextual, relógio, data, frase/versículo do dia e barra de horizonte solar com tempo de luz solar restante, ao lado de 4 cards rápidos (Clima, Próximo Evento, Mídia com Play/Pause e Bateria).
  - **Tela 3 — Relógio Pastel + Card de Música:** Relógio arredondado sobreposto em paleta pastel personalizável ao lado de card de mídia com capa ao fundo, barra de progresso interativa e controle de volume.
  - **Tela 4 — Player de Música Fullscreen:** Fundo ambiente extraído da capa do álbum, capa em destaque, controles amplos, seekbar arrastável e acesso rápido ao volume do sistema.
  - **Tela 5 — Agenda Multi-dias Minimalista:** Próximos compromissos (hoje e próximos 14 dias, com suporte preciso a eventos de dia inteiro) com barras de cor coral/oliva e acesso ao menu rápido do StandBy.
  - **Tela 6 — Porta-Retratos de Foto:** Exibição da foto selecionada em destaque com relógio editorial e alternância de enquadramento ao toque.
- 🔔 **Notificações em Tela Cheia no Modo StandBy:**
  - Ao receber uma nova notificação ou mensagem enquanto o StandBy está aberto, um alerta em **tela cheia** exibe o app, remetente e o **conteúdo completo da mensagem** (`EXTRA_BIG_TEXT` / `EXTRA_TEXT_LINES`), com ações rápidas para abrir ou dispensar e retorno automático após 10 segundos.

### 🆕 Novidades na v4.0.3
- 🕰️ **Tessera StandBy Pro 2.0:**
  - **Logo Segura para Câmera Frontal:** Cápsula superior centralizada com `WindowInsets.displayCutout` em retrato e paisagem, mantendo a logo da Tessera livre de recortes da câmera.
  - **Notificações em Tempo Real no StandBy:** Card Spotlight animado (6,5s) ao receber notificações com o StandBy aberto, pílula superior com ícones/contador, central interativa (abrir, dispensar, limpar tudo) e **Modo Privacidade** (oculta o conteúdo até tocar).
  - **4 Modos Dedicados no Dock:** `Dupla` (Relógio + Smart Stack Foto/Agenda/Tarefas + Mídia), `Música` (capa em destaque, barra de progresso e controles), `Eventos` (agenda das próximas 24h + checklist de tarefas) e `Pomodoro` (Foco 25m / Pausa 5m / Longa 15m).
  - **Personalização & Proteção OLED:** 3 estilos de relógio (`Flip`, `Editorial`, `Minimal`), 5 presets de cor, deslocamento anti-burn-in e tela sempre ativa (`FLAG_KEEP_SCREEN_ON`).
- 💎 **Nova Divisão Grátis vs. Tessera Pro:**
  - **StandBy Pro 100% Pro:** Abertura manual e ativação automática ao carregar agora fazem parte do pacote Tessera Pro (incluindo o Trial de 3 dias).
  - **Backup & Restauração (JSON) e Comandos Personalizados (`@`) no Pro:** Exportar/importar backup e criar, editar, excluir ou alterar o símbolo de comandos requerem Tessera Pro (uso dos comandos padrão na busca segue gratuito).

### 🆕 Novidades na v4.0.2
- 🖼️ **Correção da Foto Salva no Modo Repouso (StandBy) e Moldura:**
  - **Persistência em Armazenamento Interno:** Fotos selecionadas pelo Photo Picker agora são copiadas para o armazenamento interno do aplicativo (`PhotoLoaderHelper`), evitando falhas após expiração de permissão temporária de URIs `content://`.
  - **Decodificação Segura & Orientação EXIF:** Carregamento otimizado com downsampling (`inSampleSize`) e correção automática de rotação EXIF para evitar falhas de memória em fotos de alta resolução.
  - **Recarregamento Automático:** O Modo Repouso agora garante o recarregamento da foto ao ser aberto.

### 🆕 Novidades na v4.0.1
- 💳 **Pagamentos Nativos via Mercado Pago (Pix & Cartão / Checkout Pro):**
  - **Checkout Completo no App:** Nova experiência de compra integrada à vitrine **Licença & Tessera Pro** para os planos **Mensal** e **Vitalício** (`TesseraCheckoutModal`).
  - **Pix Dinâmico Instantâneo:** Geração de **QR Code** nativo e botão **Pix Copia e Cola** com verificação automática em tempo real e ativação imediata da licença após confirmação bancária.
  - **Cartão com Chrome Custom Tabs + Deep Link:** Fluxo Checkout Pro aberto em guia segura (`androidx.browser:browser`) com retorno automático via deep link `tessera://payment/callback`.
  - **Restauração por E-mail & Backend Cloudflare:** Restauração automática de licenças vinculadas ao e-mail via backend serverless gratuito (Cloudflare Workers + D1 SQLite) com validação de assinatura HMAC-SHA256 (`x-signature`).

### 🆕 Novidades na v4.0.0
- 💎 **Motor Comercial & Auto-Trial de 3 Dias (72 horas):**
  - **Experiência Pro Instantânea:** Novos usuários ganham 72 horas de acesso completo a todos os recursos Pro sem cadastro prévio.
  - **Freemium Soft Lock Ético:** Ao fim do período, recursos essenciais permanecem 100% gratuitos para sempre (gaveta de apps, busca Omni, atalhos, calculadora e temas base).
  - **Licenciamento Criptográfico Offline (HMAC-SHA256):** Chaves no formato `TESS-{TIPO}-{DADOS4}-{SIG4}` com validação em tempo real e proteção contra retrocesso de relógio do sistema.
  - **Chaves Suportadas:** `GIFT` (3 a 7 dias estritos para promoções), `MENS` (30d), `SEMS` (180d), `ANUL` (365d), `LIFE` (Vitalício) e `MSTR` (Master: Vitalício + IA + Gerador Nativo).
- 🧠 **Isolamento Absoluto de IA (Zero Custo para não-Master):**
  - Todas as chamadas de API, endpoints de IA, chips de comandos `@ai` e atalhos externos são estritamente ocultados para usuários não-Master.
  - Rótulo Niagara higienizado para `"APPS SUGERIDOS"`.
- 🎬 **Onboarding Flagship 120Hz de 4 Atos:**
  - **Ato 1 (O Despertar Minimalista):** Anéis cinéticos e tipografia editorial sobre manifesto visual minimalista.
  - **Ato 2 (Estética Viva):** Micro-mockup interativo ao vivo com alternador de temas (`AMOLED Profundo` vs `Papel Minimalista`) e paleta cromática de autor com resposta tátil instantânea.
  - **Ato 3 (A Coreografia Espacial):** Demonstração cinética de gestos, tela lateral e física fluida de molas.
  - **Ato 4 (Passaporte do Fundador & Ativação):** Cartão holográfico metálico, 1 toque para definir launcher padrão (`RoleManager`) e gaveta de ativação de licenças.
- 🛡️ **Remoção Total do Live HUD & Permissão READ_SMS:**
  - Código do Live HUD, classificadores e ilha dinâmica removidos integralmente do app.
  - Expurgo da permissão `READ_SMS` do Manifest, garantindo privacidade absoluta e conformidade total com a Google Play.
- 🚨 **Modo de Segurança com Auto-Recuperação & R8 Shrinking:**
  - Detecção inteligente de crash loops consecutivos com diálogo preventivo de recuperação de layouts.
  - Regras ProGuard/R8 otimizadas: APK final encolhido para apenas **2.4 MB**!

### 🆕 Novidades na v3.9.1
- 🔗 **Correção Completa do Ecossistema Tessera Core (`com.aistudio.tessera.xtrkna`):**
  - **Package Visibility no Android 16 (API 36):** Adicionada a autoridade do provider (`com.aistudio.tessera.xtrkna.bridge`) à tag `<queries>` no Manifest, permitindo que o `ContentResolver` acesse o ContentProvider cross-app sem bloqueios de privacidade do Android 11+.
  - **Sincronização Ativa em Primeiro Plano:** O Launcher agora dispara `refreshSnapshot()` automaticamente ao retornar do Tessera Core (`onResume`), refletindo imediatamente pontos batidos e transações.
  - **Eliminação de Zeros Enganosos:** Cards de Pulso Financeiro, Ponto CLT e Mercado agora exibem status honesto de conexão (*"Sincronizando...", "Aguardando sincronização"*) em vez de valores fictícios zerados (`R$ 0,00` ou `0h 0min`).
  - **Regra Estrita de Exibição:** Os widgets do ecossistema só aparecem para usuários que possuem o Tessera Core instalado no dispositivo.

### 🆕 Novidades na v3.9.0
- 🏝️ **Live HUD 2.0 (Tessera Island):**
  - **Redesign Arquitetural Completo:** Ilha dinâmica fluida em preto puro AMOLED (`#000000`) com bordas translúcidas sutis, sombra orgânica e física de mola espacial (`springSpatialIntSize`).
  - **Multitarefa Dinâmica (Split Island):** Quando há duas ou mais atividades simultâneas, uma bolha satélite de 48dp surge à direita, permitindo alternar a atividade primária com um simples toque.
  - **Peek Temporário Inteligente:** Expansão rápida (~4s) para leitura ágil de mensagens (WhatsApp, Telegram, SMS), chamadas e alertas prioritários, com gesto de swipe para descartar.
  - **Visualizadores Dedicados:** Onda sonora com barras oscilantes para música (`AudioWaveform`), cronômetro contínuo sem jank (`LiveChronometer`) e barra com marcos visuais (`MilestoneProgressBar`).
- 📦 **Rastreamento de Encomendas & Sticky Activities:**
  - **Reconhecimento de E-commerce:** Detecção automática de status de pedidos no Mercado Livre, Shopee, Amazon, AliExpress, Loggi, Correios, Shein e Temu.
  - **Encomendas "Grudadas":** Ao detectar "saiu para entrega" ou transporte, a ilha mantém o rastreamento ativo mesmo após a notificação sumir da barra, até entrega (+2h), 24h sem updates ou swipe manual.
  - **Painel Expandido de Encomendas:** Linha do tempo com 4 marcos visuais, extração inteligente de código de rastreio com botão de cópia rápida e atalho para o app.
- ⚙️ **Painel de Configuração & Controle Granular do HUD:**
  - **Nova Tela Dedicada:** Acessível em *Configurações > Personalização > Live HUD*.
  - **Simulador Interativo:** Prévia ao vivo para testar as animações e transições da ilha (Encomendas, Multitarefa, Mídia, Peek).
  - **Regras Individuais por App:** Configure qualquer app instalado como *Automático*, *Sempre na Ilha*, *Apenas Peek* ou *Ignorar*.
  - **Histórico e Transparência:** Registro em tempo real de notificações processadas e o motivo semântico de cada decisão do classificador.
- 🧪 **Compatibilidade Nativa com Android 16:** Sinais de `requestPromotedOngoing`, `ProgressStyle` e `CallStyle` integrados diretamente no motor de ranking e classificação.
- 🚀 **Atualizador Nativo do Launcher no App (In-App Updater):**
  - **Botão "Verificar Atualizações":** Adicionado diretamente no menu de **Configurações** (sob *Transparência & Sobre*) e dentro da tela de **Desenvolvedor**.
  - **Diálogo Interativo de Novidades:** Ao detectar uma nova versão no GitHub Releases, abre um pop-up elegante com changelog completo e botão "Baixar e Atualizar" com 1 clique (priorizando automaticamente o APK de Release assinado).
  - **Pílula de Notificação Pulsante (`Update v3.x.x`):** Pílula visual com LED verde no topo das Configurações e no card de Desenvolvedor sempre que houver update disponível.
  - **Verificação Silenciosa e Periódica:** Checagem automática a cada 6 horas ou instantânea com feedback claro ("Você já está na versão mais recente").

### 🆕 Novidades na v3.8.1
- 📲 **Reconhecimento Imediato do Tessera Core (`com.aistudio.tessera.xtrkna`):**
  - **Cards Ativos no Shelf:** Os cards de **Pulso Financeiro**, **Ponto CLT** e **Lista de Mercado** surgem imediatamente na Shelf (Tela −1) ao detectar o aplicativo instalado no celular, sem depender de sincronização prévia de ContentProvider.
  - **Abertura e Integração em 1 Toque:** Toque em qualquer card da Shelf ou no botão "Bater Ponto" abre e navega diretamente para o Tessera Core no aparelho.
  - **Exibição Completa do Card de Mercado:** Card da lista de compras agora sempre visível na Shelf com contador e tags de itens.
  - **Versículo & Ofensiva Garantidos:** O card de versículo espiritual exibe o badge de consistência (`🔥 1d`) e o selo Tessera de forma resiliente.

### 🆕 Novidades na v3.8.0
- 🌐 **Tessera Ecosystem Bridge (Integração Launcher ↔ Tessera Core):**
  - **Ponte IPC Reativa de Ultra-baixa Latência (< 15ms):** Conexão bidirecional instantânea entre a Launcher e o aplicativo principal Tessera Core via `ContentObserver` e IPC seguro.
  - **Super-comandos Headless no OmniSearch:** Execute ações do seu dia a dia diretamente da barra de busca do Launcher sem precisar trocar de app:
    - `@gasto 45 almoço` ou `@receita 500 freela` (Registro financeiro instantâneo com feedback tátil e cartão de confirmação).
    - `@mercado leite, ovos, café` (Adiciona itens diretamente à lista de compras).
    - `@ponto` (Bate ponto CLT instantaneamente com 1 toque).
    - `@agua 300` e `@peso 74.5` (Registro rápido de hidratação e métricas de saúde).
    - `saldo` e `vr` (Consulta imediata de saldos com opção de mascarar/revelar valores).
  - **Chips de Ação Rápida:** Chips de atalho `@gasto`, `@mercado`, `@ponto` e `@agua` visíveis na gaveta para acelerar ainda mais o fluxo diário.
- ⚡ **Live Activities & Cápsula Dinâmica (LiveCapsule):**
  - **Suporte Nativo a Notificações do Ecossistema:** Reconhecimento automático de atividades em tempo real do Tessera Core (`MARKET`, `TIME_CLOCK`, `FOCUS`).
  - **Controles Interativos:** A pílula/cápsula expandida agora exibe ícones contextuais e botões interativos de ação rápida extraídos diretamente da notificação.
- 🍱 **Novos Cards Bento no Shelf (Tela −1):**
  - **Pulso Financeiro (`TesseraFinancePulseCard`):** Card lapidado exibindo saldo total e saldo de benefício VR, com botão de alternância de máscara (`••••••`) e acesso direto.
  - **Jornada & Ponto CLT (`TesseraTimeClockCard`):** Monitoramento visual da jornada de trabalho, barra de progresso em tempo real e botão de 1 toque para bater ponto.
  - **Lista de Mercado (`TesseraMarketCard`):** Resumo do carrinho de compras pendente com tags dos primeiros itens e estimativa total.
- 📖 **Versículo do Dia Sincronizado & Flame Streak:**
  - **Sincronia Espiritual:** Versículo diário sincronizado diretamente do banco do Tessera Core.
  - **Streak de Consistência:** Novo selo de chama com contador de dias consecutivos (`🔥 X dias`).
  - **Deep Link Bíblia:** Toque direto para abrir a leitura completa no Tessera Core.
- 🧠 **Smart Glance Contextual com Alertas Vitais:**
  - Briefing diário agora incorpora alertas de trânsito em linhas públicas, lembretes urgentes de medicamentos e avisos de proximidade do término de expediente.

### 🆕 Novidades na v3.7.8
- 🔍 **Busca de Configurações Nativa em Primeiro Plano (Inline Foreground Search):**
  - **Fim do Modal Bottom Sheet:** A busca de configurações agora ocorre diretamente na própria tela em primeiro plano, eliminando o painel deslizante (*Modal Bottom Sheet*) intrusivo.
  - **Digitação Direta & Filtragem Instantânea:** Ao digitar na barra de busca, as categorias dão lugar dinamicamente aos resultados correspondentes com navegação de 1 toque para qualquer tela.
  - **Eliminação de Ícones Redundantes de IA:** Removido o botão circular redundante de IA no cabeçalho superior junto ao logo Tessera, mantendo apenas o ícone de IA dentro da barra de pesquisa.
  - **Assistente IA Integrado:** Resposta contextual em cartão compacto no topo dos resultados com botão de salto de 1 clique, botão rápido para limpar busca ("X") e suporte ao botão/gesto Voltar do sistema.
  - **Chips de Sugestão Rápida:** Atalhos de descoberta (*Papel de Parede*, *Gestos*, *Ocultar Apps*, *Widgets*, *Tema AMOLED*, *Modo Foco*) visíveis quando a busca está vazia para acesso com um único toque.

### 🆕 Novidades na v3.7.7
- 🪟 **Aura de Desfoque Óptico (Backing Frosted Blur) & Difusão Refinada na Doca:**
  - **Aura de Blur Traseira:** Adicionada camada de Gaussian blur óptico (`16.dp` unbounded) diretamente atrás da pílula de pesquisa e do botão de configurações, criando um halo de desfoque elegante que suaviza itens que deslizam por baixo.
  - **Difusão Atmosférica Contínua:** Novo gradiente suave de difusão atrás da base da gaveta, eliminando o corte brusco de elementos e criando uma transição aveludada.
  - **Superfície Liquid Glass Otimizada:** Ajustadas as fórmulas e opacidades de dispersão de luz em `appleLiquidGlassSurfaceBrush` (82%–90%), garantindo que o texto dos apps que passam por trás não polua nem dispute legibilidade com o texto `"Pesquisar..."` e os ícones da barra.

### 🆕 Novidades na v3.7.6
- 🤖 **Central de IA Redesenhada (*Visagism / Liquid Glass*):**
  - **Interface Limpa:** Fim do título redundante `Consultar IA sobre "@ai "` e remoção de botões irrelevantes de busca web ao acionar a IA.
  - **Hero Card Inteligente:** Aura luminosa do Gemini, indicador do modelo ativo (Gemini 2.5 Flash / Groq Llama 3.3) e 4 atalhos rápidos de prompts (*Agenda*, *Dicas de foco*, *Mensagem formal*, *Explicar conceito*).
  - **Respostas Formatadas & Ações Rápidas:** Suporte a marcadores de lista (`•`), negrito e barra inferior com ações de Copiar (com feedback tátil), Compartilhar (`ACTION_SEND`) e Regenerar.
- 🔍 **Busca Inteligente & Assistente IA nas Configurações:**
  - **Botão e Barra de Busca Rápida:** Novo atalho no topo das configurações para encontrar qualquer recurso imediatamente.
  - **Catálogo Indexado:** Busca local instantânea com sinônimos e palavras-chave cobrindo 100% dos recursos do launcher.
  - **Assistente IA de Configurações:** Compreende linguagem natural (*"como mudar papel de parede"*, *"ocultar apps"*, *"desativar feed"*) e apresenta a resposta direta com botão de salto de 1 toque para a tela correspondente.
- 🧩 **Correção e Estabilidade de Widgets de Outros Aplicativos:**
  - **Configurações Protegidas:** Suporte a widgets com telas de configuração não exportadas (`android:exported="false"`) via `startAppWidgetConfigureActivityForResult` e `MODE_BACKGROUND_ACTIVITY_START_ALLOWED` (compatível com Android 14+).
  - **Binding com Perfil Multi-usuário:** Adicionado `EXTRA_APPWIDGET_PROVIDER_PROFILE` para estabilidade em perfis de trabalho.
  - **Fim do Colapso de Altura no Compose:** Altura dinâmica baseada em `targetCellHeight`/`minHeight` com envio das opções reais de tamanho (`updateAppWidgetOptions` e `updateAppWidgetSize`), garantindo renderização perfeita de widgets de terceiros (Spotify, Google Keep, Relógio).
- 🔋 **Chip de Bateria no Modo Repouso (Standby):**
  - Chip translúcido de bateria em estilo *Liquid Glass* integrado ao lado do clima em modo retrato e paisagem, com destaque dinâmico de carregamento (verde esmeralda) e alerta de bateria fraca.
- 🪟 **Scroll Contínuo na Gaveta & Redesenho Moderno da Lupa:**
  - **Remoção da Barra Densa:** Eliminado o corte rígido que fatiava aplicativos na base da gaveta; agora os apps deslizam fluidamente por baixo da doca translúcida.
  - **Novo Desenho da Lupa (`ModernSearchIcon`):** Traço óptico contemporâneo com proporções balanceadas, haste a 45° com terminação arredondada e remoção do círculo interior redundante.

### 🆕 Novidades na v3.7.5
- 🪟 **Efeito Apple Liquid Glass na Lupa e na Barra de Pesquisa:**
  - **Medalhão de Lente Óptica (Lupa Inativa):** A lupa na tela inicial agora repousa em um medalhão lapidado de 40dp com curvatura convexa translúcida, aro chanfrado de alta refração e micro-reflexo de lente com resposta tátil de mola.
  - **Cápsula de Vidro na Busca Expandida:** A lupa interna da barra de pesquisa agora fica acomodada em uma cápsula de lente vítrea com borda de luz pura especular.
  - **Superfície Liquid Glass da Doca:** Acabamento em vidro líquido adaptável com curvatura de brilho contínuo (*sheen overlay*) e filete horizontal de luz no topo (*chamfer rim light*), brilhando tanto no tema claro (vidro de cristal puro) quanto escuro/AMOLED (vidro obsidiana de alta profundidade).
  - **Botão de Configurações Harmonizado:** O botão de ajustes do modo Split agora compartilha a mesma estética e reflexo do vidro líquido.

### 🆕 Novidades na v3.7.4
- ⏱️ **Correção Definitiva do Relógio no Modo Repouso (StandBy):**
  - **Eliminação da Duplicação de Dígitos:** Substituição da divisão em sub-caixas que provocava duplicação e compressão de algarismos no topo e na base de cada cartão (`19:36` sobre `19:36`).
  - **Placa Mecânica Unificada Split-Flap:** Cada dígito é desenhado uma única vez, perfeitamente centralizado em um cartão sólido grafite com costura mecânica central (*split seam* com relevo especular de 0.6dp) e pinos laterais de eixo.
  - **Animação Física 3D & Acabamento Acetinado:** Rotação suave em 3D ao virar o minuto/hora com sombreamento dinâmico e brilho sutil na metade superior.
  - **Alinhamento dos Dois Pontos (`:`):** Centralização milimétrica dos círculos mecânicos pulsantes com o centro vertical das placas.

### 🆕 Novidades na v3.7.3
- 🎨 **Redesign do Modo Repouso (StandBy / Smart Display):**
  - **Paleta Monocromática Premium:** Transição total do laranja/âmbar para uma estética refinada em preto OLED puro (`#000000`), números em branco nítido (`#FFFFFF`), placas grafite acetinado (`#16161A`) e detalhes em cinza platina.
  - **Layout Balanceado em 2 Quadrantes (Paisagem):** Divisão simétrica de 50%/50%. Quadrante esquerdo com relógio mecânico e data centralizados; quadrante direito com moldura de foto que expande harmoniosamente para 192dp quando a música está pausada (eliminando o vazio central assimétrico) e se acomoda lado a lado com a capa do álbum quando há música ativa.
  - **Correção da Geometria do Relógio Flip:** Ajuste de métricas com `PlatformTextStyle(includeFontPadding = false)` e alinhamento geométrico milimétrico, corrigindo cortes estranhos e duplicações visuais nos dígitos superiores e inferiores.
  - **Botão de Play/Pause de Alto Contraste:** Botão circular em branco sólido com ícone em preto puro (estética Dieter Rams / Apple).
- 🔷 **Persistência Definitiva de Pacotes de Ícones da Play Store:**
  - **Resolução de Regressão de Ícones:** Corrigido o bug onde pacotes de ícones baixados da Play Store sumiam após algum tempo. O observador de pacotes (`observeApps`) agora obtém dinamicamente o pacote configurado, prevenindo que atualizações de apps em segundo plano ou trocas de atalhos revertam os ícones para o padrão do sistema.
  - **Suporte Aprimorado a appfilter.xml:** Limpeza automática de extensões (`.png`/`.xml`) e normalização de activities relativas (`.Activity`).

### 🆕 Novidades na v3.7.2
- 🛡️ **Blindagem Geral contra Crashes e Estabilidade Reforçada:**
  - **Rotação sem Destruição de Activity:** Adicionado `android:configChanges` para tratar orientação, densidade e tamanho de tela na `MainActivity`, garantindo que o Modo Repouso gire livremente por sensor sem destruir o ciclo de vida do `AppWidgetHost`.
  - **Isolamento de Bitmaps de Mídia:** Capas de álbuns no `TesseraMediaService` agora são convertidas em cópias locais seguras em software ARGB_8888, eliminando crashes por reciclagem externa de bitmap (`Canvas: trying to use a recycled bitmap`) em `LiveCapsule`, `WidgetsPanel` e `AppleMusicJournalCard`.
  - **Compatibilidade com Hardware Bitmaps:** Proteção nas rotinas de rasterização do seletor de widgets e do papel de parede do sistema contra incompatibilidades com o Skia/Compose em renderizações de blur e cortes de superfície.
  - **Eliminação de Asserções Forçadas (`!!`):** Remoção de potenciais pontos de `NullPointerException` em molduras de fotos e papéis de parede.

### 🆕 Novidades na v3.7.1
- 🛡️ **Correção Crítica no Modo Repouso (StandBy):**
  - Resolução definitiva do crash ao ingressar no modo repouso, substituindo a chamada de `painterResource` em ícones adaptativos do sistema por renderização gráfica nativa com salvaguarda `runCatching` e salvaguarda para bitmaps reciclados.
  - Blindagem adicional para rotação por sensor e memória de artwork de mídia.

### 🆕 Novidades na v3.7.0
- 🕰️ **Relógio Mecânico Flip 3D (Estilo Placar / Split-Flap):**
  - Animação física de dobra 3D horizontal em duas abas ao virar minutos e horas, com perspectiva real de câmera, chanfros laterais de placar e sombreamento dinâmico.
  - Dois pontos `:` com pulsação suave contínua de opacidade.
  - Remoção completa do antigo texto editorial ("CONNECTED GEEK") para um display ambiente limpo e elegante.
- 🌤️ **Chip de Clima Compacto & Translúcido:**
  - Redesenho do antigo cartão volumoso em um chip pílula elegante com acabamento *frosted glass*, exibindo temperatura, condição e ícone solar/lunar adaptativo ao dia e à noite.
- 🎵 **Player Dinâmico com Capa de Álbum:**
  - Ao reproduzir música (Spotify, YouTube Music, etc.), o relógio flip reduz seu tamanho suavemente em uma transição elástica fluida (*spring physics*), revelando o cartão da capa do álbum com título, artista e controles táteis rápidos.
  - **Preservação Rigorosa do Tamanho da Foto:** O cartão de foto pessoal mantém estritamente suas dimensões originais (154dp em paisagem / 144dp em vertical), sem sofrer distorção.
- 🔷 **Ícone Oficial do Tessera Launcher no Cabeçalho:**
  - Badge no canto superior esquerdo com toque funcional para retornar instantaneamente à tela inicial do launcher.

### 🆕 Novidades na v3.6.0
- 🖼️ **Modo StandBy Autêntico Estilo Smart Display:**
  - Redesenho visual completo com tipografia digital âmbar suave com efeito glow, cabeçalho de status editorial e data completa.
  - Cards modulares duplos em squircle: card de clima com ícone celestial, temperatura, condição e cidade; e card de foto pessoal com fallback em gradiente dinâmico de pôr do sol.
- 🧩 **Seletor Visual Moderno de Widgets (Estilo Pixel / One UI):**
  - Substituição da lista em texto padrão do Android por um seletor nativo visual fluido em Bottom Sheet.
  - Agrupamento inteligente por aplicativo, contagem de widgets disponíveis e busca instantânea.
  - Pré-visualização gráfica real dos widgets (loadPreviewImage), identificação de dimensões no grid (ex: 4 × 2, 2 × 1) e vinculação direta com gestão de permissões.
- 🔷 **Correção Completa dos Formatos de Ícones:**
  - Resolução definitiva do corte de ícones (Quadrado, Retângulo, Círculo, Gotícula). O Launcher agora extrai e rasteriza ícones adaptativos do Android sem queimar a máscara circular padrão do sistema OEM, aplicando fielmente o formato definido pelo usuário.
- ⚡ **Telemetria de RAM com Dados Reais:**
  - O anel central da central de widgets agora afere o consumo de Memória RAM do sistema em tempo real via ActivityManager.MemoryInfo.
  - Mudança dinâmica de cores (verde, âmbar e vermelho) conforme a carga e toque tátil com Toast informando GB usados e disponíveis.
- 🔔 **Notificações com Ícone Real do App e Sino Limpo:**
  - Exibição do ícone nativo do aplicativo de origem em notificações únicas.
  - Apresentação limpa e moderna do ícone de sino quando há múltiplos alertas (removendo a caixa cinza de fundo).

### 🆕 Novidades na v3.5.0
- ⚡ **Omni-Search com Superpoderes Raycast:**
  - Consulta de Fusos Horários e Relógio Global (`hora em toquio`, `horário em londres`, `que horas são em nova york`) com cálculo de fuso e indicador relativo (*Hoje*, *Amanhã*, *Ontem*).
  - Ações rápidas de Timers (`timer 5 min`) e Alarmes (`alarme 07:30`) nativos com disparo no relógio do Android.
  - Conversões de armazenamento digital (GB, MB, TB, KB).
  - Acionamento instantâneo do Modo Zen via busca (`zen`, `foco`, `modo zen 30`).
- 🧘 **Modo Foco Zen / Desintoxicação Digital:**
  - Card banner minimalista com contagem regressiva em tempo real e encerramento antecipado.
  - Restrição da gaveta de aplicativos e da pesquisa apenas para apps essenciais permitidos.
  - Bloqueio automático de telas laterais (Feed RSS e Shelf de Widgets) para prevenir distrações.
  - Seletor de tempo de foco (15, 25, 30, 45, 60 min) em Extras e observador em segundo plano com restauração automática.
- 🪟 **Pop-up Widgets na Gaveta de Apps (Swipe para a Direita):**
  - Vincule qualquer widget nativo do Android diretamente a um app através do menu de contexto.
  - Indicador visual elegante na lista de apps para identificar apps com widget disponível.
  - Deslizar o app para a direita abre o widget em um modal pop-up flutuante interativo com opção de desvinculação e abertura rápida do app.

### 🆕 Novidades na v3.4.0
- 🧩 **Suporte Nativo a Widgets de Terceiros na Shelf:** Agora você pode adicionar, configurar e renderizar widgets nativos de qualquer aplicativo instalado no seu Android (Spotify, WhatsApp, Relógio, etc.) diretamente na Central Bento com botão de remoção rápida.
- 📰 **Feed RSS & Atom Customizado:** Remoção completa de redes sociais legadas (Bluesky e Reddit). O feed agora é 100% focado em fontes RSS cadastradas diretamente por você, com suporte a filtros por fonte e resumos com IA.
- 📲 **Deck de Notificações Estilo iOS:** Notificações agrupadas em pilha 3D com efeito de cartas sobrepostas, expansão fluida por toque/deslize em mola natural e recolhimento intuitivo.
- 🦖 **Dino Run Retrô em Pixel-Art Autêntica:** Minigame totalmente redesenhado fiel ao clássico T-Rex do Google Chrome, com animação de pernas, cactos com galhos, nuvens e terreno em rolagem com pedrinhas.
- 📖 **Versículo Bíblico sem Cortes:** Citação com tipografia dinâmica adaptativa e referência destacada separadamente, exibindo passagens completas de forma impecável.
- 🌤️ **Micro-Chip de Clima & Alinhamento Editorial:** Novo chip de temperatura e condição climática no topo da Shelf Bento, com alinhamento vertical harmonizado junto à saudação.
- 🧹 **Auditoria e Limpeza de Configurações:** Remoção de opções fantasmas na Tela Lateral (−1), sincronização dos toggles com os cartões Bento reais e migração do "Modo Repouso ao carregar" para a tela de Extras.

### 📋 Versões Anteriores

#### v3.3.1
- 📐 **Correção do Alinhamento da Tela Lateral (−1 Widgets / Feed):** Eliminado o erro de aninhamento onde o painel lateral herdava a transformação de paralaxe da Home, eliminando o vão à esquerda e garantindo preenchimento perfeito de 100% da largura da tela.
- 🧹 **Remoção de Bloco Redundante na Busca com IA:** Corrigido o disparo precoce do card de resposta que exibia um bloco vazio de título do Gemini acima do Hero Card ao digitar `@ai `, apresentando uma interface limpa com convite tátil para a consulta.
<details>
<summary><b>v3.3.0</b></summary>
- 🎵 **Sincronização Sub-Milissegundo do Player de Música:** Correção da referência temporal no Android para `SystemClock.elapsedRealtime()`, garantindo que o tempo decorrido e restante avancem fluidamente segundo a segundo para qualquer player (Spotify, YouTube Music, Apple Music, Deezer), com suporte a faixas longas e podcasts (`H:MM:SS`).
- ✨ **Hero Card de IA & Ações Rápidas Bento:** Redesenho moderno da busca externa com moldura Bento com aura animada em gradiente Aurora, identificação contextual do provedor de IA (`Gemini Flash` / `Groq IA`), micro-pílula de ação tátil elástica e chips Bento individuais lapidados para Google, YouTube, Play Store e Maps.
- 🌌 **Transição Espacial Cinematográfica (~650ms):** Entrada e saída da Tela Lateral (−1 Widgets / Feed) com profundidade tridimensional, paralaxe acelerada por GPU (`graphicsLayer`), cantos dinâmicos (`32.dp ↔ 0.dp`) e cascata de medalhões (`JournalCascadeItem`).
- ⏰ **Relógio Digital Animado no Modo Descanso (`16:44`):** Odômetro vertical elástico por dígito ao virar o minuto, pulso senoidal suave nos dois-pontos a cada segundo e micro-barra luminosa de 60 segundos no modo StandBy ao carregar o aparelho.
- 🧹 **Faxina Editorial na Central de Widgets:** Eliminação de blocos redundantes no rodapé, unificação da telemetria nos 3 anéis superiores (Bateria, Clima e Foco/Tempo de Tela clicável para abrir o Bem-Estar Digital) e padronização visual em molduras Bento `#EFECE2` / `#161820`.
- ⌨️ **Foco Instantâneo do Teclado ao Abrir a Gaveta:** Resolução da abertura automática do teclado virtual ao acessar a lista de apps ou realizar o gesto de deslizar para cima (swipe up).
</details>
<details>
<summary><b>v3.2.0</b></summary>
- 🎵 **Player de Música Estilo Apple Music:** Scrubber tátil interativo com busca de faixa real (`seekTo`), capa de álbum dinâmica que expande e retrai com física de mola (`68.dp`), equalizador de 3 barras e contagem de tempo transcorrido/restante.
- 🏛️ **Central de Widgets Bento Editorial:** Reformulação completa da Tela −1 no padrão editorial Journal com papel quente `#F7F4EB`, medalhões lapidados de borda dupla (`44.dp`), Quick Controls 2x2 e anéis de telemetria zero-allocation (Bateria, Clima e Foco).
- ⚡ **Física Tátil & Micro-Sheen Global (`tesseraPressable`):** Compressão tátil responsiva com feedback háptico e onda de reflexo especular zenital em todos os cartões e chips da Central e do Feed, acompanhada por animação de entrada em cascata (`JournalCascadeItem`).
- 💎 **Doca de Pesquisa Lapidada (Morphing Dock):** No modo lupa inativo opera como uma joia facetada redonda de `56.dp` e expande de forma contínua por mola espacial até a barra completa sem salto visual.
- ☀️ **Saudação Dinâmica & Edição Rápida:** Cabeçalho com data abreviada e ponto coral (`"QUA •"`), saudação personalizada por turno, chips interativos (clima, compromissos reais, notas e foco), botão voltar ergonômico apontando para a direita (`→`) e botão de ajuste com `WidgetsQuickEditBottomSheet` para ligar/desligar e reorganizar widgets ao vivo.
- 📐 **Correções Visuais e Margens Seguras:** Insets zenitais generosos respeitando cutouts de tela, e correção de contraste para o Dino Widget e modais de notas em modo claro.
</details>
<details>
<summary><b>v3.1.1</b></summary>
- 🐛 **Correção na Tela Lateral (−1):** Corrigido o problema onde a Central de Widgets não abria ao fazer o gesto na tela inicial quando selecionada individualmente ou em conjunto com o feed.
- 🔄 **Suporte Robusto aos Modos da Tela −1:** Deslizar para a direita na Home agora ativa perfeitamente a Central de Widgets, o Feed Social ou o painel híbrido com seletor estilo iOS.
- 📐 **Harmonização Visual do Painel Duplo:** Ajuste fino dos insets da barra de status na Central de Widgets e no Feed Social para eliminar espaçamentos duplicados no modo "Ambos".
- 🎯 **Novo Atalho de Gesto:** Adicionada a ação "Central de Widgets" na lista de ações configuráveis para gestos (toque duplo, deslizar, pinça, etc.).
</details>

### 📋 Versões Anteriores
<details>
<summary><b>v3.1.0</b></summary>
- 📰 **Modo Jornal Universal (Light Editorial):** Experiência clara em tons quentes de papel de livro (#F7F4EB, #EFECE2, #DDD8CB e #1C1917) estendida a 100% das telas, subpáginas de configurações e todos os modais inferiores.
- 📱 **Central de Widgets & Feed Social Unificados:** Nova página dedicada unindo a Central de Widgets e o Feed com seletor segmentado estilo iOS (TesseraSegmentedControl).
- ↔️ **Tela Lateral (−1) Híbrida na Home:** Deslize para a direita com opção AMBOS para alternar fluidamente entre widgets shelf e feed de notícias/social.
- ⚙️ **Configurações Reorganizadas e Ergonômicas:** Estruturação em 4 categorias semânticas (Tela & Experiência, Organização & Privacidade, Preferências & Sistema, Transparência & Sobre) e acesso direto a Pastas, Comandos e Apps Ocultos.
- 🤖 **IA Atualizada para Gemini 3.8 Flash:** Integração atualizada com a nova geração Gemini 3.8 Flash para respostas inteligentes ultrarrápidas na barra de pesquisa.
- 🧹 **Otimização Interna:** Remoção de ~850 linhas de código legado e compatibilidade total com o modo de tema automático diurno.
</details>
<details>
<summary><b>v2.8.1</b></summary>
- ↩️ **Restauração Completa da Interface Classic (v2.8.0):** Retorno integral à interface clássica minimalista monocromática original do Tessera Launcher com navegação vertical rápida no estilo Niagara, Live Activities para Corridas/Delivery/Navegação, gaveta A-Z fluida e dock clássico.
</details>
<details>
<summary><b>v2.8.0</b></summary>
- 🚗 **Live Activities para Transporte (Uber, 99, Lyft):** Rastreamento de corridas em tempo real com nome e avaliação do motorista, modelo e cor do carro, placa destacada e timeline de rota com mola física elástica.
- 🛵 **Live Activities para Delivery (iFood, Rappi, Zé Delivery):** Acompanhamento do status de pedidos em 4 etapas (Confirmado, Preparando, Em rota, Entregue) com motinho animada, tempo de entrega, PIN de segurança em destaque e atalhos rápidos.
- 🧭 **Live Activities para Navegação GPS (Google Maps, Waze):** Grande ícone direcional da próxima manobra curva a curva, distância imediata, nome da via, métricas consolidadas de chegada e botões de ação rápida.
- 🔴 **Notification Dots & Badges nos Ícones:** Pontos sutis e contadores estilizados nos ícones do Smart Dock, do widget de apps previstos e da gaveta de aplicativos (App Drawer) para aplicativos com notificações ativas.
- 📬 **Feed / Hub de Notificações Recentes:** Novo card de 54dp no carrossel de widgets da Home e central completa em Modal Bottom Sheet para visualizar, tocar (abrir via PendingIntent) e dispensar notificações individuais ou todas.
- 🏝️ **LiveCapsule Contextual no Topo:** Pílula expansível fluida no topo com dados ao vivo da atividade em andamento mais prioritária e expansão com um toque para o card completo.

### 📋 Versões Anteriores
<details>
<summary><b>v2.7.0</b></summary>

- 🏝️ **Live Capsule Pro & Live Activities do Android:** Mini HUD inteligente que rastreia notificações em andamento em tempo real (viagens da Uber/99, entregas do iFood/Rappi, cronômetros/timers, navegação Maps/Waze e chamadas).
- 🔄 **Transição Fluida Pílula ↔ Card Expandido:** A cápsula compacta expande em mola física (`TesseraMotion`), exibindo dados de motorista/pedido, barra de progresso em tempo real, controles de mídia completos (com suporte a deslizar para avançar faixa) e atalho para abrir o app.
- 🎨 **Design System com Tokens de Visagismo & Minimalismo:** Tokens semânticos unificados de espaçamento em grade de 4dp (`TesseraSpacing`), geometria semântica (`TesseraShapes`), paletas semânticas (`TesseraPalette`), física de molas expressivas (`TesseraMotion`) e 4 perfis de visagismo (`Sereno`, `Preciso`, `Vivo`, `Ousado`).
- 🌐 **Simulador Web Interativo de Alta Fidelidade:** Preview web instantâneo em HTML5/Tailwind/Canvas para inspecionar e interagir com temas, perfis de design, animações e simulação de Live Activities sem necessitar de build de APK.
</details>
<details>
<summary><b>v2.6.0</b></summary>

- 🍎 **Redesign de Interface Cupertino & Padrão Apple Vibrancy:** Fundo aveludado OLED profundo (`#0B0B0D`), eliminação de brilhos fluorescentes e introdução de micro-bordas especulares de luz física de 0.5dp em toda a interface.
- 📐 **Escala Modular Tipográfica 8pt:** Tipografia recalibrada em padrão editorial Apple com proporções balanceadas, contrastes harmoniosos e legibilidade instantânea.
- ⏳ **Latência de Teclado Sub-1ms (0ms Artificial Delay):** Foco e abertura imediata do teclado ao acessar a pesquisa e a gaveta, otimizado para telas de 120Hz.
- 💊 **Doca Monolítica Flutuante de 48dp:** A barra inferior em repouso agora é uma cápsula unificada minimalista de 48dp de altura, com widgets e controles desacoplados para um acesso limpo.
- 🌊 **Indexador Niagara Wave Recalibrado:** Deslocamento lateral de onda contido para 28dp e escala de 1.35x para evitar sobreposição nos nomes dos apps, com balão lupa fosco em 48dp.
- 💫 **Física de Molas com Amortecimento Crítico:** Movimento fluido e natural com resposta orgânica (`damping = 0.82`, `stiffness = 380..450`), sem oscilações artificiais.
- 🎨 **Menu de Contexto e Relógio Editorial:** Menu de contexto com cantos contínuos de 26dp e divisores de 0.5dp, além de 3 novos estilos curados de relógio (`CUPERTINO_MINIMAL`, `EDITORIAL_ELEGANCE`, `INLINE_GLANCE`).
</details>
<details>
<summary><b>v2.5.2</b></summary>

- 🌐 **Suporte Completo a Progressive Web Apps (PWAs) & Atalhos Fixados:** Integração com a ação nativa do sistema `android.content.pm.action.CONFIRM_PIN_SHORTCUT` e suporte a transmissões legadas `com.android.launcher.action.INSTALL_SHORTCUT`. Navegadores como Google Chrome, Brave, Firefox, Edge e Samsung Internet agora ativam automaticamente as opções *"Instalar aplicativo"* e *"Adicionar à tela inicial"*.
- 🖼️ **Diálogo Minimalista de Fixação:** Interface dedicada para confirmação de instalação de PWAs com renderização de ícone em alta definição, badge de identificação de aplicativo web e origem da instalação (ex: Chrome).
- ⚡ **Cache Local de Ícones e Inicialização Direta:** Gerenciamento de atalhos e ícones com armazenamento interno dedicado para carregamento instantâneo sem lentidão, sincronização com `LauncherApps` do Android e disparo via `startShortcut`.
- 📱 **PWAs Integrados na Gaveta e Dock Inteligente:** Aplicativos web aparecem em ordem alfabética na lista completa de apps com badge sutil `"PWA"`, com busca instantânea e menu de toque longo permitindo *"Remover atalho / PWA"*.
</details>
<details>
<summary><b>v2.5.1</b></summary>

- 🎯 **Posicionamento do Cursor na Busca por Gesto (`@ai `):** O cursor de digitação agora é posicionado automaticamente no final do texto após `@ai `, evitando que novas palavras sejam inseridas antes do `@` e permitindo digitar a pergunta imediatamente.
- 📱 **Visibilidade e Permissão em "Dados de Uso do App / Bem-Estar Digital":** Declaração explícita de `PACKAGE_USAGE_STATS` no manifesto e suporte a deep-link direto por pacote, fazendo o Tessera Launcher aparecer na lista de permissões de uso do sistema Android e nas configurações de permissões do launcher.
- 🏝️ **Ajuste Ergonômico da Dynamic Island (`LiveCapsule`):** Espaçamento superior da cápsula flutuante aumentado para 40.dp, posicionando-a confortavelmente abaixo do orifício da câmera frontal (punch hole) e da barra de status.
- 🏷️ **Indicativo de Foco no Topo da Gaveta:** O chip indicador de Perfil de Foco foi movido da parte inferior (onde se sobrepunha à doca de busca) para o topo da lista de aplicativos, deixando a barra de busca limpa e os controles ergonômicos.
</details>
<details>
<summary><b>v2.5.0</b></summary>

- 🧘 **Perfis de Foco Contextuais (Trabalho, Desconexão e Padrão):** Novo sistema nativo de bem-estar digital. Oculte distrações e redes sociais recreativas durante o expediente ou ative o modo zen com apenas utilitários essenciais. Inclui chip de status na gaveta, modal *Liquid Glass* e agendamento automático em dias úteis (09h às 18h).
- ⏱️ **Widget Minimalista de Tempo de Tela (54.dp):** Medição diária nativa via `UsageStatsManager` com filtragem em background, exibição de tempo total acumulado em destaque com cor do tema, barras proporcionais dos 3 apps mais utilizados e atalho direto para o Bem-Estar Digital.
- 🔀 **Smart Stacks & Rotação Contextual Inteligente:** Navegação bidimensional na doca de widgets com suporte a deslizar para cima e para baixo com resposta elástica. Rotação contextual inteligente priorizando o Player em reprodução, Bateria ao carregar, Agenda em eventos próximos, Tempo de Tela à noite e Clima pela manhã.
- 🎵 **Live Capsule (Mini HUD Flutuante no Topo):** Dynamic Island não-intrusiva no topo da tela com visualizador de espectro sonoro animado em tempo real (`rememberInfiniteTransition`), botão de play/pause instantâneo e indicador de status de carregamento.
- ⚡ **Omni-Search Avançado:** Barra de busca com motor local para conversões offline de moedas (USD, BRL, EUR, JPY, BTC), unidades métricas/imperiais (km/mi, kg/lbs, °C/°F), cálculo de porcentagem rápida e comandos com 1 toque `@wapp <número> <mensagem>` e `@call <número>`.
- 🕰️ **Relógios Tipográficos de Autor (Editorial Clocks):** 5 opções para a tela inicial: Nothing Dot-Matrix dinâmico em Canvas, Stacked Bold Bauhaus, Oversized Thin, Clean Minimal e Nenhum, com toque direto para o despertador.
- 🎨 **Sistema Accent Pop:** 6 paletas de destaque (Nothing Red, Cyber Neon Green, Electric Amber, Cyan Pulse, Purple Haze e Monocromático) aplicadas com elegância nos indexadores, badges e barras.
- 🛡️ **Desbloqueio Biométrico Nativo no Cofre:** Proteção por impressão digital (`BiometricPrompt`) com fallback de PIN para apps ocultos.
- 💫 **Física de Molas Expressivas & Haptics 2.0:** Transições no carrossel de widgets e nos chips com molas físicas elásticas (`Spring.DampingRatioLowBouncy`), compressão tátil orgânica ao pressionar e vibrações sub-milissegundo.
</details>
<details>
<summary><b>v2.4.1</b></summary>

- 🌐 **Google Search Grounding no Gemini 2.0 Flash:** Suporte à ferramenta nativa de busca em tempo real do Google. O Gemini agora consulta a web ao vivo para responder sobre eventos recentes, notícias, esportes, cotações e clima com dados frescos e precisos.
- 🧠 **Upgrade de Inteligência no Groq Cloud:** Priorização de modelos de alta capacidade com **Llama 3.3 70B Versatile** (70 bilhões de parâmetros) e **DeepSeek R1 Distill 70B**, elevando significativamente a qualidade das respostas e o raciocínio em português.
- 🎯 **Interface de Busca Sem Redundâncias:** Remoção dos ícones duplicados de IA de dentro da barra de busca e da linha de atalhos ao lado do Maps, mantendo com exclusividade o botão principal `Perguntar ao Groq (IA)`.
- 📅 **Widget de Calendário Limpo & Minimalista:** Remoção do indicador de progresso do dia que causava uma faixa branca indesejada cortando a base do widget, centralizando a tipografia de forma harmônica.
- 🛠️ **Ajustes no Menu de Configurações:** Correção de alinhamento vertical e cores do seletor segmentado de papel de parede em *Customization* e remoção do atalho legado da Tela Lateral (−1).
</details>
<details>
<summary><b>v2.4.0</b></summary>

- 🔍 **Nova Barra de Pesquisa Moderna & Flutuante:** Redesign completo com formato de cápsula fluida (*32dp smooth pill*), acabamento *glassmorphic* com borda especular física de luz, sombra difusa ambiente e micro-interações refinadas (botão de limpar animado com mola, botão de IA pulsante e feedback tátil ao toque).
- ⚡ **Eliminação Completa de Travamentos (120 FPS):** Remoção do gargalo de GPU `CompositingStrategy.Offscreen` na lista de aplicativos. O scroll agora roda a 120 FPS nativos com `contentPadding` direto sem perda de quadros ou stuttering.
- 📳 **Animações Táteis com Física de Mola nos Apps:** Cada aplicativo da gaveta reage ao toque com escala elástica orgânica (`spring physics`) antes do lançamento, elevando a percepção de resposta e acabamento da launcher.
- 🧹 **Remoção Completa da Central Nothing OS:** Remoção integral dos componentes e widgets legados da Nothing OS, deixando o launcher mais leve, limpo e com a tela lateral desativada por padrão.
- 🎨 **Ajuste de Escurecimento de Fundo:** Contenção do escurecimento excessivo de fundo na tela inicial para manter a visibilidade do papel de parede.

</details>
<details>
<summary><b>v2.3.1</b></summary>

- 🌫️ **Borrão de Fundo Acelerado por GPU (`RenderEffect`):** Correção definitiva da aplicação de desfoque no papel de parede na tela inicial e gaveta de aplicativos. O desfoque agora é processado diretamente pelo Jetpack Compose via shaders GPU de alta performance, contornando limitações do SurfaceFlinger e funcionando de forma universal em qualquer aparelho (Samsung One UI, Xiaomi HyperOS, Motorola, Pixel, etc.).
- 🖼️ **Seletor de Papel de Parede Nativo (PhotoPicker):** Opção direta em *Configurações > Customização* para escolher qualquer imagem da galeria com o seletor moderno do Android, com armazenamento local seguro e botão para sincronizar com 1 clique o papel de parede e tela de bloqueio do sistema.
- 💫 **Transição Fluida Home ↔ Gaveta de Apps:** Animação suave e contínua do raio de borrão entre o estado de repouso da Home e a abertura da gaveta de aplicativos ou pesquisa.

</details>
<details>
<summary><b>v2.3.0</b></summary>

- 🔴 **Central de Widgets Nothing OS (Tela −1):** Substituição da tela lateral clássica de notícias por um dashboard pessoal elegante e funcional inspirado na linguagem visual do Nothing OS (Relógio Dot-Matrix, Quick Settings reais para Lanterna e Volume, Anel de Bateria, Tape Recorder e Agenda).
- 🌫️ **Borrão Dinâmico de Papel de Parede:** Slider de desfoque vítreo na Home em repouso e aprofundamento na gaveta de apps.

</details>
<details>
<summary><b>v2.2.1</b></summary>

- 🧠 **Resolução Dinâmica e Multi-Modelo Groq IA:** Correção definitiva do erro HTTP 404 causado pela descontinuação de modelos estáticos no tier gratuito/developer da Groq. O motor de IA agora realiza autodescoberta (`GET /models`) dos modelos ativos e autorizados para a conta do usuário, com cascata inteligente de fallback automático entre modelos modernos de alto desempenho (`openai/gpt-oss-120b`, `openai/gpt-oss-20b`, `llama-3.1-8b-instant`, `llama-3.3-70b-versatile`, `meta-llama/llama-4-scout`, `qwen/qwen3.6`, etc.).
- 🛡️ **Sanitização de Chaves de API e Mensagens Detalhadas:** Remoção automática de aspas e espaços acidentais colados nas chaves do Groq e Gemini, com captura e exibição de mensagens claras da API em caso de problemas de credenciais ou limites de quota.
- 🎨 **Interface Refinada para Provedores de IA:** Ajuste dos textos, diálogos e cartões de resposta para refletir de forma limpa o ecossistema Groq Cloud IA.

</details>
<details>
<summary><b>v2.2.0</b></summary>

- 💡 **Luz Branca Pura de IA na Barra de Busca:** Substituição do gradiente multicolorido por feixe luminoso e borda de luz branca pura especular animada com efeito difuso suave (*bloom underglow*) e pulso de respiração orgânico, recriando a estética nativa de ativação de assistentes de IA em smartphones modernos (como Circle to Search, Pixel e Galaxy AI).
- 🛡️ **Gestos Restritos Rigorosamente à Tela Inicial em Repouso:** Garantia total de que nenhum gesto de 1 ou 2 dedos (swipes, toque duplo, pinça) interfira na navegação ou consuma toques quando o usuário estiver no Feed Social, na tela de Configurações, na Gaveta de Apps ou com a Barra de Busca expandida.
- 📳 **Feedback Háptico Tátil nos Gestos:** Resposta de vibração sutil ao confirmar o acionamento de gestos na tela inicial.
- 🧩 **Apps Sugeridos (IA) como Novo Widget Dedicado:** A linha fixa de apps sugeridos foi movida para fora da doca de busca (restaurando a altura compacta original da barra e widgets) e transformada em um card dedicado de `54.dp` integrado à Central de Widgets, permitindo ativá-lo, desativá-lo e selecioná-lo como cartão padrão.
- 🍃 **Descarte Fluido ao Tocar Fora:** Tocar na área vazia da tela inicial com a barra de busca expandida agora a recolhe imediatamente e esconde o teclado com suavidade.

</details>
<details>
<summary><b>v2.1.0</b></summary>

- 📰 **Feed de Notícias Formatado & Limpo:** Correção definitiva de símbolos de CDATA (`]]>`) e tags HTML residuais nas notícias (G1, TecMundo, etc.), decodificação completa de entidades HTML em português e deduplicação de títulos repetidos.
- 🧠 **Busca Integrada com Groq IA (`llama-3.3-70b-versatile`):** Perguntas digitadas na barra agora ativam a IA diretamente no teclado ou através do novo cartão interativo "Perguntar ao Groq (IA)" quando não há apps correspondentes, com suporte ao comando `@groq` e botão de atalho rápido.
- ✨ **Efeito Gemini ao Expandir a Barra:** Borda em gradiente rotativo multicolorido animado com halo ambiente difuso (*bloom*) ao expandir a barra de pesquisa, inspirado no Google Gemini.
- ✌️ **Gestos Multitoque com Dois Dedos:** Suporte nativo e configurável a deslizar 2 dedos para baixo, deslizar 2 dedos para cima, pinçar para dentro (*Pinch in*), pinçar para fora (*Pinch out*) e toque com dois dedos, com atribuição flexível a qualquer ação, aplicativo ou pesquisa com IA.
- 📱 **Correção do Recorte de Câmera (*Display Cutout*):** Altura e espaçamento superior do menu de configurações e sub-telas ajustados dinamicamente para não colidir com a câmera frontal (punch hole).

</details>
<details>
<summary><b>v2.0.0</b></summary>

- 🌊 **The Niagara Wave no Indexador Alfabético:** Efeito de onda elástica em arco que projeta suavemente as letras até 46dp para fora acompanhando o toque, com lupa amplificadora flutuante e feedback tátil háptico a cada transição.
- 🌫️ **Desvanecimento de Bordas (*Fading Edges*):** Gradiente suave de transparência no topo e na base da lista de aplicativos e busca, criando um visual limpo e refinado que se integra perfeitamente ao fundo.
- 💎 **Frosted Glass Scrim & Desfoque Profundo:** Desfoque vítreo aprimorado de 85px até 160px com gradiente vertical escurecido de alta fidelidade, eliminando conflito visual com relógios ou papéis de parede dinâmicos.
- 🇧🇷 **Feed de Notícias do Brasil em Português:** Integração de notícias em tempo real de canais nacionais (G1 Tecnologia, TecMundo, Canaltech, r/tecnologia) com botão de predefinição rápida de idioma (🇧🇷 Brasil / 🌐 Global).
- 🤖 **Sugestões da IA na Gaveta de Apps:** Card superior na gaveta com predições contextuais de aplicativos baseadas na IA e rotina do usuário.
- 👉 **Gesto Swipe-Right nos Apps:** Deslize para a direita sobre qualquer aplicativo para revelar instantaneamente seus atalhos do sistema Android e menu de ações rápidas.
- 💾 **Backup & Restauração em JSON:** Exporte e importe com um toque todas as suas preferências, pastas, comandos, estilos e atalhos em arquivo JSON via seletor nativo de documentos.

</details>
<details>
<summary><b>v1.9.0</b></summary>

- ⚡ **Groq AI Ultra-Rápido Integrado:** Substituição completa do Gemini pelo Groq Cloud AI, oferecendo respostas quase instantâneas através dos modelos LLaMA 3.3 70B Versatile, LLaMA 3.1 8B Instant e Mixtral 8x7B, com suporte a chave de API customizada e ajuste fino de temperatura.
- 🧑‍💻 **Tela de Perfil do Desenvolvedor (Estilo Notion):** Novo design elegante e minimalista inspirado no Notion para a tela do desenvolvedor, com avatar, bio, stack tecnológica, links sociais, visão do projeto e botão de contato direto.
- 🔍 **Tela de Transparência & Auditoria:** Detalhamento completo da arquitetura local-first da launcher, ausência total de telemetria/rastreamento, auditoria de permissões do sistema Android e créditos a todas as bibliotecas open-source utilizadas.
- 📐 **Ergonomia e Alinhamento à Direita:** Refinamentos visuais e de posicionamento ergonômico na gaveta de aplicativos com foco em navegação ágil com uma mão.
- 🗺️ **Ações Rápidas Diretas (Google Maps & Web):** Atalhos diretos na barra de pesquisa para abrir mapas e consultas na web sem fricção.
- 📖 **Versículos Bíblicos NVI no Widget/Glance:** Frases e versículos bíblicos na Nova Versão Internacional integrados dinamicamente nos widgets contextuais.
- 🛡️ **Remoção Completa da Marca Registrada Searcho & Busca de Arquivos:** Desacoplamento e remoção total de referências ao Searcho e do indexador legado de arquivos, consolidando a identidade única e limpa do Tessera Launcher.

</details>
<details>
<summary><b>v1.8.7</b></summary>

- 🎯 **Busca Precisa por Caractere Único (ex: app "X"):** Isolamento total para pesquisas de 1 letra, eliminando poluição de matches intermediários (`contains`) e nomes de pacotes que exibiam apps não relacionados (como ADP Expert, Alexa, FGTS Caixa e Google ao buscar "x"). O app "X" recebe prioridade máxima absoluta (+1000 pontos).
- ⚡ **Auto-Scroll Instantâneo para o Topo na Busca:** Ao digitar ou alterar qualquer caractere na barra de pesquisa, a lista agora reseta instantaneamente a rolagem para o primeiro resultado (`scrollToItem(0)`), garantindo que o aplicativo mais relevante apareça imediatamente sem precisar rolar a tela.
- 🐦 **Sinônimos e Segmentos de Pacote para X / Twitter:** Suporte aprimorado que localiza o aplicativo tanto pesquisando por "x" quanto por "twitter", com busca por segmentos de pacote (`com.twitter.android`) e mapeamento semântico.
</details>
<details>
<summary><b>v1.8.6</b></summary>

- 🏷️ **Categorias com Alto Contraste:** Pílulas de categorias na gaveta de aplicativos com novo acabamento escurecido translúcido e bordas sutis, garantindo legibilidade perfeita sobre qualquer papel de parede.
- 🪟 **Desfoque de Vidro (Frosted Glass) Nativo:** Ativação do desfoque nativo do Android 12+ via `setBackgroundBlurRadius` e película de fundo com opacidade dinâmica vinculada ao controle deslizante.
- ⚡ **Smart Dock Integrado à Barra de Pesquisa:** Fileira ergonômica de aplicativos sugeridos e contextuais embutida diretamente na doca inferior, posicionada entre os widgets e a barra de digitação.
- 🌤️ **Precisão do Clima & Busca Manual de Cidades:** Priorização de localização rápida de rede e nova opção de busca manual de cidades via Open-Meteo Geocoding no modal de configurações do clima.
- 📰 **Feed Social Sem Recorte & Conexão Resiliente:** Ajuste ergonômico de insets no topo respeitando o recorte de câmera (Display Cutout) e conexão com User-Agent de navegador para contornar bloqueios do Reddit/Cloudflare, além de fallback automático para feeds RSS de tecnologia.
- 🔍 **Busca Inteligente de Aplicativos com Ranking Escalonado:** Algoritmo aprimorado que prioriza matches exatos e prefixos no topo, eliminando poluição de nomes de pacotes e ordenando por relevância.
</details>
<details>
<summary><b>v1.8.5</b></summary>

- 🖼️ **Moldura de Fotos Restaurada:** Retorno do widget de fotos (`PhotoWidget`) para a sua posição ergonômica original na tela inicial, logo acima da barra de pesquisa e lupa.
- 🧹 **Home Minimalista & Desobstruída:** Remoção completa do widget de resumo da tela inicial, deixando a área central limpa e livre de distrações.
- ⚡ **Gaveta Ágil e Focada:** Remoção da dock na lista de aplicativos com manutenção do espaçamento seguro superior contra o recorte de câmera e das categorias de apps na parte inferior acima da barra de busca.
</details>
<details>
<summary><b>v1.8.4</b></summary>

- 🎯 **Reposicionamento Ergonômico de Informações & Dock:**
  - **Topo 100% Desobstruído:** Remoção do widget do topo da tela inicial, eliminando qualquer corte ou sobreposição visual com o recorte físico da câmera frontal (punch-hole/notch).
  - **Categorias na Base da Gaveta:** A barra de filtros de categorias (`AppCategoriesBar`) agora fica na base da gaveta de aplicativos, imediatamente acima da barra de busca, facilitando a navegação rápida com o polegar.
</details>
<details>
<summary><b>v1.8.3</b></summary>

- 📰 **Feed Social Mais Rápido & Resiliente:** Suporte otimizado ao endpoint JSON oficial do Reddit com User-Agent descritivo evitando rate limits, decodificação completa de entidades HTML no parser de contingência RSS, sanitização automática de handles no Bluesky e isolamento por canal contra falhas de conexão.
- 🤖 **Prompt Bar na Lupa (Gemini AI):** Digite `@ai <pergunta>` ou selecione o chip `@ai` para obter respostas instantâneas, diretas e concisas geradas pelo Gemini Flash diretamente na barra de busca com botão de cópia rápida.
- 🗂️ **Categorias Automáticas na Gaveta:** Barra horizontal de chips de categorias (Produtividade, Social, Mídia, Utilitários e Jogos) com classificação local em 2 camadas combinando categorias do Android e heurística contextual.
- ⚡ **Smart Dock (Previsão Contextual) & Smart Glance:** Sugestões inteligentes de aplicativos baseadas na rotina horária e status de fones de ouvido, além de cartão resumo Now & Next.
</details>
<details>
<summary><b>v1.8.2</b></summary>

- 📰 **Feed Social Integrado (Tela -1):** Deslize para a direita para acessar seu feed contendo posts do Reddit e do Bluesky diretamente da sua tela inicial.
- 🤖 **Resumos por Inteligência Artificial:** Integração inteligente de resumos rápidos nos cartões do feed via IA para uma leitura mais eficiente.
- 🔍 **Busca Semântica no App Drawer:** Encontre aplicativos não só pelo nome, mas pela função (ex: "pagamento", "foto", "mapa").
</details>
<details>
<summary><b>v1.8.1</b></summary>

- 🔤 **Gaveta de Aplicativos Sempre no Início (Letra A):** Ordenação alfabética natural garantindo que aplicativos com letras (`A..Z`) venham primeiro e números/símbolos (`#`) fiquem ao final, alinhado 100% à barra `AlphabetScroller`. A gaveta sempre reseta suavemente para o início na letra A ao abrir pelo gesto de deslizar para cima.
- 🇧🇷 **Normalização Diacrítica de Acentos:** Aplicativos brasileiros e internacionais com nomes acentuados (como "Área do Cliente", "Época", "Ícones") agora mapeiam corretamente para as letras `'A'`, `'E'`, `'I'` no alfabeto em vez de caírem na seção `'#'`.
- 🔍 **Isolamento de Widgets na Busca & Teclado:** Correção do bug em que o painel de widgets re-expandia sobre o teclado ao apagar o texto digitado na pesquisa. O dock agora permanece compacto como barra de busca sobre o teclado e a lista rola de volta para o topo.
- 🫧 **Lapidação do Design Líquido (Liquid Glass):** Eliminação de bordas pretas residuais e névoas esbranquiçadas em superfícies translúcidas, com sombras ambientais escalonadas e reflexo especular superior dinâmico.
</details>
<details>
<summary><b>v1.8.0 / v1.7.8</b></summary>

- 🌤️ **Widget de Clima Dual-Engine Resiliente:** Motor primário ultra-rápido (`wttr.in`, <1s) com descrições em Português e fallback automático por geolocalização IP quando o GPS estiver desligado, além de contingência secundária via `open-meteo.com` e cache offline persistente.
- ⚡ **Rolagem a 120Hz Fluida nos Widgets (Sem Conflitos de Toque):** Eliminação de bloqueios de gesto por `pointerInput`, integrando `combinedClickable` nativo para troca de páginas instantânea e sem engasgos no `HorizontalPager`.
- 🎯 **Sincronização Exata do "Cartão Padrão":** Grade harmonizada com 8 opções na Central de Widgets (Ações Rápidas, Bateria, Agenda, Música, Foco, Clima, Dino e Notas) com animação e rolagem automática ao selecionar o widget padrão.
- 🛡️ **Tela de Permissões Reestruturada em Duas Camadas:** Separação clara entre permissões do app disparadas diretamente na tela (Localização, Calendário, Contatos e SMS) e acessos protegidos pelo sistema Android (Lançador Padrão, Notificações e Acessibilidade).
- ☀️ **Refinamento do Modo Claro nos Widgets e Doca:** Paleta Slate de alto contraste (WCAG AA), sombras suaves de baixa opacidade e divisórias consistentes, eliminando manchas escuras.
- 🔒 **Auditoria de Segurança & Privacidade Concluída:** 100% dos dados processados localmente no dispositivo (*local-first*), zero telemetria e zero segredos expostos.
</details>
<details>
<summary><b>v1.7.7</b></summary>

- 🗑️ **Desinstalação de Apps com Modal de Confirmação:** Inclusão da permissão `REQUEST_DELETE_PACKAGES` e modal in-app nativo de confirmação antes de desinstalar aplicativos.
- ☀️ **Modo Claro 100% Puro & Consistente:** Remoção completa dos círculos pretos em ícones nas Configurações e Customização; tema claro estendido à Barra de Busca e aos Widgets.
- 💧 **Opacidade da Barra de Busca & Liquid Design:** Slider contínuo de 0% a 100% para opacidade da barra com acabamento *Liquid Glass* e contraste adaptativo inteligente (WCAG AA).
- ⚡ **Sliders 120Hz Reconstruídos:** Rastreamento tátil suave e contínuo em 120Hz sem travamento nos 20%.
- 🚀 **Rolagem a 120Hz sem Travamento:** Pré-rasterização de ícones em segundo plano (`Dispatchers.IO`) e requisição de taxa máxima de atualização na janela.
- 🖋️ **Logo Tessera no Cabeçalho:** Logotipo caligráfico nas Configurações ampliado para o dobro do tamanho (64dp).
</details>
<details>
<summary><b>v1.7.6</b></summary>

- 🖤 **Modo AMOLED 100% Puro:** Remoção de caixas cinzas em cartões e widgets.
- ✨ **Logo Cursiva no Cabeçalho:** Introdução do logotipo caligráfico transparente.
- 📏 **Dock com Divisória e Alinhamento:** Linha divisória e engrenagem alinhada milimetricamente.
- 🎨 **Controles de Customização:** Sliders para papel de parede e vidro na gaveta.
- 📍 **Localização e Clima Confiável:** Suporte ao Android 12+ sem redirecionamento forçado.
</details>

---

## 🚀 Como Compilar do Código-Fonte

### Pré-requisitos
- JDK 17
- Android SDK instalado com plataformas e build-tools compatíveis

### Compilação do APK
```bash
# Clone o repositório
git clone https://github.com/beyonder96/tessera-launcher.git
cd tessera-launcher

# Compile o APK de depuração
./gradlew assembleDebug
```

O arquivo gerado estará em:
`app/build/outputs/apk/debug/app-debug.apk`

### Instalação no Dispositivo
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## 📄 Licença

Distribuído sob a licença MIT. Veja `LICENSE` para mais detalhes.

</details>