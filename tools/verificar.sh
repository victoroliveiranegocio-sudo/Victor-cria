#!/bin/bash
set -e
cd "$(dirname "$0")/.."
# Icones launcher sao binarios: no repositorio viajam em base64
# (tools/icones-launcher.tar.gz.b64) e o build-ci.sh restaura antes
# de compilar. A trava roda ANTES do build no CI, entao ela mesma
# restaura os faltantes logo no inicio (idempotente), senao um
# checkout limpo reprova com "falta icone mdpi" mesmo com o pacote
# de icones presente no repo. Nao remova: trava anti-retorno no fim.
for d in mdpi hdpi xhdpi xxhdpi xxxhdpi; do
 if [ ! -f "app/src/main/res/mipmap-$d/ic_launcher.png" ] || [ ! -f "app/src/main/res/mipmap-$d/ic_launcher_foreground.png" ]; then
  if [ -f tools/icones-launcher.tar.gz.b64 ]; then
   base64 -d tools/icones-launcher.tar.gz.b64 | tar xzf - -C .
  fi
  break
 fi
done
for p in core home profile backup folders board sites colors books themes; do
 test -d "app/src/main/java/com/victor/victorcria/novo/$p" || { echo "falta pacote $p"; exit 1; }
done
grep -q "importVictorCria" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q "MAX_ITEMS=800" app/src/main/java/com/victor/victorcria/novo/board/BoardView.java
grep -q "originals" app/src/main/java/com/victor/victorcria/novo/sites/ImageCollector.java
grep -q "imageId" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q "boardcam" app/src/main/java/com/victor/victorcria/novo/board/BoardView.java
grep -q "boardconn" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q "FADE_MS" app/src/main/java/com/victor/victorcria/novo/core/Motion.java
grep -q "crossFade" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "activityFade" app/src/main/java/com/victor/victorcria/novo/books/PdfOpener.java
grep -q "LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES" app/src/main/java/com/victor/victorcria/novo/core/Fullscreen.java
grep -q 'maxAspectRatio="2.4"' app/src/main/AndroidManifest.xml
grep -q 'android:icon="@mipmap/ic_launcher"' app/src/main/AndroidManifest.xml
grep -q 'android:roundIcon="@mipmap/ic_launcher_round"' app/src/main/AndroidManifest.xml
test -f app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml
test -f app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml
for d in mdpi hdpi xhdpi xxhdpi xxxhdpi; do
 test -f "app/src/main/res/mipmap-$d/ic_launcher.png" || { echo "falta icone $d"; exit 1; }
 test -f "app/src/main/res/mipmap-$d/ic_launcher_foreground.png" || { echo "falta foreground $d"; exit 1; }
done
grep -q "FOLDER_GRID_COLS=3" app/src/main/java/com/victor/victorcria/novo/folders/FoldersScreen.java
grep -q "folderThumbs" app/src/main/java/com/victor/victorcria/novo/folders/FoldersScreen.java
grep -q "folderStyle" app/src/main/java/com/victor/victorcria/novo/folders/FoldersScreen.java
grep -q "addThumbs(h,col,folder,imgs)" app/src/main/java/com/victor/victorcria/novo/folders/FoldersScreen.java # 1.46: organizacao configuravel, padrao Pinterest
grep -q "harmonyOffsets" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
grep -q "drawHarmonyMarkers" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
grep -q "wheel.invalidate()" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
grep -q '"Complementar":return new float\[\]{0,180}' app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
grep -q '"Tríade":return new float\[\]{0,120,240}' app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
grep -q "PaletteExtractor" app/src/main/java/com/victor/victorcria/novo/colors/PaletteExtractor.java
grep -q "Extrair paleta de imagem" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
grep -q "pickImage(35)" app/src/main/java/com/victor/victorcria/novo/colors/ImagePaletteScreen.java # 1.88: seletor na pagina nova da paleta
grep -q "code==35" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "Paleta da imagem" app/src/main/java/com/victor/victorcria/novo/colors/ImagePaletteScreen.java
# 1.6: tag String nunca pode virar rota (bug abrir pasta -> inicial)
! grep -rq "wireTiles" app/src/main/java || { echo "wireTiles voltou"; exit 1; }
! grep -rq "setTag(path)" app/src/main/java/com/victor/victorcria/novo/folders || { echo "setTag(path) voltou"; exit 1; }
grep -q "void go(String name)" app/src/main/java/com/victor/victorcria/novo/core/Host.java
grep -q "default:return null;" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
# 1.7: imagem pela galeria; PDF pelo ZArchiver/gestor com raiz guardada
grep -q "ACTION_PICK" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "MediaStore.Images.Media.EXTERNAL_CONTENT_URI" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "ru.zdevs.zarchiver" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "EXTRA_INITIAL_URI" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "collectPdfs" app/src/main/java/com/victor/victorcria/novo/books/BooksScreen.java
# 1.39: rede de acao detalhada (funcoes comunicando, memoria/bateria)
test -f app/src/main/java/com/victor/victorcria/novo/core/ActionNet.java
test -f app/src/main/java/com/victor/victorcria/novo/core/ImageLoader.java
grep -q "ActionNet.init(this)" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "ActionNet.subscribe" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "ActionNet.setForeground" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "onTrimMemory" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "static void changed" app/src/main/java/com/victor/victorcria/novo/core/Store.java
grep -q "ImageLoader.into" app/src/main/java/com/victor/victorcria/novo/folders/FoldersScreen.java
grep -q "ImageLoader.loadHiResFor" app/src/main/java/com/victor/victorcria/novo/board/BoardView.java # 1.73: prancheta em alta resolucao no carregador central
grep -q "registerCache" app/src/main/java/com/victor/victorcria/novo/books/PdfCoverCache.java # 1.61: capa PDF segmentada
grep -q "canPrefetch" app/src/main/java/com/victor/victorcria/novo/folders/ViewerScreen.java
grep -q "canAnimate" app/src/main/java/com/victor/victorcria/novo/home/CoverWaves.java
grep -q "onPagePresented" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q 'ActionNet.heavy("backup:process"' app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q 'ActionNet.heavy("download:batch"' app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "bitmapBudgetBytes" app/src/main/java/com/victor/victorcria/novo/core/ImageLoader.java
# nada de pool/thread propria fora da rede (era a fonte de duplicacao/crash)
if grep -RInE "Executors\.new|new Thread\(" app/src/main/java --exclude=ActionNet.java | grep -v "core/ActionNet.java"; then
 echo "pool/thread fora da rede de acao"; exit 1; fi
# 1.40: velocidade das animacoes (geracao IA e icones fora, a pedido dele)
test -f app/src/main/java/com/victor/victorcria/novo/themes/AnimSpeed.java
grep -q "SPEED_KEYS" app/src/main/java/com/victor/victorcria/novo/core/Motion.java
grep -q "CAT_PAGES" app/src/main/java/com/victor/victorcria/novo/core/Motion.java
grep -q "CAT_WINDOWS" app/src/main/java/com/victor/victorcria/novo/core/Motion.java
grep -q "CAT_MEDIA" app/src/main/java/com/victor/victorcria/novo/core/Motion.java
grep -q "Motion.configure(store)" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "Animações e transições" app/src/main/java/com/victor/victorcria/novo/themes/*.java
grep -q "SPEED_KEYS" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q "fadeAnim.start()" app/src/main/java/com/victor/victorcria/novo/board/BoardView.java
# (1.42: geracao IA voltou so p/ imagem inferior, via Muse; sem AiBackgrounds generico)
! grep -Rq "AiBackgrounds" app/src/main/java || { echo "AiBackgrounds generico voltou"; exit 1; }
! grep -q "vcicones" app/src/main/java/com/victor/victorcria/novo/themes/*.java || { echo "icones instalaveis nao era para trazer"; exit 1; }
# 1.41/1.85: janela flutuante com desfoque real do sistema;
# captura virou so reserva alinhada (ver secao 1.85 no fim)
test -f app/src/main/java/com/victor/victorcria/novo/core/PopupBackdrop.java
grep -q "PopupBackdrop.applyFallback(d,t)" app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
grep -q "BACKDROP_TINT_DARK=0x590D0218" app/src/main/java/com/victor/victorcria/novo/core/PopupBackdrop.java
grep -q "BACKDROP_TINT_LIGHT=0x80FBF7FF" app/src/main/java/com/victor/victorcria/novo/core/PopupBackdrop.java
grep -q "behind.draw(sc)" app/src/main/java/com/victor/victorcria/novo/core/PopupBackdrop.java
grep -q "boxBlur(shot,r)" app/src/main/java/com/victor/victorcria/novo/core/PopupBackdrop.java
grep -q "glass(t,Math.round(POPUP_RADIUS_DP" app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
! grep -q "0x40FFFFFF" app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java || { echo "celula cinza sobre fundo nitido voltou"; exit 1; }
echo "verificar ok"
# 1.8: sites sem piscar, retorno exato, leitura X/play
! grep -q "Motion.fadeIn(v)" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java || { echo "fade no site voltou (piscar)"; exit 1; }
grep -q "canGoBack" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "setBackInterceptor" app/src/main/java/com/victor/victorcria/novo/core/Host.java
grep -q "showNoFade" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "Ler imagens da tela" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "Retomar" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "Retornar ao app" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java

# 1.9: pilha deterministica, permanencia, retorno em todas as janelas
grep -q "popTo" app/src/main/java/com/victor/victorcria/novo/core/Nav.java
grep -q "class Entry" app/src/main/java/com/victor/victorcria/novo/core/Nav.java
! grep -q "recreate()" app/src/main/java/com/victor/victorcria/novo/MainActivity.java || { echo "recreate voltou (volta a inicial)"; exit 1; }
grep -q "rebuildEntry" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "nav.popTo(key)" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "permanece na pasta/prancheta aberta" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "Supplier<View> factory" app/src/main/java/com/victor/victorcria/novo/core/Host.java

# 1.10: respiro entre botoes de harmonia em Cores
grep -q "HARMONY_BUTTON_GAP=32" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
grep -q "lp.setMargins(HARMONY_BUTTON_GAP/2,8,HARMONY_BUTTON_GAP/2,8)" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java

# 1.11: capa PDF + rodape recolhe + casinha + gesto de borda
grep -q "renderFirstPage" app/src/main/java/com/victor/victorcria/novo/books/PdfCoverCache.java
grep -q "PdfRenderer" app/src/main/java/com/victor/victorcria/novo/books/PdfCoverCache.java
grep -q "updateChrome" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "dispatchTouchEvent" app/src/main/java/com/victor/victorcria/novo/MainActivity.java

# 1.12: extincao de bordas (paginas, cartoes e miniaturas)
! grep -rq "setStroke(" app/src/main/java/com/victor/victorcria/novo/core/Ui.java || { echo "stroke/borda voltou no vidro"; exit 1; }
! grep -rq "clipRound" app/src/main/java || { echo "recorte de miniatura voltou"; exit 1; }
! grep -q "setBackground(Ui.glass" app/src/main/java/com/victor/victorcria/novo/core/Icons.java || { echo "cartao atras do tile voltou"; exit 1; }
! grep -q "setBackground(Ui.glass" app/src/main/java/com/victor/victorcria/novo/folders/FoldersScreen.java || { echo "cartao de pasta voltou"; exit 1; }
! grep -q "setBackground(Ui.glass" app/src/main/java/com/victor/victorcria/novo/books/BooksScreen.java || { echo "cartao de livro voltou"; exit 1; }

# 1.13: salvar paleta extraida em Paletas do usuário
grep -q "Salvar em Paletas do usuário" app/src/main/java/com/victor/victorcria/novo/colors/ImagePaletteScreen.java
grep -q "PaletteSaver.save" app/src/main/java/com/victor/victorcria/novo/colors/ImagePaletteScreen.java
grep -q 'FOLDER="Paletas do usuário"' app/src/main/java/com/victor/victorcria/novo/colors/PaletteSaver.java
grep -q 'folders.contains(FOLDER)' app/src/main/java/com/victor/victorcria/novo/colors/PaletteSaver.java
grep -q '"imgs:"+FOLDER' app/src/main/java/com/victor/victorcria/novo/colors/PaletteSaver.java
grep -q "renderCard" app/src/main/java/com/victor/victorcria/novo/colors/PaletteSaver.java

# 1.14: giro da roda suave/sincronizado (sem reconstruir por evento)
grep -q "postOnAnimation" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
grep -q "requestDisallowInterceptTouchEvent(true)" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
grep -q "static void updateColors(State" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
grep -q "new Wheel(c,st,()->updateColors(st))" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
! grep -q "render(h,results));wheelRef" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java || { echo "giro reconstruindo pagina voltou"; exit 1; }

# 1.15: aba Paletas do usuário no + de Cores
 grep -q "setPlusOptions" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
 grep -q "h.go(PaletteSaver.FOLDER)" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
 grep -q "case PaletteSaver.FOLDER" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
 grep -q "FoldersScreen.detail(this,PaletteSaver.FOLDER)" app/src/main/java/com/victor/victorcria/novo/MainActivity.java

# 1.16: segurar imagem abre menu em todo lugar
IA=app/src/main/java/com/victor/victorcria/novo/core/ImageActions.java
test -f "$IA"
for o in "Renomear" "Girar" "Deletar para a lixeira" "Deletar definitivamente" "Adicionar à prancheta" "Enviar para a galeria do aparelho"; do
 grep -q "$o" "$IA" || { echo "falta opcao $o"; exit 1; }
done
grep -q "ImageActions.attach(h,iv,imgs.get(idx)" app/src/main/java/com/victor/victorcria/novo/folders/FoldersScreen.java
grep -q "CoverMosaic.build" app/src/main/java/com/victor/victorcria/novo/folders/FoldersScreen.java
grep -q "ImageActions.show(host,imgs.get(idx)" app/src/main/java/com/victor/victorcria/novo/folders/ViewerScreen.java
grep -q "ImageActions.show(h,path,\"board:\"+name" app/src/main/java/com/victor/victorcria/novo/board/BoardScreen.java
grep -q 'ImageActions.attach(h,cover' app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q 'ImageActions.attach(h,prof' app/src/main/java/com/victor/victorcria/novo/profile/ProfileScreen.java
grep -q '"paletteImage"' app/src/main/java/com/victor/victorcria/novo/colors/ImagePaletteScreen.java
grep -q "ImageActions.showTrash(h)" app/src/main/java/com/victor/victorcria/novo/profile/ProfileScreen.java
grep -q "Pictures/VICTOR CRIA" "$IA"
grep -q "referencedElsewhere" "$IA"
grep -q "removeBoardIndex" "$IA"

# 1.17: + em todas as paginas, opcoes da pagina + Inicio, sem rodape
test -f app/src/main/java/com/victor/victorcria/novo/core/PlusOption.java
grep -q "void setPlus(String label,Runnable r)" app/src/main/java/com/victor/victorcria/novo/core/Host.java
grep -q "setPlusOptions(PlusOption... options)" app/src/main/java/com/victor/victorcria/novo/core/Host.java
grep -q "List<PlusOption> plusOptions" app/src/main/java/com/victor/victorcria/novo/core/Nav.java
grep -q "void openPlusMenu()" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q 'new PlusOption("Início","⌂",()->go("Início"))' app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "plusFab.setVisibility(View.VISIBLE)" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
! grep -q "footerBar\|homeFab\|View footer()" app/src/main/java/com/victor/victorcria/novo/MainActivity.java || { echo "rodape/casinha voltou"; exit 1; }
for o in "Nova pasta" "Importar imagens da galeria" "Opções da imagem" "Nova prancheta" "Salvar site" "Funções do site" "Trocar pasta de PDFs (ZArchiver)" "Exportar backup total" "Editar perfil"; do
 grep -rq "setPlus(\"$o\"\|PlusOption(\"$o\"" app/src/main/java || { echo "falta opcao do +: $o"; exit 1; }
done
grep -q 'PlusOption.page("Extrair paleta de imagem"' app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
grep -q 'PlusOption.page("Paletas do usuário"' app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java

# 1.18: nitidez do fundo com blur real, nunca opacidade/transparencia
test -f app/src/main/java/com/victor/victorcria/novo/core/BackgroundBlur.java
test -f app/src/main/java/com/victor/victorcria/novo/core/BackgroundBlur31.java
grep -q "createBlurEffect" app/src/main/java/com/victor/victorcria/novo/core/BackgroundBlur31.java
grep -q "boxBlur" app/src/main/java/com/victor/victorcria/novo/core/BackgroundBlur.java
grep -q "view.setAlpha(1f)" app/src/main/java/com/victor/victorcria/novo/core/BackgroundBlur.java
grep -q '"Nitidez do fundo"' app/src/main/java/com/victor/victorcria/novo/themes/*.java
grep -q 'Esquerda: desfoque máximo • Direita: nítido' app/src/main/java/com/victor/victorcria/novo/themes/*.java
grep -q "h.previewBackground(p)" app/src/main/java/com/victor/victorcria/novo/themes/*.java
grep -q "void previewBackground(int sharpness)" app/src/main/java/com/victor/victorcria/novo/core/Host.java
grep -q "BackgroundBlur.apply(bgView,bgBitmap,theme.bgSharpness)" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
! grep -rq "bgOpacity\|Opacidade do fundo\|desfocado/transparente" app/src/main/java || { echo "opacidade/transparencia do fundo voltou"; exit 1; }

# 1.19: funcoes VC adaptadas, + abre nova tela, retorno por gesto
grep -q "nova tela de Funcoes\|NOVA TELA" app/src/main/java/com/victor/victorcria/novo/MainActivity.java || grep -q "Funções" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q 'show(Ui.scroll(this,col),"Funções")' app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "handleShare" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "android.intent.action.SEND" app/src/main/AndroidManifest.xml
grep -q "pauseAll" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "mediaMap" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q "exportToCache" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
test -f app/src/main/java/com/victor/victorcria/novo/core/ShareProvider.java
grep -q "typeface(boolean bold)" app/src/main/java/com/victor/victorcria/novo/core/Theme.java
grep -q "studyTimer" app/src/main/java/com/victor/victorcria/novo/profile/ProfileScreen.java
! grep -q "VICTOR CRIA 1.18" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java || { echo "versao hardcoded voltou"; exit 1; }

# 1.20: inicial limpa sem tiles; + da inicial = funcoes do app; Inicio volta sem funcoes
! grep -q "Icons.tile" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java || { echo "tiles de funcoes voltaram a inicial"; exit 1; }
grep -q "appFunctions()" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q 'boolean home="Início".equals(currentTitle)' app/src/main/java/com/victor/victorcria/novo/MainActivity.java
for o in Pastas Pranchetas Sites Cores Livros Temas Backup Perfil; do
 grep -q "\"$o\"" app/src/main/java/com/victor/victorcria/novo/MainActivity.java || { echo "falta funcao do app no +: $o"; exit 1; }
done

# 1.21: retorno site sempre exato/suave, sem congelamento de uma vez so
grep -q "BrowserState" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "h.setBackInterceptor(bs.back)" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "scheduleRestore" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "expectReturn" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
! grep -q "pendingRestore\|postDelayed(restore" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java || { echo "restauracao de uma vez/saltos voltou"; exit 1; }

# 1.22: capa maior proporcional + ondas gradiente transparente animadas sem reinicio
test -f app/src/main/java/com/victor/victorcria/novo/home/CoverWaves.java
grep -q "COVER_SCREEN_FRACTION=0.54f" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q "setWaveColors" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
! grep -q "760" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java || { echo "capa fixa 760 voltou"; exit 1; }
grep -q "WAVE_PERIOD_MS=14000" app/src/main/java/com/victor/victorcria/novo/home/CoverWaves.java
grep -q "Choreographer.FrameCallback" app/src/main/java/com/victor/victorcria/novo/home/CoverWaves.java
grep -q "phase-=2\*Math.PI" app/src/main/java/com/victor/victorcria/novo/home/CoverWaves.java
grep -q "LinearGradient" app/src/main/java/com/victor/victorcria/novo/home/CoverWaves.java
grep -q "Math.sin(Math.PI\*Math.pow(x,0.82))" app/src/main/java/com/victor/victorcria/novo/home/CoverWaves.java # alfa 0 nas pontas do sino
! grep -q "ValueAnimator\|ObjectAnimator\|setRepeat" app/src/main/java/com/victor/victorcria/novo/home/CoverWaves.java || { echo "animacao com reinicio voltou nas ondas"; exit 1; }
grep -q "onDetachedFromWindow" app/src/main/java/com/victor/victorcria/novo/home/CoverWaves.java

# 1.23: retorno site suave sem travada, todos os sites (logica unica)
grep -q "RESTORE_CHECK_MS=90" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "RESTORE_TOLERANCE_PX=24" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "RESTORE_STABLE_CHECKS=2" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q 'covering\[0\]?50:RESTORE_CHECK_MS' app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "putScrollState" app/src/main/java/com/victor/victorcria/novo/core/Store.java
grep -q "st.putScrollState(rootUrl,curUrl\[0\],lastY\[0\])" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
! grep -q "restoreHoldUntil" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java || { echo "correcao por quadro no retorno voltou (travada)"; exit 1; }
! grep -q "Math.abs(y-target2)>2" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java || { echo "micro-correcao de rolagem voltou"; exit 1; }

# 1.24: nome do app no topo + capa/ondas sem corte seco (transparencia real)
test -f app/src/main/java/com/victor/victorcria/novo/home/CoverFadeView.java
grep -q 'Ui.text(c,t,"VICTOR CRIA",17,true)' app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q "Gravity.TOP|Gravity.START" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q "new CoverFadeView(c)" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q "PorterDuff.Mode.DST_IN" app/src/main/java/com/victor/victorcria/novo/home/CoverFadeView.java
grep -q "FADE_START=0.34f" app/src/main/java/com/victor/victorcria/novo/home/CoverFadeView.java
! grep -q "t.bg()}" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java || { echo "faixa opaca da capa voltou (corte seco)"; exit 1; }
grep -q "int\[\] alpha={95,120,145}" app/src/main/java/com/victor/victorcria/novo/home/CoverWaves.java
! grep -q "alpha={120,150,255}" app/src/main/java/com/victor/victorcria/novo/home/CoverWaves.java || { echo "onda terminando opaca voltou (corte seco)"; exit 1; }

# 1.66 substitui 1.28/1.29: texto FIXO pela cor do modo (sem
# adaptatividade trocando preto/branco) + sombra difusa 50% abaixo
test ! -f app/src/main/java/com/victor/victorcria/novo/core/ReadableTextView.java
test ! -f app/src/main/java/com/victor/victorcria/novo/core/AdaptiveTextView.java
test ! -f app/src/main/java/com/victor/victorcria/novo/core/Backdrop.java
! grep -rq "ReadableTextView\|setHaloColor\|AdaptiveTextView\|Backdrop\.register\|Backdrop\.luminanceBehind" app/src/main/java || { echo "texto adaptativo/halo voltou"; exit 1; }
grep -q "TEXT_SHADOW_ALPHA=128" app/src/main/java/com/victor/victorcria/novo/core/Ui.java
grep -q "readableShadow(v,t)" app/src/main/java/com/victor/victorcria/novo/core/Ui.java
grep -q "ThemeIdentity.TEXT_DARK:ThemeIdentity.TEXT_LIGHT" app/src/main/java/com/victor/victorcria/novo/core/Theme.java
grep -q "ThemeIdentity.SUB_DARK:ThemeIdentity.SUB_LIGHT" app/src/main/java/com/victor/victorcria/novo/core/Theme.java
! grep -q "setTextColor(0xFFFFFFFF)" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java || { echo "texto da inicial fora da cor do modo voltou"; exit 1; }

# 1.26: ondas com cores do papel de fundo (bgphoto), nao acentos fixos
test -f app/src/main/java/com/victor/victorcria/novo/home/WallpaperPalette.java
grep -q "WallpaperPalette.waveColors(bmp,t)" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q 'st.s("bgphoto","")' app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q "WAVE_COLOR_COUNT=3" app/src/main/java/com/victor/victorcria/novo/home/WallpaperPalette.java
grep -q "MIN_WAVE_DISTANCE=56" app/src/main/java/com/victor/victorcria/novo/home/WallpaperPalette.java
grep -q "int\[\] cols=waveColors" app/src/main/java/com/victor/victorcria/novo/home/CoverWaves.java
! grep -q "int\[\] cols={t.accent,t.accent2,t.bg()}" app/src/main/java/com/victor/victorcria/novo/home/CoverWaves.java || { echo "ondas com acentos fixos voltaram"; exit 1; }

# 1.27: textos da inicial de volta (comentario nao pode engolir setText)
grep -q "v.setText(s);v.setTextSize(t.scaledText(sp));v.setTextColor(t.text());" app/src/main/java/com/victor/victorcria/novo/core/Ui.java
! grep -q "fundov.setText\|capaappName" app/src/main/java/com/victor/victorcria/novo/core/Ui.java app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java || { echo "comentario engolindo codigo voltou"; exit 1; }
grep -q "Gravity.TOP|Gravity.END" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q "Ui.text(c,t,version(c),15,true)" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q "userName=Ui.text" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q "ProfilePhotoView.widthFor" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q "info.addView(dateView);" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q '"Objetivo: "+st.s("goal"' app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java

# 1.30: fontes externas (memoria/site/Google Fonts), previa na propria fonte, backup
test -f app/src/main/java/com/victor/victorcria/novo/themes/Fonts.java
grep -q "Da memória interna" app/src/main/java/com/victor/victorcria/novo/themes/Fonts.java
grep -q "Instalar do site" app/src/main/java/com/victor/victorcria/novo/themes/Fonts.java
grep -q "fonts.googleapis.com/css2" app/src/main/java/com/victor/victorcria/novo/themes/Fonts.java
grep -q "isFontMagic" app/src/main/java/com/victor/victorcria/novo/themes/Fonts.java
grep -q "MAX_FONT_BYTES" app/src/main/java/com/victor/victorcria/novo/themes/Fonts.java
grep -q "tv.setTypeface(tf)" app/src/main/java/com/victor/victorcria/novo/themes/Fonts.java
grep -q "AaBbGg" app/src/main/java/com/victor/victorcria/novo/themes/Fonts.java
grep -q '"ext:"+file' app/src/main/java/com/victor/victorcria/novo/themes/Fonts.java
grep -q 'font.startsWith("ext:")' app/src/main/java/com/victor/victorcria/novo/core/Theme.java
grep -q "FONT_CACHE" app/src/main/java/com/victor/victorcria/novo/core/Theme.java
grep -q "void pickFiles(int code,String mime)" app/src/main/java/com/victor/victorcria/novo/core/Host.java
grep -q "code==36" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "Fonts.installFromUri" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q 'Fonts.build(h),"Fontes"' app/src/main/java/com/victor/victorcria/novo/themes/*.java
grep -q 'root.put("fonts"' app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q "Fonts.installed(st)" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
! grep -q "setItems(f" app/src/main/java/com/victor/victorcria/novo/themes/*.java || { echo "dialogo antigo de fontes voltou"; exit 1; }

grep -q 'new PlusOption("Foto de fundo"' app/src/main/java/com/victor/victorcria/novo/themes/*.java
# 1.30b: fonte aplicada em tudo (paginas, menus, dialogos, progresso)
grep -q "applyFont" app/src/main/java/com/victor/victorcria/novo/core/Motion.java
grep -q "fontDialog(d)" app/src/main/java/com/victor/victorcria/novo/core/Motion.java
grep -q "showProgress" app/src/main/java/com/victor/victorcria/novo/core/Motion.java
! grep -rq "pd.show()" app/src/main/java || { echo "progresso sem fonte do app voltou"; exit 1; }
! grep -q "Typeface.MONOSPACE" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java || { echo "hex fora da fonte do app voltou"; exit 1; }
grep -q "theme.typeface(true)" app/src/main/java/com/victor/victorcria/novo/colors/PaletteSaver.java

# 1.31: estilos de organizacao do menu + tamanhos botoes/icones/textos
test -f app/src/main/java/com/victor/victorcria/novo/themes/MenuLayout.java
for st in grade2 grade3 grade4 lista icones texto; do grep -q "\"$st\"" app/src/main/java/com/victor/victorcria/novo/themes/MenuLayout.java || { echo "falta estilo menu $st"; exit 1; }; done
for k in buttonScale iconScale textScale menuStyle; do grep -rq "$k" app/src/main/java/com/victor/victorcria/novo/themes/MenuLayout.java app/src/main/java/com/victor/victorcria/novo/core/Theme.java || { echo "falta controle $k"; exit 1; }; done
grep -q "Tamanho dos botões" app/src/main/java/com/victor/victorcria/novo/themes/MenuLayout.java
grep -q "Tamanho dos ícones" app/src/main/java/com/victor/victorcria/novo/themes/MenuLayout.java
grep -q "Tamanho dos textos" app/src/main/java/com/victor/victorcria/novo/themes/MenuLayout.java
grep -q "Prévia do menu" app/src/main/java/com/victor/victorcria/novo/themes/MenuLayout.java
grep -q "menuTile" app/src/main/java/com/victor/victorcria/novo/core/Icons.java
grep -q "menuGrid" app/src/main/java/com/victor/victorcria/novo/core/Ui.java
grep -q "PinterestMenu.section(this,theme,col" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "Menu e tamanhos" app/src/main/java/com/victor/victorcria/novo/themes/*.java
grep -q "scaledText" app/src/main/java/com/victor/victorcria/novo/core/Ui.java
grep -q 'root.put("menuStyle"' app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q "FOLDER_GRID_COLS=3" app/src/main/java/com/victor/victorcria/novo/folders/FoldersScreen.java

# 1.32: PDF direto no leitor Xiaomi, nunca Xodo/padrao generico
test -f app/src/main/java/com/victor/victorcria/novo/books/PdfOpener.java
grep -q "cn.wps.xiaomi.abroad.lite" app/src/main/java/com/victor/victorcria/novo/books/PdfOpener.java
grep -q "com.android.fileexplorer" app/src/main/java/com/victor/victorcria/novo/books/PdfOpener.java
grep -q "com.mi.android.globalFileexplorer" app/src/main/java/com/victor/victorcria/novo/books/PdfOpener.java
grep -q "isXodo" app/src/main/java/com/victor/victorcria/novo/books/PdfOpener.java
grep -q "PdfOpener.open(h,doc)" app/src/main/java/com/victor/victorcria/novo/books/BooksScreen.java
grep -q "grantUriPermission" app/src/main/java/com/victor/victorcria/novo/books/PdfOpener.java
grep -q "cn.wps.xiaomi.abroad.lite" app/src/main/AndroidManifest.xml
! grep -q "ACTION_VIEW" app/src/main/java/com/victor/victorcria/novo/books/BooksScreen.java || { echo "PDF generico (Xodo) voltou"; exit 1; }

# 1.33: linha do gradiente difusa/imperceptivel (capa+ondas+fundo)
grep -q "smootherstep" app/src/main/java/com/victor/victorcria/novo/home/CoverFadeView.java
grep -q "int n=25" app/src/main/java/com/victor/victorcria/novo/home/CoverFadeView.java
grep -q "bell\*bell" app/src/main/java/com/victor/victorcria/novo/home/CoverWaves.java
test -f app/src/main/java/com/victor/victorcria/novo/home/WavesBlur31.java
grep -q "WAVE_BLUR_RADIUS=58f" app/src/main/java/com/victor/victorcria/novo/home/WavesBlur31.java
grep -q "WavesBlur31.apply(this)" app/src/main/java/com/victor/victorcria/novo/home/CoverWaves.java
grep -q "wavesH\*1.45f" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
! grep -q "0xB3000000" app/src/main/java/com/victor/victorcria/novo/home/CoverFadeView.java || { echo "quina de gradiente da capa voltou"; exit 1; }

# 1.34: janelas popup 3x3 vidro transparente com blur atras (todas)
test -f app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
test -f app/src/main/java/com/victor/victorcria/novo/core/GlassPopup31.java
grep -q "POPUP_GRID_COLS=3" app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
grep -q "POPUP_GRID_ROWS=3" app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
grep -q "POPUP_BLUR_RADIUS=140" app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
grep -q "a.height=WindowManager.LayoutParams.WRAP_CONTENT" app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java # 1.60: altura do conteudo, sem quadrado vazio
grep -q "a.dimAmount=0f" app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
grep -q "setBackgroundBlurRadius" app/src/main/java/com/victor/victorcria/novo/core/GlassPopup31.java
grep -q "GlassPopup.apply(d,t)" app/src/main/java/com/victor/victorcria/novo/core/Motion.java
grep -q "showDialog(AlertDialog.Builder b)" app/src/main/java/com/victor/victorcria/novo/core/Motion.java
grep -q "showProgress(ProgressDialog d){present(d);}" app/src/main/java/com/victor/victorcria/novo/core/Motion.java
if grep -rn "new AlertDialog.Builder" app/src/main/java | grep -v "Motion.showDialog(new AlertDialog.Builder" | grep -v "AlertDialog.Builder b=new AlertDialog.Builder" | grep -q .; then echo "dialogo fora do popup 3x3 voltou"; exit 1; fi
if grep -rn '\.show()' app/src/main/java --include=*.java | grep -v "core/Motion.java" | grep -v "Toast.makeText" | grep -q .; then echo "show direto de dialogo voltou"; exit 1; fi

# 1.35: layout Pinterest (lista/secoes) + desfoque de fundo agressivo
test -f app/src/main/java/com/victor/victorcria/novo/core/PinterestMenu.java
grep -q 'STYLE="pinterest"' app/src/main/java/com/victor/victorcria/novo/core/PinterestMenu.java
grep -q "PinterestMenu.row" app/src/main/java/com/victor/victorcria/novo/core/Icons.java
grep -q "PinterestMenu.active(t)" app/src/main/java/com/victor/victorcria/novo/core/Ui.java
grep -q 'menuStyle="pinterest"' app/src/main/java/com/victor/victorcria/novo/core/Theme.java
grep -q "menuStyleV135" app/src/main/java/com/victor/victorcria/novo/core/Theme.java
grep -q '"pinterest","☰","Pinterest (lista)"' app/src/main/java/com/victor/victorcria/novo/themes/MenuLayout.java
grep -q 'PinterestMenu.section(this,theme,col,"Estudar"' app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q 'PinterestMenu.section(this,theme,col,"Conta e ajustes"' app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q 'PinterestMenu.section(c,t,col,"Aparência"' app/src/main/java/com/victor/victorcria/novo/themes/*.java
grep -q 'PinterestMenu.section(c,t,inner,"Conta"' app/src/main/java/com/victor/victorcria/novo/profile/ProfileScreen.java
grep -q 'PinterestMenu.section(c,t,col,"Exportar"' app/src/main/java/com/victor/victorcria/novo/backup/BackupScreen.java
grep -q "MAX_BLUR_RADIUS=160f" app/src/main/java/com/victor/victorcria/novo/core/BackgroundBlur.java
grep -q "reduced(bitmap,sharpness,r)" app/src/main/java/com/victor/victorcria/novo/core/BackgroundBlur.java
grep -q "Esquerda: desfoque máximo" app/src/main/java/com/victor/victorcria/novo/themes/*.java
! grep -q "56.0" app/src/main/java/com/victor/victorcria/novo/core/BackgroundBlur.java || { echo "blur fraco antigo voltou"; exit 1; }

# 1.36: crash do + nos sites / coletor limitado / selecionar imagens
test -f app/src/main/java/com/victor/victorcria/novo/sites/ImageCollector.java
test -f app/src/main/java/com/victor/victorcria/novo/sites/ImagePickerScreen.java
grep -q "MAX_PER_READ=800" app/src/main/java/com/victor/victorcria/novo/sites/ImageCollector.java
grep -q "MAX_READ_TOTAL=1200" app/src/main/java/com/victor/victorcria/novo/sites/ImageCollector.java
grep -q "data-original" app/src/main/java/com/victor/victorcria/novo/sites/ImageCollector.java
grep -q "JSON.stringify(out)" app/src/main/java/com/victor/victorcria/novo/sites/ImageCollector.java
grep -q "pollBusy" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "readingStops" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "Baixar em lote as imagens lidas" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "Selecionar imagens lidas manualmente" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "Selecionar todas" app/src/main/java/com/victor/victorcria/novo/sites/ImagePickerScreen.java
grep -q "Baixar selecionadas" app/src/main/java/com/victor/victorcria/novo/sites/ImagePickerScreen.java
grep -q "ActionNet.io" app/src/main/java/com/victor/victorcria/novo/sites/ImagePickerScreen.java
! grep -q "querySelectorAll('\*')" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java || { echo "coletor varrendo pagina inteira voltou"; exit 1; }
! grep -q "getComputedStyle" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java || { echo "getComputedStyle no coletor voltou"; exit 1; }
! grep -q "v.postDelayed(o.action" app/src/main/java/com/victor/victorcria/novo/MainActivity.java || { echo "acao do + em tile desanexado voltou"; exit 1; }
grep -q "Handler(android.os.Looper.getMainLooper())" app/src/main/java/com/victor/victorcria/novo/MainActivity.java

# 1.37: pranchetas com comportamento/opcoes do VICTOR CRIA adaptados
BV=app/src/main/java/com/victor/victorcria/novo/board/BoardView.java
BS=app/src/main/java/com/victor/victorcria/novo/board/BoardScreen.java
test -f "$BV"; test -f app/src/main/java/com/victor/victorcria/novo/board/BoardImport.java
grep -q "pinchSpan" "$BV"          # pinca 1:1 no foco, conta unica
grep -q "dragMode=2" "$BV"         # um dedo no vazio passeia
grep -q "hitHandle" "$BV"          # alca redimensiona so a imagem
grep -q "VelocityTracker" "$BV"    # inercia suave
grep -q "handleConnectTap" "$BV"   # conectar / arvore de ideias
grep -q "moveLayer" "$BV"          # camadas frente/tras
grep -q "removeItem" "$BV"         # tirar da prancheta
grep -q "fitAll" "$BV"; grep -q "resetView" "$BV"
grep -q "LruCache" "$BV"           # miniaturas fora da UI com cache
for o in "Adicionar das pastas" "Adicionar da galeria" "Notas da selecionada" "Conectar imagens" "Tirar selecionada" "Enquadrar tudo" "Zoom normal" "Girar tela" "Como usar (gestos)" "Renomear prancheta" "Excluir prancheta" "Trazer para a frente" "Jogar para trás"; do
 grep -q "$o" "$BS" || { echo "falta opcao da prancheta: $o"; exit 1; }
done
grep -q "ImageActions.notes" "$BS"
grep -q '"notes"' app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q "Selecionar todas" app/src/main/java/com/victor/victorcria/novo/board/BoardImport.java
! grep -q "Ui.load(imgs.get(i),500)" "$BS" || { echo "decode sincrono na prancheta voltou"; exit 1; }

# 1.37b: popup legivel (blur forte + vidro com contraste do tema)
grep -q "0xF21D0A38" app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
grep -q "tv.setTypeface(t.typeface(true))" app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
# 1.37c: pastas com opcoes do VICTOR CRIA + notas em todo lugar
test -f app/src/main/java/com/victor/victorcria/novo/folders/FolderSelect.java
for o in "Selecionar imagens" "Renomear pasta" "Excluir pasta"; do
 grep -q "$o" app/src/main/java/com/victor/victorcria/novo/folders/FoldersScreen.java || { echo "falta opcao de pasta: $o"; exit 1; }
done
for o in "Enviar para prancheta" "Mover para pasta" "Selecionar todas"; do
 grep -q "$o" app/src/main/java/com/victor/victorcria/novo/folders/FolderSelect.java || { echo "falta selecao: $o"; exit 1; }
done
grep -q '"Notas"' app/src/main/java/com/victor/victorcria/novo/core/ImageActions.java
grep -q "Trocar de prancheta" app/src/main/java/com/victor/victorcria/novo/board/BoardScreen.java
grep -q "Tempo de estudo" app/src/main/java/com/victor/victorcria/novo/board/BoardScreen.java

grep -q "Compartilhar" app/src/main/java/com/victor/victorcria/novo/core/ImageActions.java
grep -q "Editar em outro app" app/src/main/java/com/victor/victorcria/novo/core/ImageActions.java
grep -q "Recarregar página" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "Editar endereço" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "Remover capa" app/src/main/java/com/victor/victorcria/novo/profile/ProfileScreen.java
grep -q "Remover foto de fundo" app/src/main/java/com/victor/victorcria/novo/themes/*.java
grep -q "getParcelableArrayListExtra" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "Ordenar A-Z" app/src/main/java/com/victor/victorcria/novo/books/BooksScreen.java
grep -q "miniPlayer" app/src/main/java/com/victor/victorcria/novo/profile/ProfileScreen.java

# 1.38: funcoes do VICTOR CRIA adaptadas + varredura
for o in "Aulas" "Inspiração" "Ajuda"; do
 grep -q "\"$o\"" app/src/main/java/com/victor/victorcria/novo/MainActivity.java || { echo "falta pagina $o"; exit 1; }
done
! grep -q 'case "Imagens"' app/src/main/java/com/victor/victorcria/novo/MainActivity.java || { echo "pagina Imagens nao era para trazer"; exit 1; }
! grep -q 'case "Histórico"' app/src/main/java/com/victor/victorcria/novo/MainActivity.java || { echo "historico de links nao era para trazer"; exit 1; }
grep -q "instanceof Uri" app/src/main/java/com/victor/victorcria/novo/MainActivity.java # SEND_MULTIPLE sem crash
grep -q "transformList" app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
grep -q "AdBlock" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "destroyBrowser" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "PdfReaderScreen" app/src/main/java/com/victor/victorcria/novo/books/BooksScreen.java
grep -q "PalettesScreen" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
grep -q "BackupCrypto" app/src/main/java/com/victor/victorcria/novo/backup/BackupScreen.java
grep -q "folderStyle" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q "zip-bomb" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
# 1.39: rede de acao detalhada (funcoes comunicando, memoria/bateria)
test -f app/src/main/java/com/victor/victorcria/novo/core/ActionNet.java
test -f app/src/main/java/com/victor/victorcria/novo/core/ImageLoader.java
grep -q "ActionNet.init(this)" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "ActionNet.subscribe" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "ActionNet.setForeground" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "onTrimMemory" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "static void changed" app/src/main/java/com/victor/victorcria/novo/core/Store.java
grep -q "ImageLoader.into" app/src/main/java/com/victor/victorcria/novo/folders/FoldersScreen.java
grep -q "ImageLoader.loadHiResFor" app/src/main/java/com/victor/victorcria/novo/board/BoardView.java # 1.73: prancheta em alta resolucao no carregador central
grep -q "registerCache" app/src/main/java/com/victor/victorcria/novo/books/PdfCoverCache.java # 1.61: capa PDF segmentada
grep -q "canPrefetch" app/src/main/java/com/victor/victorcria/novo/folders/ViewerScreen.java
grep -q "canAnimate" app/src/main/java/com/victor/victorcria/novo/home/CoverWaves.java
grep -q "onPagePresented" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q 'ActionNet.heavy("backup:process"' app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q 'ActionNet.heavy("download:batch"' app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "bitmapBudgetBytes" app/src/main/java/com/victor/victorcria/novo/core/ImageLoader.java
# nada de pool/thread propria fora da rede (era a fonte de duplicacao/crash)
if grep -RInE "Executors\.new|new Thread\(" app/src/main/java --exclude=ActionNet.java | grep -v "core/ActionNet.java"; then
 echo "pool/thread fora da rede de acao"; exit 1; fi
# 1.40: velocidade das animacoes (geracao IA e icones fora, a pedido dele)
test -f app/src/main/java/com/victor/victorcria/novo/themes/AnimSpeed.java
grep -q "SPEED_KEYS" app/src/main/java/com/victor/victorcria/novo/core/Motion.java
grep -q "CAT_PAGES" app/src/main/java/com/victor/victorcria/novo/core/Motion.java
grep -q "CAT_WINDOWS" app/src/main/java/com/victor/victorcria/novo/core/Motion.java
grep -q "CAT_MEDIA" app/src/main/java/com/victor/victorcria/novo/core/Motion.java
grep -q "Motion.configure(store)" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "Animações e transições" app/src/main/java/com/victor/victorcria/novo/themes/*.java
grep -q "SPEED_KEYS" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q "fadeAnim.start()" app/src/main/java/com/victor/victorcria/novo/board/BoardView.java
# (1.42: geracao IA voltou so p/ imagem inferior, via Muse; sem AiBackgrounds generico)
! grep -Rq "AiBackgrounds" app/src/main/java || { echo "AiBackgrounds generico voltou"; exit 1; }
! grep -q "vcicones" app/src/main/java/com/victor/victorcria/novo/themes/*.java || { echo "icones instalaveis nao era para trazer"; exit 1; }
echo "verificar ok"

# 1.42: imagem inferior de inicio (Temas: galeria/pastas/sites/IA Muse, blur na conexao)
test -f app/src/main/java/com/victor/victorcria/novo/home/LowerHomeImageView.java
test -f app/src/main/java/com/victor/victorcria/novo/themes/HomeLowerImage.java
grep -q "SHARP_TOP_FULL" app/src/main/java/com/victor/victorcria/novo/home/LowerHomeImageView.java
grep -q "WavesBlur31.apply(blurred," app/src/main/java/com/victor/victorcria/novo/home/LowerHomeImageView.java
grep -q "WavesBlur31.apply(ambient," app/src/main/java/com/victor/victorcria/novo/home/LowerHomeImageView.java
grep -q 'st.s("homeLower","")' app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q '"Imagem inferior de início"' app/src/main/java/com/victor/victorcria/novo/themes/*.java
for o in "Galeria do aparelho" "Pastas do app" "Buscar nos sites salvos" "Gerar com IA no Muse" "Enviar pedido ao Muse"; do
 grep -q "$o" app/src/main/java/com/victor/victorcria/novo/themes/HomeLowerImage.java || { echo "falta fonte inferior: $o"; exit 1; }
done
grep -q "h.pickImage(37)" app/src/main/java/com/victor/victorcria/novo/themes/HomeLowerImage.java
grep -q "code==37" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "PENDING_AI" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "showHomeLower" app/src/main/java/com/victor/victorcria/novo/sites/ImagePickerScreen.java
grep -q "downloadHomeLower" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q '"homeLower"' app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q '"homeLower"' app/src/main/java/com/victor/victorcria/novo/core/ImageActions.java

# 1.43: pastas abrem no clique, vazias removidas, miniaturas fundidas
test -f app/src/main/java/com/victor/victorcria/novo/folders/ThumbBlendView.java
test -f app/src/main/java/com/victor/victorcria/novo/folders/ThumbBlur31.java
FS=app/src/main/java/com/victor/victorcria/novo/folders/FoldersScreen.java
grep -q "pruneEmptyFolders" "$FS"
grep -q "folderKeep:" "$FS"
grep -q "downloaded.isEmpty())return" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java # 1.66: pasta so nasce com download
grep -q "keepEmpty" app/src/main/java/com/victor/victorcria/novo/profile/ProfileScreen.java
grep -q "v.setOnClickListener(z->open.run())" app/src/main/java/com/victor/victorcria/novo/folders/CoverMosaic.java # toque na miniatura abre
grep -q "CoverMosaic" "$FS"
grep -q "CONNECT_FRACTION" app/src/main/java/com/victor/victorcria/novo/folders/ThumbBlendView.java
grep -q "ThumbBlur31.apply(blurred)" app/src/main/java/com/victor/victorcria/novo/folders/ThumbBlendView.java
! grep -q "gapLp" "$FS" || { echo "brecha no mosaico voltou (miniaturas desconectadas)"; exit 1; }

# 1.44: estilos na mostra de pranchetas + perfil POCO M6 Pro 4G
BS=app/src/main/java/com/victor/victorcria/novo/board/BoardScreen.java
grep -q "boardStyle" "$BS"
grep -q '"Estilo das pranchetas"' "$BS"
grep -q "CoverMosaic" "$BS"
grep -q '"board:"+board' "$BS"
grep -q "boardStyle" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q "boardStyle" app/src/main/java/com/victor/victorcria/novo/core/Store.java
test -f app/src/main/java/com/victor/victorcria/novo/core/DeviceProfile.java
DP=app/src/main/java/com/victor/victorcria/novo/core/DeviceProfile.java
grep -q "pocoM6Pro4g" "$DP"
grep -q "preferredDisplayModeId" "$DP"
grep -q "targetRefresh" "$DP"
grep -q "laneSizes" "$DP"
grep -q "DeviceProfile.applyDisplay" app/src/main/java/com/victor/victorcria/novo/core/Fullscreen.java
grep -q "DeviceProfile.init" app/src/main/java/com/victor/victorcria/novo/core/ActionNet.java
grep -q "hardwareAccelerated" app/src/main/AndroidManifest.xml
echo "verificar: OK"

# 1.45: ambientacao padrao da inferior como a capa, p/ toda troca futura
LH=app/src/main/java/com/victor/victorcria/novo/home/LowerHomeImageView.java
grep -q "PADRAO DE AMBIENTACAO" "$LH"
grep -q "alphaFor" "$LH"
grep -q "llp.setMargins(0,-220,0,0)" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q "ambientação padrão" app/src/main/java/com/victor/victorcria/novo/themes/HomeLowerImage.java
! grep -q "0.92f\*(1f-s)" "$LH" || { echo "topo opaco da inferior voltou"; exit 1; }
echo "verificar: OK 1.45"

# 1.46: panoramica/conexoes igual VICTOR CRIA, tamanho em Temas,
# organizacao dentro da pasta com padrao Pinterest
CM=app/src/main/java/com/victor/victorcria/novo/folders/CoverMosaic.java
FL=app/src/main/java/com/victor/victorcria/novo/themes/FolderLayout.java
test -f "$CM"; test -f "$FL"
grep -q "FADE_DP=18" "$CM"
grep -q "PANORAMA_RATIO=0.36f" "$CM"
grep -q "x-=fade;cw+=fade" "$CM"
grep -q "y-=fade;ch+=fade" "$CM"
grep -q "new ThumbBlendView(c,edges,fade,expansiveGradient)" "$CM"
grep -q "countLabel" "$CM"
grep -q "rampPx" app/src/main/java/com/victor/victorcria/novo/folders/ThumbBlendView.java
grep -q 'cols=("panoramica".equals(style)||"detalhada".equals(style))?1' "$FS"
grep -q 'cols=("panoramica".equals(style)||"detalhada".equals(style))?1' "$BS"
grep -q "CoverMosaic.coverScale" "$FS"
grep -q "CoverMosaic.coverScale" "$BS"
grep -q '"Pastas e miniaturas"' app/src/main/java/com/victor/victorcria/novo/themes/*.java
grep -q '"Tamanho das capas (pastas e pranchetas)"' "$FL"
grep -q '"coverScale"' "$FL"
grep -q '"thumbScale"' "$FL"
grep -q 'st.s("thumbLayout","pinterest")' "$FS"
for o in pinterest grade3 grade2 grade4 lista panoramica; do
 grep -q "\"$o\"" "$FS" || { echo "falta organizacao miniaturas: $o"; exit 1; }
done
grep -q "aspectRatio" "$FS"
grep -q '"Organização das miniaturas"' "$FS"
for k in coverScale thumbLayout thumbScale; do
 grep -q "\"$k\"" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java || { echo "backup sem $k"; exit 1; }
 grep -q "\"$k\"" app/src/main/java/com/victor/victorcria/novo/core/Store.java || { echo "rede sem $k"; exit 1; }
done
! grep -q 'previewH=previewW\*9/16' "$FS" || { echo "panoramica antiga 2 colunas voltou"; exit 1; }
echo "verificar: OK 1.46"

# 1.47: desfoque de fundo invadindo mais a inferior, bordas invisiveis
grep -q "SHARP_TOP_FULL=0.78f" "$LH"
! grep -q "SIDE_FEATHER" "$LH" || { echo "pena retangular antiga voltou (borda visivel)"; exit 1; }
echo "verificar: OK 1.47"

# 1.48: gradiente expansivo de transparencia real so nas pastas
grep -q "EXPANSIVE_FRACTION=0.60f" "$CM"
grep -q "EXPANSIVE_MAX_FRACTION=0.68f" "$CM"
grep -q "open,null,true" "$FS"
grep -q "open,null,true" "$FL"
grep -q "a\*(1f-a)\*0.90f" app/src/main/java/com/victor/victorcria/novo/folders/ThumbBlendView.java
! grep -q "open,null,true" "$BS" || { echo "gradiente expansivo vazou p/ pranchetas"; exit 1; }
echo "verificar: OK 1.48"

# 1.50: inferior SEM contorno oval/vinheta — alfa so depende
# de y, foto sangra ate as laterais, dissolucao so topo/base
grep -q "SHARP_TOP_FULL=0.78f" "$LH"
grep -q "alphaFor(int layer,float y)" "$LH"
grep -q "PorterDuff.Mode.DST_IN" "$LH"
! grep -q "EXPONENT" "$LH" || { echo "superelipse/oval da inferior voltou"; exit 1; }
! grep -q "setScaleX" "$LH" || { echo "escala lateral da inferior voltou"; exit 1; }
! grep -q "sideMask" "$LH" || { echo "mascara lateral da inferior voltou"; exit 1; }
echo "verificar: OK 1.50"

# 1.51: configuracao do gradiente da inferior (formato/intensidade/
# quatro lados, grafico, previa) com transparencia real no alfa
LG=app/src/main/java/com/victor/victorcria/novo/home/LowerGradientConfig.java
LGS=app/src/main/java/com/victor/victorcria/novo/themes/LowerGradientSettings.java
test -f "$LG";test -f "$LGS"
grep -q "DEF_TOP=78" "$LG";grep -q "DEF_BOTTOM=0" "$LG"
grep -q "DEF_LEFT=0" "$LG";grep -q "DEF_RIGHT=0" "$LG"
grep -q "clampIntensity" "$LG";grep -q "clampSide" "$LG"
for f in suave linear expansivo concentrado; do
 grep -q "\"$f\"" "$LG" || { echo "falta formato gradiente $f"; exit 1; }
done
grep -q "setGradientConfig" "$LH"
grep -q "config.alpha(layer,x,y)" "$LH"
grep -q "LowerGradientConfig.fromStore(st)" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q "Regular gradiente" app/src/main/java/com/victor/victorcria/novo/themes/HomeLowerImage.java
grep -q "GradientGraphView" "$LGS"
grep -q "Intensidade geral" "$LGS"
for o in Topo Base Esquerda Direita; do
 grep -q "\"$o\"" "$LGS" || { echo "falta lado gradiente $o"; exit 1; }
done
grep -q "homeLowerGrad" app/src/main/java/com/victor/victorcria/novo/core/Store.java
grep -q "K_INTENSITY" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q 'title.equals("Gradiente da imagem inferior")' app/src/main/java/com/victor/victorcria/novo/MainActivity.java
echo "verificar: OK 1.51"

# 1.52: graficos mandam na TRANSPARENCIA REAL das bordas — blur/
# ambiente sem alcance proprio invadindo os cantos (so faixa de
# transicao a*(1-a), ambiente minimo); sem botoes duplicados embaixo
grep -q "4f\*a\*(1f-a)" "$LG"
grep -q "layer==1?0.30f:0.06f" "$LG"
! grep -q "otherF" "$LG" || { echo "blur/ambiente com alcance proprio voltou (invade cantos)"; exit 1; }
! grep -q "topF" "$LG" || { echo "blur/ambiente dissolvendo antes da nitida voltou"; exit 1; }
grep -q "WavesBlur31.apply(blurred,18f)" "$LH"
grep -q "WavesBlur31.apply(ambient,28f)" "$LH"
! grep -q '"Predefinições"' "$LGS" || { echo "botoes duplicados embaixo voltaram"; exit 1; }
! grep -q "prow" "$LGS" || { echo "fileira de botoes duplicados voltou"; exit 1; }
echo "verificar: OK 1.52"

# 1.53: inferior ENCAIXADA embaixo/laterais como a capa em cima
# (base/laterais 0, foto ancorada na base, sem respiro final) e
# progressao do gradiente mais agressiva na transparencia
grep -q "DEF_INTENSITY=110" "$LG"
grep -q "K_FITTED" "$LG"
grep -q "c.bottom=0;c.left=0;c.right=0" "$LG"
grep -q "a\*a\*(3f-2f\*a)" "$LG"
grep -q "fitMatrix" "$LH"
grep -q "h-bh\*scale" "$LH"
grep -q "ScaleType.MATRIX" "$LH"
! grep -q "setScaleY" "$LH" || { echo "ampliacao blur/ambiente deslocando inferior das bordas voltou"; exit 1; }
grep -q "screenH\*0.50f" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q "hasLower?0:160" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
echo "verificar: OK 1.53"

# 1.54: roda de cores sem auto-reset (Cores nao se reconstroi pela
# propria gravacao; matiz grava so ao soltar) + cores dos botoes
# padrao do app inteiro (fundo/tema/neutro, config em Temas)
BC=app/src/main/java/com/victor/victorcria/novo/core/ButtonColors.java
BCS=app/src/main/java/com/victor/victorcria/novo/themes/ButtonColorSettings.java
test -f "$BC";test -f "$BCS"
grep -q 'title.equals("Cores")' app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "return ActionNet.T_THEME.equals(topic)||ActionNet.T_DATA.equals(topic);" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
! grep -q "saveHue(false)" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java || { echo "matiz gravando durante o giro voltou (auto-reset)"; exit 1; }
grep -q "st.saveHue(true); // matiz atual" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
grep -q "Ui.restylePill" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
grep -q 'FUNDO="fundo"' "$BC";grep -q 'TEMA="tema"' "$BC";grep -q 'NEUTRO="neutro"' "$BC"
grep -q 'st.s("bgphoto"' "$BC";grep -q "onColor" "$BC"
grep -q "buttonPalette=ButtonColors.palette" app/src/main/java/com/victor/victorcria/novo/core/Theme.java
grep -q "t.buttonColor(idx)" app/src/main/java/com/victor/victorcria/novo/core/Ui.java
grep -q "t.buttonPalette" app/src/main/java/com/victor/victorcria/novo/core/Icons.java
grep -q "Icons.icon(glyph,idx,t)" app/src/main/java/com/victor/victorcria/novo/core/PinterestMenu.java
grep -q "Icons.icon(glyph,idx,theme)" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "t.buttonColor(0)" app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
grep -q '"Cores dos botões"' app/src/main/java/com/victor/victorcria/novo/themes/*.java
grep -q "ButtonColors.KEY" app/src/main/java/com/victor/victorcria/novo/core/Store.java
grep -q "ButtonColors.KEY" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
! grep -q "g.setColor(t.dark?0xFFFFFFFF:0xFF111827)" app/src/main/java/com/victor/victorcria/novo/core/Ui.java || { echo "botao preto/branco fixo voltou"; exit 1; }
echo "verificar: OK 1.54"

# 1.55: inferior desce ate cobrir o rodape da tela (folga medida
# no layout real vira altura da vista; laterais/gradiente intactos)
grep -q "col.getHeight()-lowerView.getBottom()" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q "llp.height+=gap" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q "addOnLayoutChangeListener" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
echo "verificar: OK 1.55"

# 1.56: crash em Sites/qualquer pagina salva — interceptador do
# bloqueador roda FORA da UI e nao pode tocar na WebView (getUrl
# fora da thread da tela derrubava o processo em qualquer site)
SS=app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "AtomicReference<String> pageHost" "$SS"
grep -q "pageHost.set(hostOf(u))" "$SS"
grep -q "AtomicBoolean adBlock" "$SS"
grep -q "String ph=pageHost.get()" "$SS"
! grep -Eq '(^|[^A-Za-z])v\.getUrl\(\)' "$SS" || { echo "WebView tocada fora da UI no interceptador voltou (crash em sites)"; exit 1; }
grep -q "renderFails\[0\]>2" "$SS"
grep -q "reopenDestroyed" "$SS"
grep -q "SitesScreen.reopenDestroyed" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "SitesScreen.onPagePresented(nav.top" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
! grep -q "SitesScreen.pauseAll(false)" app/src/main/java/com/victor/victorcria/novo/MainActivity.java || { echo "WebView escondida retomando voltou"; exit 1; }
grep -q "browserFallback" "$SS"
grep -q '"fav:"+host' "$SS"
echo "verificar: OK 1.56"

# 1.57: pinca diminuindo nao pode empurrar a foto para fora da tela
# (zoom ancorado no foco + clampPan + assentamento ao soltar)
VS=app/src/main/java/com/victor/victorcria/novo/folders/ViewerScreen.java
grep -q "void clampPan()" "$VS"
grep -q "void settleZoom()" "$VS"
grep -q "tx=focusX-cx-ns\*(lastFocusX-cx-tx)/scale" "$VS"
grep -q "scale=ns;clampPan()" "$VS"
grep -q "tx+=mx;ty+=my;clampPan()" "$VS"
grep -q "lastDist=0;settleZoom()" "$VS"
! grep -q "scale=Math.max(1,Math.min(6,scale\*d/lastDist))" "$VS" || { echo "escala solta sem ancora/clamp voltou (foto some ao diminuir o zoom)"; exit 1; }
echo "verificar: OK 1.57"

# 1.58: retorno de site sem travadas duras fora de sincronismo —
# tela congelada no ato do toque cobre o retorno, restauracao
# escondida embaixo, revelacao so com o ponto estavel
grep -q "PixelCopy.request" "$SS"
grep -q "freezeForce\[0\]=true;freezePage.run()" "$SS"
grep -q "cover.setImageBitmap(frozen\[0\])" "$SS"
grep -q "covering\[0\]=true" "$SS"
grep -q "revealCover.run()" "$SS"
grep -q "history.scrollRestoration='manual'" "$SS"
grep -q "dest.equals(frozenUrl\[0\])" "$SS"
! grep -q "postDelayed(revealCover,2800)" "$SS" && { echo "capa de retorno sem teto (pode prender a tela)"; exit 1; } || true
grep -q "uiHandler.postDelayed(revealCover,2800)" "$SS"
echo "verificar: OK 1.58"

# 1.59: tocar na imagem inferior da inicial NAO abre as
# configuracoes dela — acesso so pelo + > Temas (tile e opcao
# do + de Temas); segurar segue o menu geral da imagem
HS=app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
! grep -q "lowerView.setOnClickListener" "$HS" || { echo "clique na imagem inferior abrindo configuracoes voltou"; exit 1; }
! grep -q "HomeLowerImage.build" "$HS" || { echo "inicial abrindo configuracoes da inferior voltou"; exit 1; }
grep -q "lowerView.setClickable(false)" "$HS"
grep -q 'ImageActions.attach(h,lowerView,lower,"homeLower")' "$HS"
grep -q '"Imagem inferior de início",0' app/src/main/java/com/victor/victorcria/novo/themes/*.java
grep -q '"Imagem inferior de início",0' app/src/main/java/com/victor/victorcria/novo/themes/*.java
echo "verificar: OK 1.59"

# 1.60: prioridade por BOTAO de nivel (Sem/Baixa/Media/Alta, sem
# digitar sufixo) + janela flutuante que abraca o conteudo e cabe
# na tela (fundo sem altura minima, teto pos-layout, teclado)
SN=app/src/main/java/com/victor/victorcria/novo/board/StudyingNow.java
grep -q "LEVEL_LABEL={\"Sem\",\"Baixa\",\"Média\",\"Alta\"}" "$SN"
grep -q "studyForm(h,\"Adicionar estudo\"" "$SN"
grep -q "studyItem(txt,lv)" "$SN"
grep -q "\"Sem prioridade\"" "$SN"
! grep -q "Ex.: mãos — alta" "$SN" || { echo "prioridade digitada no nome voltou"; exit 1; }
GP=app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
PB=app/src/main/java/com/victor/victorcria/novo/core/PopupBackdrop.java
grep -q "POPUP_FORM_MAX_DP=560" "$GP"
grep -q "POPUP_MAX_HEIGHT_PCT=72" "$GP"
grep -q "SOFT_INPUT_ADJUST_RESIZE" "$GP"
grep -q "wrapCustomIfNeeded(d,dm);refit(d,t,fside)" "$GP"
grep -q "styleActionButton" "$GP"
! grep -q "a.height=grid?side" "$GP" || { echo "quadrado vazio da janela voltou"; exit 1; }
grep -q "class StretchDrawable" "$PB"
grep -q "getIntrinsicHeight(){return -1;}" "$PB"
! grep -q "new BitmapDrawable" "$PB" || { echo "fundo com altura minima (vazio gigante) voltou"; exit 1; }
echo "verificar: OK 1.60"

# 1.61: carregamento de todas as paginas/funcoes (fila por
# visibilidade + cache disco + crossfade) e pagina escolhida no
# menu voltando ao MENU, nao a inicial
IL=app/src/main/java/com/victor/victorcria/novo/core/ImageLoader.java
grep -q "loadFor" "$IL"
grep -q "eligible(Request r)" "$IL"
grep -q "thumb-cache" "$IL"
grep -q "deliverBatched" "$IL"
grep -q "MAX_ACTIVE=2" "$IL"
! grep -q "WeakReference<Consumer" "$IL" || { echo "callback fraco de imagem voltou (imagem pode nunca chegar)"; exit 1; }
grep -q "ImageLoader.loadFor" app/src/main/java/com/victor/victorcria/novo/folders/ThumbBlendView.java
grep -q "ImageLoader.loadHiResFor" app/src/main/java/com/victor/victorcria/novo/board/BoardView.java # 1.73: prancheta em alta resolucao no carregador central
grep -q "Lane.INTERACTIVE" app/src/main/java/com/victor/victorcria/novo/folders/ViewerScreen.java
grep -q "Lane.INTERACTIVE" app/src/main/java/com/victor/victorcria/novo/books/PdfReaderScreen.java
grep -q "FAV_MEM" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "buttonPaletteCache" app/src/main/java/com/victor/victorcria/novo/core/ButtonColors.java
BS=app/src/main/java/com/victor/victorcria/novo/books/BooksScreen.java
PC=app/src/main/java/com/victor/victorcria/novo/books/PdfCoverCache.java
test -f "$PC"
grep -q "booksIndex" "$BS"
grep -q "TILE_BATCH" "$BS"
grep -q "refreshWhenIdle" "$BS"
grep -q "pdf-covers" "$PC"
grep -q "eligible(Request r)" "$PC"
! grep -q "POOL.execute" "$BS" || { echo "capa PDF FIFO voltou"; exit 1; }
grep -q "startsWith(\"booksIndex\")" app/src/main/java/com/victor/victorcria/novo/core/Store.java
grep -q "opensPage" app/src/main/java/com/victor/victorcria/novo/core/PlusOption.java
grep -q "PlusOption.page(name" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "o.opensPage" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "ImageLoader.wake" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
echo "verificar: OK 1.61"

# 1.62: pontos fracos da auditoria resolvidos sem quebrar o
# existente — backup em streaming (nada do zip inteiro em
# memoria), grades grandes virtualizadas com reciclagem e
# relatorio de falha proprio
BU=app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q "static Staged readZip" "$BU"
grep -q "backup-import-" "$BU"
grep -q "staged.cleanup()" "$BU"
grep -q "copyFile(data,tmp)" "$BU"
! grep -q "Map<String,byte\[\]>" "$BU" || { echo "backup lendo zip inteiro em memoria voltou"; exit 1; }
VG=app/src/main/java/com/victor/victorcria/novo/core/VirtualGrid.java
test -f "$VG"
grep -q "OVERSCAN_PX" "$VG"
grep -q "pool.pollFirst()" "$VG"
grep -q "indexOf=new IdentityHashMap" "$VG"
! grep -q "v.setTag(i)" "$VG" || { echo "indice na tag da vista (conflita com token do ImageLoader)"; exit 1; }
grep -q "addOnScrollChangedListener" "$VG"
! grep -q "scroller.setOnScrollChangeListener" "$VG" || { echo "grade virtual roubando ouvinte da pagina"; exit 1; }
FS=app/src/main/java/com/victor/victorcria/novo/folders/FoldersScreen.java
grep -q "VIRTUAL_MIN=60" "$FS"
grep -q "addThumbsVirtual" "$FS"
grep -q "imgs.size()>VIRTUAL_MIN" "$FS"
grep -q "FoldersScreen.VIRTUAL_MIN" app/src/main/java/com/victor/victorcria/novo/folders/FolderSelect.java
CR=app/src/main/java/com/victor/victorcria/novo/core/CrashReport.java
test -f "$CR"
grep -q "setDefaultUncaughtExceptionHandler" "$CR"
grep -q "prev.uncaughtException" "$CR"
grep -q "CrashReport.install(this)" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "CrashReport.offerIfAny(this)" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "Relatório de falha" app/src/main/java/com/victor/victorcria/novo/extras/ExtraScreens.java
echo "verificar: OK 1.62"

# 1.63: tela de funcao abre inteira e REABRE ao voltar ao menu —
# sem trava permanente no tile do menu retido (1.61) e animacao
# padrao de entrada/saida sincronizada sem sobrescrever
MO=app/src/main/java/com/victor/victorcria/novo/core/Motion.java
MA=app/src/main/java/com/victor/victorcria/novo/MainActivity.java
! grep -q "setTag(Boolean.TRUE)" "$MA" || { echo "trava permanente no tile do menu voltou (pagina nao reabre)"; exit 1; }
grep -q "crossFadeGen" "$MO"
grep -q "pageTransitionRemainingMs" "$MO"
grep -q "cancelPageTransition" "$MO"
grep -q "Motion.cancelPageTransition(content)" "$MA"
grep -q "if(!stale(top))return;" "$MA"
grep -q "Motion.pageTransitionRemainingMs()" "$MA"
grep -q "scheduleNetRebuild" "$MA"
echo "verificar: OK 1.63"

# 1.64: transicao de pagina sem fantasma (video dele: Cores/Inspiracao
# sobre o menu Funcoes) — relogio UNICO sequencial: antiga sai na
# primeira metade, nova entra na segunda, nunca as duas visiveis;
# navegar no meio assenta a anterior; escudo segura toque no fade
grep -q "pageAnimator" "$MO"
grep -q "t<0.5f" "$MO"
grep -q "applyExit(gone,style,dir,slide" "$MO"
grep -q "next.setAlpha(0f)" "$MO"
grep -q "shield.setClickable(true)" "$MO"
grep -q "previewPageTransition" "$MO"
! grep -q "gone.animate().alpha(1f)" "$MO" || { echo "antiga solida sob a nova voltou (fantasma)"; exit 1; }
echo "verificar: OK 1.64"

# 1.65: pacote de mascote de pausas REMOVIDO a pedido dele (tela,
# emocoes instalaveis e opcoes no + do Perfil/Pranchetas/Estatisticas);
# fica SO a janela flutuante de aviso de pausa (profile/PauseNotice,
# chamada pelo tempo de estudo, com +5 min).
test ! -f app/src/main/java/com/victor/victorcria/novo/profile/PauseMascot.java || { echo "PauseMascot voltou"; exit 1; }
test -f app/src/main/java/com/victor/victorcria/novo/profile/PauseNotice.java
grep -q "PauseNotice.show" app/src/main/java/com/victor/victorcria/novo/profile/ProfileScreen.java
grep -q 'setTitle("Pausa")' app/src/main/java/com/victor/victorcria/novo/profile/PauseNotice.java
grep -q '"+5 min"' app/src/main/java/com/victor/victorcria/novo/profile/PauseNotice.java
! grep -Rq "PauseMascot\|pauseMascots\|Mascote de pausas" app/src/main/java || { echo "mascote de pausas voltou ao codigo"; exit 1; }
echo "verificar: OK 1.65"

# 1.66: itens invisiveis removidos e sem gerar de novo; GIF mascote
# removido; janela flutuante de vidro fosco elegante SEM tiles
PI=app/src/main/java/com/victor/victorcria/novo/core/PhantomItems.java
test -f "$PI"
grep -q "validImage(String path,boolean deep)" "$PI"
grep -q "cleanFolderImages" "$PI"
grep -q "cleanBoardImages" "$PI"
grep -q "boardKeep:" "$PI"
grep -q "PhantomItems.cleanAll(store,false)" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q 'ActionNet.io("phantom:clean"' app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "PhantomItems.cleanAll(st,true)" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
! grep -q 'boards.add("Prancheta 1");st.list("boards",boards)' app/src/main/java/com/victor/victorcria/novo/board/BoardScreen.java || { echo "prancheta vazia automatica voltou"; exit 1; }
! grep -q 'folders.add("Referências");st.list("folders",folders)' app/src/main/java/com/victor/victorcria/novo/board/BoardImport.java || { echo "pasta vazia automatica voltou"; exit 1; }
! grep -Rq '"GIF mascote"\|"Remover mascote"\|pickFile(34\|code==34\|st.s("mascot"' app/src/main/java || { echo "GIF mascote voltou"; exit 1; }
grep -q 'st.p.contains("mascot")' "$PI" # migracao apaga a chave antiga
GP=app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
! grep -q "cellGlass" "$GP" || { echo "tile dentro da janela flutuante voltou"; exit 1; }
grep -q "e.setBackgroundColor(Color.TRANSPARENT); // campo sem tile" "$GP"
grep -q "b.setBackgroundColor(Color.TRANSPARENT);" "$GP"
grep -q "Ui.readableShadow(b,t)" "$GP"
grep -q "PILL_POPUP_TAG" app/src/main/java/com/victor/victorcria/novo/core/Ui.java
grep -q "LinearGradient(0,0,0,fh" app/src/main/java/com/victor/victorcria/novo/core/PopupBackdrop.java
echo "verificar: OK 1.66"

# 1.67: texto adaptativo fora de vez; velocidade condizente com o
# valor selecionado no app inteiro (um relogio so: core/Motion)
test ! -f app/src/main/java/com/victor/victorcria/novo/core/AdaptiveTextView.java
test ! -f app/src/main/java/com/victor/victorcria/novo/core/Backdrop.java
! grep -Rq "AdaptiveTextView\|Backdrop\.register\|Backdrop\.luminanceBehind\|luminanceBehind" app/src/main/java || { echo "texto adaptativo voltou"; exit 1; }
MO=app/src/main/java/com/victor/victorcria/novo/core/Motion.java
grep -q "public static double factor(int cat)" "$MO"
grep -q "Math.max(16,Math.min(8000,d))" "$MO"
! grep -q "Math.max(60,Math.min(1600" "$MO" || { echo "piso/teto distorcendo velocidade voltou"; exit 1; }
grep -q "windowStyleRes(d.getContext())" "$MO"
grep -q "animRes(a,CAT_PAGES,true)" "$MO"
! grep -q "android.R.style.Animation_Dialog" "$MO" || { echo "animacao de janela fixa do sistema voltou"; exit 1; }
for ms in 80 107 142 160 213 284 320 427 569 640 853 1280; do
  test -f "app/src/main/res/anim/fade_in_$ms.xml" || { echo "fade_in_$ms sumiu"; exit 1; }
  test -f "app/src/main/res/anim/fade_out_$ms.xml" || { echo "fade_out_$ms sumiu"; exit 1; }
  grep -q "WindowAnim_$ms" app/src/main/res/values/styles.xml || { echo "WindowAnim_$ms sumiu"; exit 1; }
done
grep -q "inertia.setDuration(Motion.duration(Motion.CAT_MEDIA,650))" app/src/main/java/com/victor/victorcria/novo/board/BoardView.java
! grep -q "inertia.setDuration(650)" app/src/main/java/com/victor/victorcria/novo/board/BoardView.java || { echo "inercia fixa voltou"; exit 1; }
grep -q "Motion.generalFactor()" app/src/main/java/com/victor/victorcria/novo/home/CoverWaves.java
! grep -Rq "Motion.fadeIn(tile)" app/src/main/java || { echo "fade proprio de tile dessincronizado voltou"; exit 1; }
! grep -q "Math.max(60,Motion.duration" app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java || { echo "piso de 60ms na revelacao do site voltou"; exit 1; }
# nenhuma duracao de animacao fixa fora do relogio unico
! grep -Rn "setDuration([0-9]" app/src/main/java --include="*.java" | grep -v "core/Motion.java" | grep -q . || { echo "duracao fixa fora de core/Motion"; grep -Rn "setDuration([0-9]" app/src/main/java --include="*.java" | grep -v "core/Motion.java"; exit 1; }
echo "verificar: OK 1.67"

# 1.68: lote direto no + do site (app/galeria/aparelho), miniaturas
# selecionadas sempre visiveis, mesmo lote nas pastas baixadas,
# capas PDF pre-aquecidas/sincronas e fontes FONTES/nova/instalar
SS=app/src/main/java/com/victor/victorcria/novo/sites/SitesScreen.java
grep -q "Baixar em lote as imagens lidas" "$SS"
grep -q "Selecionar imagens lidas manualmente" "$SS"
grep -q "Baixar pasta do Pinterest" "$SS"
grep -q "updatePlusForView" "$SS"
grep -q "Galeria do celular · Pictures/VICTOR CRIA" "$SS"
grep -q "Escolher pasta do aparelho" "$SS"
grep -q "Dest.gallery" "$SS"
grep -q "Salvar site de fontes" "$SS"
grep -q "FONTES na memória interna" "$SS"
grep -q "Criar nova pasta na memória interna" "$SS"
grep -q "Instalar fonte no app" "$SS"
grep -q "collectFontLinks" "$SS"
test -f app/src/main/java/com/victor/victorcria/novo/core/DeviceFolders.java
grep -q "pickFolderTree" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "og:image" app/src/main/java/com/victor/victorcria/novo/sites/ImageCollector.java
grep -q "Selecionadas para baixar:" app/src/main/java/com/victor/victorcria/novo/sites/ImagePickerScreen.java
grep -q "THUMB_WAITERS" app/src/main/java/com/victor/victorcria/novo/sites/ImagePickerScreen.java
grep -q "Baixar/exportar selecionadas em lote" app/src/main/java/com/victor/victorcria/novo/folders/FolderSelect.java
grep -q "exportToGalleryFolder" app/src/main/java/com/victor/victorcria/novo/core/ImageActions.java
grep -q "public static void prewarm" app/src/main/java/com/victor/victorcria/novo/books/BooksScreen.java
grep -q "BooksScreen.prewarm(this)" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "step\[0\].doFrame(0)" app/src/main/java/com/victor/victorcria/novo/books/BooksScreen.java
grep -q "static void prewarm" app/src/main/java/com/victor/victorcria/novo/books/PdfCoverCache.java
grep -q "fontSites" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
echo "verificar: OK 1.68"

# 1.69: "Retornar ao app" sai direto sem andar no historico do
# site (Instagram nao executava, Google Imagens retrocedia) e
# capas de PDF sem atraso: promocao do prewarm, lane interativa
# p/ capa na tela, longe da tela nao renderiza, scan atrasado
grep -q "void leavePage(View v)" app/src/main/java/com/victor/victorcria/novo/core/Host.java
grep -q "public void leavePage(View v)" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "Runnable returnToApp" "$SS"
grep -q "h.leavePage(f)" "$SS"
! grep "h\.back();" "$SS" | grep -v "public void back(){h.back();}" | grep -q . || { echo "retornar ao app voltou a andar no historico do site"; exit 1; }
PC=app/src/main/java/com/victor/victorcria/novo/books/PdfCoverCache.java
grep -q "r.prewarm=false; // vista na tela promove" "$PC"
grep -q "ACTIVE.get(key)" "$PC"
grep -q "ActionNet.interactive(null" "$PC"
grep -q "MAX_ACTIVE=4" "$PC"
grep -q "waiterState" "$PC"
grep -q "prewarmCap" "$PC"
! grep -q "500000+r.seq" "$PC" || { echo "prewarm depriorizado voltou"; exit 1; }
BS=app/src/main/java/com/victor/victorcria/novo/books/BooksScreen.java
grep -q "ActionNet.uiDelayed(col,1200" "$BS"
grep -q "col.post(PdfCoverCache::wake)" "$BS"
echo "verificar: OK 1.69"

# 1.70 planilha: transicoes sincronizadas c/ opcoes, claro gelo/
# escuro prata, icones/botoes sem tile/borda so forma + sombra 50%,
# ZArchiver internos + nativo so backup, sites conteudo Pinterest,
# ordem das misturas, livros organizacoes, temas por pagina +
# paleta gerada inteligente, foto perfil formato/tamanho/borda
MO=app/src/main/java/com/victor/victorcria/novo/core/Motion.java
grep -q "animTransitionStyle" "$MO"
grep -q "crossFade(ViewGroup parent,View next,boolean forward)" "$MO"
for st in sequencial deslize zoom desvanecer; do grep -q "$st" app/src/main/java/com/victor/victorcria/novo/themes/AnimSpeed.java || { echo "transicao $st sumiu"; exit 1; }; done
test -f app/src/main/res/anim/slide_in_320.xml
test -f app/src/main/res/anim/zoom_in_320.xml
grep -q "WindowAnimSlide_320" app/src/main/res/values/styles.xml
grep -q "ThemeIdentity.bg(dark)" app/src/main/java/com/victor/victorcria/novo/core/Theme.java
grep -q "BG_DARK=0xFF0D0218" app/src/main/java/com/victor/victorcria/novo/core/ThemeIdentity.java
! grep -q "drawRoundRect" app/src/main/java/com/victor/victorcria/novo/core/Icons.java || { echo "tile de icone voltou"; exit 1; }
grep -q "TEXT_SHADOW_ALPHA" app/src/main/java/com/victor/victorcria/novo/core/Ui.java
grep -q "ru.zdevs.zarchiver" app/src/main/java/com/victor/victorcria/novo/core/InternalFiles.java
grep -q "ZArchiver não encontrado" app/src/main/java/com/victor/victorcria/novo/MainActivity.java
grep -q "sitesLayout" "$SS"
grep -q "site-snaps" "$SS"
grep -q "Organização dos sites" "$SS"
grep -q "Ordem das cores" app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
grep -q "booksLayout" "$BS"
for lo in grade2 grade3 grade4 grade6 lista pinterest; do grep -q "$lo" "$BS" || { echo "livros $lo sumiu"; exit 1; }; done
test -f app/src/main/java/com/victor/victorcria/novo/themes/ThemeSections.java
test -f app/src/main/java/com/victor/victorcria/novo/themes/AppPaletteSettings.java
grep -q "themePalette" app/src/main/java/com/victor/victorcria/novo/colors/PalettesScreen.java
test -f app/src/main/java/com/victor/victorcria/novo/core/ProfilePhotoView.java
test -f app/src/main/java/com/victor/victorcria/novo/themes/ProfilePhotoSettings.java
grep -q "profileBorderHue" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q "animTransitionStyle" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
echo "verificar: OK 1.70"

# 1.71 foto de perfil na frente e nitida: sombra com pincel
# proprio, foto sempre opaca, bringToFront inicial/perfil
PP=app/src/main/java/com/victor/victorcria/novo/core/ProfilePhotoView.java
grep -q "shadowPaint" "$PP"
grep -q "paint.setAlpha(255)" "$PP"
grep -q "c.drawPath(path,shadowPaint)" "$PP"
! grep -q "c.drawPath(path,paint)" "$PP" || { echo "sombra voltou ao pincel da foto (alfa vaza)"; exit 1; }
grep -q "prof.bringToFront()" app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
grep -q "prof.bringToFront()" app/src/main/java/com/victor/victorcria/novo/profile/ProfileScreen.java
echo "verificar: OK 1.71"

# 1.72 Sites salvos: Conteudo Pinterest padrao + miniatura de
# conteudo gerada sozinha p/ site sem snapshot (print: so icone)
grep -q "sitesLayout172" "$SS"
grep -q 'st.s("sitesLayout","conteudo")' "$SS"
grep -q "Conteúdo · Pinterest (padrão)" "$SS"
! grep -q 'st.s("sitesLayout","logo")' "$SS" || { echo "Sites voltou p/ Logo como padrao"; exit 1; }
grep -q "ensureContentThumb" "$SS"
grep -q "contentImageCandidates" "$SS"
grep -q "og:image" "$SS"
grep -q "sitesnaptry:" "$SS"
grep -q "snapshotKey" "$SS"
grep -q "getLocationInWindow" "$SS"
! grep -q "wv.getLocationOnScreen" "$SS" || { echo "PixelCopy voltou p/ coordenada da tela"; exit 1; }
grep -q "isBlankFrame" "$SS"
grep -q "drawFallback" "$SS"
grep -q "postDelayed(freezePage,2200)" "$SS"
grep -q "sitesLayout172" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
echo "verificar: OK 1.72"

# 1.73 prancheta em alta resolucao: sem teto de miniatura (384px
# no POCO pixelava no zoom), sem disco recomprimido, decode pelo
# tamanho na tela (item x zoom, faixas ate 3200)
BV=app/src/main/java/com/victor/victorcria/novo/board/BoardView.java
IL=app/src/main/java/com/victor/victorcria/novo/core/ImageLoader.java
grep -q "loadHiResFor" "$BV"
grep -q "cachedHiRes" "$BV"
grep -q "BUCKETS={512,1024,1536,2048,2560,3200}" "$BV"
! grep -q "ImageLoader.loadFor(this,path,bucket" "$BV" || { echo "prancheta voltou p/ decode de miniatura (pixelado no zoom)"; exit 1; }
! grep -q "need<=360?360:need<=720?720:1080" "$BV" || { echo "teto 1080 da prancheta voltou"; exit 1; }
grep -q "loadHiResFor" "$IL"
grep -q "hiWanted" "$IL"
grep -q "if(!job.hi){bmp=readDisk" "$IL"
grep -q "!job.hi&&job.wanted<=900" "$IL"
grep -q "createScaledBitmap" app/src/main/java/com/victor/victorcria/novo/core/Ui.java
echo "verificar: OK 1.73"

# 1.74 prancheta sem piscar no zoom: bitmap mostrado em referencia
# forte, upgrade so com gesto assentado, troca atomica p/ maior
grep -q "LinkedHashMap<String,Bitmap> shown" "$BV"
grep -q "void upgradeVisible()" "$BV"
grep -q "postDelayed(settleRun,220)" "$BV"
grep -q "scheduleUpgrade();}}" "$BV"
grep -q "carried.addAll(o.waiters)" "$IL"
# 1.82: admissao virou teto por tipo (miniatura /3; hi-res de
# exibicao ate 20MB e 2/3 do cache) - gigante da prancheta
# continua fora do LRU, referencia forte dela intacta.
grep -q "bmp.getByteCount()<=admit" "$IL"
grep -q ":CACHE.maxSize()/3;" "$IL"
echo "verificar: OK 1.74"

# 1.75 desfoque real regulavel das janelas flutuantes + sombra 50%:
# regulador em Temas > App inteiro > Janelas flutuantes, chave no
# backup com clamp, intensidade manda no PopupBackdrop e no raio
# do sistema; sombra desfocada a 50% atras de cada janela.
grep -q "popupBlur" app/src/main/java/com/victor/victorcria/novo/core/Theme.java
grep -q "clampPopupBlur" app/src/main/java/com/victor/victorcria/novo/core/PopupBackdrop.java
grep -q "POPUP_SHADOW_ALPHA=0x80" app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
grep -q "setOutlineAmbientShadowColor" app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
grep -q "Janelas flutuantes" app/src/main/java/com/victor/victorcria/novo/themes/ThemeSections.java
grep -q "popupBlur" app/src/main/java/com/victor/victorcria/novo/themes/PopupBlurSettings.java
grep -q '"popupBlur"' app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
echo "verificar: OK 1.75"

# 1.76 Aulas no app escolhido (Morphe): escolha unica guardada,
# abertura direta na mesma pilha (voltar retorna), fallback seletor,
# estado da pagina guardado, queries minimos sem permissao nova.
LL=app/src/main/java/com/victor/victorcria/novo/extras/LessonLauncher.java
grep -q "lessonsAppPkg" "$LL"
grep -q "queryIntentActivities" "$LL"
grep -q "createChooser" "$LL"
grep -q "Limpar padrão" "$LL"
! grep -q "addFlags(Intent.FLAG_ACTIVITY_NEW_TASK" "$LL" || { echo "Aulas com NEW_TASK: voltar nao retorna a pagina"; exit 1; }
grep -q "LessonLauncher.open" app/src/main/java/com/victor/victorcria/novo/extras/ExtraScreens.java
grep -q "lessonsQuery" app/src/main/java/com/victor/victorcria/novo/extras/ExtraScreens.java
grep -q "lessonsScroll" app/src/main/java/com/victor/victorcria/novo/extras/ExtraScreens.java
grep -q '"lessonsAppPkg"' app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q "validPkg" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q 'android:host="www.youtube.com"' app/src/main/AndroidManifest.xml
! grep -q "QUERY_ALL_PACKAGES" app/src/main/AndroidManifest.xml || { echo "QUERY_ALL_PACKAGES proibido"; exit 1; }
echo "verificar: OK 1.76"

# 1.77 organizacao profissional sem mudar comportamento: mapa de
# arquitetura presente e cobrindo os pacotes, consistencia de versao
# (versao.txt = README = LEIA-ME = eco final desta trava) e imports
# mortos removidos nao voltam.
test -f ARQUITETURA.md || { echo "falta ARQUITETURA.md"; exit 1; }
for p in core home folders board sites colors books themes profile backup extras; do
 grep -q "\`$p/\`" ARQUITETURA.md || { echo "ARQUITETURA.md sem pacote $p"; exit 1; }
done
read -r VC VN < tools/versao.txt
grep -q "^# VICTOR CRIA $VN" README.md || { echo "README fora da versao $VN"; exit 1; }
grep -q "Snapshot completo do app em \*\*$VN / versionCode $VC\*\*" LEIA-ME-PARA-OUTRA-IA.md || { echo "LEIA-ME fora da versao $VN/$VC"; exit 1; }
! grep -q "import java.io.File;" app/src/main/java/com/victor/victorcria/novo/extras/ExtraScreens.java || { echo "import morto voltou (ExtraScreens)"; exit 1; }
! grep -q "import android.graphics.Bitmap;" app/src/main/java/com/victor/victorcria/novo/themes/HomeLowerImage.java || { echo "import morto voltou (HomeLowerImage)"; exit 1; }
! grep -q "import java.util.Collections;" app/src/main/java/com/victor/victorcria/novo/sites/AdBlock.java || { echo "import morto voltou (AdBlock)"; exit 1; }
! grep -q "import android.graphics.Typeface;" app/src/main/java/com/victor/victorcria/novo/core/Motion.java || { echo "import morto voltou (Motion)"; exit 1; }
grep -q 'read -r DEF_CODE DEF_NAME < "$ROOT/tools/versao.txt"' tools/build-apk.sh || { echo "build-apk com versao fixa defasada"; exit 1; }
echo "verificar: OK 1.77"

# Correcao de CI (sem versao nova, app 1.77 intacto): a trava roda
# antes do build no GitHub Actions e os PNGs do icone nao sao
# arquivos do repo (viajam em tools/icones-launcher.tar.gz.b64).
# A trava restaura os faltantes no inicio, como o build-ci.sh;
# sem isso checkout limpo reprova "falta icone mdpi".
grep -q "icones-launcher.tar.gz.b64" tools/verificar.sh || { echo "trava sem restaurar icones do pacote b64"; exit 1; }
grep -q "icones-launcher.tar.gz.b64" tools/build-ci.sh || { echo "build-ci sem restaurar icones do pacote b64"; exit 1; }
echo "verificar: OK icones CI"

# 1.78 mesclas de Cores como cartoes de receita (referencia dele):
# nome da receita, pontinhos numerados na ordem, formula com hex e
# pesos, resultado = media ponderada exata da formula; grade 2
# colunas, no maximo 6 receitas, sem voltar a grade antiga de pares
# soltos (1+2) nem a reconstruir a pagina no giro.
CS=app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
grep -q "Mesclas desta combinação" "$CS"
grep -q "Todas · partes iguais" "$CS"
grep -q "Primeira dobrada" "$CS"
grep -q "Última dobrada" "$CS"
grep -q "Primeira + última" "$CS"
grep -q "static List<Recipe> recipes(int n)" "$CS"
grep -q "static int weightedMix(int\[\] cols,Recipe r)" "$CS"
grep -q "static String recipeFormula(int\[\] cols,Recipe r)" "$CS"
grep -q "Ui.grid(c,out,mx,2)" "$CS"
grep -q "for(MixCard card:st.mixCards)card.set(cols)" "$CS"
! grep -q "Mesclas (até 6)" "$CS" || { echo "grade antiga de mesclas voltou"; exit 1; }
! grep -q "mixSwatches" "$CS" || { echo "mescla antiga sem receita voltou"; exit 1; }
grep -q "cartões de receita" app/src/main/java/com/victor/victorcria/novo/extras/ExtraScreens.java
grep -q "Cores — feito" PEDIDOS.md
echo "verificar: OK 1.78"

# 1.79 paleta da imagem: espacos de coleta so com cores
# reais detectadas (teto antigo de 8 deixava cor distinta de
# fora) + cartoes de mistura da paleta no mesmo MixCard da roda.
PE=app/src/main/java/com/victor/victorcria/novo/colors/PaletteExtractor.java
grep -q "public static final int MAX_COLORS=20" "$PE"
! grep -q "MAX_COLORS=8" "$PE" || { echo "teto antigo de 8 cores voltou"; exit 1; }
grep -q "static final int MIN_DISTANCE=42" "$PE"
grep -q "static final int FILL_DISTANCE=24" "$PE"
grep -q "pick(sorted,out,MIN_DISTANCE)" "$PE"
grep -q "pick(sorted,out,FILL_DISTANCE)" "$PE"
grep -q "decode(c,uri,256)" "$PE"
grep -q "Misturas da paleta da imagem" app/src/main/java/com/victor/victorcria/novo/colors/ImagePaletteScreen.java
grep -q "static List<Recipe> paletteRecipes(int n)" "$CS"
grep -q "Principais · partes iguais" "$CS"
grep -q "ColorsScreen.paletteRecipes(arr.length)" app/src/main/java/com/victor/victorcria/novo/colors/ImagePaletteScreen.java
grep -q "ColorsScreen.MixCard card=new ColorsScreen.MixCard(c,t,r)" app/src/main/java/com/victor/victorcria/novo/colors/ImagePaletteScreen.java
grep -q "até 20 cores coletadas" app/src/main/java/com/victor/victorcria/novo/extras/ExtraScreens.java
grep -q "Cores — feito (1.88)" PEDIDOS.md
echo "verificar: OK 1.79"

# 1.80 janelas flutuantes na proporcao da referencia dele:
# 88% largura, canto 36dp, opcoes que nao cabem miram 64% da
# altura com rolagem interna da grade; blur SO dentro da
# janela (atras/fora nitido, sem veu/dim); conteudo pequeno
# abraca o que tem.
GP=app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
PB=app/src/main/java/com/victor/victorcria/novo/core/PopupBackdrop.java
grep -q "POPUP_WIDTH_PCT=88" "$GP"
grep -q "POPUP_RADIUS_DP=36" "$GP"
grep -q "POPUP_OPTIONS_HEIGHT_PCT=64" "$GP"
grep -q "dm.widthPixels\*POPUP_WIDTH_PCT/100" "$GP"
grep -q "screenH\*POPUP_OPTIONS_HEIGHT_PCT/100" "$GP"
grep -q "lp.height=Math.min(contentH,gridCap)" "$GP"
grep -q "grid.setSmoothScrollbarEnabled(true)" "$GP"
grep -q "OVER_SCROLL_IF_CONTENT_SCROLLS" "$GP"
grep -q "wrapCustomIfNeeded" "$GP"
grep -q "a.dimAmount=0f" "$GP"
grep -q "a.flags&=~WindowManager.LayoutParams.FLAG_DIM_BEHIND" "$GP"
! grep -q "flags|=.*FLAG_DIM_BEHIND" "$GP" || { echo "veu/dim atras da janela voltou"; exit 1; }
grep -q "GlassPopup.POPUP_RADIUS_DP" "$PB"
grep -q "App inteiro — feito (1.89)" PEDIDOS.md
echo "verificar: OK 1.80"

# 1.81 CORRECAO TOTAL das janelas (relato dele: na 1.80 nenhuma
# janela de nenhuma pagina mudou). Causa: largura 94%->88% e
# altura igual nas opcoes comuns, e o blur nao mudou - veu
# 60%/80% sobre captura borrada ate virar cor chapada + vidro
# 95% opaco atras do decor escondiam o desfoque. Agora veu leve
# (35%/50%), captura 1/4 e fundo da janela transparente: o
# desfoque aparece dentro de TODA janela, atras/fora nitido.
# REGRA PERMANENTE: atualizacao de janela e TOTAL ou nao e -
# nenhuma janela fora do caminho unico Motion->GlassPopup.
grep -q "BACKDROP_TINT_DARK=0x590D0218" "$PB" || { echo "veu escuro pesado voltou (esconde o blur)"; exit 1; }
grep -q "BACKDROP_TINT_LIGHT=0x80FBF7FF" "$PB" || { echo "veu claro pesado voltou (esconde o blur)"; exit 1; }
! grep -q "0x990D0218\|0xCCFBF7FF" "$PB" || { echo "veu antigo da 1.80 voltou"; exit 1; }
! grep -q "SCALE=0.25f" "$PB" || { echo "captura reduzida simulada voltou (1.85)"; exit 1; }
grep -q "PopupBackdrop.veil(t," "$GP" || { echo "veu leve arredondado da janela sumiu (1.85)"; exit 1; }
# Nenhuma janela fora do caminho unico, em pagina nenhuma:
if grep -rn --include='*.java' -E "new (Dialog|PopupWindow|BottomSheetDialog|DatePickerDialog|TimePickerDialog)\\(" app/src/main/java | grep -q .; then echo "janela fora do caminho unico (Dialog/PopupWindow proprio)"; exit 1; fi
if grep -rn --include='*.java' "\\.show()" app/src/main/java | grep -v "core/Motion.java" | grep -v "Toast" | grep -q .; then echo "janela aberta fora do Motion.showDialog/showProgress"; exit 1; fi
if grep -rn "new AlertDialog.Builder" app/src/main/java | grep -v "Motion.showDialog(new AlertDialog.Builder" | grep -v "AlertDialog.Builder b=new AlertDialog.Builder" | grep -q .; then echo "AlertDialog fora do caminho unico"; exit 1; fi
if grep -rn "new ProgressDialog" app/src/main/java | grep -vq .; then :; fi
for f in $(grep -rl "new ProgressDialog" app/src/main/java); do grep -q "Motion.showProgress" "$f" || { echo "progresso fora do caminho unico: $f"; exit 1; }; done
grep -q "atualizacao de" "$GP" && grep -q "TOTAL ou nao e" "$GP" || { echo "regra permanente da janela total sumiu do GlassPopup"; exit 1; }
grep -q "TOTAL ou nao e" ARQUITETURA.md || { echo "regra permanente da janela total sumiu da ARQUITETURA"; exit 1; }
grep -q "TOTAL ou nao e" LEIA-ME-PARA-OUTRA-IA.md || { echo "regra permanente da janela total sumiu do LEIA-ME"; exit 1; }
echo "verificar: OK 1.81"

# 1.82 capa do Perfil ate a linha magenta (fim de "Estudando
# agora", ~62% da tela) com alfa REAL + qualidade hi-res
# TOTAL. Causa da qualidade: capa Perfil/Inicial e imagem
# inferior pediam 1200-1600px pelo carregador de miniaturas,
# cortado p/ 384px no POCO (thumbCap) e servido do cache em
# disco JPEG 82/RGB_565. Agora hi-res em todos os lugares
# onde capa/inferior/foto aparecem, sem veu nem corte seco.
PR=app/src/main/java/com/victor/victorcria/novo/profile/ProfileScreen.java
HS=app/src/main/java/com/victor/victorcria/novo/home/HomeScreen.java
IL=app/src/main/java/com/victor/victorcria/novo/core/ImageLoader.java
CF=app/src/main/java/com/victor/victorcria/novo/home/CoverFadeView.java
grep -q "COVER_END_SCREEN_FRACTION=0.62f" "$PR" || { echo "capa do Perfil sem o limite de 62% da linha magenta"; exit 1; }
grep -q "COVER_FADE_START=0.48f" "$PR" || { echo "capa do Perfil sem esmaecimento gradativo ate o limite"; exit 1; }
grep -q "new CoverFadeView(c)" "$PR" || { echo "capa do Perfil fora da vista de alfa real"; exit 1; }
grep -q "cover.setFadeStart(COVER_FADE_START)" "$PR" || { echo "capa do Perfil sem fade configurado"; exit 1; }
grep -q "studyAnchorTile.addOnLayoutChangeListener" "$PR" || { echo "limite da capa nao mede o fim real de Tempo de estudo (1.84)"; exit 1; }
grep -q "stack.addView(col" "$PR" || { echo "conteudo do Perfil nao esta na frente da capa"; exit 1; }
grep -q "return Ui.scroll(c,stack)" "$PR" || { echo "capa do Perfil fora da rolagem (fixa atras)"; exit 1; }
! grep -q "GradientDrawable" "$PR" || { echo "veu de cor sobre a capa do Perfil voltou"; exit 1; }
! grep -q "ImageLoader.into" "$PR" || { echo "capa do Perfil voltou p/ miniatura"; exit 1; }
grep -q "public void setFadeStart(float f)" "$CF" || { echo "CoverFadeView sem fadeStart configuravel"; exit 1; }
grep -q "h\*fadeStart" "$CF" || { echo "mascara da capa nao usa fadeStart"; exit 1; }
grep -q "PorterDuff.Mode.DST_IN" "$CF" || { echo "alfa real DST_IN da capa sumiu"; exit 1; }
grep -q "public static final int DISPLAY_MAX=2560" "$IL" || { echo "DISPLAY_MAX hi-res sumiu/mudou"; exit 1; }
grep -q "public static final int PROFILE_MAX=768" "$IL" || { echo "PROFILE_MAX hi-res sumiu/mudou"; exit 1; }
grep -q "Math.min(20\*1024\*1024,CACHE.maxSize()\*2/3)" "$IL" || { echo "hi-res de exibicao fora do cache (pisca/redecodifica)"; exit 1; }
# TOTAL: cada lugar onde capa/inferior/foto aparece, hi-res.
for f in "$PR" "$HS" app/src/main/java/com/victor/victorcria/novo/themes/HomeLowerImage.java app/src/main/java/com/victor/victorcria/novo/themes/LowerGradientSettings.java; do
 grep -q "ImageLoader.DISPLAY_MAX" "$f" || { echo "imagem grande fora do hi-res TOTAL: $f"; exit 1; }
 grep -q "loadHiResFor" "$f" || { echo "imagem grande sem loadHiResFor: $f"; exit 1; }
done
for f in "$PR" "$HS" app/src/main/java/com/victor/victorcria/novo/themes/ProfilePhotoSettings.java; do
 grep -q "ImageLoader.PROFILE_MAX" "$f" || { echo "foto de perfil fora do hi-res TOTAL: $f"; exit 1; }
done
# (amostra de 256px p/ cor das ondas nao e exibicao: fica)
! grep -q 'loadAsync(st.s("cover",""),1600' "$HS" || { echo "capa da Inicial voltou p/ miniatura"; exit 1; }
! grep -q "loadAsync(lower," "$HS" || { echo "imagem inferior voltou p/ miniatura"; exit 1; }
! grep -q 'loadAsync(st.s("profile"' "$HS" || { echo "foto da Inicial voltou p/ miniatura"; exit 1; }
! grep -q "ImageLoader.load(cur,1200" app/src/main/java/com/victor/victorcria/novo/themes/HomeLowerImage.java || { echo "previa da inferior voltou p/ miniatura"; exit 1; }
! grep -q "ImageLoader.load(path,1200" app/src/main/java/com/victor/victorcria/novo/themes/LowerGradientSettings.java || { echo "previa do gradiente voltou p/ miniatura"; exit 1; }
! grep -q 'ImageLoader.load(st.s("profile",""),500' app/src/main/java/com/victor/victorcria/novo/themes/ProfilePhotoSettings.java || { echo "previa da foto voltou p/ miniatura"; exit 1; }
grep -q "Pedido executado na 1.82" PEDIDOS.md || { echo "PEDIDOS sem historico Perfil 1.82"; exit 1; }
grep -q "Inicio — feito (1.82)" PEDIDOS.md || { echo "PEDIDOS sem Inicio feito 1.82 (TOTAL)"; exit 1; }
echo "verificar: OK 1.82"

# 1.83 identidades claro/escuro das imagens dele, TOTAL:
# claro branco/rosa e azul pastel textos PRETOS, escuro roxo
# profundo textos BRANCOS; imagens embutidas sao o fundo
# predominante sem foto propria; foto propria predomina e
# manda no grading; grading geral da imagem de fundo.
TI=app/src/main/java/com/victor/victorcria/novo/core/ThemeIdentity.java
test -f "$TI" || { echo "ThemeIdentity sumiu"; exit 1; }
test -s app/src/main/assets/fundo-claro.jpg.b64 || { echo "fundo claro embutido sumiu"; exit 1; }
test -s app/src/main/assets/fundo-escuro.jpg.b64 || { echo "fundo escuro embutido sumiu"; exit 1; }
grep -q "TEXT_LIGHT=0xFF000000" "$TI" || { echo "texto claro deixou de ser preto"; exit 1; }
grep -q "TEXT_DARK=0xFFFFFFFF" "$TI" || { echo "texto escuro deixou de ser branco"; exit 1; }
grep -q "BG_LIGHT=0xFFFBF7FF" "$TI" || { echo "base clara pastel sumiu"; exit 1; }
grep -q "BG_DARK=0xFF0D0218" "$TI" || { echo "base escura roxa sumiu"; exit 1; }
grep -q "PALETTE_LIGHT" "$TI" && grep -q "PALETTE_DARK" "$TI" || { echo "paletas da identidade sumiram"; exit 1; }
grep -q "ThemeIdentity.loadBackground" app/src/main/java/com/victor/victorcria/novo/MainActivity.java || { echo "fundo do tema nao entra sem foto propria"; exit 1; }
grep -q 'identity?100:theme.bgSharpness' app/src/main/java/com/victor/victorcria/novo/MainActivity.java || { echo "fundo do tema perdeu a nitidez/foto propria perdeu o desfoque"; exit 1; }
grep -q "if(path.isEmpty())return ThemeIdentity.palette(dark);" app/src/main/java/com/victor/victorcria/novo/core/ButtonColors.java || { echo "grading sem foto propria fora da identidade"; exit 1; }
! grep -q 'if(path.isEmpty())path=st.s("cover","");' app/src/main/java/com/victor/victorcria/novo/core/ButtonColors.java || { echo "grading voltou p/ capa sem foto propria"; exit 1; }
# TOTAL: nenhuma cor da identidade antiga (azul gelo/prata) no app
if grep -rn --include='*.java' -E "0xFF2F7FC4|0xFF7FB6DE|0xFFF2F7FC|0xFF050607|0xFFD6DADE|0xCC17191C|0xB317191C|azul gelo|preto/prata|preto/cinza" app/src/main/java | grep -q .; then echo "cor da identidade antiga voltou (tema nao foi TOTAL)"; exit 1; fi
grep -q "Claro (rosa/azul pastel)" app/src/main/java/com/victor/victorcria/novo/themes/ThemeSections.java || { echo "rotulo claro pastel sumiu"; exit 1; }
grep -q "Escuro (roxo profundo)" app/src/main/java/com/victor/victorcria/novo/themes/ThemeSections.java || { echo "rotulo escuro roxo sumiu"; exit 1; }
grep -q "Temas — feito (1.83)" PEDIDOS.md || { echo "PEDIDOS sem Temas feito 1.83"; exit 1; }
grep -q "App inteiro — feito (1.89)" PEDIDOS.md || { echo "PEDIDOS sem App inteiro feito 1.86 (TOTAL)"; exit 1; }
echo "verificar: OK 1.83"

# 1.84 Estudando agora em Pranchetas ACIMA das miniaturas
# (print dele, sem molduras/tiles: so nome + cor da prioridade
# vermelho alta/amarelo media/verde baixa), ate 6, setas,
# contadores, ordenar por prioridade, toque edita/exclui.
# Remocao TOTAL do Perfil/ESTUDO e das Estatisticas; mesma
# chave studying (migracao/backup sem perda, >6 preservados).
SN=app/src/main/java/com/victor/victorcria/novo/board/StudyingNow.java
BS=app/src/main/java/com/victor/victorcria/novo/board/BoardScreen.java
PR=app/src/main/java/com/victor/victorcria/novo/profile/ProfileScreen.java
SS2=app/src/main/java/com/victor/victorcria/novo/profile/StudyStatsScreen.java
test -f "$SN" || { echo "StudyingNow sumiu"; exit 1; }
grep -q "col.addView(StudyingNow.build(h))" "$BS" || { echo "Estudando agora fora de Pranchetas"; exit 1; }
awk '/StudyingNow.build/{a=NR} /Ui.grid\(c,col,tiles/{b=NR} END{exit !(a&&b&&a<b)}' "$BS" || { echo "Estudando agora nao esta ACIMA das miniaturas"; exit 1; }
grep -q "MAX_STUDIES=6" "$SN" || { echo "limite de 6 estudos sumiu"; exit 1; }
grep -q "COLOR_ALTA=0xFFE53935" "$SN" || { echo "vermelho da prioridade alta sumiu"; exit 1; }
grep -q "COLOR_MEDIA_DARK=0xFFFFC400" "$SN" || { echo "amarelo da prioridade media sumiu"; exit 1; }
grep -q "COLOR_BAIXA_DARK=0xFF35D07F" "$SN" || { echo "verde da prioridade baixa sumiu"; exit 1; }
grep -q '"↑"' "$SN" && grep -q '"↓"' "$SN" || { echo "setas de reordenar sumiram"; exit 1; }
grep -q "Ordenar por prioridade" "$SN" || { echo "ordenar por prioridade sumiu"; exit 1; }
grep -q "＋ Adicionar" "$SN" || { echo "Adicionar sumiu"; exit 1; }
grep -q "Excluir estudo?" "$SN" || { echo "excluir estudo sumiu"; exit 1; }
grep -q 'st.list("studying")' "$SN" || { echo "chave studying mudou (migracao/backup quebram)"; exit 1; }
grep -q 'root.put("studying"' app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java || { echo "backup novo sem studying"; exit 1; }
grep -q '"studying","palette"' app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java || { echo "backup antigo sem restaurar studying"; exit 1; }
# sem moldura/tile/fundo atras do estudo ou dos botoes dele
if grep -q -E "GradientDrawable|setBackgroundResource|menuTile|Ui\.glass|Ui\.pill" "$SN"; then echo "tile/moldura voltou no Estudando agora"; exit 1; fi
# remocao TOTAL do lugar antigo, sem residuo
if grep -q -E '"Estudando agora"|studying\(h\)|studyForm|list\("studying"\)' "$PR"; then echo "Estudando agora voltou ao Perfil"; exit 1; fi
if grep -q -E '"Estudando agora"|list\("studying"\)' "$SS2"; then echo "Estudando agora voltou as Estatisticas"; exit 1; fi
grep -q "Acima das miniaturas fica Estudando agora" app/src/main/java/com/victor/victorcria/novo/extras/ExtraScreens.java || { echo "Ajuda de Pranchetas sem Estudando agora"; exit 1; }
grep -q "Pranchetas — feito (1.84)" PEDIDOS.md || { echo "PEDIDOS sem Pranchetas feito 1.84"; exit 1; }
grep -q "Perfil — feito (1.84)" PEDIDOS.md || { echo "PEDIDOS sem Perfil feito 1.84 (remocao TOTAL)"; exit 1; }
echo "verificar: OK 1.84"

# 1.85 desfoque REAL nas janelas flutuantes, TOTAL (print dele:
# fundo dentro nao batia com o de fora; era SIMULADO - captura
# 1/4 esmagada opaca, e o blur do sistema nunca aparecia sem
# tema translucido). Caminho principal: blur do sistema so
# dentro da janela; captura so reserva alinhada sem ele.
GP=app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
PB=app/src/main/java/com/victor/victorcria/novo/core/PopupBackdrop.java
G31=app/src/main/java/com/victor/victorcria/novo/core/GlassPopup31.java
grep -q "setBackgroundBlurRadius" "$G31" || { echo "blur real do sistema sumiu"; exit 1; }
grep -q "isCrossWindowBlurEnabled" "$G31" || { echo "checagem de suporte ao blur sumiu"; exit 1; }
grep -q "a.flags&=~WindowManager.LayoutParams.FLAG_BLUR_BEHIND" "$G31" || { echo "limpeza do FLAG_BLUR_BEHIND sumiu"; exit 1; }
if grep -rn --include='*.java' -E "flags\|=.*FLAG_BLUR_BEHIND|\.blurBehindRadius|setBlurBehindRadius\(" app/src/main/java | grep -q .; then echo "blur da tela inteira (fora incluido) voltou"; exit 1; fi
grep -q "windowIsTranslucent" app/src/main/res/values/styles.xml || { echo "janela translucida sumiu (blur real nao aparece)"; exit 1; }
grep -q "windowIsFloating" app/src/main/res/values/styles.xml || { echo "janela flutuante sumiu"; exit 1; }
grep -q 'android:theme="@style/Theme.VictorCria"' app/src/main/AndroidManifest.xml || { echo "tema com dialogo translucido fora do manifesto"; exit 1; }
grep -q "a.format=PixelFormat.TRANSLUCENT" "$GP" || { echo "formato translucido da janela sumiu"; exit 1; }
grep -q "GlassPopup31.apply(w,blurRadiusPx)" "$GP" || { echo "blur real nao liga no caminho unico"; exit 1; }
grep -q "POPUP_BLUR_RADIUS\*blur/70f" "$GP" || { echo "regulador deixou de mandar no raio (0/70/100)"; exit 1; }
grep -q "systemBlur||blur<=0" "$GP" || { echo "0%/blur real deixou de ser veu sobre fundo de verdade"; exit 1; }
grep -q "paintBackdrop(d,t,systemBlur,blur,dens)" "$GP" || { echo "decisao real/reserva sumiu do GlassPopup"; exit 1; }
# reserva alinhada, nunca caminho principal nem mancha generica
grep -q "applyFallback" "$PB" || { echo "reserva alinhada sumiu"; exit 1; }
grep -q "FALLBACK_SCALE=0.5f" "$PB" || { echo "reserva voltou a esmagar as formas"; exit 1; }
! grep -q "createScaledBitmap" "$PB" || { echo "esmagamento da captura simulada voltou"; exit 1; }
grep -q "rx=Math.max(0,left-radiusPx)" "$PB" || { echo "reserva sem margem de continuidade da borda"; exit 1; }
grep -q 'key="fb"+left' "$PB" || { echo "reserva sem chave de posicao (desalinhada)"; exit 1; }
grep -q "decor.getLocationOnScreen" "$PB" || { echo "reserva sem posicao real da janela"; exit 1; }
# nenhuma janela fora do caminho unico (TOTAL, todas as paginas)
if grep -rn --include='*.java' -E "new (Dialog|PopupWindow|BottomSheetDialog|DatePickerDialog|TimePickerDialog)\\(|PopupMenu|Snackbar" app/src/main/java | grep -q .; then echo "janela fora do caminho unico voltou (1.85)"; exit 1; fi
if grep -rn --include='*.java' "\\.show()" app/src/main/java | grep -v "core/Motion.java" | grep -v "Toast" | grep -q .; then echo "janela aberta fora do Motion (1.85)"; exit 1; fi
grep -q "era SIMULADO" README.md || { echo "README sem admitir o simulado (1.85)"; exit 1; }
grep -q "App inteiro — feito (1.89)" PEDIDOS.md || { echo "PEDIDOS sem App inteiro feito 1.86"; exit 1; }
echo "verificar: OK 1.85"

# 1.86 esporas pontudas nos cantos das janelas, TOTAL (print
# dele: blur real funcionando, pontas quadradas claras fora
# dos 4 cantos). Causa: a regiao do blur do sistema imita o
# OUTLINE do fundo da janela e o Drawable.getOutline padrao
# e o retangulo QUADRADO; VeilDrawable/StretchDrawable
# desenhavam arredondado sem declarar outline. Agora toda
# camada (blur/veu/reserva/vidro/sombra/conteudo/rolagem)
# recortada pelo mesmo canto 36dp; camada quadrada fora do
# outline reprova. Sem prejudicar desfoque real, regulador,
# rolagem, funcoes/ferramentas, fluidez, dados/backup.
GP=app/src/main/java/com/victor/victorcria/novo/core/GlassPopup.java
PB=app/src/main/java/com/victor/victorcria/novo/core/PopupBackdrop.java
[ "$(grep -c 'public void getOutline(Outline outline)' "$PB")" = "2" ] || { echo "veu/reserva sem getOutline arredondado (esporas nos cantos)"; exit 1; }
[ "$(grep -c 'outline.setRoundRect(b.left,b.top,b.right,b.bottom,radius)' "$PB")" = "2" ] || { echo "outline do fundo da janela nao e o canto arredondado"; exit 1; }
! grep -q "outline.setRect" "$PB" "$GP" || { echo "outline quadrado de janela voltou (esporas)"; exit 1; }
[ "$(grep -c 'canvas.clipPath(clip)' "$PB")" = "2" ] || { echo "desenho do veu/reserva sem recorte no canto"; exit 1; }
grep -q "StretchDrawable(Bitmap b,float radiusPx)" "$PB" || { echo "reserva sem raio do canto"; exit 1; }
grep -q "new StretchDrawable(out," "$PB" || { echo "reserva criada sem raio (1.86)"; exit 1; }
grep -q "decor.setClipToOutline(true)" "$GP" || { echo "conteudo/rolagem sem recorte do decor"; exit 1; }
grep -q "decor.invalidateOutline()" "$GP" || { echo "outline do decor sem invalidar (sombra/recorte)"; exit 1; }
grep -q "setClipChildren(true)" "$GP" || { echo "filhos da janela sem recorte"; exit 1; }
grep -q "o.setRoundRect(0,0,v.getWidth(),v.getHeight(),radiusPx)" "$GP" || { echo "outline arredondado do decor sumiu"; exit 1; }
grep -q "g.setCornerRadius(radius)" "$GP" || { echo "vidro reserva sem canto arredondado"; exit 1; }
# nenhum Drawable proprio fora do PopupBackdrop (fundo de
# janela novo sem outline arredondado nao entra escondido)
if grep -rn --include='*.java' "extends Drawable" app/src/main/java | grep -v "core/PopupBackdrop.java" | grep -q .; then echo "Drawable fora do caminho unico das janelas (sem outline conferido)"; exit 1; fi
# fundo de janela so no caminho unico
if grep -rn --include='*.java' "setBackgroundDrawable" app/src/main/java | grep -v "core/GlassPopup.java" | grep -v "core/PopupBackdrop.java" | grep -q .; then echo "fundo de janela fora do caminho unico"; exit 1; fi
# nenhuma janela fora do caminho unico (TOTAL, todas as paginas)
if grep -rn --include='*.java' -E "new (Dialog|PopupWindow|BottomSheetDialog|DatePickerDialog|TimePickerDialog)\(|PopupMenu|Snackbar" app/src/main/java | grep -q .; then echo "janela fora do caminho unico voltou (1.86)"; exit 1; fi
if grep -rn --include='*.java' "\.show()" app/src/main/java | grep -v "core/Motion.java" | grep -v "Toast" | grep -q .; then echo "janela aberta fora do Motion (1.86)"; exit 1; fi
grep -q "esporas pontudas" README.md || { echo "README sem a correcao das esporas (1.86)"; exit 1; }
grep -q "App inteiro — feito (1.89)" PEDIDOS.md || { echo "PEDIDOS sem App inteiro feito 1.86"; exit 1; }
echo "verificar: OK 1.86"

# 1.87 paleta da imagem: mais 6 espacos, de 14 p/ ate 20 cores
# unicas (print dele com a grade de 14 cheia). Teto novo na
# coleta, criterio/ordem os mesmos (frequencia, 42 principal,
# 24 preenchimento so com balde real distinto): primeiras
# cores estaveis, imagem pobre devolve menos, sem duplicar/
# quase igual p/ encher. Consumidores (mistura, salvar,
# paletas, temas, backup) aceitam 20 sem mudar formato.
PE=app/src/main/java/com/victor/victorcria/novo/colors/PaletteExtractor.java
CS=app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
grep -q "public static final int MAX_COLORS=20" "$PE" || { echo "teto de 20 cores da paleta sumiu"; exit 1; }
! grep -q "MAX_COLORS=14" "$PE" || { echo "teto antigo de 14 cores voltou"; exit 1; }
! grep -q "MAX_COLORS=8" "$PE" || { echo "teto antigo de 8 cores voltou"; exit 1; }
grep -q "static final int MIN_DISTANCE=42" "$PE" || { echo "distancia principal 42 mudou (primeiras cores instaveis)"; exit 1; }
grep -q "static final int FILL_DISTANCE=24" "$PE" || { echo "distancia de preenchimento 24 mudou (quase igual p/ encher)"; exit 1; }
grep -q "pick(sorted,out,MIN_DISTANCE)" "$PE" || { echo "escolha principal da paleta sumiu"; exit 1; }
grep -q "pick(sorted,out,FILL_DISTANCE)" "$PE" || { echo "preenchimento distinto da paleta sumiu"; exit 1; }
grep -q "if(out.size()<MAX_COLORS)pick(sorted,out,FILL_DISTANCE)" "$PE" || { echo "preenchimento sem respeitar o teto de 20"; exit 1; }
grep -q "if(out.size()>=MAX_COLORS)break" "$PE" || { echo "pick sem teto de 20 cores"; exit 1; }
# unicidade: pick so entra longe de TODAS as escolhidas e o
# minimo monocromatico nunca repete cor ja presente
grep -q "for(int o:out)if(distance(col,o)<minDist){far=false;break;}" "$PE" || { echo "unicidade/distancia do pick sumiu (duplicada/quase igual)"; exit 1; }
grep -q "if(!out.contains(col))out.add(col)" "$PE" || { echo "minimo monocromatico sem checar duplicada"; exit 1; }
grep -q "decode(c,uri,256)" "$PE" || { echo "decode da coleta mudou (primeiras cores instaveis)"; exit 1; }
# grade/toque/mistura/salvar com a lista inteira (20)
grep -q "Ui.grid(c,col,sw,4)" app/src/main/java/com/victor/victorcria/novo/colors/ImagePaletteScreen.java || { echo "grade 4 colunas da paleta sumiu"; exit 1; }
grep -q "cm.setPrimaryClip(ClipData.newPlainText(\"cor\",hx))" app/src/main/java/com/victor/victorcria/novo/colors/ImagePaletteScreen.java || { echo "toque copia hex da paleta sumiu"; exit 1; }
grep -q "Color.colorToHSV(color,hsv)" app/src/main/java/com/victor/victorcria/novo/colors/ImagePaletteScreen.java || { echo "toque usa na roda sumiu"; exit 1; }
grep -q "ColorsScreen.paletteRecipes(arr.length)" app/src/main/java/com/victor/victorcria/novo/colors/ImagePaletteScreen.java || { echo "cartoes de mistura fora da lista inteira"; exit 1; }
grep -q "PaletteSaver.save(h,hexes)" app/src/main/java/com/victor/victorcria/novo/colors/ImagePaletteScreen.java || { echo "salvar em Paletas do usuario sumiu"; exit 1; }
grep -q "int rows=(hexes.size()+cols-1)/cols" app/src/main/java/com/victor/victorcria/novo/colors/PaletteSaver.java || { echo "cartao salvo sem linhas pela contagem (20 nao cabe)"; exit 1; }
# tetos dos consumidores >= 20 (paletas salvas/temas/material)
grep -q "MAX_PALETTES=100,MAX_COLORS=24" app/src/main/java/com/victor/victorcria/novo/colors/PalettesScreen.java || { echo "teto de paletas salvas abaixo de 20"; exit 1; }
grep -q "MAX_MATERIALS=100,MAX_COLORS=24" app/src/main/java/com/victor/victorcria/novo/colors/MaterialScreen.java || { echo "teto de material abaixo de 20"; exit 1; }
# backup novo guarda e antigo restaura a chave palette inteira
grep -q 'root.put("palette",new JSONArray(st.list("palette")))' app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java || { echo "backup novo sem guardar a paleta"; exit 1; }
grep -q '"studying","palette"' app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java || { echo "backup antigo sem restaurar a paleta"; exit 1; }
grep -q "até 20 cores coletadas" app/src/main/java/com/victor/victorcria/novo/extras/ExtraScreens.java || { echo "Ajuda sem as 20 cores"; exit 1; }
grep -q "Cores — feito (1.88)" PEDIDOS.md || { echo "PEDIDOS sem Cores feito 1.88"; exit 1; }
grep -q "ate 20 cores unicas" PEDIDOS.md || { echo "PEDIDOS sem o pedido das 20 cores"; exit 1; }
echo "verificar: OK 1.87"

# 1.88 lote aprovado 2026-12-27: (A) mesclas da roda 8 opcoes
# nas harmonias de 3/4 cores e 7 proporcoes na Complementar;
# (B) ate 20 cartoes de mistura da paleta coletada; (C) pagina
# nova e independente p/ coleta a partir de foto; (D) salvar
# paleta exatamente como estava; (E) segurar imagem -> gerar
# paleta, TOTAL onde o gesto aparece, sem remover opcao.
CS=app/src/main/java/com/victor/victorcria/novo/colors/ColorsScreen.java
IPS=app/src/main/java/com/victor/victorcria/novo/colors/ImagePaletteScreen.java
PE=app/src/main/java/com/victor/victorcria/novo/colors/PaletteExtractor.java
IA=app/src/main/java/com/victor/victorcria/novo/core/ImageActions.java
MA=app/src/main/java/com/victor/victorcria/novo/MainActivity.java
# A) 8/7 com as receitas novas nomeadas e pesos exatos
grep -q '"Segunda dobrada",all,new int\[\]{1,2,1}' "$CS" || { echo "A: Segunda dobrada 3 cores sumiu"; exit 1; }
grep -q '"Extremas dobradas",all,new int\[\]{2,1,2}' "$CS" || { echo "A: Extremas dobradas sumiu"; exit 1; }
grep -q '"Meio dobrado",all,new int\[\]{1,2,2,1}' "$CS" || { echo "A: Meio dobrado sumiu"; exit 1; }
grep -q '"Par 2 + 3",new int\[\]{1,2}' "$CS" || { echo "A: Par 2+3 sumiu"; exit 1; }
for prop in 'Partes iguais · 1:1' 'Primeira dobrada · 2:1' 'Segunda dobrada · 1:2' 'Primeira triplicada · 3:1' 'Segunda triplicada · 1:3' 'Primeira reforçada · 3:2' 'Segunda reforçada · 2:3'; do
 grep -q "$prop" "$CS" || { echo "A: Complementar sem $prop"; exit 1; }
done
# conta verdadeira/formula/pontinhos/grade 2 colunas/giro mesmo quadro
grep -q "static int weightedMix(int\[\] cols,Recipe r)" "$CS" || { echo "A: media ponderada sumiu"; exit 1; }
grep -q "recipeFormula(cols,recipe)" "$CS" || { echo "A: formula do cartao sumiu"; exit 1; }
grep -q "for(MixCard card:st.mixCards)card.set(cols)" "$CS" || { echo "A: cartao nao atualiza no giro"; exit 1; }
grep -q "Ui.grid(c,out,mx,2)" "$CS" || { echo "A: grade 2 colunas das mesclas sumiu"; exit 1; }
# B) ate 20 misturas da paleta, sem duplicar, menor gera menos
grep -q "MAX_PALETTE_MIXES=20" "$CS" || { echo "B: teto 20 misturas sumiu"; exit 1; }
grep -q "while(out.size()>MAX_PALETTE_MIXES)out.remove(out.size()-1)" "$CS" || { echo "B: corte p/ 20 sumiu"; exit 1; }
grep -q "static void addRecipe(List<Recipe> out,Recipe r)" "$CS" || { echo "B: anti-duplicada sumiu"; exit 1; }
grep -q "Arrays.equals(o.idx,r.idx)" "$CS" || { echo "B: anti-duplicada sem idx"; exit 1; }
grep -q "Principais · partes iguais" "$CS" || { echo "B: principais iguais sumiu"; exit 1; }
grep -q "Par do meio" "$CS" || { echo "B: par do meio sumiu"; exit 1; }
grep -q "public static final int MAX_COLORS=20" "$PE" || { echo "B: coleta ate 20 cores sumiu"; exit 1; }
# C) pagina nova independente, entrada de Cores, Cores sem paleta
test -f "$IPS" || { echo "C: pagina nova da paleta sumiu"; exit 1; }
grep -q "ImagePaletteScreen.open(h)" "$CS" || { echo "C: entrada de Cores p/ pagina nova sumiu"; exit 1; }
! grep -q "renderPalette" "$CS" || { echo "C: paleta voltou espremida em Cores"; exit 1; }
! grep -q '"Paleta da imagem"' "$CS" || { echo "C: secao da paleta voltou p/ Cores"; exit 1; }
grep -q "h.show(build(h),TITLE,()->build(h))" "$IPS" || { echo "C: pagina nova fora da pilha/fabrica"; exit 1; }
grep -q "pickImage(35)" "$IPS" || { echo "C: escolher foto na pagina nova sumiu"; exit 1; }
grep -q "FIT_CENTER" "$IPS" || { echo "C: foto inteira p/ analisar sumiu"; exit 1; }
grep -q "Ui.grid(c,col,mx,2)" "$IPS" || { echo "C: grade 2 colunas das misturas sumiu"; exit 1; }
grep -q "ImagePaletteScreen.TITLE" "$MA" || { echo "C: retorno do seletor fora da pagina nova"; exit 1; }
! grep -q 'go("Cores")' "$MA" || { echo "C: seletor voltou p/ pagina Cores"; exit 1; }
# D) salvar exatamente como estava (PaletteSaver intacto) e backup
grep -q "PaletteSaver.save(h,hexes)" "$IPS" || { echo "D: salvar em Paletas do usuario sumiu"; exit 1; }
grep -q "public static String save(Host h,List<String> hexes)" app/src/main/java/com/victor/victorcria/novo/colors/PaletteSaver.java || { echo "D: PaletteSaver mudou"; exit 1; }
grep -q "renderCard(imagePath,hexes,h.theme())" app/src/main/java/com/victor/victorcria/novo/colors/PaletteSaver.java || { echo "D: imagem gerada da paleta mudou"; exit 1; }
grep -q 'root.put("palette",new JSONArray(st.list("palette")))' app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java || { echo "D: backup novo sem paleta"; exit 1; }
grep -q '"studying","palette"' app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java || { echo "D: backup antigo sem restaurar paleta"; exit 1; }
# E) segurar imagem -> gerar paleta TOTAL, sem remover opcoes
grep -q '"Gerar paleta da imagem"' "$IA" || { echo "E: opcao gerar paleta sumiu do menu unico"; exit 1; }
grep -q "h.openImagePalette(path)" "$IA" || { echo "E: menu unico nao gera paleta"; exit 1; }
for opt in Notas Renomear Girar 'Deletar para a lixeira' 'Deletar definitivamente' 'Adicionar à prancheta' 'Enviar para a galeria do aparelho' Compartilhar 'Editar em outro app'; do
 grep -q "$opt" "$IA" || { echo "E: opcao existente removida: $opt"; exit 1; }
done
grep -q "void openImagePalette(String path)" app/src/main/java/com/victor/victorcria/novo/core/Host.java || { echo "E: Host sem openImagePalette"; exit 1; }
grep -q "PaletteExtractor.extractFile(path)" "$MA" || { echo "E: coleta do arquivo da pasta sumiu"; exit 1; }
grep -q "public static List<Integer> extractFile(String path)" "$PE" || { echo "E: extractFile sumiu"; exit 1; }
grep -q '"Gerar paleta da imagem"' app/src/main/java/com/victor/victorcria/novo/board/BoardScreen.java || { echo "E: segurar na prancheta sem gerar paleta"; exit 1; }
grep -q "ImageActions.attach(h,iv,imgs.get(idx)" app/src/main/java/com/victor/victorcria/novo/folders/FoldersScreen.java || { echo "E: segurar na pasta fora do menu unico"; exit 1; }
grep -q "ImageActions.show(host,imgs.get(idx)" app/src/main/java/com/victor/victorcria/novo/folders/ViewerScreen.java || { echo "E: segurar no visualizador fora do menu unico"; exit 1; }
grep -q "8 mesclas" app/src/main/java/com/victor/victorcria/novo/extras/ExtraScreens.java || { echo "Ajuda sem mesclas 8/7"; exit 1; }
grep -q "até 20 cartões de mistura" app/src/main/java/com/victor/victorcria/novo/extras/ExtraScreens.java || { echo "Ajuda sem ate 20 misturas"; exit 1; }
grep -q "Cores — feito (1.88)" PEDIDOS.md || { echo "PEDIDOS sem Cores feito 1.88"; exit 1; }
echo "verificar: OK 1.88"

# 1.89 lote profissional enxuto (aprovado 2026-12-27 22:01;
# excluidos: outro aparelho, acessibilidade, loja).
# 1) Backup ponta a ponta: entrada unica, lixeira, marcas,
# tempos, adblock, pdfpage, nota por caminho, reimport sem
# duplicar, antigo pelo nome-base.
BU=app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java
grep -q 'root.put("mediaEntries",mediaEntries)' "$BU" || { echo "1.89 backup sem mediaEntries (nome-base duplicado derruba exportacao)"; exit 1; }
grep -q "saveByOriginalPath" "$BU" || { echo "1.89 backup sem importar pelo caminho original"; exit 1; }
grep -q 'root.put("folderKeep",folderKeep)' "$BU" || { echo "1.89 backup sem folderKeep"; exit 1; }
grep -q 'root.put("boardKeep",boardKeep)' "$BU" || { echo "1.89 backup sem boardKeep"; exit 1; }
grep -q 'root.put("adblock",adblock)' "$BU" || { echo "1.89 backup sem adblock por site"; exit 1; }
grep -q 'root.put("pdfPages",pdfPages)' "$BU" || { echo "1.89 backup sem pagina do PDF"; exit 1; }
grep -q 'm.put("times",times)' "$BU" || { echo "1.89 backup sem tempo de estudo da prancheta"; exit 1; }
grep -q 'm.put("orient"' "$BU" || { echo "1.89 backup sem orientacao da prancheta"; exit 1; }
grep -q 'st.list("trash",trashM)' "$BU" || { echo "1.89 lixeira nao volta na importacao"; exit 1; }
grep -q "imp\"+sha256(key,data)" "$BU" || { echo "1.89 reimport duplicando imagem (nome nao deterministico)"; exit 1; }
! grep -q "imp\"+System.nanoTime()" "$BU" || { echo "1.89 nome aleatorio de midia importada voltou"; exit 1; }
grep -q "notes.put(e.getKey().substring(5),e.getValue())" "$BU" || { echo "1.89 nota voltou a colidir por nome-base"; exit 1; }
grep -q "K_FITTED" "$BU" || { echo "1.89 backup sem flag do gradiente"; exit 1; }
# 2) Biblioteca grande: virtualizacao, miniatura por celula,
# proporcao em cache persistido/pre-aquecida, dedupe O(n),
# visualizador hi-res so atual+vizinha fora da UI.
FS=app/src/main/java/com/victor/victorcria/novo/folders/FoldersScreen.java
grep -q "VIRTUAL_MIN=60" "$FS" || { echo "1.89 grade virtual sumiu"; exit 1; }
grep -q "new VirtualGrid" "$FS" || { echo "1.89 VirtualGrid fora da pasta aberta"; exit 1; }
grep -q "thumbWantedFor" "$FS" || { echo "1.89 miniatura sem tamanho da celula"; exit 1; }
! grep -q "ImageLoader.into(iv,imgs.get(i),320)" "$FS" || { echo "1.89 miniatura fixa 320 voltou"; exit 1; }
grep -q "RATIO_CAP=4096" "$FS" || { echo "1.89 teto de proporcoes voltou a 512"; exit 1; }
grep -q "ratio-cache.txt" "$FS" || { echo "1.89 cache persistido de proporcoes sumiu"; exit 1; }
grep -q "prewarmRatios" "$FS" || { echo "1.89 pre-aquecimento de proporcoes sumiu"; exit 1; }
grep -q 'path+"@"+f.lastModified()' "$FS" || { echo "1.89 proporcao sem invalidar ao girar/editar"; exit 1; }
grep -q "seen.add(p)" app/src/main/java/com/victor/victorcria/novo/core/PhantomItems.java || { echo "1.89 dedupe O(n^2) voltou"; exit 1; }
grep -q "Ui.load(path,1600)" app/src/main/java/com/victor/victorcria/novo/folders/ViewerScreen.java || { echo "1.89 visualizador sem hi-res"; exit 1; }
grep -q "canPrefetch" app/src/main/java/com/victor/victorcria/novo/folders/ViewerScreen.java || { echo "1.89 visualizador sem pre-carga sensata"; exit 1; }
grep -q "MAX_POOL=64" app/src/main/java/com/victor/victorcria/novo/core/VirtualGrid.java || { echo "1.89 reciclagem da grade sumiu"; exit 1; }
grep -q "DISK_CAP_BYTES" app/src/main/java/com/victor/victorcria/novo/core/ImageLoader.java || { echo "1.89 cache em disco de miniatura sumiu"; exit 1; }
# 3) Erro em linguagem simples, sem notificacao/fundo/envio.
CR=app/src/main/java/com/victor/victorcria/novo/core/CrashReport.java
grep -q "O que aconteceu, em palavras simples" "$CR" || { echo "1.89 falha sem linguagem simples"; exit 1; }
grep -q "plainReason" "$CR" || { echo "1.89 falha sem motivo simples"; exit 1; }
grep -q "summary(h.activity())" "$CR" || { echo "1.89 proxima abertura sem resumo simples"; exit 1; }
grep -q "Nada é enviado" "$CR" || { echo "1.89 falha sem aviso de nao enviar sozinho"; exit 1; }
if grep -qi "NotificationManager\|startService\|WorkManager" "$CR"; then echo "1.89 falha com notificacao/fundo voltou"; exit 1; fi
# 4) Ajuda por pagina + Sobre com versao/mudancas.
ES=app/src/main/java/com/victor/victorcria/novo/extras/ExtraScreens.java
for pg in "Início" "Janelas flutuantes" "Pastas" "Pasta aberta" "Selecionar imagens" "Visualizador de imagem" "Pranchetas" "Prancheta aberta" "Sites salvos" "Site aberto" "Cores" "Paleta da imagem" "Livros" "Aulas" "Inspiração" "Temas" "Backup" "Perfil" "Estatísticas de estudo" "Se o app fechar sozinho" "Sobre e mudanças" "Offline"; do
 grep -q "{\"$pg\"" "$ES" || { echo "1.89 Ajuda sem pagina $pg"; exit 1; }
done
grep -q "public static View about(Host h)" "$ES" || { echo "1.89 pagina Sobre sumiu"; exit 1; }
grep -q "O que mudou, versão por versão" "$ES" || { echo "1.89 Sobre sem registro de mudancas"; exit 1; }
grep -q 'case "Sobre":return ExtraScreens.about(this)' app/src/main/java/com/victor/victorcria/novo/MainActivity.java || { echo "1.89 rota Sobre sumiu"; exit 1; }
grep -q "App inteiro — feito (1.89)" PEDIDOS.md || { echo "PEDIDOS sem App inteiro feito 1.89"; exit 1; }
grep -q "Backup — feito (1.89)" PEDIDOS.md || { echo "PEDIDOS sem Backup feito 1.89"; exit 1; }
echo "verificar: OK 1.89"
# 4.0.0: reconstrucao VICTOR CRIA na estrutura/interface DRAWING V.
grep -q 'package="com.victor.victorcria.novo"' app/src/main/AndroidManifest.xml || { echo "4.0 pacote mudou"; exit 1; }
grep -q 'android:label="VICTOR CRIA"' app/src/main/AndroidManifest.xml || { echo "4.0 nome mudou"; exit 1; }
grep -q "migrateLocalVictor" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java || { echo "4.0 migracao sumiu"; exit 1; }
grep -q "needsLocalMigration" app/src/main/java/com/victor/victorcria/novo/MainActivity.java || { echo "4.0 marca migracao sumiu"; exit 1; }
grep -q "booksFolderUri" app/src/main/java/com/victor/victorcria/novo/backup/BackupUtil.java || { echo "4.0 livros na migracao sumiu"; exit 1; }
! grep -rq "DRAWING V" app/src/main/java/com/victor/victorcria/novo/ || { echo "4.0 nome antigo na interface"; exit 1; }
echo "verificar: OK 4.0.0"
