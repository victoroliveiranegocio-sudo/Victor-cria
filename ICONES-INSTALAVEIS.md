# Pacotes de ícones instaláveis ("+ ícones" na loja)

Botão **+ ícones** na dimensão *Estilo de ícones* da Loja de temas,
caminho isolado igual ao das fontes ("+ fontes"):

- **Instalar do celular**: pacote `.vcicones` (ou `.zip` com
  `icones.json`). Validação completa antes de instalar (manifesto
  estrito, whitelist de glifos e arquivos, assinatura PNG, dimensão,
  abertura pelo Android, fundo transparente sem moldura, tetos):
  arquivo inválido/corrompido/grande demais é recusado sem tocar
  aparência nem dados. Instalar **não aplica** — toque no pacote na
  loja para usar.
- **Baixar conjunto pronto**: caminhos já instalados no app para os
  conjuntos livres **Lucide** (ISC), **Tabler** (MIT), **Phosphor**
  (MIT), **Iconify/Material** (Apache 2.0), **Solar** (CC BY 4.0,
  atribuição: Solar Icon Set por 480 Design — registrada no app, na
  descrição do pacote instalado e aqui) e os **artísticos/coloridos**
  **Fluent Color** e **Fluent Emoji Flat** (MIT, Microsoft —
  ilustrados no espírito dos temas Xiaomi, sem copiar ícone
  proprietário; gradiente local do SVG é pintado pelo rasterizador)
  — nada proprietário. Outros
  conjuntos populares do Iconify foram avaliados; só entram os de
  licença livre compatível e mapeáveis por função sem desenho sem
  relação. Um
  toque baixa, para cada função do app, só o ícone **relacionado** do
  catálogo de funções (abaixo), valida, rasteriza e instala como
  pacote. Nada manual.
- **Buscar por função nos sites livres**: catálogo com cada
  ícone/função do app identificado (nome, id, semântica e termos de
  busca pt/en). Tocar numa função abre o site escolhido já no ícone
  relacionado daquela função (ou na busca filtrada pelo termo dela).
- **Abrir sites livres de ícones**: abre diretamente Iconify,
  Lucide, Tabler, Phosphor, Solar ou Fluent (nunca busca genérica pelo formato do
  app, que só existe aqui dentro). Baixar um `.vcicones` — ou um `.zip` com
  `icones.json` dentro — cai no mesmo fluxo validado de instalação,
  sem recarregar a página (ela fica congelada onde parou) e sem mexer
  no download de imagens nem na grade de imagens do site.

## Catálogo de funções (nada de ícone nada a ver)

Cada função tem id/semântica/termos e o ícone relacionado em cada
conjunto (`IconCatalog.java`, nomes conferidos na API do Iconify).
Ex.: **fechar é X em todos os conjuntos — exclamação é só do aviso**.
Função sem equivalente relacionado num conjunto (ex.: sapo) não baixa
desenho inventado: fica o desenho atual naquela função. O pacote só
aplica cobrindo as funções que traz; nas faltantes, desenho atual —
a loja mostra a cobertura ("Cobre X de 75 funções"). Cobertura atual:
Lucide 68, Tabler 73, Phosphor 70, Iconify/Material 72, Solar 69,
Fluent Color 40 e Fluent Emoji 68 de 75 (a loja de temas tem ícone de
aparência/pincel em todos os conjuntos e no menu; rodar/paisagem usa
celular com setas no desenho do app).

**Dimensão independente e mesclável:** o pacote em uso combina com
qualquer tema aplicado (pronto ou instalado). Trocar de tema não
troca os ícones; trocar os ícones não desmonta o tema. Glifo que o
pacote não traz continua o desenhado do app — um só estilo embutido
pré-instalado, bem desenhado por função (os estilos padrão repetidos
foram retirados). Para voltar aos desenhados: chip **VICTOR CRIA
(desenho próprio)** na mesma dimensão. Pacotes baixados/instalados
de sites de ícones não são tocados por essa mudança.

Use só material de licença livre. Pacote nunca carrega código, SVG,
script nem imagem externa — só PNGs de glifo.

## Formato do pacote (.vcicones = ZIP)

ZIP chapado (sem subpastas) com `icones.json` + um PNG por glifo:

```json
{"formato":"victor-cria-icones","versao":1,"nome":"Meus ícones",
 "descricao":"...","icones":{"imagem":"imagem.png","pasta":"pasta.png",
 "menu":"menu.png","buscar":"buscar.png"}}
```

Regras (qualquer desvio recusa o pacote inteiro):

- Só as chaves de glifo da whitelist abaixo; o mesmo PNG pode servir
  a mais de um glifo. Arquivo no ZIP fora do manifesto, referência
  faltando, duplicado, subpasta ou `..` = recusado.
- PNG de verdade (assinatura conferida), quadrado, de 48 a 512 px
  (192 px recomendado), até 256 KB por ícone, 6 MB de ícones no
  total, 8 MB de pacote. Sem limite de quantidade de pacotes
  instalados/exibidos — só tetos de segurança por arquivo.
- **Fundo transparente, glifo solto, sem moldura/caixinha/tile atrás**
  do desenho (imagem opaca ou retângulo opaco atrás é recusado).
- A legibilidade se adapta ao fundo real onde o ícone está (aba,
  menu, submenu, diálogo): se a cor do glifo sumiria naquela
  superfície, ele é tingido pela forma até contrastar.

## Chaves de glifo (whitelist)

`imagem, pasta, prancheta, livro, play, paleta, perfil, ideia, ajuda,
link, salvar, nuvem, baixar, enviar, lixeira, buscar, camera, musica,
relogio, escudo, olho, menu, fechar, mais, confirmar, estrela, globo,
pin, frasco, roda_cores, lapis, grade, sair, atualizar, aviso, brilho,
alvo, roupa, pata, predio, caixa, celular, ajustes, grafico, camadas,
coracao, cadeado, engrenagem, voltar, cima, baixo, compartilhar, sapo,
pato, adulto, rosto, corpo, mao, osso, mulher, homem, calendario,
parar, pontos, expandir, nota, abrir, ordenar, pausar, anime, anterior,
proximo, chevron, tema, rodar_paisagem`

(A bolinha de cor dos temas não é substituível: ela carrega a cor do
tema que representa.)

## Onde fica / backup / remover

Instalados vivem em `installed-icons/` (registro + PNGs), aparecem na
dimensão *Estilo de ícones* com prévia e botão **Remover** (remover o
pacote em uso volta aos ícones desenhados, com o tema intacto) e
entram no backup completo (pasta `icons/` do ZIP), voltando na
restauração.

Exemplo pronto para testar: `exemplos/icones-exemplo.vcicones`
(glifos simples desenhados para este formato, uso livre).

Em site de ícones, "Baixar imagens desta tela" não confunde mais:
o app reconhece o contexto e oferece baixar o conjunto pronto
mapeado por função (com opção de baixar imagens mesmo assim), sem
tocar página nem posição.


## Outros formatos

Além do `.vcicones`, a loja aceita ZIP comum de ícones, SVG/PNG soltos e pasta de ícones: o nome do arquivo é mapeado para a função do app (ex.: `pasta.png`, `folder.svg`, `close.svg` vira fechar). O que não casa com função nenhuma fica de fora ou é recusado com motivo.

Na busca online (conjunto pronto, coleção ou link colado de site de ícones), PNG de fundo transparente tem prioridade na mesma função, depois SVG/WebP/ICO. Todo ícone instalado é guardado como PNG de fundo transparente no tamanho padrão de 192×192, desenho encaixado sem esticar e centrado — o tamanho padrão exibido no app não muda. PNG com fundo opaco ou moldura/caixinha atrás do glifo é recusado na validação.


## Conjuntos artísticos predefinidos

Em "+ ícones" há conjuntos artísticos predefinidos inspirados no estilo associado a Samsung (silhueta cheia redonda e cor viva), Xiaomi (vidro quente em gradiente com reflexo), Apple (traço fino neutro, quase só contorno), RedMagic (angular cortado, neon vermelho/laranja), cartão vibrante (motivo solto na cor vibrante com brilhos), neon macinho (motivo solto na cor neon com sombra macia), vidro colorido (motivo rico e grande em faixas translúcidas de cores análogas que se mesclam onde se cruzam, com vazados de cor e brilho suave) e brilho vibrante (motivo rico e grande em gradiente vibrante de três cores análogas, com brilho colorido embaixo e luz macia por cima). Nenhum deles desenha caixa, cartão ou squircle em volta do ícone; o fundo continua transparente. É só inspiração de linguagem visual: cada conjunto tem desenho próprio por função — forma, preenchimento, cor e caráter distintos, não o mesmo glifo com filtro — sem ícone, logo, marca ou material proprietário de nenhuma delas. Reinstalar um conjunto substitui o pacote antigo dele; pacotes de sites de ícones ficam intactos. Um toque gera localmente (sem download) o pacote casado com todas as funções do app, como PNG de fundo transparente no tamanho padrão de 192×192, sem moldura atrás do glifo; aplicar continua sendo o toque no pacote na loja, combinando com qualquer tema.

## Conjuntos cartoon padrão do app

Em "+ ícones", junto aos conjuntos artísticos, há os conjuntos
**cartoon padrão do app** nas paletas Sky Gradients escolhidas
pelo usuário: **15 ultravioleta, 04 rosa incandescente, 03 coral
ameixa e 10 sol laranja**. Desenho próprio por função (símbolo
cartoon redesenhado em vidro fosco branco sobre squircle em
gradiente vivo, sem símbolos por fora do desenho principal,
desenho expandido e vazamento de luz nos tons do gradiente no
fundo transparente), cobrindo todas as funções do catálogo
(76, incluindo a casinha de início), em PNG 192×192 — o
controle de aumento de tamanho dos ícones vale sobre eles como
sobre os demais. Os pacotes viajam embutidos no app
(`assets/icones-cartoon/*.b64`, o `.vcicones` em base64) e um
toque instala localmente, sem download; aplicar continua sendo
o toque no pacote na loja, combinando com qualquer tema.
Reinstalar substitui o pacote antigo do mesmo conjunto.

É a única exceção à regra do glifo solto: no conjunto embutido,
o conjunto inteiro (squircle + brilho) é o ícone, validado pela
regra própria do embutido (cantos transparentes, fundo
transparente de verdade). Pacote externo continua recusado com
moldura/caixinha atrás do glifo.
