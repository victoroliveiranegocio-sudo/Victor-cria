# Ícones gerados por IA em folha -> pacote .vcicones

Caminho provado em 2026-12-26. É a alternativa honesta a
"copiar do banco de imagens": banco livre (Lucide/Tabler/
Phosphor/Solar/Fluent, já integrados na loja) tem licença ok,
mas o desenho é linha/flat — nenhum entrega squircle
branco-frio com glifo em gradiente nem contorno neon com halo
no estilo das referências; e imagem de banco sem licença livre
não pode entrar. Gerar a folha no estilo (sem copiar ícone
nenhum) resolve desenho e licença ao mesmo tempo.

## Estado (3.49.8)

Folhas completas e validadas visualmente, 4 por estilo,
76 funções cada (20+20+20+16), sem chave duplicada nem
faltante, PNG transparente 192x192 passando na regra do app
(`glyphPixelsOk`, cantos transparentes):

- `tools/folhas-icones/{neon,suave}-folha1..4.webp` — folhas
  geradas (fonte, só local; não vão no push).
- `tools/folhas-icones/{neon,suave}-folha1..4.vcicones` —
  recortes por folha (só local; não vão no push).
- `tools/folhas-icones/suave-claro-gerado.vcicones` (1,84 MB)
  e `tools/folhas-icones/neon-escuro-gerado.vcicones`
  (2,74 MB) — pacote único juntado de cada estilo, manifesto
  "Suave claro gerado" / "Neon escuro gerado", PNGs
  re-gravados com otimização lossless (pixel idêntico ao
  recorte validado).
- `app/src/main/assets/icones-gerados/suave-claro-gerado.b64`
  (2,49 MB) e `neon-escuro-gerado.b64` (3,70 MB) — os mesmos
  pacotes em base64, embutidos no APK igual aos cartoon.

## Como vale no app

Pré-instalado por modo (`GeneratedIconSets` +
`InstalledIconPacks.generatedBitmapLocked`), sem entrar no
registro de pacotes do usuário nem no backup (já viaja no
APK; restaurar backup não duplica nem ressuscita versão
velha):

- Modo claro (branco frio) -> **Suave claro gerado**.
- Modo escuro (Estilo A) e preto AMOLED -> **Neon escuro
  gerado**. Troca automática com o modo, sem reiniciar.
- Tema do Victor e tema de imagem: manda o fundo real da
  paleta ativa (claro -> Suave, escuro -> Neon), nunca o
  estilo do fundo oposto.
- **Pacote instalado e aplicado pelo usuário continua
  mandando** em qualquer modo, inclusive cartoon/artístico
  aplicado. Sem pacote aplicado — ou no glifo que o pacote
  aplicado não traz — vale o gerado do modo. Cartoon
  instalado sem escolha não é mais o padrão (era o padrão
  até a 3.49.7).
- Cores do gerado são preservadas (`preserveColors`): o
  resgate de legibilidade do pacote do usuário escureceria o
  squircle branco frio no fundo claro e lavaria o halo neon.
- Asset ilegível/incompleto (manifesto, 76 funções, tetos e
  pixels conferidos na leitura) cai para o desenho Suave/
  Neon em Canvas (`AppIcons.drawBuiltIn`), nunca ícone
  invisível. Um conjunto por vez fica na memória; pressão de
  memória solta os PNGs e relê ao usar.
- Na Loja, o pré-instalado é o chip "VICTOR CRIA (Suave/Neon
  gerado)"; tocar nele limpa o pacote aplicado e volta ao
  gerado do modo.

## Como gerar cada folha (para refazer/ampliar)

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
squircle branco-frio some em fundo branco; glifo sem rosa/
magenta/roxo, senão o chroma-key come o desenho):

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
trocar/duplicar um glifo e recorte nenhum corrige glifo errado —
folha com erro se regenera ou se corrige só a célula errada.

Ordem das chaves (whitelist do IconPack), 20 por folha:

1. imagem,pasta,prancheta,livro,play,paleta,perfil,ideia,ajuda,
   link,salvar,nuvem,baixar,enviar,lixeira,buscar,camera,musica,
   relogio,escudo
2. olho,menu,fechar,mais,confirmar,estrela,globo,pin,frasco,
   roda_cores,lapis,grade,sair,atualizar,aviso,brilho,alvo,roupa,
   pata,predio
3. caixa,celular,ajustes,grafico,camadas,coracao,cadeado,
   engrenagem,voltar,cima,baixo,compartilhar,sapo,pato,adulto,
   rosto,corpo,mao,osso,mulher
4. homem,calendario,parar,pontos,expandir,nota,abrir,ordenar,
   pausar,anime,anterior,proximo,chevron,tema,rodar_paisagem,
   inicio (16; grade 4x4)

Depois de recortar as 4 folhas de um estilo: juntar num
`.vcicones` só (76 ícones, manifesto com o nome do conjunto),
conferir 76 chaves únicas = catálogo, e gravar o mesmo arquivo
em base64 (76 colunas) em `app/src/main/assets/icones-gerados/`.
Arte nova sobe `GeneratedIconSets.VERSION`.

## Limites honestos

- Não é cópia pixel a pixel da referência nem de banco: é desenho
  novo no mesmo estilo. Consistência entre folhas (peso do traço,
  intensidade do halo, paleta) foi conferida folha a folha nas
  folhas atuais; folha nova precisa da mesma conferência.
- Tamanho: os dois conjuntos somam 4,58 MB de pacote
  (6,19 MB em base64 no repositório; no APK o base64 comprime
  e o acréscimo fica perto do tamanho do pacote). Quantizar os
  PNGs cortaria ~85% disso, mas é perda visual (banding no
  gradiente/halo) e não foi feito sem conferência visual.
- A primeira leitura do conjunto do modo acontece no primeiro
  ícone desenhado (asset + base64 + zip, uma vez por conjunto);
  depois vale o cache de bitmaps. Não medido no aparelho.
