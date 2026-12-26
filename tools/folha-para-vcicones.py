#!/usr/bin/env python3
"""Folha gerada por IA -> pacote .vcicones do VICTOR CRIA.

Uso:
  folha-para-vcicones.py folha.png --cols 5 --rows 4 \
      --keys imagem,pasta,prancheta,... --modo neon \
      --nome "Neon escuro gerado" --saida neon.vcicones

Modos de fundo da folha:
  neon   fundo preto puro: alfa = brilho do pixel (o halo neon
         vira transparencia suave), cor desmultiplicada.
  suave  fundo magenta puro (#FF00FF) atras dos squircles
         branco-frio: alfa = distancia da cor do fundo.

Cada celula e recortada, aparada pelo alfa, encaixada em
192x192 (tamanho padrao) sem esticar e conferida pela mesma
regra do app (IconPack.glyphPixelsOk). Icone reprovado fica
fora do pacote e e listado no relatorio — nunca entra torto.
A ordem das chaves e a ordem de leitura da folha (linha a
linha); conferir visualmente a folha ANTES: o modelo pode
trocar/duplicar glifo, e recorte nenhum corrige glifo errado.
"""
import argparse, io, json, math, sys, zipfile
from PIL import Image

KEYS_OK = set("""imagem pasta prancheta livro play paleta perfil ideia ajuda
link salvar nuvem baixar enviar lixeira buscar camera musica relogio escudo
olho menu fechar mais confirmar estrela globo pin frasco roda_cores lapis
grade sair atualizar aviso brilho alvo roupa pata predio caixa celular
ajustes grafico camadas coracao cadeado engrenagem voltar cima baixo
compartilhar sapo pato adulto rosto corpo mao osso mulher homem calendario
parar pontos expandir nota abrir ordenar pausar anime anterior proximo
chevron tema rodar_paisagem inicio""".split())
SIZE = 192


def alpha_neon(img):
    px = img.convert("RGB")
    out = Image.new("RGBA", px.size)
    data = []
    for r, g, b in px.getdata():
        raw = max(r, g, b)
        # curva: apaga o halo fraco da celula inteira (senao o
        # recorte vira um tile de brilho com borda visivel) e
        # mantem o halo perto do traco
        if raw <= 26:
            data.append((0, 0, 0, 0))
        else:
            a = int((((raw - 26) / 229.0) ** 1.25) * 255)
            f = 255.0 / raw
            data.append((min(255, int(r * f)), min(255, int(g * f)),
                         min(255, int(b * f)), a))
    out.putdata(data)
    return out


def alpha_chroma(img, bg=(255, 0, 255)):
    # Chroma-key por excesso de magenta (min(r,b)-g), nao por
    # distancia euclidiana: a sombra do squircle sobre o magenta
    # e magenta escuro — por distancia ela virava halo rosado
    # quadrado ao redor do tile (provado na folha Suave 1).
    # Excesso alto = fundo/sombra (transparente); faixa do meio
    # e a borda antialiasada, com despill (r,b puxados ate g).
    # Exige glifo sem rosa/magenta/roxo no prompt da folha.
    px = img.convert("RGB")
    out = Image.new("RGBA", px.size)
    data = []
    for r, g, b in px.getdata():
        m = min(r, b) - g
        if m <= 12:
            data.append((r, g, b, 255))
        elif m >= 90:
            data.append((0, 0, 0, 0))
        else:
            a = int(255 * (90 - m) / 78)
            data.append((max(g, r - m), g, max(g, b - m), a))
    out.putdata(data)
    return out


def glyph_pixels_ok(img):
    w, h = img.size
    alpha = img.getchannel("A")
    ring_x, ring_y = max(1, w // 8), max(1, h // 8)
    visible = opaque = ring = ring_opaque = 0
    px = alpha.load()
    for y in range(h):
        for x in range(w):
            a = px[x, y]
            if a > 16:
                visible += 1
            if a > 200:
                opaque += 1
            if x < ring_x or y < ring_y or x >= w - ring_x or y >= h - ring_y:
                ring += 1
                if a > 200:
                    ring_opaque += 1
    total = w * h
    if visible / total < 0.005 or visible / total > 0.98:
        return False
    if opaque / total > 0.90:
        return False
    return ring == 0 or ring_opaque / ring <= 0.55


def cell_icon(sheet, col, row, cols, rows, mode):
    w, h = sheet.size
    cw, ch = w / cols, h / rows
    inset_x, inset_y = cw * 0.03, ch * 0.03
    box = (int(col * cw + inset_x), int(row * ch + inset_y),
           int((col + 1) * cw - inset_x), int((row + 1) * ch - inset_y))
    cell = sheet.crop(box)
    rgba = alpha_neon(cell) if mode == "neon" else alpha_chroma(cell)
    bbox = rgba.getchannel("A").point(lambda a: 255 if a > 16 else 0).getbbox()
    if bbox is None:
        return None
    rgba = rgba.crop(bbox)
    # Suave: o squircle cheio a 176 reprova no anel externo do
    # glyphPixelsOk do app (imagem/buscar da folha 1); 164 passa
    # com folga e continua grande. Neon (so traco) usa 176.
    fit = SIZE - 16 if mode == "neon" else SIZE - 28
    scale = min(fit / rgba.width, fit / rgba.height)
    nw = max(1, round(rgba.width * scale))
    nh = max(1, round(rgba.height * scale))
    rgba = rgba.resize((nw, nh), Image.LANCZOS)
    canvas = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    canvas.alpha_composite(rgba, ((SIZE - nw) // 2, (SIZE - nh) // 2))
    return canvas


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("folha")
    ap.add_argument("--cols", type=int, required=True)
    ap.add_argument("--rows", type=int, required=True)
    ap.add_argument("--keys", required=True,
                    help="chaves separadas por virgula, ordem de leitura")
    ap.add_argument("--modo", choices=["neon", "suave"], required=True)
    ap.add_argument("--nome", required=True)
    ap.add_argument("--descricao", default="Gerado por IA no estilo da referencia, recortado em PNG transparente 192x192.")
    ap.add_argument("--saida", required=True)
    args = ap.parse_args()

    keys = [k.strip() for k in args.keys.split(",") if k.strip()]
    bad = [k for k in keys if k not in KEYS_OK]
    if bad:
        sys.exit("chaves fora da whitelist: " + ",".join(bad))
    if len(keys) > args.cols * args.rows:
        sys.exit("mais chaves que celulas na folha")
    if len(set(keys)) != len(keys):
        sys.exit("chave duplicada")

    sheet = Image.open(args.folha)
    icons, rejected = {}, []
    for i, key in enumerate(keys):
        col, row = i % args.cols, i // args.cols
        icon = cell_icon(sheet, col, row, args.cols, args.rows, args.modo)
        if icon is None or not glyph_pixels_ok(icon):
            rejected.append(key)
            continue
        buf = io.BytesIO()
        icon.save(buf, "PNG")
        icons[key] = buf.getvalue()

    manifest = {"formato": "victor-cria-icones", "versao": 1,
                "nome": args.nome, "descricao": args.descricao,
                "icones": {k: k + ".png" for k in icons}}
    with zipfile.ZipFile(args.saida, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("icones.json", json.dumps(manifest, ensure_ascii=False))
        for k, data in icons.items():
            z.writestr(k + ".png", data)
    print(f"{args.saida}: {len(icons)}/{len(keys)} icones ok"
          + (f"; reprovados: {','.join(rejected)}" if rejected else ""))
    return 0 if icons else 1


if __name__ == "__main__":
    sys.exit(main())
