# Histórico de versões

## 3.52.0
- Transplante do sistema estético do DRAWING V (só
  estética/base de cores; função não foi mexida):
  caminho único de cor — a imagem de fundo manda e o
  color grading geral nasce dela em todas as páginas.
- Tema claro: fundo rosa/azul pastel embutido, textos e
  ícones pretos. Tema escuro: fundo roxo profundo
  embutido, textos e ícones brancos. Foto de fundo
  própria predomina com grading nascendo dela; remover
  volta ao fundo do tema e trocar o tema não perde a foto.
- Removidos: bases de interface antigas (Estilo A,
  branco frio, preto AMOLED), Temas do Victor/gradientes
  como fonte de cor, estilos de botão vidro claro/pastel/
  neon e o pacote gerado Suave/Neon. Preferências e
  backups antigos migram sem quebrar.
- Janelas flutuantes em todas as páginas no padrão único:
  88% da largura, cantos generosos, desfoque real só
  dentro da janela (regulador 0-100% na loja, padrão
  70%), sombra desfocada a 50% atrás, atrás nítido sem
  véu na tela inteira, rolagem interna quando não couber
  e confirmação abraçando o conteúdo.
- Capa do Perfil estendida descendo atrás do conteúdo
  com transparência real em gradiente até dissolver no
  fundo; capa, foto de perfil e fundo em qualidade
  hi-res sem teto de miniatura.

## 3.51.3
- Botoes Backup/Menu/Loja de temas da tela inicial
  removidos por completo, sem substituir por nada:
  duplicavam o rodape, que continua fazendo o mesmo.

## 3.51.2
- Interface antiga apagada e reescrita no estilo unico
  (Pinterest+Telegram): sem botoes antigos grandes, sem
  tile/pilula/caixa atras de icone ou texto, sem neon.
- O pacote de icones vermelho salvo foi desativado uma
  vez: o padrao monocromatico branco no escuro/AMOLED e
  preto no claro manda agora; o pacote continua instalado
  na loja para escolher depois (se escolher, fica).
- Rodape com icones mono soltos e rotulos inteiros;
  painel de abas da tela inicial em lista de textos.
- Restaurar/importar backup continua existindo e
  funcionando, instalando dados, links e midias,
  inclusive de backup feito nas versoes antigas.

## 3.51.1
- Correção literal: ícones padrão monocromáticos estilo
  rodapé do Pinterest (branco no escuro/AMOLED, preto no
  claro), sem neon; pacotes de ícones só se escolher na
  loja (gerado Suave/Neon vira pacote opcional).
- Rodapé Pinterest presente e reconhecível em todas as
  páginas de navegação, inclusive tela inicial (que fica
  como está) e com lista de abas/caixa de funções abertas,
  sem sumir nem ficar coberto: casa (segurar = tela
  inicial), backup, + contextual (segurar = inserir
  mídia), loja e foto do perfil, maiores e legíveis.
- Menu só textos: lista de abas e caixa de funções em
  lista de textos, sem caixas, tiles ou pílulas atrás;
  ícone monocromático pequeno ao lado, sem fundo.
- Loja e perfil sem pílulas gradiente antigas: seções e
  funções em lista de textos; botões de ação em vidro
  fosco sem tile/moldura/borda/glow neon (claro segue
  gelatina pastel), estilo neon salvo migra sozinho.

## 3.51.0
- Refinamento em lote (14 pedidos): Pastas grade/
  detalhada (fileira no topo com posicao gravada +
  alvenaria organica), engrenagem no topo direito,
  rodape Pinterest (casa/backup/+/loja/foto) em todas
  as paginas de navegacao, expandir/recolher a partir
  do icone do rodape, + contextual (funcoes extras;
  segurar insere midia), abas em lista pela casinha,
  caixa de funcoes em vidro fosco com app atras nitido
  e linhas icone+nome rolaveis, estilingue tambem na
  alvenaria.
- Perfil: capa com bordas em gradiente de transparencia
  real, foto circular com borda de cor trocavel (40
  opcoes na loja), nome ao lado, data/hora/objetivos/
  versao abaixo e funcoes do perfil na sequencia.
- Temas: claro branco azulado suave + azul vivo com
  brilhos pastel, rodape pilula pastel e botoes
  gelatina/neumorficos sem borda; AMOLED preto
  profundo azul luminoso com toque quente, icones
  neon e glass fosco sem tile/moldura/borda; tema do
  usuario pega as cores da foto sem foto nas janelas,
  desfoque e opacidade 0-100% na loja.

## 3.50.0
- Reformulação Pinterest + Telegram (primeira versão
  completa): barra inferior estilo Telegram com destinos
  principais, Funções (☰) integrado e Abas com todas as
  funções; some em início/menu/site/visualizador/leitor/
  tela cheia/seleção.
- Pinterest: aba Imagens e pasta aberta em feed de
  alvenaria de 2 colunas com alturas pela proporção real
  (w/h persistidos, backfill das antigas), rolagem
  infinita em lotes, busca sempre em destaque em Imagens,
  segurar abre opções, "Mais desta pasta" no visualizador
  com salto para a relacionada. Seleção e reorganização
  seguem na grade quadrada exata.
- Temas com os mesmos estilos adaptados à nova UI:
  barra, feed, busca e folhas vestem superfície/acentos/
  estilo de botão do tema ativo, sem mesclar fontes.
- Dados, pastas, links e backup no mesmo formato: nada
  de conteúdo se perde na troca de casca.

## 3.49.12
- Deslize: total do gesto medido em coordenadas cruas da
  tela; arrastar e segurar fica firme sob o dedo, sem o
  tremor da coordenada local realimentando a translação.
- CI: trava de pin aceita SHA ou versão maior (@v4);
  branch/sem pin continua barrado (3.49.10/3.49.11 não
  geraram APK por essa trava).
- Limpeza: origem local morta do deslize removida;
  auditoria sem classes/assets órfãos confirmados.

## 3.49.11
- Deslize: vizinha só entra no assentamento da troca,
  nunca durante arrasto/segurar; fundo parado.

## 3.49.10
- Plano estrutural: deslize segurar estável sem faixa,
  animações sincronizadas, otimização, backup com senha
  opcional e CI pinada.

## 3.49.9
- Deslize de imagem: fundo parado travado na tela,
  página opaca colada sem costura nem vizinha vazando.

## 3.49.8
- Ícones gerados pré-instalados por modo: claro Suave
  gerado, escuro/AMOLED Neon gerado (76 funções cada,
  folhas validadas juntadas num pacote único por estilo),
  troca automática com o modo. Pacote instalado e aplicado
  continua mandando em qualquer modo; cartoon instalado sem
  escolha não é mais o padrão.

## 3.49.7
- Varredura: sites salvos retornam onde parou ao baixar;
  ícones Suave/Neon com desenho próprio por modo.

## 3.49.6
- Deslize entre imagens com página opaca de largura
  total (placa do backdrop): imagem mais estreita que a
  tela não deixa mais a vizinha vazar como faixa lateral.
- Trava corrigida: regras velhas do cabeçalho apontavam
  para função removida e quebravam o CI a cada push.

## 3.49.5
- Cabeçalho com gradiente de transparência real em todo
  o app: conteúdo esmaece sob a barra sem corte, config
  fixa travada em teste contra regressão.

## 3.49.4
- Mesclagem dos tons dos botões homogênea em todo o
  app: corpo, glow da base e brilho do topo em rampa
  vertical suave pela altura toda, sem faixa horizontal
  de corte no meio dos botões largos.

## 3.49.3
- Deslize entre imagens sem vazamento da vizinha: a imagem
  que entra não encolhe nem esmaece mais em nenhuma
  transição (antes fade/zoom/íris deixavam a faixa da
  vizinha vazar pela borda como fantasma, inclusive sem
  prévia pronta). Paginação colada e opaca, 1:1 com o
  dedo, assentamento suave proporcional ao que falta.
- Velocidade das animações configurável na Loja: geral,
  janelas e popups, abas e tela inicial, imagens e
  prancheta, de 0,5× a 2× (1× é o ritmo de sempre; a
  geral multiplica as outras). Vale na hora no app
  inteiro pelo mecanismo compartilhado, persiste e vai
  no backup. Diálogos acompanham a velocidade de
  janelas na animação de janela.
- Revista de caminhos fechados: testes mortos de
  sistemas removidos e animações de janela órfãs fora.

## 3.49.2
- Ícones do app por modo: claro squircle suave com glifo em gradiente; escuro/preto AMOLED contorno neon brilhante.

## 3.49.1
- Removida a forma quadrada que ficava do lado de fora
  do botão, de todo o app: o glow era um retângulo
  tingido pintado sem recorte, sobrando nos cantos fora
  da forma arredondada (menu de abas, caixa de menus,
  janelas 2x2, atalhos, grades, chips, botões de ação,
  flutuantes, loja/prévia e diálogos, em todos os
  estilos e temas). Fora do botão agora é transparente,
  fundo limpo; a iluminação mora dentro da forma,
  recortada nela. O toque (ripple) também recorta na
  forma do botão e a sombra de elevação acompanha o
  contorno arredondado, nunca o retângulo da célula.
- Ícones restaurados: os estilos de botão novos não
  ignoram mais os pacotes instalados (era isso que
  deixava todos os ícones iguais, mínimos, com
  partículas). Cada pacote volta a ter sua cara em
  todos os estilos de botão e temas; sem pacote
  escolhido, o padrão é o cartoon aprovado. Glifo
  embutido sem partículas fora do desenho principal.

## 3.49.0
- Configuração dos botões com GRÁFICO de exemplos na
  parte superior, em tempo real, sem atraso e sem
  animação pesada/dura/fora de sincronismo: largura,
  altura, transparência e tamanho do ícone dentro do
  botão redesenham só os exemplos a cada movimento;
  ao soltar vale no app inteiro. Tamanho geral, forma
  e estilo seguem na mesma seção.
- Papel de fundo vira o "Tema do usuário": o app
  baseia as cores dele nas cores do wallpaper
  selecionado, tudo ambientado.
- Cada tema só com as cores dele por todo o app:
  tema claro (branco frio) na montanha pastel
  (céu azul-gelo, sol lilás/rosa-pêssego/laranja,
  neve rosada) com botões gelatina pastel sem
  exceção; tema escuro nas barras neon (fundo
  profundo, luz laranja/rosa/roxo/azul/turquesa)
  e preto AMOLED no corredor neon (preto puro,
  linhas magenta/ciano/laranja), ambos com botões
  neon acesos destacando no fundo escuro. Botões
  seguem os exemplos à risca, com os ícones do app.
- Tema claro vem com duas imagens instaladas como
  fundo extra escolhível (barras pastel suaves e
  faixas pastel), com intensidade de blur ajustável
  nas configurações do tema.
- Backup guarda altura/transparência/ícone dos
  botões; migração veste o botão do tema ativo.

## 3.48.9
- Estilos de botões na Loja de temas (referências do
  Victor): ícone DIRETO no botão, sem tile atrás, em
  todo o app — nenhuma aba ou menu sem fazer.
- Duas versões novas além da atual: Vidro claro
  (bolha transparente, brilho no topo, glow suave da
  cor do ícone por baixo) e Neon escuro (vidro escuro,
  ícone aceso, brilho da cor vazando pela base).
- Controles de tamanho, largura e forma dos botões
  (quadrado arredondado, cantos suaves, bem redondo,
  pílula) com prévia ao vivo na loja, valendo na hora
  em caixa de menus, menu de abas, janelas de funções,
  escolha e diálogos, atalhos, botões de ação, loja,
  backup, cores e sub-telas, sites, leitor e
  visualizador, adaptados à fonte de tema ativa sem
  mesclar fontes. Caixa de menus pura e menu de abas
  aprovado preservados; backup guarda as novas chaves.

## 3.48.8
- Cabeçalho com gradiente de transparência REAL de
  verdade, em todos os temas/fontes (bases de
  interface, temas do Victor, tema de imagem), todas
  as abas onde surge cabeçalho e por todo o app.
- Causa da faixa sólida corrigida: o vidro desfocado
  e o véu tingido empilhavam ~72% de tinta sobre o
  conteúdo, com dissolução tardia e curta — o
  conteúdo só aparecia de repente perto da borda,
  lendo como corte seco (Perfil rolado).
- Agora o alfa combinado vidro+véu tem teto baixo
  travado em teste, a dissolução começa no topo e a
  zona de esmaecimento é mais longa: o conteúdo
  rolando aparece por baixo desde o topo, desfocado
  e tingido, sumindo suavemente até totalmente
  transparente, sem corte nem emenda. Título e
  avatar continuam legíveis.
- Caixa de menus 87%x64% pura, menu de abas
  aprovado, ☰ sempre presente, download de sites,
  temas separados, panorama e transições intactos.

## 3.48.7
- Caixa de menus das abas no tamanho da marcação do
  Victor (caixa amarela no print): ~87% da largura e
  ~64% da altura da tela, centrada, forma quadrada de
  cantos arredondados, em todas as abas sem exceção
  (janela do ☰, camada de escolha e diálogos de opções).
- Caixa pura, sem sombreados por baixo: sem sombra,
  glow ou elevação sob a caixa nem sob os tiles dela.
- Ícones das opções encaixando perfeitamente: grade
  2x2 de quadradinhos proporcionais à caixa maior,
  ícone expandido com nome abaixo, texto expandido,
  grade centrada e rolagem até o fim das funções.
  Menu de abas aprovado, ☰ sempre presente, download
  de sites, temas separados, panorama e transições
  intactos.

## 3.48.6
- Janela de funções/opções refeita no padrão pedido: painel
  ÚNICO de vidro, inteiro, CENTRADO flutuando com folga em
  volta para se construir sem se espremer, sem vazado/faixa
  sobrepondo nas extremidades e altura pelo conteúdo.
- Células QUADRADAS menores de cantos arredondados
  (112dp), nome ABAIXO do ícone, tile menor com ícone e
  texto EXPANDIDOS ocupando bem o quadradinho; grade 2x2
  rolável até o fim das funções, nada cortado nas bordas.
- Padrão para todo o app: janela do ☰, camada de escolha
  e diálogos de opções saem do mesmo componente central.
  Menu de abas aprovado, ☰ sempre presente, download de
  sites, temas separados, panorama e transições intactos.

## 3.48.5
- Baixar imagens pelos sites linkados conferido de ponta a
  ponta (botão ⬇, coleta da página, grade de seleção e
  salvar na pasta) e travado na verificação; os botões
  ☰/⬇/🚫 do site ficam acima de mascote e mini player.
- Botão ☰ de submenus sempre presente: elevação acima de
  mascote, mini player e retrato de transição, e volta na
  hora ao fechar o menu por rotação/compartilhar/tela
  inicial e ao retornar ao app.
- Opções de volta em 2x2 com tile menor (célula 76dp):
  janela de funções, camada de escolha e diálogos de
  opções em grade de 2 colunas rolável, painel suspenso
  bem posicionado com margens e nada recortado nas bordas.
  O menu de abas aprovado mantém a disposição distribuída
  de 3 colunas, com a última fileira sem recorte atrás do
  botão Menu ao rolar até o fim.

## 3.48.4
- Estilo das pastas de volta (loja de temas e funções da
  aba Pastas): atual arredondada, quadradas, redondas e
  panorâmicas — 4 fotos em faixa mescladas por gradiente
  com transparência real, sem emenda. A escolha antiga
  salva volta a valer e entra no backup.
- Transição de telas de volta (loja de temas): atual
  (deslize + fade), fade, deslize, zoom, sem animação,
  subir suave, deslize vertical, expandir do centro,
  esmaecer cruzado, deslize diagonal, virar página,
  assentar suave e íris — em trocas de tela/aba, menus,
  diálogos e passagem de imagem. Escolha antiga salva
  volta a valer e entra no backup.
- Tela de abas redistribuída: grade ocupando o painel até
  perto do rodapé, respiro uniforme entre fileiras, tile
  pequeno de vidro com ícone e nome alinhados igual em
  todos os cards e Menu integrado ao fim da grade, sem
  vazio embaixo. Janela de funções continua suspensa
  (62%, célula 88dp).
- Tile sem listra de borda: no branco frio, sombra difusa
  suave embaixo e brilho branco quente por baixo do tile;
  nas outras escolhas, sombra/glow na colorimetria ativa,
  também sem contorno riscado.

## 3.48.3
- Temas atuando separadamente, uma escolha ativa por vez,
  sem mesclar: Bases de interface (Estilo A, Branco frio,
  Preto AMOLED), Temas do Victor (o gradiente compõe o
  layout inteiro na colorimetria dele, em variantes
  monocromáticas) e Tema de imagem (imagem da galeria,
  Geração por IA, pré-instalada, internet ou pastas do app
  ambienta o app inteiro). Loja reorganizada nas três
  seções, ✓ só na escolha ativa; estado antigo migra para
  a escolha única equivalente.
- Branco frio com a essência dos exemplos: cores suaves
  na medida, sopro pastel frio/quente bem diluído no
  vidro e glow pastel contido, sem roxo inundando nem
  branco chapado.
- Janela de funções menor e suspensa sobre a tela viva,
  com margens em volta e cards/tiles menores na proporção
  dos exemplos, mantendo grade 3x3 rolável, título, ✕,
  Início e o ☰ inferior direito em todas as abas. Mesmo
  tamanho nos diálogos de opções e no menu de abas.

## 3.48.2
- Bases monocromáticas: cada UI é uma escala da própria
  cor (branco frio com fundo mais aberto e botões num
  branco menos aberto; preto AMOLED em preto/cinza neutro;
  Estilo A em escala escura própria). O gradiente do tema
  não inunda mais o app de roxo: entra só como acento e
  glow contido, sem recolorir fundo, cartões ou botões.
- Imagem de fundo: selecionar uma imagem e o app inteiro
  baseia as cores nela, tudo ambientado — escala
  monocromática derivada da imagem (fundo, superfícies/
  botões menos abertos, bordas, textos, vidro tingido),
  com tinta adaptativa para legibilidade. Sem imagem, cai
  no Estilo A e a loja orienta.
- Prévias da loja mostram a base real de cada UI.

## 3.48.1
- Cabeçalho com gradiente de transparência real em todo o
  app: a faixa desfocada atrás do título não é mais opaca
  (era faixa sólida cortando a capa no Perfil); agora o
  conteúdo aparece por baixo, tingido pela UI ativa, e
  dissolve em curva suave desde perto do topo até totalmente
  transparente, com zona de dissolução mais longa. Vale
  para o Perfil e para o título das demais abas, nas 4 UIs
  e nos Temas do Victor.

## 3.48.0
- Reconstrução de interface: quatro UIs (Estilo A padrão,
  Branco frio, Preto AMOLED, Imagem de fundo com cores
  derivadas da imagem) + Temas do Victor (gradientes dele:
  Magenta Azul, Vermelho Rosa, Ciano Azul, Rosa Azul,
  Magenta Roxo e as 4 paletas aprovadas) sobre qualquer UI,
  com prévia na loja e aplicar na hora.
- Glassmorphism de verdade em todas as telas: vidro fosco
  translúcido tingido, borda clara fina, cantos generosos,
  sombra suave, brilho superior e glow do gradiente por
  baixo dos ícones (tile elegante, sem tile quadrado).
- Fundo com brilho vivo no topo/base e centro calmo;
  texto/ícone/acento adaptativos com contraste verificado.
- ☰ inferior direito em todas as abas e telas abrindo folha
  de vidro deslizável de baixo com funções em grade 3x3
  rolável, título, ✕ e Início (submenu, escolha, diálogos
  de opções, painel de abas e menu interno em 3 colunas).
- Removidos: 18 cores rápidas, cor personalizada, estampas
  procedurais, forma, forma de pastas, 12 transições (fica
  deslize+fade), relógio splash como opção, glass_mode,
  presets instaláveis, TabPreviewContent, showSocialMenu.
  Backup antigo restaura sem travar (chaves antigas
  ignoradas/migradas; sem ui_modo cai no Estilo A).
- Botão + fontes religado: instalar fonte de verdade.

## 3.47.0
- Pacote Galeria Imersiva aprovado aplicado nos tokens e
  componentes centrais (vale para todas as abas, menus e
  submenus): margem lateral 16, cartão médio 22, cartão
  grande/capa 28, pop-up 26; modo claro em branco quente
  ambientado (sai o branco frio das 3.46.7); ícones grandes
  sem caixinha de volta nos popups/submenus (sai o só texto
  das 3.46.3). Vidro, preto AMOLED, fade de capa e demais
  avanços das 3.45/3.46 preservados.

## 3.46.8
- Popup de funções quadrado centralizado, grade 2x2
  rolável (submenu, escolha, menu e diálogos de opções);
  sem brilhos verde/roxo de canto em abas, popups e
  tela inicial — vidro neutro claro/noturno, fundo e
  capa nas cores reais; rodapé inicial sem caixa atrás
  de Backup/Menu/Loja.

## 3.46.7
- Sem neblina arroxeada: claro branco frio/texto negro,
  escuro preto AMOLED/texto branco, fundo mesclado por
  baixo; sem card de data duplicado; ondas monocromáticas
  da capa.

## 3.46.6
- Varredura completa: grade 3x3 com brechinha em Imagens
  e pasta aberta, zoom+fade em imagem/prancheta/início,
  rodapé recolhido nas abas com 3 listras, popup só texto,
  perfil em vidro sem faixas, sem saturação nem texto
  adaptativo, código do VICTOR 001/feed removido.

## 3.46.5
- Rodapé oculto dentro dos sites salvos.

## 3.46.4
- Miniaturas rápidas rolando; cores vivas e textos
  legíveis.

## 3.46.3
- Popups e submenus só texto, sem desenhos nem botão
  Submenus.

## 3.46.2
- Sem prévia ao vivo; popup de vidro menor e rolável
  nas cores do fundo, sem linhas de borda.

## 3.46.1
- Caixas de vidro esmaecidas sem recorte, rodapé com
  gradiente de transparência real.

## 3.46.0
- UI de vidro claro/noturno, rodapé novo com menu
  central e +, tela inicial com data/hora/meta.

## 3.45.19
- Animações mais calmas e sutis; mini tela natural em
  tempo real; capas de Livros aquecidas.

## 3.45.18
- Regresso à seleção de onde parou no rodapé.

## 3.45.17
- Cor do rodapé da mescla do papel de parede; prévia
  pronta na seleção e sincronizada.

## 3.45.16
- Prévias assentadas com capas reais; linhas do rodapé
  removidas.

## 3.45.15
- Transição entre abas sincronizada num relógio só,
  prévia leve na hora.

## 3.45.14
- Rodapé com gradiente de transparência real; mini tela
  fluida sem atraso.

## 3.45.13
- Cabeçalhos com gradiente de transparência real, sem
  corte duro.

## 3.45.12
- Prévias de todas as abas voltando dos links; ícones
  do rodapé com cores próprias.

## 3.45.11
- Rodapé sempre presente na tela inicial ao voltar
  dos links.

## 3.45.10
- Papel de parede gera mescla análoga de 4 cores para
  ondas, inferior, rodapé e destaques, sem cinza.

## 3.45.9
- Animação da mini tela da Loja otimizada.

## 3.45.8
- Rodapé se oculta rolando para baixo e retorna por
  movimento ou botão no canto inferior esquerdo.

## 3.45.7
- Rolagens otimizadas em todo o app sem mudar o visual.

## 3.45.6
- Ondulações atrás da borda da prévia em todas as abas,
  acompanhando expansão e reverso.

## 3.45.5
- Prévia é a própria aba aberta, mesmo layout e
  conteúdo; resumo montado removido.

## 3.45.4
- Ondulações atrás da borda da prévia com desfoque
  ocultando o corte.

## 3.45.3
- Ícone selecionado cresce sem borda; prévia de Livros
  com capas reais dos PDFs e miniaturas nas outras abas.

## 3.45.2
- Rodapé responde na hora; prévia mostra conteúdo real
  de cada aba preenchendo a capa.

## 3.45.1
- Rodapé fluido num relógio só, prévia com conteúdo
  real na capa, expansão e reverso, casinha no rodapé.

## 3.45.0
- Revisão completa de 25/12: VICTOR 001 igual ao vídeo
  visível na tela inicial, prévia na capa, segundo
  clique expande, temas acompanham a estética.

## 3.44.3
- VICTOR 001 substitui os 3 botões da tela inicial;
  casinha no centro do rodapé.

## 3.44.2
- Ícones do rodapé VICTOR 001 inteiros em qualquer
  tamanho; prévia viva animada seguindo a seção.

## 3.44.1
- Retorno da imagem imediato: fundo esmaece junto com
  o encolhimento, feed revelado desde o início.

## 3.44.0
- Estilo de menu VICTOR 001 na Loja: rodapé ondulado
  com gradiente real e bolha; popup enquadrado.

## 3.43.2
- Sem botão de menu no centro inferior; retorno pela
  casinha nos submenus. Auditoria de detalhes no lote.

## 3.43.1
- Sem cascata; menu no centro inferior volta ao início;
  um só ⋮ que muda com a tela; estilo vidro fosco do
  popup na Loja; revista geral de caminhos fechados.

## 3.43.0
- Pasta aberta e aba Imagens em feed: fileira de pastas
  rolando, imagens grandes com nota, toque expande, ⋮.

## 3.42.2
- Sincronizacao com a 3.42.1 do aparelho: conjuntos cartoon,
  fade continuo nas capas e Backup direto preservados, junto
  do compartilhar link direto (baixar imagens, salvar nos
  sites e abrir, sobre qualquer tela).

## 3.42.1
- Capas de pasta: transicao entre imagens com transparencia
  real e continua (mascara de alfa em gradiente, mesma
  largura em toda emenda), sem as bandas dos 5 degraus de
  alfa e sem emenda seca, na faixa panoramica e na colagem.
- Botao Backup da tela inicial entra direto nas opcoes de
  backup, sem abrir o painel de abas; com o painel aberto
  ele continua sendo Submenus, e Menu/Loja nao mudam.

## 3.42.0
- Conjuntos cartoon padrão do app nas paletas Sky Gradients
  15 ultravioleta, 04 rosa incandescente, 03 coral ameixa e
  10 sol laranja: squircle em gradiente vivo, símbolo cartoon
  redesenhado por função em vidro fosco branco, desenho
  expandido e luz do gradiente vazando no fundo transparente,
  cobrindo todas as funções (76), PNG 192x192 com o controle
  de tamanho valendo sobre eles. Em "+ ícones" da loja,
  junto aos conjuntos artísticos; instalar não aplica.

## 3.41.2
- Paginacao de imagens colada e opaca, sem faixa fantasma,
  sem encolher, chrome sincronizado no deslize.

## 3.41.1
- Limpeza de codigo morto: arquivos, metodos, imports e
  recursos sem uso removidos; APK menor.

## 3.41.0
- Deslize de imagens 1:1 responsivo e sincronizado;
  varredura total: seguranca, navegacao, bateria, memoria,
  desempenho e crashes corrigidos na raiz.

## 3.40.0
- Loja de temas com opcoes a direita e previa ao vivo a
  esquerda em todas as configuracoes; desfoque sem atraso
  em todos os menus.

## 3.39.3
- Desfoque de fundo ja no primeiro quadro dos submenus
  e dialogos, sem atraso nem gargalo.

## 3.39.2
- Icones contidos no layout: celula cresce ou icone limita,
  sem sobreposicao em cascata, menus, recentes e simulacao.

## 3.39.1
- Paletas de mistura em tamanho fixo, menu segundo clique
  volta a tela inicial e otimizacao das animacoes.

## 3.39.0
- Casinha no canto inferior direito do popup, sem botoes de
  voltar (so gesto), um toque entra na aba, desempenho,
  vidro reflexivo, icones caricatos e transicoes em 1x.

## 3.38.0
- Popup estreito e longo, cascata inteira, cores mescladas
  com a imagem de fundo, grading analogo de 4 pontos nos
  temas prontos e reflexos sem cor chapada.

## 3.37.3
- Ondas mais altas e grossas atras da foto; icones maiores,
  teto de tamanho 220%.

## 3.37.2
- Novo pacote Brilho vibrante: analogas de 3 cores e brilho.

## 3.37.1
- Novo pacote Vidro colorido: cores analogas mesclando, vazados.

## 3.37.0
- Tela total sem rodape: menu flutuante, cascata de abas,
  casinha no meio e seta de voltar.

## 3.36.0
- Ultimos acessos na tela inicial, textos adaptativos, animacoes
  encaixadas, capa mesclada, ondas complementares e tetrade.

## 3.35.2
- Botoes sem caixa nem borda: so icone e nome resumido.

## 3.35.1
- Painel sem aba cortada, sem contorno, capa mesclada em blur,
  rodape maior e layout novo sustentado.

## 3.35.0
- Nova tela inicial: capa esmaecendo sobre o fundo desfocado,
  forma dividindo a tela, painel de abas descendo de cima.

## 3.34.3
- Icone da Loja de temas de volta; resgate de legibilidade
  preserva o desenho.

## 3.34.2
- Barra do rodape em vidro fosco igual ao cabecalho.

## 3.34.1
- Barra do rodape fixa e fina na cor do fundo; ultimos acessos
  sem moldura no icone.

## 3.34.0
- Loja de temas: tamanho dos icones (rodape, abas, ultimos
  acessos) e saturacao da interface, com simulacao em tempo real.

## 3.33.5
- Icone sem borda; borda fina so no botao de acao, na forma da loja.

## 3.33.4
- Interface mais saturada e viva; midia fiel, sem filtro.

## 3.33.3
- Icones maiores em todo o app; selecionado maior que os outros.

## 3.33.2
- Cabecalho, tela inicial e menu em vidro fosco tingido pela
  imagem de fundo; foto e Iniciar sem moldura.

## 3.33.1
- Dois iconpacks novos: Cartao vibrante e Neon macinho.

## 3.33.0
- Menu de icones no rodape com rolagem e reordenacao; tela inicial
  com capa/foto e ultimos 4 acessos.

## 3.32.1
- PDF pesado abre rapido no leitor do aparelho, mesma entrega
  da abertura fora do app.

## 3.32.0
- Mesclar com a roda completa em quadrados arredondados e todas
  as misturas da paleta; PDF abre direto no leitor do aparelho.

## 3.31.0
- Sem linhas de borda em botoes, menus, abas e submenus;
  varredura completa de erros, crashes e comunicacao entre funcoes.

## 3.30.1
- Temas prontos com previa em mockup de celular.

## 3.30.0
- Oito temas dark premium novos e tres estampas de fundo.

## 3.29.1
- Transicoes mais suaves e um pouco mais lentas, troca de
  imagens mais calma.

## 3.29.0
- Transicao escolhida em todas as abas, menus, submenus e midias;
  mascotes de perfil removidos, foto comum parada.

## 3.28.1
- Mascotes de perfil na estetica carneirinho de pelucia pastel.

## 3.28.0
- Mascotes de perfil na loja: oito personagens animados, oi ao
  abrir e tchau chorando ao sair.

## 3.27.0
- Um so estilo pre-instalado com desenho proprio e conjuntos
  artisticos redesenhados funcao por funcao.

## 3.26.0
- Detalhe vivo acolhedor: foto com microanimacoes raras e
  reacao ao iniciar acoes.

## 3.25.0
- Sistema visual moderno e minimalista: curvas harmonicas,
  espacamento com respiro, superficies fosca e icones refinados.

## 3.24.0
- Loja de temas como aba do menu, funcoes em submenus.

## 3.23.0
- Cabecalho completo so no Perfil; camadas na prancheta ao
  segurar numa imagem.

## 3.22.2
- Transicao menu-aba sincronizada e suave; download antigo de
  atualizacao descartado.

## 3.22.1
- Tela de inicio so ao abrir o app, acima do menu.

## 3.22.0
- Funcoes recolhidas no submenu, pilha de navegacao com voltar
  um nivel, animacoes a 0,80x, reordenar segurando a alca e
  saida com mascote cansado.

## 3.21.0
- Prancheta em paisagem pelo botao de rodar e abertura com fundo
  desfocado do app atual.

## 3.20.0
- Submenu de cada aba no botao de 3 tracinhos, pop-up de canto
  com desfoque ao fundo e funcoes da aba.

## 3.19.0
- Animacoes padronizadas e suaves em todos os caminhos, novas
  transicoes, textos resumidos, mascote e tempo de estudo na
  Prancheta e tela de carregamento do download da atualizacao.

## 3.18.0
- Menu em tela cheia ao abrir o app, cabecalho com capa, foto e
  nome, rodape com data, nome do app e versao; icones PNG
  transparentes no tamanho padrao e conjuntos artisticos
  predefinidos inspirados em Samsung, Xiaomi, Apple e RedMagic.

## 3.17.0
- Menu compacto do tamanho do conteudo, funcoes lado a lado com
  avancar/voltar, cabecalho com foto circular, nome e versao;
  animacoes a 0,75 com novos efeitos; atualizacao interna sem
  navegador, baixando para Downloads e chamando o instalador.

## 3.16.0
- Loja de temas e menus em secoes reduzidas por botao; Geracao
  por IA com campo digitavel, galeria do celular e pastas do app.

## 3.15.0
- Lojinha Geração por IA na loja de temas: pedir fundo sob medida
  ao Muse por prompt ou imagem de referência, pasta GERAÇÃO POR IA
  com pré-instalados e instalados, aplicar com a mesma barra de
  desfoque da galeria e entrar no backup.

## 3.14.1
- Todos os menus no cartao fosco, inclusive o menu principal.
- Desfoque proprio atras dos dialogos e cor do cartao seguindo o tema.

## 3.14.0
- Menus e dialogos em cartao flutuante creme fosco, cantos
  arredondados, sombra e fundo desfocado atras.

## 3.13.1
- Foto abre direto no Lightroom e PDF direto no leitor da
  Xiaomi, sem seletor (seletor so como reserva).

## 3.13.0
- Editor interno de fotos removido; edicao pelo editor do
  aparelho (botao Editar no Lightroom). Auditoria ponta a ponta:
  chooser sem editor, queries do manifest, provedor com escrita,
  travas de verificacao que nao rodavam agora rodam.

## 3.12.2
- Editor: protecoes anti-fechamento na previa/histograma e
  trava de verificacao contra regressao do crash da curva.

## 3.12.1
- Editor: corrige fechamento ao usar a curva (previa leve era
  reciclada por engano).

## 3.12.0
- Editor: previa temporaria leve (256px) em tempo real, imagem
  cheia so ao salvar; aba Curva com grafico de curvas de tons
  RGB/vermelho/verde/azul e pad de balanco de branco.

## 3.11.7
- Editor: caminho rapido exato para sliders simples
  (exposicao/contraste/WB/curvas) e etapas zeradas puladas.

## 3.11.6
- Editor: previa leve enquanto arrasta o slider, cheia ao soltar.

## 3.11.5
- Editor em tempo real de verdade: LUT de contraste, contraste
  local paralelo, pool fixo e HSL sem alocacao (motor ~3,5x).

## 3.11.4
- Editor em tempo real: motor processa em paralelo (bandas de
  linhas) e previa menor; exportacao segue em resolucao cheia.

## 3.11.2
- Editor: previa responde ao arrastar os sliders (pedidos
  agrupados, so o mais recente processa).

## 3.11.1
- Atalho para editar a foto no editor do aparelho, direto do
  visualizador. Projeto sob licenca GPL-3.0 (LICENSE + README).

## 3.11.0
- Editor de imagens interno estilo Lightroom: luz, cor, HSL de
  8 canais, curva de tons, divisao de tons, textura, clareza,
  nevoa, vinheta e grao, antes/depois e salvar copia.
- Presets .xmp do Lightroom: importar (varios de uma vez),
  biblioteca agrupada no app e 6 presets embutidos.

## 3.10.25
- PDF: a escolha do leitor do aparelho (Sempre/Perguntar/Não)
  é perguntada na primeira abertura da aba Livros.

## 3.10.24
- PDF: opção de abrir os livros no leitor nativo do aparelho
  (Sempre / Perguntar antes / Não, perguntado na primeira
  abertura e trocável nas opções do leitor). Leitor interno
  continua disponível. Diagnóstico do rótulo removido.

## 3.10.23
- PDF: pagina pesada tenta render menor sem slot nulo.

## 3.10.22
- PDF: avanço na borda da faixa (da .21) + diagnóstico temporário
  no rótulo do leitor (versão, faixa, slot, avanço, modo).

## 3.10.21
- PDF: avanço/recuo dispara ao chegar na borda da faixa de
  páginas (o limiar pelo centro da tela era inalcançável na
  última página da faixa e prendia a rolagem a cada ~2 páginas,
  nos dois sentidos e em todos os modos).

## 3.10.20
- PDF: corrige loop avanço/recuo que prendia a página no lugar:
  após instalar a faixa nova, o marcador fica na página visual,
  não no centro alvo. Inclui cache maior e página leve da .19.

## 3.10.19
- PDF: cache de páginas maior (15 páginas/64 MB, sem despejar a
  faixa ao pré-renderizar), página base mais leve para renderizar
  rápido, duas threads no leitor e desenho sem retângulo gigante
  por quadro.

## 3.10.18
- PDF: lote completo das correções de rolagem (parede no fim da
  faixa, histerese, watchdog, inércia longa, faixa completa, fila
  dedicada) com teste de física corrigido de verdade.

## 3.10.17
- PDF: mesmo lote da 3.10.16 (parede no fim da faixa, histerese,
  watchdog, inércia longa) com o teste de física ajustado ao novo
  alcance da rolagem rápida — a .16 não publicou por esse teste.

## 3.10.16
- PDF: corrige parede no fim da faixa de páginas (avanço não
  disparava no último slot), histerese anti-oscilação na fronteira,
  watchdog sem pular página, inércia com alcance de rolagem rápida
  de verdade e textura preparada antes do fling.

## 3.10.15
- PDF: faixa de páginas instala completa de uma vez (sem parcial
  + refill reinstalando no meio do gesto), fila de renderização
  dedicada do leitor e pré-render das páginas da próxima faixa ao
  aproximar da borda. Rolagem rápida sem trava, sem faixa preta e
  sem página indo/voltando.

## 3.10.14
- PDF: liga o deslize dentro da faixa já renderizada (a função
  existia sem chamador): atravessar página vizinha não reinstala
  faixa nem renderiza de novo. Refill passa a respeitar o marcador
  deslizado e o pré-render fica dentro do teto do cache. Corrige
  travamento na rolagem rápida, páginas indo/voltando e faixas
  pretas entre páginas.

## 3.10.13
- Desfaz camada deslizante que fazia páginas irem e voltarem
  em loop; volta ao avanço da 3.10.7 mantendo pré-render
  fundo (rolo entre polias).

## 3.10.12
- PDF como rolo entre polias: pré-render mais fundo nos dois
  sentidos (i±5) — a página já está pronta antes de chegar,
  a janela só desliza sobre o filme.

## 3.10.11
- Corrige camada única: depois de deslizar uma página a
  rolagem morria (próxima/anterior zeradas bloqueavam o
  avanço). Agora avança/recua sempre que há página.

## 3.10.10
- Corrige compilação que segurava as releases 3.10.8/3.10.9
  (rolagem suave + camada única estilo Xodo).

## 3.10.9
- PDF como camada única (estilo Xodo): avançar/recuar dentro
  da faixa instalada não renderiza nem reinstala nada, só
  desliza o marcador — rolagem prolongada e fluida como um
  arquivo só. Reinstala apenas perto da borda da faixa.

## 3.10.8
- Rolagem do PDF suave e uniforme: salvar página com atraso
  (não a cada avanço), faixa completa só instala com a
  rolagem assentada e renderização mais leve — fim das
  microtravas a cada página.

## 3.10.7
- PDF abrangente para qualquer formato de página (deitada,
  larga, estreita, mista): avanço/recuo da faixa quando o
  centro da tela cruza a fronteira da página, em vez de
  fração da página — que travava a rolagem na borda nos dois
  sentidos em página baixa/larga.

## 3.10.6
- Rolagem do PDF sem travar ao subir: recorte de detalhe é
  cancelado para dar prioridade ao avanço de faixa e trava de
  segurança destrava avanço preso em vez de congelar a rolagem
  na borda da página.

## 3.10.5
- Atualização volta a avisar só no pop-up ao abrir o app,
  perguntando se quer baixar — sem balão de permissão de
  notificação e sem notificação na barra (decisão do Victor).

## 3.10.4
- Loja de temas memoriza a última posição: voltar da janela
  de download de ícones/fontes ou reabrir a loja retorna do
  ponto onde estava, sem rolar até o início. Idem "mais
  ícones" e catálogo de funções.

## 3.10.3
- Notificação de atualização na barra do celular, sem segundo
  plano: ao abrir o app, se a checagem achar versão nova,
  notifica na barra além da janela; tocar baixa o APK. Pede a
  permissão de notificação na abertura. Antes nunca notificava.

## 3.10.2
- Ícones também em WebP e ICO (além de SVG/PNG), em arquivo
  solto, ZIP, pasta, pasta de entrada e busca por link —
  convertidos e validados como glifo transparente. JPG/BMP
  ficam de fora (sem transparência) e EPS/AI/ICNS o Android
  não abre.

## 3.10.1
- Pasta própria do app em Download/VICTOR CRIA (obb não serve:
  expansão de jogo sem acesso do usuário): entrada/fontes e
  entrada/icones para jogar .ttf/.otf/.zip/.svg/.png — pode
  descompactar o ZIP na pasta — e o botão "Ler pasta de
  entrada" na aba Backup instala o compatível, marcando o
  arquivo com prefixo instalado-. Backup com paletas,
  configurações e links salvos continua nessa pasta.

## 3.10.0
- Busca por link na loja: em "+ ícones" e "+ fontes", colar o
  link de um site e tocar em Buscar. Ícones: só os compatíveis
  com as funções do app (coleção Iconify/site conhecido baixa o
  relacionado de cada função; página comum só aceita SVG/PNG
  com nome de função), validados e instalados como pacote.
  Fontes: arquivo direto, página do Google Fonts ou página com
  .ttf/.otf/.zip ligados — baixa e instala pelo app, validado.
- Fonte padronizada: qualquer fonte (sistema, embutida ou
  instalada) é medida contra a original e o tamanho corrigido
  em largura e altura, para trocar de fonte não mudar o layout
  de pastas, botões e cartões.

## 3.9.11
- Mascote aceita WebP animado além de GIF, mesmas regras:
  fundo transparente, 32–1024 px, 2–240 quadros, até 10 MB por
  emoção. Vale no criador (galeria), pacote instalável, arquivo
  solto, download de stickers e backup/restauração. Extensão
  decidida pelo conteúdo; reprodução via AnimatedImageDrawable
  (Android 9+), quadro parado sem crash antes disso.

## 3.9.10
- Conserta a compilação no GitHub, quebrada desde a 3.6.0: os
  textos de licença OFL das fontes embutidas faltavam no
  repositório e o teste parava o build antes do APK. Licenças
  restauradas da origem (google/fonts) e teste do backup
  compilando com o teto de 10 MB da fonte única.

## 3.9.9
- Correção da verificação de ponta a ponta: o teto do GIF de
  mascote no backup também sobe para 10 MB (estava fixo em 3 MB
  na restauração). Sem isso, GIF grande entrava no app mas o
  backup dele seria recusado ao restaurar.

## 3.9.8
- GIF de mascote até 10 MB por emoção (antes 3 MB), na galeria,
  no pacote instalável e no backup. Teto do pacote sobe para
  96 MB para caber as 8 emoções no novo limite.

## 3.9.7
- Favicon pelo site real: link encurtado (pin.it) segue o redirect
  até o domínio final e pega o logo de verdade. Ícone do site
  ocupando o círculo inteiro, sem quadrado pequeno dentro, no
  Perfil, chips, abas e menu.

## 3.9.6
- Padrão único de botões em todo o app: respiro consistente na
  pilha e na fileira, mesma linha para todos, altura mínima e texto
  que quebra em vez de cortar. Botão novo já nasce no padrão.

## 3.9.5
- Baixar vários conjuntos de ícones em sequência não se apaga mais:
  cada instalação usa pasta temporária própria. Sem limite de
  pacotes de ícones nem de exibição; resultado de cada download
  aparece em diálogo, falha nunca calada.

## 3.9.4
- Botão "mais ícones" na loja abrindo janela com todos os pacotes
  baixados, prévia visual de cada um, aplicar, apagar, instalar e
  reordenar com ordem salva e no backup. Instalação aceita também
  ZIP comum de ícones, SVG/PNG soltos e pasta de ícones, mapeados
  por função com validação.

## 3.9.3
- Mascote criado/selecionado aparece na fileira do Perfil com nome
  e animação, na hora. Limite de 4 mascotes seus na fileira
  (embutidos fora da conta); o quinto só entra apagando algum.

## 3.9.2
- Criador de mascotes: tocar numa emoção abre a galeria para
  escolher o GIF transparente dela, com prévia e validação;
  "criar novo mascote" com nome salva no perfil ao lado de XEREKA
  e PATÔNIO, já em uso. Botão "apagar mascotes" depois do
  "+ mascotes" apaga só os criados, com confirmação.

## 3.9.1
- Diálogo de GIFs sem fundo com os botões dos sites visíveis
  (GIPHY, Tenor, Pixabay); trava impede o padrão que escondia a
  lista de opções em qualquer diálogo.

## 3.9.0
- Sites salvos mostram o ícone real do site (favicon) no Perfil,
  abas e menu, com cache offline e letra de reserva; vale para os
  já salvos e os futuros, sem filtro.
- Mascote animado com emoções e escalada de paciência: cada
  lembrete adiado muda a animação e acelera, pausa feita comemora.
  Botão "+ mascotes" com caminho isolado igual fontes/ícones para
  instalar GIFs sem fundo do celular ou buscar online.

## 3.8.3
- Conjuntos artísticos coloridos nos conjuntos prontos: Fluent
  Color e Fluent Emoji (Microsoft, MIT), mapeados por função no
  espírito dos temas Xiaomi, sem material proprietário. Loja de
  temas ganha ícone próprio de pincel no menu, seguindo o estilo e
  o pacote ativos.

## 3.8.2
- Conjunto Solar (CC BY 4.0, com atribuição) nos conjuntos prontos
  de ícones, mapeado por função. Em site de ícones, baixar imagens
  da tela agora reconhece o contexto e oferece baixar o conjunto
  pronto, sem o diálogo confuso de nenhuma imagem.

## 3.8.1
- "+ ícones" sem busca inútil pelo formato do app: a opção virou
  "Abrir sites livres de ícones" (Iconify, Lucide, Tabler,
  Phosphor) direto dentro do app.

## 3.8.0
- Ícones com desenhos realmente variados: 14 estilos na loja
  (preenchido, duplo tom, traço fino/grosso, vazado, vidro, pastel,
  natureza fosca, petróleo, pontilhado e mais), trocáveis à vontade
  independente do tema. Botão "+ ícones" com caminho isolado igual
  ao das fontes: instalar do celular, buscar online e baixar
  conjunto pronto (Lucide, Tabler, Phosphor, Iconify) mapeado por
  função — cada ícone relacionado à sua função, validado antes de
  aplicar e entrando no backup.

## 3.7.1
- Download do Google Fonts instala de verdade: a família vem sem
  extensão no caminho e era ignorada como "não é uma imagem"; agora
  a detecção reconhece o download e fareja o conteúdo, mantendo as
  validações. Downloads de imagem seguem como antes.

## 3.7.0
- Botão "+ fontes" na loja: instalar fonte (.ttf/.otf), tema
  (.vctema/.json) ou pacote (.zip) do celular, com validação antes
  de aplicar e remoção segura; buscar online abre o Google Fonts
  no app e o download instala pelo mesmo fluxo. Instalados entram
  no backup completo.

## 3.6.1
- Zoom do PDF refeito: pinça contínua e responsiva nos dois
  sentidos, sem travar, sem página congelada por cima, sem corte
  seco ao soltar e sem retorno sozinho ao tamanho original.

## 3.6.0
- Lote final de profissionalização: Perfil, Aulas e Cores vivos
  retidos como as grades; Drive com upload/download retomáveis e
  conferência de integridade; backup transacional que recusa arquivo
  inválido sem tocar nos dados; importação com tetos seguros; zoom
  do PDF nítido; pinça da prancheta 1:1; popups de login em pilha;
  diálogos sem salto; quatro fontes livres embutidas na loja
  (Manrope, Lora, JetBrains Mono e Caveat).

## 3.5.1
- Primeira imagem da pasta nunca mais negra: miniatura em carga tem
  entrega garantida a quem espera, sem polling nem desistência.
- Site permanece onde estava ao abrir/fechar imagem ou janela:
  página congelada na posição atrás da camada, sem rolar ao topo e
  voltar.

## 3.5.0
- Arquitetura de telas vivas: Pastas, Imagens, pasta aberta e Livros
  continuam vivos ao sair e voltar só revela a mesma tela, na posição
  exata, sem reconstruir, sem tela vazia, sem piscar e sem atraso.
  Sites não desanexam mais ao trocar de aba. Auditoria estrutural
  completa: animações, visualizador, PDF, prancheta, dados, backup e
  importação reforçados contra perda silenciosa e falhas de caminho.

## 3.4.9
- Retorno exatamente onde a tela parou: a lista nasce invisível,
  assenta no índice e pixel exatos de onde saiu e só aparece já
  posicionada — sem quadro no topo, sem subir/descer até lá, sem
  piscada. Âncora no item clicado como garantia em Pastas, Imagens,
  pasta aberta, Livros e listas roláveis.

## 3.4.8
- Posição de rolagem preservada de verdade ao voltar de pasta,
  imagem, livro ou aba: a posição salva não é mais apagada antes do
  primeiro desenho da grade, em Pastas, Imagens e Livros, com
  captura explícita ao abrir e guarda nas listas roláveis e na loja.

## 3.4.7
- Sem bloco negro abaixo do cabeçalho e com a transparência real
  preservada; listas voltam na mesma posição de rolagem ao sair de
  pasta, imagem ou aba; transições sem piscar, sobrepor telas ou
  tremer.

## 3.4.6
- Correção urgente: o mesmo aperto do botão de retorno chegava por
  mais de um caminho e era tratado duas vezes, fechando o app ao sair
  de pasta. Agora um único voltar por aperto em todas as abas, menus
  e funções, com guardas anti-crash no retorno às listas e
  miniaturas de pastas atuais e futuras.

## 3.4.5
- Correção urgente: o gesto de voltar fechava o app ao sair de pasta
  e de qualquer tela interna. Agora tecla, gesto e predictive back
  seguem o mesmo caminho: voltam uma tela por vez e só pedem
  confirmação na tela principal.

## 3.4.4
- Varredura completa do app: backup passa a levar a loja de temas e
  nunca é sobrescrito por save pendente, exportações gravam tudo antes,
  importações não travam em arquivo ruim, adblock sem bloquear login
  nem domínios parecidos, coleta de imagens não atravessa abas, aulas
  sem cache parcial, lixeira poda a prancheta, visualizador libera
  memória ao fechar e menu/splash sem ações duplicadas ou atrás da
  tela de início.

## 3.4.3
- Correção urgente: o app não abria na 3.4.2 (a pilha de conteúdo do
  cabeçalho sobreposto tentava se adicionar dentro dela mesma).
  Transparência real do cabeçalho preservada.

## 3.4.2
- Cabeçalho com transparência real sobre o conteúdo: ao rolar, textos
  e ícones esmaecem de verdade sob a borda inferior, sem corte duro
  em nenhum tema, estampa ou foto de fundo.

## 3.4.1
- Rolagem rápida do PDF desacelera gradualmente e pousa suave, em
  todos os modos de leitura, atravessando páginas sem parar de vez e
  encostando macio no início/fim do livro.

## 3.4.0
- Menu sem faixa/chip/contorno atrás dos itens: glifo e texto soltos
  sobre o desfoque, com cor adaptada ao fundo real amostrado atrás de
  cada item e contraste de verdade. Cabeçalho some em gradiente até
  invisível na borda inferior, sem corte seco nem cápsula atrás dos
  ícones.

## 3.3.9
- Botões só de ícone sem caixa/borda na cor do tema em volta do glifo,
  em todos os temas, abas, menus e submenus: só o desenho solto,
  maior e adaptativo ao fundo.

## 3.3.8
- PDF sem repetir/sobrepor páginas ao rolar (deslocamento exato da
  faixa, inclusive no início/fim e com páginas de tamanhos diferentes).
  Ícones adaptativos à superfície real atrás deles, sempre visíveis,
  e sem sombra/halo escuro em volta do glifo.

## 3.3.7
- Ícones sem moldura em todo o app, maiores, com o estilo da loja
  aplicado ao glifo em todas as abas e menus. Fundo de tela com imagem
  da galeria e barra contínua de nível de desfoque para qualquer tema
  ou estampa, sem perder imagem/desfoque ao trocar de tema. PDF com
  rolagem livre fluida em todos os modos, sem trava/encaixe de página.
  Capas de pasta com recorte no desenho: estilo aplicado a todas,
  sempre, mesmo rolando e trocando de tema.

## 3.3.6
- Correções das capturas: abas do app também no fim dos diálogos de
  cores e da loja, ícones monocromático/fosco legíveis, capas de pasta
  proporcionais em todos os estilos, saída de menu/diálogo suave,
  desfoque opcional das estampas de fundo, transição escolhida no
  deslize de imagens, rolagem livre contínua no PDF e texto adaptativo
  ao fundo.

## 3.3.5
- Forma pílula removida da loja de temas (quem a usava migra para a
  arredondada) e menu unificado sem fundo sólido, só com o conteúdo
  atrás desfocado.

## 3.3.4
- Correções após varredura: estilo aplicado a todas as pastas ao
  trocar de tema, forma pílula com teto sem oval cortando conteúdo,
  gradiente das capas sem estourar memória ao trocar de tema e
  cabeçalho estável em tela estreita.

## 3.3.3
- Menu unificado no botão de três linhas do canto superior direito:
  funções da tela atual primeiro, linha separadora e as abas do app
  abaixo, acessível de qualquer aba ou tela interna.

## 3.3.2
- Miniaturas coladas sem espaçamento, cantos arredondados recortados
  de verdade e transição em gradiente entre as fotos das capas de
  pasta (panorâmica e colagem), sem corte seco.

## 3.3.1
- Loja de temas expandida: 8 novos temas inspirados nas referências
  do usuário (vidro preto, natureza fosca, mono preto, pastel azul,
  petróleo profundo, paisagem translúcida, mínimo escuro e azul
  geométrico), novos estilos de ícones, fundos procedurais
  mescláveis e relógio grande translúcido opcional na tela de início.

## 3.3.0
- Loja interna de temas: 8 temas prontos com prévia e mescla livre
  de forma dos botões, estilo de ícones, fonte, forma das pastas
  (incl. panorâmica com fotos internas) e transição de telas.
  Padrão continua o visual atual.

## 3.2.2
- Acessibilidade opcional: interruptor no Perfil (vem desligado),
  descrições faladas e alvos de toque ampliados quando ligado.
- Textos revisados, dicas mais legíveis e mais testes automatizados
  (estudo/pausas e lixeira).

## 3.2.1
- Arquitetura: aba Cores, abas Histórico/Perspectiva/Inspiração/
  Ajuda/Lixeira e carregamento de miniaturas em arquivos próprios.
  MainActivity vira o esqueleto de navegação/ciclo de vida.

## 3.2.0
- Arquitetura: importação/download, estudo/pausas do mascote e
  foto de tema em controladores próprios. Sem mudança de
  comportamento.

## 3.1.9
- Correção: botões da barra inferior da prancheta inteiros
  (altura e respiro inferior maiores).
- Arquitetura: aulas e livros/leitor em controladores próprios.

## 3.1.8
- Arquitetura: núcleo da prancheta (tela do quadro, importações,
  opções, listener) em BoardController.java. Sem mudança de
  comportamento.

## 3.1.7
- Arquitetura: núcleo do visualizador (estado, abrir/deslizar/
  fechar, prévias, decode) em ViewerController.java. Sem mudança
  de comportamento.

## 3.1.6
- Arquitetura: núcleo do navegador de sites (abas, popup, clientes
  WebView, coleta de imagens, grade densa) em SocialBrowser.java.
  Sem mudança de comportamento.

## 3.1.5
- Arquitetura: aba Perfil inteira e diálogos de tema em arquivos
  próprios. Sem mudança de comportamento.

## 3.1.4
- Arquitetura: chrome da UI (cabeçalhos, busca, chips, botão
  flutuante, diálogos do tema) e notas da imagem em arquivos
  próprios. Sem mudança de comportamento.

## 3.1.3
- Arquitetura (pastas/imagens): abas, diálogos, seleção/reorganização,
  menu principal e tela da pasta em arquivos próprios. Sem mudança
  de comportamento.

## 3.1.2
- Arquitetura (backup/mídia): seções de backup e Drive, restauração,
  mini player (view + controlador) e diálogo de progresso em
  arquivos próprios. Sem mudança de comportamento.

## 3.1.1
- Correção (causa raiz, pista do usuário): ao terminar a animação
  do deslize, as prévias agora sincronizam com a posição final —
  nada de imagem vizinha visível atrás da atual em repouso.
- Arquitetura: adaptadores das grades e listeners (pinça densa,
  arrastar mini player, ponte de coleta) em arquivos próprios.

## 3.1.0
- Arquitetura (aulas/leitor): conversão de favoritas (LessonConvert),
  cache de páginas (ReaderPageCache), varredura de livros
  (BookScanner) e barra do leitor (ReaderChrome) em arquivos
  próprios. Sem mudança de comportamento.

## 3.0.9
- Correção (causa raiz): prévia do deslize não congela mais atrás
  da imagem — reset/cancelamento do deslize sincronizam as prévias,
  prévia escondida sem camada de hardware e camada do visualizador
  ocupando a tela inteira.
- Arquitetura (prancheta): layout/colocação (BoardLayout) e seletor/
  ajuda/barra (BoardViews) em arquivos próprios.

## 3.0.8
- Correção: prévias da anterior/próxima não vazam mais nos cantos
  do visualizador ao trocar de imagem.
- Arquitetura (perfil): tema (ThemeApplier), mascote (MascotCard),
  peças do perfil (ProfileViews) e foto do tema (ThemePhotoFiles)
  em arquivos próprios.

## 3.0.7
- Arquitetura (visualizador): sequência da grade (ViewerSequence),
  animação de abrir/fechar (ViewerAnimation) e fundo/prévias/deslize
  (ViewerViews) em arquivos próprios. Sem mudança de comportamento.

## 3.0.6
- Correção: fechar a janela do site (imagem aberta) restaura a
  rolagem da página onde estava, em vez de voltar ao topo.
- Adblock cosmético cobre também caixas .ads/#ads.

## 3.0.5
- Arquitetura (área sites): persistência de página/rolagem das abas
  (SocialSessionStore), CSS da grade densa (DenseGridCss) e scripts
  de coleta (SocialCollectScripts) em arquivos próprios. Sem
  mudança de comportamento.

## 3.0.4
- Arquitetura: tela de início (SplashScreen), arquivos (FileUtil),
  matemática (MathUtil), compartilhamento (ShareUtil) e URLs sociais
  (SocialUrlUtil) em arquivos próprios; helpers de cor/formato/URL
  completados. Sem mudança de comportamento.

## 3.0.3
- Segundo plano rigoroso: todas as abas de site pausam (JS/mídia/
  timers), além de mascote, monitoramento de mídia e relógio de
  estudo já parados. Em primeiro plano a tela segue acesa.

## 3.0.2
- Bateria: tela acesa só estudando (prancheta/leitor/imagem/site),
  mascote descansa após alguns ciclos, cache dimensionado pelo aparelho.
- Arquitetura: desfoque extraído para BlurUtil; testes e trava
  anti-regressão rodando no CI antes de compilar.

## 3.0.1
- Bloqueador de anúncios e rastreadores nos sites salvos (rede + visual).

## 3.0.0
- Ícone do app na janela de abertura do Android (sem tela preta).

## 2.9.9
- Tela de início aparece primeiro; o app monta atrás dela.

## 2.9.4 – 2.9.8
- Foto de capa com cantos arredondados.
- Tela de início: foto de perfil quadrada arredondada, nome, versão,
  dia/data/hora e botão Iniciar; fundo com o app desfocado
  acompanhando foto e tema atuais; entrada só pelo botão.

## 2.9.3
- Auditoria de desempenho: salvamento fora da UI, teto de abas de
  site, busca de aulas em paralelo com cache, backup sem
  recomprimir mídia, loops parados fora de uso.

## 2.8.9 – 2.9.2
- Fechamento de imagem sem travada/piscada (visualizador em camada
  sobre a grade viva); foto de perfil já na abertura.

## 2.8.8
- Abertura de imagem com zoom a partir da miniatura e fundo desfocado.

## 2.8.7
- Deslize entre imagens suavizado por quadro.

## 2.8.6
- Abas próprias por site/banco (página, histórico e rolagem por aba),
  rolagem preservada ao fechar imagem/janela, migração de assinatura
  via backup completo.
