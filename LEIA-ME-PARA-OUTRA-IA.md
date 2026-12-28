# VICTOR CRIA — código raiz (guia para outra IA / desenvolvedor)

Snapshot completo do app em **4.0.0 / versionCode 371** (27/12/2026).
Pacote: `com.victor.victorcria.novo` · Java puro · **zero dependências externas** ·
minSdk 26 · target/compileSdk 34 · uma única Activity · APK ≈ 1,5 MB.
Aparelho de referência do dono: POCO M6 Pro 4G (Helio G99 Ultra, AMOLED
1080×2400 120 Hz). O app é de estudo de desenho, uso pessoal, sem Play Store.

Mudanças desde o snapshot 1.88:
- **1.89**: lote profissional enxuto aprovado 2026-12-27 22:01
  (excluídos por ele: outro aparelho, acessibilidade, loja).
  (1) Backup testado ponta a ponta (69 conferências, cópia
  limpa) e corrigido: nome-base duplicado derrubava a
  exportação total (entrada única + `mediaEntries`, antigo
  importa pelo nome-base); lixeira volta com arquivo;
  `folderKeep`/`boardKeep`, orientação/selecionada/tempo da
  prancheta, adblock por site, página do PDF, `booksDesc`,
  prompt da inferior, assinaturas e flag do gradiente
  restauram; nota por caminho inteiro; reimportar não
  duplica (nome determinístico). **Não volte** mídia por
  nome-base único nem import sem lixeira/marcas. (2) Pasta
  de 1000 imagens medida: grade virtual (14–21 vistas),
  miniatura dimensionada à célula, proporções em cache
  persistido `files/ratio-cache.txt` (chave
  caminho@mtime:tamanho, teto 4096, pré-aquecimento fora da
  UI em Pastas) — **não volte** cabeçalho+EXIF de todas na
  thread principal nem teto 512. (3) Falha em linguagem
  simples na próxima abertura (enviar/copiar/depois), sem
  notificação/fundo/envio automático. (4) Ajuda por página
  completa + página Sobre (versão + mudanças por versão).
Mudanças 1.88:
- **1.88**: lote aprovado 2026-12-27 21:45. (A) Mesclas da roda
  8 opções nas harmonias de 3 cores (+ Segunda dobrada 1+2×2+3,
  Extremas dobradas 2×1+2+2×3) e de 4 cores (+ Par 2+3, Meio
  dobrado 1+2×2+2×3+4); Complementar 7 proporções (1:1, 2:1,
  1:2, 3:1, 1:3, 3:2, 2:3). Fórmula/pontinhos numerados/hex/
  média ponderada exata/giro no mesmo quadro/grade 2 colunas
  como na 1.78. (B) Até **20 cartões de mistura** da paleta
  coletada (`ColorsScreen.paletteRecipes`, teto
  `MAX_PALETTE_MIXES=20`, sem duplicar receita/conta; paleta
  menor gera menos: 2→7, 3→8, 4→14, 5+→20). (C) Página NOVA e
  independente `colors/ImagePaletteScreen` p/ coleta a partir
  de foto (foto grande p/ analisar, até 20 cores, até 20
  misturas); entrada de Cores leva a ela, Cores sem a paleta
  espremida embaixo da roda, voltar retorna onde estava.
  **Não volte** a paleta p/ dentro da página Cores. (D) Salvar
  em Paletas do usuário EXATAMENTE como estava (`PaletteSaver`
  intacto, imagem gerada igual, backup antigo/novo mesmas
  chaves). (E) Segurar imagem → "Gerar paleta da imagem" no
  menu único `core/ImageActions` (TOTAL: pastas, mosaicos,
  visualizador, prancheta incl. menu de camadas, capa/perfil/
  inferior, foto da página da paleta) abre a página nova com
  cores+misturas daquela imagem sem alterar imagem/pasta
  (`PaletteExtractor.extractFile`, `Host.openImagePalette`).
Mudanças 1.87:
- **1.87**: paleta da imagem de 14 p/ até **20 cores únicas**
  (+6 espaços, print dele com a grade de 14 cheia).
  `colors/PaletteExtractor.MAX_COLORS=20`, critério/ordem os
  mesmos (frequência, distância 42 principal, preenchimento
  ≥24 só com baldes reais distintos, decode 256px): primeiras
  cores estáveis, imagem pobre devolve menos, sem duplicar/
  quase igual p/ encher (mínimo antigo de 4 monocromático
  fica). Grade/toque copia hex+roda/cartões de mistura/
  Salvar em Paletas do usuário/paletas/temas/backup já
  aceitavam 20 (teto 24 onde havia), formato intacto.
  **Não volte** o teto p/ 14 nem baixe as distâncias.
Mudanças 1.86:
- **1.86**: esporas pontudas nos cantos das janelas corrigidas,
  TOTAL. Causa: a região do blur real imita o OUTLINE do fundo
  da janela e o `Drawable.getOutline` padrão é o retângulo
  quadrado; `VeilDrawable`/`StretchDrawable` desenhavam
  arredondado sem declarar outline, então o blur claro vazava
  fora dos cantos 36dp. Agora os dois declaram outline
  arredondado no mesmo raio e recortam o desenho pelo mesmo
  canto (vidro `GradientDrawable` já declarava); decor mantém
  `clipToOutline` p/ conteúdo/rolagem e sombra do outline.
  **Não volte** fundo de janela sem `getOutline` arredondado.
  Desfoque real/regulador/rolagem/funções intactos.
Mudanças 1.85:
- **1.85**: desfoque REAL nas janelas flutuantes, TOTAL (print
  dele: fundo da janela nao batia com o de fora). Admitido: era
  SIMULADO (captura 1/4 esmagada + box blur opaca) e o blur do
  sistema nunca aparecia (sem tema translucido + captura por
  cima). Agora caminho principal e o blur real do sistema so
  dentro da janela (`core/GlassPopup31.setBackgroundBlurRadius`,
  Android 12+, tema `Theme.VictorCria.Dialog` translucido+
  flutuante, veu leve 35%/50% como fundo da janela, fora
  nitido, sem FLAG_BLUR_BEHIND/dim). Regulador 0–100% padrão
  70% manda no raio (0% nitido atras do veu, 100% maximo),
  sombra 50%. Captura so RESERVA alinhada a area exata da
  janela onde o sistema nao borra entre janelas
  (`PopupBackdrop.applyFallback`). **Não volte** captura como
  caminho principal nem janela nao translucida.
Mudanças 1.84:
- **1.84**: Estudando agora saiu do Perfil/ESTUDO e mora na
  página de Pranchetas, ACIMA das miniaturas
  (`board/StudyingNow`): até 6 estudos, sem molduras e sem
  tiles — só o nome (preto no claro, branco no escuro) e a
  cor da prioridade (vermelho alta, amarelo média, verde
  baixa), contadores, Ordenar por prioridade, setas ↑ ↓,
  toque edita/exclui, Adicionar. **Não volte** o item p/ o
  Perfil nem p/ as Estatísticas (remoção TOTAL); capa do
  Perfil mantém ~62% medido no fim de Tempo de estudo.
  Mesma chave/formato `studying` ("nome — alta"): migração e
  backup antigo/novo sem perda; mais de 6 existentes são
  preservados, limite só p/ novos.
Mudanças 1.83:
- **1.83**: identidades visuais claro/escuro das imagens dele
  (`core/ThemeIdentity` + assets/fundo-claro.jpg.b64/fundo-escuro.jpg.b64):
  claro branco/rosa e azul pastel, textos PRETOS; escuro roxo
  profundo/preto, textos BRANCOS. Sem foto própria (`bgphoto`
  vazio), a imagem do tema é o fundo predominante nítido e o
  grading geral (botões/ícones/menus/janelas/cartões/destaques)
  nasce dela; com foto própria, ela predomina como sempre
  (nitidez/desfoque regulável, ButtonColors extrai dela) e
  trocar de tema não a perde. **Não volte** a fundo liso sem
  imagem, texto claro azulado/prata nem grading fora da
  identidade/foto de fundo — atualização de tema é TOTAL.
Mudanças 1.82:
- **1.82**: capa do Perfil desce atrás de foto/nome/foco/
  CONTA/ESTUDO até o fim real de "Estudando agora" (~62% da
  tela no POCO, linha magenta do print dele), com alfa real
  gradiente (CoverFadeView/DST_IN, esmaece de 48% da altura
  da capa até alfa 0 exato nesse limite) — nunca véu de cor
  por cima, sem corte seco; dentro da rolagem, conteúdo e
  toques na frente intactos. Qualidade: capa (Perfil e
  Inicial), imagem inferior e prévias delas em Temas estavam
  capadas em 384px no POCO (thumbCap) + cache em disco
  JPEG 82/RGB_565, apesar dos pedidos de 1200–1600px; agora
  hi-res `loadHiResFor` a `DISPLAY_MAX=2560` (foto de perfil
  `PROFILE_MAX=768` em Inicial/Perfil/prévia), cache de
  memória admitindo hi-res de exibição (≤20MB, ≤2/3 do
  cache) p/ não piscar/redecodificar no retorno. **Não volte
  imagem grande de exibição para `load`/`into`/miniatura.**
Mudanças 1.81:
- **1.81**: correção TOTAL das janelas (relato dele: na 1.80
  nenhuma janela de nenhuma página mudou — verdade: largura
  94%→88%, altura igual nas opções comuns e blur escondido por
  véu 60%/80% sobre captura borrada até virar cor chapada +
  vidro 95% opaco atrás do decor). Agora véu leve (escuro 35%,
  claro 50%), captura 1/4, fundo da janela transparente: o
  desfoque do regulador (padrão 70%) aparece dentro de TODA
  janela, atrás/fora nítido. **REGRA PERMANENTE: atualização de
  janela é TOTAL ou nao e** — toda janela flutuante de toda
  página pelo caminho único Motion→GlassPopup, sem exceção; a
  trava reprova Dialog/PopupWindow/bottom sheet/.show() fora.
Mudanças 1.80:
- **1.80**: janelas flutuantes no formato da referência dele:
  88% da largura, canto 36dp, opções que não cabem miram
  janela de 64% da altura com rolagem interna da grade 3
  colunas até a última função; formulário longo rola dentro
  (teto 72%); poucas opções/campo/mensagem/progresso abraçam
  o conteúdo. Blur só DENTRO da janela (regulador 1.75, sombra
  50%); atrás/fora a tela fica nítida (dimAmount 0, sem
  FLAG_DIM_BEHIND). Não volte a véu na tela inteira nem a
  janela que corta função sem rolar.
Mudanças 1.79:
- **1.79**: paleta da imagem com até 14 cores (+6 espaços) e
  cartões de mistura dela. Causa confirmada no código: teto de
  8 em `colors/PaletteExtractor.MAX_COLORS` deixava a 9ª cor
  distinta em diante de fora; distância mínima 42 barrava tons
  distintos próximos mesmo sobrando espaço. Agora escolha
  principal igual (frequência + distância 42), preenchimento
  dos espaços restantes só com baldes reais ainda distintos
  (distância ≥24, `FILL_DISTANCE`), decode 256px; poucas cores
  distintas = paleta menor, nunca duplicar/quase igual p/
  encher (mínimo antigo de 4 em quase monocromática fica).
  "Misturas da paleta da imagem" em Cores: até 6 `MixCard`
  (mesmo visual/conta da roda, `ColorsScreen.paletteRecipes`:
  principais iguais, primeira/última dobrada, primeira+última,
  pares vizinhos das pontas, sem duplicar receita). Salvar/
  paletas/temas/backup já aceitavam lista maior (teto 24 onde
  havia); formato não mudou, backup antigo restaura igual.
Mudanças 1.78:
- **1.78**: mesclas da página Cores como cartões de receita
  (referência dele): "Mesclas desta combinação", 2 cartões por
  linha com cor resultante arredondada, hex, nome da receita
  (Todas · partes iguais / Primeira dobrada / Última dobrada /
  Primeira + última / pares vizinhos), pontinhos numerados na
  ordem das cores e fórmula escrita com hex e pesos
  (ex.: `2×#EB6F3B + #3BEB6F + #6F3BEB`). Resultado = média
  ponderada RGB exata da fórmula (`ColorsScreen.recipes/
  weightedMix/recipeFormula`), mesma conta das mesclas antigas
  (par 1+1 dá o mesmo hex de antes), ao vivo no giro da roda.
  No máximo 6 cartões; Complementar não duplica
  primeira+última (= todas em partes iguais). Resto de Cores e
  do app intacto.
Mudanças 1.77:
- **1.77**: organização profissional da cadeia de códigos, sem mudar
  comportamento: novo `ARQUITETURA.md` (mapa de pacotes, como uma
  mudança atravessa o app, fluxo entre frentes, pontos sensíveis),
  cabeçalho de responsabilidade nas classes que não tinham, imports
  mortos removidos, documentação defasada corrigida e trava conferindo
  consistência de versão entre `tools/versao.txt`, README, este guia
  e o eco final da trava. Nenhuma função/tela/visual mudou.
Mudanças 1.76:
- **1.76**: Aulas abrem no app escolhido pelo dono (ex.: YouTube
  Morphe). Escolha única na página de Aulas entre apps que abrem
  links do YouTube (`extras/LessonLauncher`, chaves
  `lessonsAppPkg`/`lessonsAppLabel` no backup com validação);
  depois abre direto. **Nunca** lance com `FLAG_ACTIVITY_NEW_TASK`:
  mesma pilha é o que faz voltar/gesto retornar à página de Aulas
  viva, com busca/rolagem guardadas (`lessonsQuery`/`lessonsScroll`).
  App sumido/recusando cai no seletor do Android. Queries mínimos
  no manifesto, sem `QUERY_ALL_PACKAGES`/permissão nova/overlay.
Mudanças 1.75:
- **1.75**: desfoque real das janelas flutuantes regulável em
  Temas > App inteiro > Janelas flutuantes (`themes/PopupBlurSettings`,
  chave `popupBlur` 0–100, padrão 70 = visual anterior, no backup com
  clamp). Intensidade dimensiona redução+box blur do `PopupBackdrop`
  e o raio do blur do sistema; sombra desfocada a 50% atrás de cada
  janela (`GlassPopup.POPUP_SHADOW_ALPHA`). Não volte a fixar o blur.
Mudanças 1.74:
- **1.74**: prancheta sem piscar no zoom. Bitmap ja mostrado fica em
  referencia forte propria da prancheta (nunca cai p/ placeholder);
  resolucao so sobe com o gesto assentado (220ms), troca atomica so
  p/ maior; pedido hi-res novo substitui pendente menor; bitmap
  gigante fora do LRU compartilhado. NAO voltar a decodificar a cada
  faixa durante o gesto nem a guardar hi-res so no cache comum.
  Repositorio: github.com/victoroliveiranegocio-sudo/Victor-cria
  (push sem .github/workflows; workflow entra pela web).
Mudanças 1.73:
- **1.73**: prancheta sem perder qualidade no zoom. Causa: o decode da
  prancheta passava pelo carregador de miniaturas, que no POCO corta
  qualquer pedido para 384px (`thumbCap` em `core/DeviceProfile`) — pedia
  1080, recebia 384 e esticava (pixelado). Agora há caminho de alta
  resolução no `core/ImageLoader` (`loadHiResFor`/`cachedHiRes`): sem teto
  de miniatura, sem cache em disco recomprimido (JPEG 82/RGB_565), decode
  direto do original no tamanho que a imagem ocupa na tela (item × zoom,
  faixas `BUCKETS` 512–3200 em `board/BoardView`), reaproveitando o maior
  tamanho já decodificado; `Ui.load` reduz exato com filtro após a
  amostragem potência-de-2. **Não volte a prancheta para `loadFor`/miniatura.**
  Mudanças 1.71–1.72:
- **1.71**: foto de perfil nítida — a sombra difusa de 50% tinha pincel
  próprio separado (`shadowPaint` em `core/ProfilePhotoView`); antes o alfa
  128 da sombra vazava para a foto (metade da opacidade). Foto opaca
  (alfa 255) e na frente de capa/ondas/gradientes, inicial e perfil.
- **1.72**: Sites salvos mostrando o **conteúdo da página** em miniatura
  (Conteúdo · Pinterest é o padrão, migração única `sitesLayout172`;
  depois a escolha no + manda, inclusive Logo). Sem snapshot, a miniatura
  é gerada sozinha da imagem principal da página salva e, ao visitar o
  site, vira a captura real da página onde ele estava (nome no canto
  inferior esquerdo dentro da miniatura; retorno/rolagem/login intactos).

> **Leia este arquivo inteiro antes de editar.** Depois leia `ARQUITETURA.md`
> (mapa de pacotes) e `README.md`
> (histórico detalhado versão a versão, 1.0 → 1.89, com a causa de cada
> defeito já corrigido) e rode a trava. Quase todo "erro óbvio" aqui já
> aconteceu uma vez e tem regra na trava impedindo o retorno.

## Planilha compartilhada — `PEDIDOS.md` (alimentar nos dois canais)

Os pedidos do dono (desejos, erros e falhas por página) moram em
**`PEDIDOS.md` na raiz do repositório**
(github.com/victoroliveiranegocio-sudo/Victor-cria). É a planilha
compartilhada entre os dois assistentes dele: o JARVIS no app do Muse
e o Muse do WhatsApp. A planilha "VICTOR CRIA — Páginas" do app é só a
tela de preenchimento de um lado; **o que vale para os dois é o
`PEDIDOS.md`** — é ele que qualquer um lê antes de executar.

- **Alimentar:** o dono pode anotar em qualquer um dos dois. No app,
  preenche a planilha e o JARVIS espelha no `PEDIDOS.md` com push. No
  WhatsApp, diz "anota no PEDIDOS: página X, quero isso" e quem
  recebeu escreve direto no arquivo, na página certa, status
  `pendente`, com push em lote único. Anotar **não** é executar.
- **Executar:** só quando ele disser **"pode fazer"**, para qualquer um
  dos dois. Quem recebeu sincroniza com o repositório, confere a versão
  instalada, executa **todos** os `pendente` com texto em lote único
  conferido (trava verde), compila/assina com a mesma chave, entrega o
  APK, marca cada página como `feito` com a versão e faz push.
- Antes de anotar ou executar, sincronizar: nunca apagar pedido que o
  outro canal acabou de registrar. Push sempre sem `.github/workflows`
  (o app do Muse não tem permissão para essa pasta) e sem segredos.

## ⚠️ Assinatura — o ponto que mais importa

- A **chave de release original NÃO está neste zip** (de propósito: é segredo
  do dono, compartilhada com o outro app dele, VICTOR CRIA).
- Sem ela, o build assina com chave **debug** local: compila e roda num
  aparelho limpo/emulador, mas **NÃO instala por cima** do VICTOR CRIA já
  instalado no celular do dono. Forçar isso exigiria desinstalar = **perder
  todos os dados salvos** (pastas, pranchetas, sites, logins). Nunca peça
  isso ao dono.
- Para entregar atualização que instala por cima sem perder dados: mesma
  chave de release + `versionCode` **maior** que o instalado. Peça a chave
  ao dono por canal seguro (nunca senha/keystore pelo chat) e passe por
  variáveis de ambiente (ver `tools/build-apk.sh`).
- Nunca gere uma chave nova "para resolver" e nunca mude o `applicationId`
  (`com.victor.victorcria.novo`): os dois quebram a atualização por cima.

## Como compilar (sem Gradle, de propósito)

Pré-requisitos: **JDK 17** e **Android SDK** com `platforms;android-34` e
`build-tools;34.0.0`. Não há Gradle/AGP no projeto: a UI é 100% programática
(sem XML de layout) e o build manual é a fonte da verdade.

```bash
export JAVA_HOME=/caminho/jdk-17          # se javac não estiver no PATH
export ANDROID_HOME=/caminho/android-sdk  # se não estiver num local comum
bash tools/verificar.sh                   # trava anti-regressão (obrigatória)
bash tools/build-apk.sh                   # versao de tools/versao.txt, chave debug
bash tools/build-apk.sh 87 1.86 /tmp/VictorCria-1.86.apk
# release (chave do dono, via ambiente — nunca grave senha em arquivo):
DRAWINGV_KEYSTORE=/seguro/chave.keystore DRAWINGV_KEY_ALIAS=... \
DRAWINGV_KEYSTORE_PASSWORD=... DRAWINGV_KEY_PASSWORD=... \
  bash tools/build-apk.sh 87 1.86
```

Os PNGs do icone launcher nao sao arquivos do repositorio: viajam em
`tools/icones-launcher.tar.gz.b64` e sao restaurados pelo
`tools/build-ci.sh` antes de compilar e pela propria trava
(`tools/verificar.sh`, logo no inicio) antes de conferir os icones.
Sem a restauracao na trava, o CI reprova em checkout limpo com
"falta icone mdpi" (a trava roda antes do build). Nao remova.

O script roda a trava antes de compilar, gera R.java com aapt2, compila com
javac contra android.jar, dex com d8, zipalign, assina e confere certificado
+ badging dentro do APK. Confira sempre pacote/versionCode/versionName na
saída antes de entregar — já houve APK de conferência sobrescrevendo o
entregue com o mesmo nome.

Android Studio: dá para abrir a pasta e navegar no código, mas **não**
converta para Gradle/Compose/Kotlin nem adicione dependências sem o dono
pedir: o projeto nasceu segmentado e sem dependências para não quebrar.

## Estrutura (segmentada por função/tela — pedido original do dono)

```
app/src/main/AndroidManifest.xml     permissões, queries, MainActivity, provider
app/src/main/java/com/victor/victorcria/
  MainActivity.java        só hospeda navegação/chrome, seletores, intents
  core/      ActionNet (rede de ação), Nav, Host, Motion (relógio único de
             animação/transição), Theme, Ui, Icons, Store (dados),
             ImageLoader (carregador único), GlassPopup/PopupBackdrop
             (janelas flutuantes), ButtonColors, DeviceProfile (POCO),
             PhantomItems (limpeza de itens invisíveis), VirtualGrid,
             CrashReport, InternalFiles, DeviceFolders, Fullscreen…
  home/      inicial limpa: capa, ondas, foto de perfil, imagem inferior
             + gradiente regulável (LowerGradientConfig)
  folders/   Pastas, pasta aberta, visualizador, mosaicos/conexões
  board/     Pranchetas (Estudando agora acima das miniaturas; canvas até 800 imagens, gestos 1/2 dedos, pinça)
  sites/     navegador interno, coletor de imagens, download em lote,
             retorno exato de rolagem/URL, adblock por site
  colors/    roda de cores, harmonias, mesclas, paletas, material
  books/     Livros (PDFs), capas PdfRenderer, leitor Xiaomi/interno
  themes/    Loja de Temas organizada por página, fontes, velocidades,
             cores dos botões, foto de perfil, imagem inferior…
  profile/   Perfil, tempo de estudo, estatísticas, aviso de pausa
  backup/    exportar/importar (streaming, senha AES-GCM), ler VICTOR CRIA
  extras/    Aulas, Inspiração, Ajuda, Sobre
app/src/main/res/          animações de janela por duração, ícones launcher,
                           styles/colors, file_paths
tools/verificar.sh         trava anti-regressão (~1000 linhas de conferências)
tools/build-apk.sh         build portátil (este zip)
tools/gerar-icone.py       regenera ícones launcher a partir da arte
README.md                  histórico completo 1.0→1.89 (causas e correções)
ARQUITETURA.md             mapa de pacotes e de como uma mudança atravessa o app
IDEIAS.md                  especificação original ditada pelo dono
```

## Arquitetura — como as peças se falam (não contorne)

1. **Rede de ação (`core/ActionNet`)** é o ponto único de comunicação:
   eventos por tópico coalescidos, 3 lanes de trabalho limitadas
   (interactive/io/heavy, dedupe, cancelamento, fila com teto), governador
   de memória/bateria/térmico/primeiro-segundo plano. **Proibido** criar
   `new Thread`/pool próprio fora dela (a trava reprova).
2. **Dados (`core/Store`)**: SharedPreferences com leitura tolerante a tipo
   trocado; gravar só avisa a rede quando o valor muda; chaves transitórias
   (rolagem, câmera) silenciosas. Toda chave nova precisa entrar no backup
   (exportar/importar em `backup/BackupUtil`) com clamp/validação na
   importação — backup antigo não pode derrubar nem apagar dados (mescla).
3. **Navegação (`core/Nav` + `Host`)**: pilha determinística de telas vivas
   retidas (teto 24), cada tela com rota, opções do botão **+** próprias e
   interceptador de voltar. Rota desconhecida **nunca** vira tela inicial.
   Página escolhida no menu Funções empilha sobre o menu (sair volta ao
   menu). "Início" volta à inicial limpa. Sem botões de voltar no app:
   gesto/botão nativo, um nível por vez.
4. **Animação (`core/Motion`)**: relógio único sequencial — nunca duas
   telas visíveis ao mesmo tempo (páginas são transparentes sobre o papel
   de parede; crossfade sobreposto = texto fantasma). Durações sempre via
   `Motion.duration(...)`, respeitando as velocidades configuradas em
   Temas (Geral × categoria). Duração fixa fora de Motion reprova na trava.
   Gesto 1:1 e GIF não escalam.
5. **Imagens (`core/ImageLoader`)**: carregador único com coalescência,
   prioridade por visibilidade, cache memória (bytes) + disco, crossfade.
   Decode sempre com bounds+amostragem, fora da UI. Não crie decode solto.
6. **Janelas flutuantes**: tudo passa por `Motion.showDialog/showProgress`
   → `GlassPopup` (vidro fosco com desfoque REAL do sistema só dentro
   da janela, 1.85; captura só reserva alinhada sem blur do sistema;
   **sem tiles**: só texto com sombra difusa de 50%). Janela abraça o
   conteúdo, nunca quadrado vazio. Não crie AlertDialog cru.
7. **Botões/ícones**: sem tile, sem borda/moldura/caixa — só a forma/glifo
   em gradiente com sombra difusa de 50%, cores do fundo/tema/paleta
   (`core/ButtonColors`). Seleção por cor/negrito/escala contida.
8. **Textos**: cor fixa por modo (preto no claro pastel, branco no
   escuro roxo — identidades 1.83 em `core/ThemeIdentity`) +
   sombra difusa 50% abaixo. **Sem texto adaptativo** (removido a pedido;
   vivia trocando de cor). Único contraste dinâmico: texto sobre o
   gradiente sólido do próprio botão pill.

## Regras do dono que não podem regredir (resumo; detalhe no README)

- Inicial sempre limpa; funções pelo **+** em nova tela, retorno por gesto;
  + em todas as páginas com opções da página e "Início" por último.
- Sem página de Imagens, sem Histórico de links, sem ícones instaláveis,
  sem geração de IA de fundos/ícones (estética por IA detonou o outro app),
  sem mascote de pausas nem GIF mascote (só aviso flutuante de pausa),
  sem saturação, sem neblina/brilho colorido, sem filtro de conteúdo nos
  sites (ele baixa referência de nu artístico; safesearch desativado).
- Sites: login/cookies memorizados, retorno ao ponto exato (URL+rolagem,
  inclusive SPA/Instagram/Google Imagens), "Retornar ao app sem perder o
  caminho" sai de uma vez sem andar no histórico do site, download em lote
  pelo + na maior qualidade, miniaturas selecionadas sempre visíveis,
  destino pasta do app/galeria/pasta do aparelho; Pinterest idem; fontes
  para pasta FONTES. Em segundo plano WebViews pausam de verdade.
  Sites salvos mostram o conteúdo da página em miniatura (Pinterest,
  padrão), não só o favicon/ícone; favicon é só reserva temporária.
- Pastas/pranchetas: miniaturas contidas, conexões em gradiente com blur
  real e transparência real, organizações (Pinterest é o padrão dentro da
  pasta), tamanhos na Loja; segurar imagem abre o menu dela em qualquer
  lugar; itens invisíveis/vazios gerados sozinhos são limpos
  (`PhantomItems`) — pasta/prancheta só nasce com conteúdo ou marca
  `folderKeep`/`boardKeep` quando criada de propósito.
- Imagem inferior da inicial: encaixada embaixo/laterais como a capa, só o
  topo dissolve; gradiente de transparência real regulável (formato,
  intensidade, 4 lados, gráfico) em Temas; tocar nela não abre nada.
- Arquivos: imagem pela **galeria**; arquivos internos pelo **ZArchiver**;
  gestor nativo só no backup (Drive/local). PDF abre no leitor Xiaomi por
  padrão (nunca Xodo), sem copiar o arquivo; capas em sincronia com Livros.
- Backup: total/parcial, mesclando sem apagar, streaming (não lê zip
  inteiro na memória), tetos anti zip-bomb/traversal, senha opcional
  AES-256-GCM+PBKDF2, lê backup/pranchetas do VICTOR CRIA. Backup não leva
  login/cookies dos sites.
- Desempenho/bateria: sem serviço/wakelock/polling; 120 Hz no POCO em uso,
  60 Hz em economia/calor; blur com imagem reduzida antes; grades grandes
  virtualizadas (`VirtualGrid` acima de 60).

## Fluxo de trabalho seguro para editar

1. Leia o pedido e o trecho do README da área; entenda a cadeia inteira
   (o dono não é programador e não deve diagnosticar: corrija a raiz,
   valendo para itens atuais e futuros e caminhos vizinhos).
2. Edite só os arquivos da função/tela; função nova = arquivo/pacote
   próprio segmentado, extras pelo +, sem mexer na aparência sem pedido.
3. Toda correção de defeito ganha **regra nova na trava**
   (`tools/verificar.sh`) impedindo o retorno; remoção pedida sai de todas
   as instâncias (código, Store, backup, Ajuda) e ganha proibição na trava.
4. Chave nova no Store ⇒ backup exportar/importar + clamp. Texto novo na
   Ajuda se for função visível.
5. Suba a versão: `versionCode` +1 e `versionName` novo nos argumentos do
   build **e** no título/entrada do `README.md` e no eco final da trava
   (`verificar: OK x.y`). Nunca entregue versão ≤ instalada.
6. `bash tools/verificar.sh` verde → `bash tools/build-apk.sh <code> <nome>`
   → confira pacote/versão/certificado na saída.
7. Não afirme "resolvido" antes do teste do dono no aparelho: entregue com
   uma lista curta de teste em uma passada só. Um lote conferido por vez;
   nada de APK parcial gastando os dados/limite dele.
8. Se ele disser para esperar o "pode fazer", anote e não mexa até liberar.

## O que NÃO está neste zip (de propósito)

- Chave/senhas de assinatura (segredo do dono — ver acima).
- Dados do usuário, backups, APKs prontos, SDK/JDK (instale os seus).
- O outro app (VICTOR CRIA) e o repositório dele: este zip é só o VICTOR CRIA
  versão de `tools/versao.txt`. Compatibilidade de leitura do backup dele está no código
  (`backup/BackupUtil.importVictorCria`, `board/BoardImport`).
