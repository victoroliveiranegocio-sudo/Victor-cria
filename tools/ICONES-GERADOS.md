# Ícones gerados por IA em folha -> pacote .vcicones

Caminho provado em 2026-12-26 (folha Neon 1: 20/20 glifos certos,
recorte limpo, `tools/folhas-icones/neon-folha1.vcicones`). É a
alternativa honesta a "copiar do banco de imagens": banco livre
(Lucide/Tabler/Phosphor/Solar/Fluent, já integrados na loja) tem
licença ok, mas o desenho é linha/flat — nenhum entrega squircle
branco-frio com glifo em gradiente nem contorno neon com halo no
estilo das referências; e imagem de banco sem licença livre não
pode entrar. Gerar a folha no estilo (sem copiar ícone nenhum)
resolve desenho e licença ao mesmo tempo.

## Como gerar cada folha

Folha 5x4 (20 ícones), 2400x1920, grade estrita, sem texto,
sem partículas. Prompt-base Neon escuro (fundo preto puro):

> exactly 5 columns and 4 rows = 20 app icons in a strict evenly
> spaced grid on a pure solid black background (#000000), no text,
> no labels, no borders, no grid lines, no particles, no sparkles.
> Each icon is ONLY a glowing neon outline (hollow, no fill, no
> tile, no squircle) in one single vivid color per icon, thin
> uniform neon tube line with soft halo glow of the same color,
> centered in its cell, all icons the same size. Reading order
> left to right, top to bottom: <lista da folha, com cor por ícone>

Prompt-base Suave claro (fundo magenta puro p/ recorte, porque o
squircle branco-frio some em fundo branco):

> exactly 5 columns and 4 rows = 20 app icons in a strict evenly
> spaced grid on a pure solid magenta background (#FF00FF), no
> text, no labels, no particles, no sparkles. Each icon is a
> soft cold-white rounded squircle tile with a soft drop shadow
> and a bold filled glyph in a vivid analogous-color gradient
> centered inside it, all tiles the same size. Reading order
> left to right, top to bottom: <lista da folha>

## Recortar e empacotar

```
python3 tools/folha-para-vcicones.py folha.webp --cols 5 --rows 4 \
  --keys imagem,pasta,... --modo neon \
  --nome "Neon escuro gerado" --saida neon-folhaN.vcicones
```

O script apara pelo alfa, encaixa em 192x192 e confere a mesma
regra do app (`glyphPixelsOk`); reprovado fica fora e é listado.
**Conferir a folha visualmente antes de recortar**: o modelo pode
trocar/duplicar um glifo (na folha 1 não trocou nenhum) e recorte
nenhum corrige glifo errado — folha com erro se regenera ou se
corrige só a célula errada.

## Folhas que faltam (76 funções por estilo)

Ordem das chaves (whitelist do IconPack), 20 por folha:

1. imagem,pasta,prancheta,livro,play,paleta,perfil,ideia,ajuda,
   link,salvar,nuvem,baixar,enviar,lixeira,buscar,camera,musica,
   relogio,escudo — **Neon pronta**; Suave pendente
2. olho,menu,fechar,mais,confirmar,estrela,globo,pin,frasco,
   roda_cores,lapis,grade,sair,atualizar,aviso,brilho,alvo,roupa,
   pata,predio
3. caixa,celular,ajustes,grafico,camadas,coracao,cadeado,
   engrenagem,voltar,cima,baixo,compartilhar,sapo,pato,adulto,
   rosto,corpo,mao,osso,mulher
4. homem,calendario,parar,pontos,expandir,nota,abrir,ordenar,
   pausar,anime,anterior,proximo,chevron,tema,rodar_paisagem,
   inicio (16; grade 4x4)

Total: 3 folhas Neon + 4 folhas Suave. Depois: juntar as folhas
de cada estilo num `.vcicones` só (76 ícones) e ou entregar como
pacote instalável, ou embutir como conjunto pré-instalado igual
ao cartoon (asset .b64 + install em InstalledIconPacks).

## Limites honestos

- Não é cópia pixel a pixel da referência nem de banco: é desenho
  novo no mesmo estilo. Consistência entre folhas (peso do traço,
  intensidade do halo, paleta) precisa de conferência folha a
  folha; divergiu, regenera.
- Suave claro ainda não foi provado: o recorte por magenta pode
  deixar franja rosa na borda do squircle e glifo rosa/roxo pode
  perder alfa. Testar a folha 1 do Suave antes de gerar as outras.
- Funções abstratas (sapo, pato, adulto, anime, roda_cores) são
  as mais prováveis de sair erradas/genéricas; conferir uma a uma.
- Pacote gerado é PNG: não troca de cor com o modo sozinho. Para
  o embutido trocar Suave/Neon pelo modo, os dois pacotes precisam
  virar conjuntos pré-instalados e a escolha por modo apontar
  para eles (hoje o embutido é o desenho Canvas corrigido).
