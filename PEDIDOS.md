# VICTOR CRIA — Pedidos por página

Planilha compartilhada dos dois canais (JARVIS no app do Muse e Muse
do WhatsApp): e ESTE arquivo, no repositorio, que vale para os dois.
A planilha "VICTOR CRIA — Páginas" do app do Muse e so a tela de
preenchimento de um dos lados; o que esta aqui e o que os dois leem.
Ultima sincronizacao: 2026-12-27, base 1.89/90.

## Como funciona (fluxo "pode fazer")

1. O usuario alimenta desejos, erros e falhas por pagina em QUALQUER
   um dos dois assistentes, e os dois escrevem no mesmo lugar:
   - no app do Muse (JARVIS): preenche a planilha "VICTOR CRIA —
     Páginas", com imagens de referencia, e o JARVIS espelha aqui e
     faz push;
   - no WhatsApp: diz "anota no PEDIDOS: pagina X, quero isso" (com
     imagem de referencia se quiser) e o Muse do WhatsApp escreve
     direto neste arquivo, na pagina certa, como `pendente`, e faz
     push em lote unico.
   Quem anota NAO executa nada ainda: pedido anotado so entra na
   proxima atualizacao quando ele disser **"pode fazer"**. Antes de
   anotar ou executar, sincronizar com o repositorio para nao apagar
   pedido que o outro canal acabou de registrar.
2. Ao dizer "pode fazer" para qualquer um dos dois canais, quem recebeu:
   - sincroniza com este repositorio e confere a versao instalada;
   - le este arquivo e executa TODOS os pedidos com status `pendente`
     e texto preenchido, em lote unico conferido (trava
     `tools/verificar.sh` verde antes de compilar);
   - compila e assina com a mesma chave (APK instala por cima, sem
     perder dados) e entrega o APK;
   - marca cada pagina executada como `feito` aqui, com a versao em que
     entrou, e faz push em lote unico (sem `.github/workflows`).
3. Pedido novo entra como `pendente` com o texto dele, venha de qual
   canal vier. Pagina sem texto nao e pedido. Ao executar, limpar o
   texto executado e deixar a pagina pronta para a proxima rodada.
4. Imagens de referencia: as da planilha ficam citadas pelo nome em
   cada pagina; as mandadas no WhatsApp, quem recebeu cita o nome/
   descreve a referencia aqui. Quem nao tiver acesso a imagem pede ao
   usuario ou ao outro canal antes de executar no escuro.
5. Nunca entregar versao menor ou igual a instalada. Nada vale como
   confirmado antes do teste dele no aparelho.

## Paginas

### App inteiro — feito (1.89)
Vale para todas as paginas: navegacao e retorno, botao + flutuante,
fade entre telas, tela toda no POCO M6 Pro, segurar imagem abre opcoes.
Pedido executado na 1.70: animacoes sincronizadas sem atrasos/falhas,
opcoes de transicao em Temas sincronizadas com velocidades; claro pela
imagem 1, escuro pela imagem 3, icones pela imagem 2, cor do botao
conforme tema/fundo, sombra difusa 50% sob botoes; arquivos internos
pelo ZArchiver e gestor nativo so no backup.
Referencias na planilha: 1000070248.jpg, 1000070119.jpg, 1000070303.jpg.
Pedido executado na 1.80 ("pode fazer" 2026-12-27, WhatsApp, com
imagem de referencia): janelas flutuantes no formato/proporcao da
referencia conforme a tela do POCO M6 Pro 4G — retangulo grande
centralizado, cantos bem arredondados, 88% da largura; fundo dentro
da janela desfocado (regulador 1.75, sombra 50%) e atras/fora
nitido, sem veu na tela inteira; funcoes extras que nao cabem
rolam dentro da janela (mira 64% da altura) ate a ultima, sem
crescer/empurrar a tela; confirmacao/progresso/campo abracam o
conteudo. Resto do app intacto.
Correcao executada na 1.81 (relato dele 2026-12-27: "em nenhuma
janela de nenhuma pagina houve a modificacao" + "em todas as
janelas flutuantes de todo o app, cuide para gerar as
atualizacoes serem totais"): causa - a 1.80 encolheu a largura
(94%->88%), manteve a altura das opcoes comuns e nao mexeu no
blur visivel (veu 60%/80% sobre captura borrada ate virar cor
chapada + vidro opaco atras do decor). Agora, no caminho unico
de TODAS as janelas de todas as paginas: veu leve (35%/50%),
captura 1/4, fundo da janela transparente - desfoque do
regulador (padrao 70%) visivel dentro, atras/fora nitido, 88%
largura, canto 36dp, rolagem interna se nao couber. Regra
permanente na trava/LEIA-ME/ARQUITETURA: atualizacao de janela
e TOTAL ou nao e.
Pedido executado na 1.85 ("pode fazer" 2026-12-27, WhatsApp,
print de Pranchetas > Adicionar estudo): desfoque REAL nas
janelas flutuantes, TOTAL em todo o app. Admitido: ate a 1.84
era simulado (captura reduzida 1/4 esmagada + box blur opaca;
formas dentro nao batiam com as de fora, manchas falsas) e o
blur do sistema nunca aparecia (janela sem tema translucido +
captura opaca por cima). Agora caminho principal e o blur real
do sistema so dentro da janela (setBackgroundBlurRadius,
Android 12+, janela translucida/flutuante, veu leve 35%/50%),
fora nitido sem dim/veu na tela; regulador 0-100% padrao 70%
manda no raio (0% fundo real nitido atras do veu, 100%
maximo), sombra 50% mantida. Captura so como reserva alinhada
a area exata da janela onde o sistema nao borra entre janelas
(API<31/isCrossWindowBlurEnabled falso). Trava reprova captura
falsa como caminho principal e janela fora do caminho unico.
Correcao executada na 1.86 (relato/print dele 2026-12-27
18:42: esporas pontudas claras nos 4 cantos da janela, com
o desfoque real funcionando; "sem prejudicar o
funcionamento do app seja nos codigos ou no proprio app e
suas ferramentas"): causa provada - a regiao do blur do
sistema imita o OUTLINE do fundo da janela e o getOutline
padrao do Drawable e quadrado; veu/reserva desenhavam
arredondado sem declarar outline, blur vazava fora dos
cantos. Agora TODAS as camadas de TODAS as janelas
recortadas pelo mesmo canto 36dp (outline arredondado do
veu/reserva/vidro, desenho recortado, decor clipToOutline
p/ conteudo/rolagem, sombra do outline). Preservados:
desfoque real, regulador 0-100% padrao 70%, atras nitido,
rolagem interna, funcoes/ferramentas, fluidez,
dados/backup. Trava reprova camada quadrada fora do
outline e janela fora do caminho unico.
Lote profissional enxuto executado na 1.89 (aprovado
2026-12-27 22:01, WhatsApp; excluidos por ele: aparelho
diferente do POCO, acessibilidade, loja): backup testado
ponta a ponta com dados completos em copia limpa (69
conferencias item a item) e divergencias corrigidas
(nome-base duplicado derrubava a exportacao total,
lixeira nao voltava, pasta/prancheta vazia intencional
sumia, tempo de estudo/orientacao/selecao da prancheta,
adblock por site, pagina do PDF e outras chaves fora;
reimportar duplicava imagens); biblioteca grande medida
com 1000 imagens (grade virtual 14-21 vistas, miniatura
dimensionada a celula, proporcoes em cache persistido
com pre-aquecimento fora da UI, dedupe O(n)); erro em
linguagem simples na proxima abertura com enviar/copiar,
sem notificacao/fundo/envio automatico; Ajuda cobrindo
cada pagina atual e pagina Sobre com versao e registro
de mudancas por versao. Backup antigo restaura.

### Inicio — feito (1.82)
Tela inicial: capa, foto de perfil, nome e foco, atalhos para as paginas.
Correcao aplicada na 1.82 (atualizacao TOTAL do pedido do
Perfil): capa, imagem inferior e foto de perfil em alta
resolucao pelo caminho hi-res (2560/768px), sem o teto de
miniatura de 384px do POCO nem cache recomprimido que
lavavam as tres. Layout/ondas/gradiente intactos.

### Pastas — pendente
Grade das pastas com mosaico das miniaturas contidas; + com Nova pasta
e Importar imagens.
Pedido: (vazio)

### Pasta aberta — pendente
Imagens da pasta em grade; importar imagens da galeria.
Pedido: (vazio)

### Visualizador de imagem — pendente
Imagem em tela cheia: zoom, arrastar, deslizar entre imagens, Opcoes
da imagem no +.
Pedido: (vazio)

### Pranchetas — feito (1.84)
Lista das pranchetas; + com Nova prancheta e Importar imagens. Le
pranchetas do VICTOR CRIA.
Pedido executado na 1.84 ("pode fazer" 2026-12-27, WhatsApp,
print do Victor Cria): Estudando agora saiu do Perfil/ESTUDO e
veio p/ esta pagina, ACIMA das miniaturas. Ate 6 estudos como
no print MAS sem molduras e sem tiles: so nome (preto claro/
branco escuro) e cor da prioridade (vermelho alta, amarelo
media, verde baixa), contadores, Ordenar por prioridade,
setas p/ organizar a ordem, toque edita/exclui, Adicionar.
Mesma chave studying: atuais/backup antigo migram sem perda
p/ o lugar novo; mais de 6 preservados, limite so p/ novos.

### Prancheta aberta — pendente
Canvas da prancheta: mover e redimensionar imagens, conexoes, camera
com zoom e deslocamento.
Pedido: (vazio)

### Sites salvos — feito (1.70, reforcado 1.72)
Pedido executado: organizacao mostrando o conteudo do site como
miniatura em vez de so a logo, estilo Pinterest, nome no canto inferior
esquerdo dentro da miniatura da pagina atual onde ele estava, mantendo
sincronismo de entrada/retorno/rolagem.
Referencia na planilha: 1000070516.jpg.

### Site aberto — pendente
Navegador dentro do app: Funcoes do site no + (ler imagens da tela,
parar/play, baixar em lote, retornar ao app sem perder o caminho).
Pedido: (vazio)

### Cores — feito (1.88)
Pedido executado na 1.70: misturas mostrando a ordem das cores usadas
para obter as resultantes.
Referencia na planilha: 1000070513.jpg.
Pedido executado na 1.78 ("pode fazer" 2026-12-27, WhatsApp, com foto
do atual e foto de referencia): mesclas da combinacao como cartoes de
receita em 2 colunas — cor resultante arredondada, hex, nome da
receita (Todas partes iguais / Primeira dobrada / Ultima dobrada /
Primeira + ultima / pares), pontinhos das cores na ordem e formula
escrita com hex e pesos; resultado calculado exatamente da formula.
Resto da pagina Cores e do app intacto.
Pedido executado na 1.79 (2026-12-27, WhatsApp, condicional dele:
se a coleta deixasse cores de fora, corrigir): deixava — teto de
8 cores na extracao. Agora ate 14 espacos de coleta (+6),
preenchidos so por cores realmente detectadas quando disponiveis
(sem duplicar/quase igual p/ encher), e cartoes de mistura da
paleta da imagem no mesmo visual das mesclas da roda (resultado,
hex, receita, pontinhos numerados na ordem, formula com pesos),
p/ entender a composicao/harmonia e se inspirar. Estrutura,
paginas e caminhos intactos; paletas/backup antigos restauram.
Pedido executado na 1.87 ("pode fazer" 2026-12-27 21:30,
WhatsApp, print da paleta com 14 cores numeradas e hex,
grade 4 colunas): mais 6 espacos na paleta da imagem, de 14
p/ ate 20 cores unicas quando a imagem tiver cores distintas
disponiveis; espaco so preenchido com cor realmente
detectada, sem duplicar/quase igual p/ encher, imagem pobre
devolve menos; ordem/criterio atuais coerentes e primeiras
cores estaveis. Cartoes de mistura, Salvar em Paletas do
usuario, toque copia hex/usa na roda funcionando com 20;
paletas antigas e backup antigo intactos, backup novo
guarda. Isolado na coleta/paleta da imagem, resto intacto.
Pedido executado na 1.88 (lote aprovado 2026-12-27 21:45,
WhatsApp, uma versao so): (A) mesclas da roda 8 opcoes nas
harmonias de 3 cores (Analogas/Triade: + Segunda dobrada
1+2x2+3 e Extremas dobradas 2x1+2+2x3) e de 4 cores
(Tetradica/Quadrada/Monocromatica: + Par 2+3 e Meio dobrado
1+2x2+2x3+4); Complementar 7 proporcoes equilibradas (1:1,
2:1, 1:2, 3:1, 1:3, 3:2, 2:3) com nome claro; formula,
pontinhos numerados na ordem, hex verdadeiros, conta exata
da formula, atualizacao ao girar a roda no mesmo quadro,
grade 2 colunas. (B) Paleta da imagem com ate 20 cartoes de
mistura das cores coletadas quando disponiveis, iguais aos
cards da roda (resultado, hex, receita, pontinhos numerados
na ordem, formula com pesos, conta verdadeira), sem duplicar
receita/conta, receitas coerentes (principais iguais,
primeira/ultima dobrada, pares vizinhos relevantes,
proporcoes etc.); paleta menor gera menos, sem inventar.
(C) Pagina NOVA e independente p/ coleta a partir de foto,
com espaco de tela p/ analisar a imagem, ate 20 cores e ate
20 cards; entrada de Cores ("Extrair paleta de imagem")
leva a pagina nova, pagina Cores sem espremer a paleta;
voltar retorna onde estava, rolagem/estado sensatos,
navegacao/retorno preservados. (D) Salvar paletas a partir
de imagem exatamente como estava; imagem gerada salva nas
pastas do app permanece igual; paletas antigas/backup
antigo intactos, backup novo guarda. (E) Imagem das pastas
gerando paleta: segurar na imagem dentro da pasta -> opcao
gerar paleta -> abre a pagina nova com cores+cards daquela
imagem, sem alterar imagem/pasta; total onde o gesto de
segurar imagem aparece, sem remover opcoes existentes.

### Livros — feito (1.70)
Pedido executado: miniaturas com organizacoes 2x2, 3x3, 4x4, 6x6,
lista e Pinterest.
Referencia na planilha: 1000070514.jpg.

### Temas — feito (1.83)
Pedido executado: paletas geradas na pagina de Cores aplicaveis como
paleta do app de forma inteligente; loja de temas organizada por
configuracoes dedicadas a cada pagina.
Referencia na planilha: 1000070471.jpg.
Correcao aplicada na 1.82 (TOTAL): previas da imagem
inferior, do gradiente dela (incl. usando a capa) e da foto
de perfil em alta resolucao, mesmo pedido/cache da Inicial
e do Perfil.
Pedido executado na 1.83 ("pode fazer" 2026-12-27, WhatsApp,
duas imagens de referencia): identidade visual do tema claro
baseada na primeira imagem (branco com rosa e azul pastel,
textos pretos) e do escuro na segunda (roxo profundo sobre
preto, textos brancos), color grading geral baseado na imagem
que esta de fundo valendo p/ todo o app sem excecao (telas,
menus, botoes, janelas, cartoes, destaques); imagens embutidas
como fundo predominante de cada tema; foto de fundo propria
continua predominando e mandando no grading como antes, sem
se perder ao trocar de tema.

### Backup — feito (1.89)
Exportar total/parcial, importar backup do VICTOR CRIA e do VICTOR CRIA,
enviar para o Drive, importar pasta.
Pedido executado na 1.89 (lote profissional): backup total
testado ponta a ponta em copia limpa, item a item, com as
divergencias corrigidas (ver App inteiro). Backup antigo
continua restaurando e importar de novo nao duplica.
Pedido: (vazio)

### Perfil — feito (1.84)
Pedido executado: escolher em Temas como a foto de perfil aparece
(formato, tamanho), sombra difusa 50% nas cores do fundo na inicial,
borda nenhuma ou cor da roda com espessura, na inicial e no perfil.
Pedido executado na 1.82 ("pode fazer" 2026-12-27, WhatsApp,
print com linha magenta entre "Estudando agora" e "Tempo de
estudo", ~62% da altura): capa descendo atras de foto
redonda/nome/foco/CONTA/ESTUDO ate o fim de "Estudando
agora", chegando nesse limite com transparencia real
gradiente (alfa 0 exato, mascara DST_IN, sem veu de cor por
cima nem corte seco), rolando junto com o conteudo, itens e
toques intactos e legiveis na frente. Qualidade real da
capa e da imagem inferior sem teto de miniatura nem
recompressao (causa: pedidos de 1200-1600px cortados p/
384px no POCO + cache JPEG 82/RGB_565), aplicado TOTAL:
Perfil, Inicial e previas em Temas (ver Inicio/Temas).

Pedido executado na 1.84: Estudando agora removido do Perfil
em todos os caminhos (tile de ESTUDO, janela e bloco das
Estatisticas; Ajuda atualizada) e movido p/ Pranchetas (ver
Pranchetas). Capa mantem ~62% medido no fim de Tempo de
estudo; resto do Perfil intacto.
