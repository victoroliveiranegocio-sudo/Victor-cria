# VICTOR CRIA — mapa de arquitetura

Como a cadeia de códigos está organizada, onde cada função mora e como
uma mudança atravessa o app. Leia junto com `LEIA-ME-PARA-OUTRA-IA.md`
(regras que não podem regredir) e `README.md` (histórico versão a
versão com a causa de cada defeito). Versão atual: `tools/versao.txt`
é a fonte única do número — README, LEIA-ME e o eco final da trava
precisam bater com ela (a trava confere).

## Princípios

- Java puro, zero dependências, UI 100% programática, uma Activity.
- Segmentado por função/tela: cada pacote é uma área do app; função
  nova nasce em arquivo/pacote próprio, nunca dentro de outra tela.
- Um caminho único para cada preocupação transversal (rede de ação,
  dados, imagens, animação, janelas): tela nenhuma cria o seu.
- Organizar sem mudar comportamento: refatoração só com a trava verde
  antes e depois; parte arriscada sem ganho real não se mexe.

## Pacotes (`app/src/main/java/com/victor/victorcria/`)

| Pacote | Responsabilidade |
|---|---|
| (raiz) `MainActivity` | Hospeda navegação/chrome, seletores de arquivo/imagem, intents e o botão +. Não contém tela. |
| `core/` | Infraestrutura comum: `ActionNet` (eventos + lanes de trabalho + governador), `Store` (dados), `Nav`/`Host` (pilha de telas e contrato com as telas), `Motion` (relógio único de animação e janelas), `Theme`/`ThemeIdentity`/`Ui`/`Icons`/`ButtonColors` (visual: identidades claro pastel/escuro roxo 1.83, fundos embutidos em assets), `ImageLoader` (carregador único, incl. hi-res da prancheta), `GlassPopup`/`PopupBackdrop` (janelas flutuantes e blur), `DeviceProfile` (POCO), `PhantomItems`, `VirtualGrid`, `CrashReport`, `Fullscreen`, arquivos/pastas do aparelho. |
| `home/` | Tela inicial limpa: capa (`CoverFadeView`, alfa real), ondas, foto de perfil, imagem inferior + gradiente regulável. A capa do Perfil reusa `CoverFadeView`. |
| `folders/` | Pastas, pasta aberta, visualizador, mosaicos de capa e conexões. 1.89: proporções Pinterest em cache persistido com pré-aquecimento fora da UI e miniatura dimensionada à célula (pasta de 1000 medida). |
| `board/` | Pranchetas: Estudando agora acima das miniaturas (`StudyingNow`, até 6, cor da prioridade, setas; saiu do Perfil na 1.84), canvas (`BoardView`, gestos e hi-res), tela e importação. |
| `sites/` | Navegador interno (`SitesScreen`), coletor de imagens, seletor de imagens e adblock por site. |
| `colors/` | Roda de cores/harmonias e mesclas (1.88: 8 opções nas harmonias de 3/4 cores, 7 proporções na Complementar), paletas, material e página própria de coleta a partir de foto (`ImagePaletteScreen`, 1.88: foto grande p/ analisar, até 20 cores únicas — `PaletteExtractor.MAX_COLORS=20`, frequência + distância 42/24 — e até 20 cartões de mistura sem duplicar; entrada de Cores e segurar imagem → "Gerar paleta da imagem" pelo menu único `core/ImageActions`/`Host.openImagePalette`, TOTAL onde o gesto aparece; salvar em Paletas do usuário é o `PaletteSaver` de sempre, intacto). |
| `books/` | Livros (PDF): lista, capas (`PdfCoverCache`), abertura no leitor e leitor interno. |
| `themes/` | Loja de Temas por página (`ThemeSections`): fontes, velocidades, cores de botões, foto de perfil, imagem inferior, blur das janelas (`PopupBlurSettings`) etc. |
| `profile/` | Perfil (capa estendida até ~62%, fim de Tempo de estudo, alfa 0 no limite), estatísticas e aviso de pausa. |
| `backup/` | Exportar/importar (`BackupUtil`, streaming, senha AES-GCM, lê VICTOR CRIA) e a página. 1.89: entrada de mídia única por arquivo (`mediaEntries`, antigo pelo nome-base), lixeira/marcas de vazia/tempo de estudo/adblock/página de PDF restauram, reimportar não duplica (nome determinístico). |
| `extras/` | Aulas (com `LessonLauncher`: app externo escolhido), Inspiração, Ajuda (uma seção por página atual, 1.89) e Sobre (versão + registro de mudanças por versão, 1.89). |

Classes `*31` (`GlassPopup31`, `BackgroundBlur31`, `ThumbBlur31`,
`WavesBlur31`) isolam APIs do Android 12+ para o minSdk 26 não quebrar:
quem chama decide pela versão, a classe 31 nunca é tocada abaixo dela.

## Como uma mudança atravessa o app

1. **Tela** (`*Screen.build(Host)`): monta a vista com `Ui`/`Theme`,
   lê/grava pelo `Store`, pede navegação/seletores pelo `Host` e
   declara as opções do botão + da página.
2. **Dados**: chave nova no `Store` ⇒ entra no backup
   (`backup/BackupUtil` exportar/importar, com clamp/validação na
   importação; backup antigo mescla, nunca apaga) e, se visível, na
   Ajuda (`extras/ExtraScreens`).
3. **Trabalho pesado** (decode, rede, disco): sempre pela `ActionNet`
   (lanes interactive/io/heavy) e imagens pelo `ImageLoader`. Nada de
   `new Thread`/pool/decode solto — a trava reprova.
4. **Animação/janela**: durações via `Motion.duration(...)`; diálogo e
   progresso via `Motion.showDialog/showProgress` → `GlassPopup`.
   Nada de AlertDialog cru nem duração fixa fora do Motion.
   **REGRA PERMANENTE (1.81, ordem dele): atualização de janela é
   TOTAL ou nao e** — toda janela flutuante de toda página pelo
   caminho único, sem exceção nem caminho próprio; a trava
   (`tools/verificar.sh`) reprova Dialog/PopupWindow/bottom
   sheet/`.show()` fora de `Motion`. Desfoque REAL do sistema só
   dentro da janela (1.85: `GlassPopup31.setBackgroundBlurRadius`,
   Android 12+, tema translúcido/flutuante, véu leve 35%/50% como
   fundo da janela, regulador 0–100% padrão 70%, sombra 50%),
   atrás/fora nítido sem dim/`FLAG_BLUR_BEHIND`, 88% da largura,
   canto 36dp, rolagem interna quando não couber. Captura só
   como reserva alinhada à área exata da janela onde o sistema
   não borra entre janelas (`PopupBackdrop.applyFallback`);
   captura como caminho principal reprova na trava (era o
   simulado até a 1.84). Todas as camadas recortadas pelo
   mesmo canto 36dp (1.86): a região do blur imita o outline
   do fundo da janela, então véu/reserva declaram
   `getOutline` arredondado (o padrão quadrado vazava blur
   claro nos cantos — esporas) e recortam o desenho; decor
   com `clipToOutline` recorta conteúdo/rolagem e a sombra
   nasce do outline. Fundo de janela sem outline arredondado
   reprova na trava.
5. **Imagem grande de exibição (1.82)**: capa (Perfil/Inicial),
   imagem inferior, foto de perfil e prévias delas em Temas vão
   pelo caminho hi-res do `ImageLoader` (`loadHiResFor`,
   `DISPLAY_MAX=2560`/`PROFILE_MAX=768`), nunca pelo teto de
   miniatura (384px no POCO) nem pelo cache em disco
   recomprimido. Item repetido atualiza TOTAL em todas as
   páginas onde aparece; a trava reprova pedido grande fora
   do hi-res nesses lugares.
6. **Tema/identidade (1.83)**: claro (branco/rosa e azul pastel,
   textos pretos) e escuro (roxo profundo, textos brancos) nascem
   das imagens dele em `assets/fundo-claro.jpg.b64`/`fundo-escuro.jpg.b64`
   via `core/ThemeIdentity` — fundo predominante nítido sem foto
   própria e grading geral (botões/ícones/menus/janelas/cartões)
   da imagem que está de fundo; foto própria (`bgphoto`) predomina
   e manda no grading como sempre. Cor de tema fora de
   ThemeIdentity/Theme/ButtonColors reprova na trava.
7. **Correção de defeito**: ganha regra nova em `tools/verificar.sh`
   impedindo o retorno, na seção da versão que a introduziu.
8. **Versão**: sobe `tools/versao.txt`, título/entrada do `README.md`,
   snapshot do `LEIA-ME-PARA-OUTRA-IA.md` e o eco final da trava —
   os quatro juntos (a trava confere a consistência).

## Fluxo de trabalho entre frentes

- Repositório `github.com/victoroliveiranegocio-sudo/Victor-cria` é a
  fonte da verdade. Sincronizar antes de editar; push ao fim de toda
  mudança; um editor por vez; divergência de outra frente = parar e
  reportar. Push sem `.github/workflows` (workflow entra pela web) e
  sem chave/segredos (assinatura só via variáveis de ambiente).
- Antes de entregar: `bash tools/verificar.sh` verde, compilação
  inteira assinada, pacote/versão/certificado conferidos no APK.
  Comportamento final quem confirma é o dono no POCO.

## Pontos sensíveis conhecidos (não fatiar sem necessidade)

- `sites/SitesScreen.java` é a maior classe (navegador, retorno exato,
  download em lote, miniaturas de conteúdo). Mexer nela exige o
  trecho do README da área e teste do dono; não dividir por estética.
- `board/BoardView.java` + hi-res do `ImageLoader`: regras 1.73/1.74
  (bitmap mostrado em referência forte, upgrade com gesto assentado).
- `backup/BackupUtil.java`: formatos antigos e do VICTOR CRIA precisam
  continuar legíveis; tetos anti zip-bomb/traversal são intencionais.

7. **Estudando agora (1.84)**: mora em Pranchetas acima das
   miniaturas (`board/StudyingNow`), até 6, sem moldura/tile,
   nome + cor da prioridade (vermelho/amarelo/verde), setas,
   ordenar por prioridade. Removido TOTAL do Perfil e das
   Estatísticas; mesma chave `studying` (migração/backup sem
   perda, >6 existentes preservados).
