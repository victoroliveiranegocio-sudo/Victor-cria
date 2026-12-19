# Fontes embutidas — créditos e licenças

A loja de temas inclui quatro fontes livres **embutidas no APK**
(`app/src/main/assets/fonts/`), sem download e sem rede. Todas são
licenciadas sob a **SIL Open Font License, versão 1.1 (OFL-1.1)**, que
permite usar, embutir e redistribuir as fontes junto com o app,
inclusive comercialmente, desde que o aviso de copyright e a licença
acompanhem os arquivos — por isso o texto integral da licença de cada
fonte vai junto, em `assets/fonts/OFL-<fonte>.txt`, e os arquivos são
distribuídos **sem modificação** (sem subset, sem renomear a família).

Baixadas em 2026-12-19 do repositório oficial do Google Fonts
(`github.com/google/fonts`, pasta `ofl/`). São fontes variáveis
(eixo `wght`); o app carrega o peso 400 (normal) e 700 (negrito) via
`Typeface.Builder` com variação `'wght'`, com cache e fallback para a
família do sistema mais próxima se algo falhar.

| Fonte (valor na loja) | Arquivo | Versão | Tamanho | Origem |
|---|---|---|---|---|
| Manrope (6) | `fonts/manrope.ttf` | 4.505 | 164.700 bytes | https://github.com/google/fonts/tree/main/ofl/manrope |
| Lora (7) | `fonts/lora.ttf` | 3.008 | 212.196 bytes | https://github.com/google/fonts/tree/main/ofl/lora |
| JetBrains Mono (8) | `fonts/jetbrains-mono.ttf` | 2.211 | 187.208 bytes | https://github.com/google/fonts/tree/main/ofl/jetbrainsmono |
| Caveat (9) | `fonts/caveat.ttf` | 2.000 | 403.648 bytes | https://github.com/google/fonts/tree/main/ofl/caveat |

Total das fontes: 967.752 bytes (~0,97 MB), mais ~17,6 KB dos textos
de licença. Todas cobrem os acentos do português (á à â ã é ê í ó ô õ
ú ü ç, maiúsculas e minúsculas).

## Copyright de cada fonte (como consta no OFL.txt de origem)

- **Manrope** — Copyright 2018 The Manrope Project Authors
  (https://github.com/googlefonts/manrope)
- **Lora** — Copyright 2011 The Lora Project Authors
  (https://github.com/cyrealtype/Lora-Cyrillic), with Reserved Font
  Name "Lora"
- **JetBrains Mono** — Copyright 2020 The JetBrains Mono Project
  Authors (https://github.com/JetBrains/JetBrainsMono)
- **Caveat** — Copyright 2014 The Caveat Project Authors
  (https://github.com/googlefonts/caveat)

## SHA-256 dos arquivos embutidos (conferência de integridade)

```
3ae11c49db0455a3cc33e37d380f20fdb8c7f8b41dc07625c177e3d87a9d6ae6  manrope.ttf
822a6621ccbe8d97d20ac88c1c41f5615c9c2c202eaa75f272cd452aac6475a7  lora.ttf
48715a42ec242c21e9f02692891e147d022299a52e48d5e413e1a942193ffeda  jetbrains-mono.ttf
0bdb6b660482d31531b3945849fba5916b3ef8695da7024a9e6b9ee3c4157988  caveat.ttf
```

## Regras ao mexer nisto

- Não remover os `OFL-*.txt` de `assets/fonts/` nem este arquivo:
  são a condição da licença para redistribuir as fontes.
- Não modificar/subsetar os `.ttf` mantendo o nome da família
  (a Lora tem Reserved Font Name). Fonte nova ou atualizada entra
  inteira, com o `OFL.txt` de origem e uma linha nova nesta tabela.
- Os valores 0–5 da dimensão Fonte (famílias do sistema) e os
  presets não mudam: as embutidas são só valores novos (6–9).
