#!/usr/bin/env python3
"""Gera icone launcher adaptativo + legado do DRAWING V a partir de uma imagem.

Uso: gerar-icone.py <imagem> <dir-res>
Recorta um quadrado centrado no assunto (redemoinhos/lua da Noite Estrelada)
e gera foreground adaptativo (108dp) e icone legado (48dp) em todas as
densidades. O foreground e full-bleed: a mascara do launcher recorta as
bordas, por isso o assunto fica no centro do recorte.
"""
import os
import sys

from PIL import Image

DENSITIES = {  # pasta: (legado 48dp, foreground adaptativo 108dp)
    "mipmap-mdpi": (48, 108),
    "mipmap-hdpi": (72, 162),
    "mipmap-xhdpi": (96, 216),
    "mipmap-xxhdpi": (144, 324),
    "mipmap-xxxhdpi": (192, 432),
}

def main():
    src, res = sys.argv[1], sys.argv[2]
    img = Image.open(src).convert("RGB")
    w, h = img.size
    side = min(w, h)
    # Recorte quadrado: largura toda, topo a ~18% da altura para manter
    # galho, lua e redemoinhos centrais dentro da zona segura.
    top = max(0, min(h - side, int(h * 0.18))) if h > w else 0
    left = max(0, (w - side) // 2)
    square = img.crop((left, top, left + side, top + side))
    print(f"origem {w}x{h} recorte {side}x{side} em ({left},{top})")
    for folder, (legacy, fg) in DENSITIES.items():
        out = os.path.join(res, folder)
        os.makedirs(out, exist_ok=True)
        square.resize((legacy, legacy), Image.LANCZOS).save(
            os.path.join(out, "ic_launcher.png"), optimize=True)
        square.resize((legacy, legacy), Image.LANCZOS).save(
            os.path.join(out, "ic_launcher_round.png"), optimize=True)
        square.resize((fg, fg), Image.LANCZOS).save(
            os.path.join(out, "ic_launcher_foreground.png"), optimize=True)
        print(folder, legacy, fg)
    # Cor de fundo adaptativa: azul profundo medio das bordas do recorte.
    px = square.resize((8, 8), Image.LANCZOS)
    edge = [px.getpixel((x, y)) for x in range(8) for y in (0, 7)]
    edge += [px.getpixel((x, y)) for y in range(8) for x in (0, 7)]
    avg = tuple(sum(c[i] for c in edge) // len(edge) for i in range(3))
    print("fundo #%02X%02X%02X" % avg)

if __name__ == "__main__":
    main()
