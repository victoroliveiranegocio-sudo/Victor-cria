# HANDOFF — VICTOR CRIA (app × WhatsApp)

GitHub é a fonte da verdade. Um Muse de cada vez; cada alteração sobe
em lote único antes de trocar. Nunca pedir token/senha/keystore no
chat. Atualização instala por cima (mesmo `com.victor.victorcria.novo`,
mesma chave, versionCode maior); nunca pedir desinstalar/limpar dados.
Antes de build: `tools/verificar.sh` + `tools/testar.sh`. Sem APK
parcial: varredura completa e só o final (dados gratuitos do usuário).

## Estado em 2026-12-19 (lote final de profissionalização, local)

Base confirmada no aparelho: **3.5.1 / versionCode 189** (retorno,
adblock e sites sem impedimento confirmados pelo usuário).

Lote local pronto para o pai fechar como próxima versão (subir
versionCode/CHANGELOG/`tools/ultima-versao.txt`, push em lote único
incluindo binários de fonte, entregar APK):

1. **Perfil/Aulas/Cores vivos retidos** (`perfil`/`aulas`/`cores`),
   refresh antes de revelar, carimbos de dados, abas fixas protegidas
   do despejo LRU (máx. 10), foco/teclado soltos ao esconder.
2. **Drive robusto**: single-flight + cancelamento, upload resumível
   com sessão persistida e retomada por `Content-Range`, download com
   `Range` 206 validado, MD5 conferido nos dois sentidos, OAuth
   `state`. Backup transacional: whitelist de ZIP, tetos, zip-bomb,
   rollback de prefs/arquivos, auto-backup valida o ZIP antes de
   trocar. Importação com tetos/streaming/cancelamento.
3. **PDF zoom nítido** (recorte de detalhe sobre a faixa, teto
   compartilhado, sem snap), **pinça 1:1** da prancheta, **pilha de
   popups** de login (aninhado, sem gesto, popunder de anúncio fecha,
   auth fora do adblock), diálogos sem salto de largura, desempenho
   de prancheta/grades.
4. **Fontes livres embutidas** (OFL 1.1): Manrope, Lora, JetBrains
   Mono, Caveat em `assets/fonts/` + `FONTES-LICENCAS.md`; valores
   6–9 na dimensão Fonte, antigos intactos.

Trava: 167 regras verdes (CI). Testes: 13 suítes verdes em
`tools/testar.sh`. `Frente3Test` existe mas ainda não roda no CI
(precisa das classes do app compiladas + android.jar).

## Conferir no aparelho antes de afirmar corrigido

- Perfil/Aulas/Cores: sair/voltar na mesma posição/estado, rascunhos,
  foto/capa, busca de aulas, roda/paletas/tabela/mescla.
- Drive: interromper (modo avião/cancelar) e retomar upload/download;
  restaurar **backup antigo real** (whitelist pode recusar mídia com
  extensão fora da lista ou subpasta em `images/` — se recusar,
  ampliar a whitelist, nunca voltar ao `continue` calado).
- PDF com zoom 2×/4×/8×: alinhamento do recorte é o item nº 1.
- Login em janela (com/sem gesto, aninhado), prancheta pinça,
  diálogos, fontes embutidas (negrito da Manrope, acentos).
- `ProfileTab.java` teve um trecho reconstruído após edição falha:
  conferir tempo de estudo/lixeira/avatar contra o comportamento.

## Dívida conhecida (não é regressão deste lote)

- Retomada do Drive após desinstalar/trocar de aparelho; upload em
  segundo plano; barra de progresso percentual (cancelar existe).
- Presets ainda não usam fontes embutidas (opcional: Papel e tinta →
  Lora). Caveat em texto pequeno perde legibilidade (escolha do
  usuário, prévia no chip).
- Janela de popup coberta não pausa (polling de auth); `isAuthUrl`
  por substring pode tirar adblock de página comum com "login" na URL.
- Manequins 3D: ideia abortada pelo usuário, não retomar.
