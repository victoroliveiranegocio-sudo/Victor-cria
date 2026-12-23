# Temas e fontes instaláveis ("+ fontes" na loja)

Botão **+ fontes** na Loja de temas:

- **Instalar do celular**: fonte `.ttf`/`.otf`, tema `.vctema`/`.json`
  ou pacote `.zip`. Validação antes de aplicar (assinatura da fonte,
  abertura pelo Android, tetos de tamanho, formato estrito): arquivo
  inválido/corrompido/grande demais é recusado sem tocar aparência
  nem dados.
- **Buscar online**: abre o Google Fonts dentro do app. O download de
  fonte/pacote cai no mesmo fluxo validado de instalação (ZIP de
  família do Google Fonts instala as fontes válidas de dentro dele).

Use só material de licença livre. Tema nunca carrega código nem
imagem externa — só forma, ícones, fonte, pastas, transição, fundo e
cores.

## Formato do tema (JSON)

```json
{"formato":"victor-cria-tema","versao":1,"nome":"Meu tema",
 "descricao":"...","forma":0,"icones":0,"fonte":6,"pastas":0,
 "transicao":0,"fundo":0,"relogio":false,
 "cores":{"fundo":"#101418","superficie":"#1A2027","destaque":"#7FD4E6"}}
```

- `forma` 0..2, `icones` 0..13, `fonte` 0..9 (sistema/embutidas),
  `pastas` 0..3, `transicao` 0..12, `fundo` 0..7
- cores só `#RRGGBB`

## Pacote ZIP

ZIP com `tema.json` (formato acima) e, opcionalmente, `fonte.ttf` ou
`fonte.otf` — a fonte do pacote é instalada junto e o tema a usa.
Qualquer outra entrada no ZIP recusa o pacote inteiro.

## Onde fica / backup / remover

Instalados vivem em `installed-themes/` (registro + arquivos de
fonte), aparecem nos temas prontos e na dimensão Fonte da loja, têm
botão **Remover** (remover a fonte em uso volta para a do sistema;
remover o tema aplicado mantém o visual como mescla) e entram no
backup completo (pasta `themes/` do ZIP), voltando na restauração.
