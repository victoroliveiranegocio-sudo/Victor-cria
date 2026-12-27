#!/bin/bash
# Trava de qualidade VICTOR CRIA: roda antes de cada build.
# Falha se um erro já corrigido voltar ou se a identidade do app mudar.
set -u
cd "$(dirname "$0")/.." || exit 1
SRC=app/src/main/java/com/victor/victorcria
FAIL=0
check() { # nome, padrão proibido, arquivo
  if grep -q "$2" "$SRC/$3" 2>/dev/null; then
    echo "FALHOU: $1 ($3)"; FAIL=1
  else
    echo "ok: $1"
  fi
}
must() { # nome, padrão obrigatório, arquivo
  if grep -q "$2" "$SRC/$3" 2>/dev/null; then
    echo "ok: $1"
  else
    echo "FALHOU: $1 ($3)"; FAIL=1
  fi
}
# identidade nunca muda (senão perde dados na atualização)
grep -q "applicationId 'com.victor.victorcria.novo'" app/build.gradle && echo "ok: applicationId" || { echo "FALHOU: applicationId mudou"; FAIL=1; }
# correções que não podem regredir
must "visualizador em camada sobre a grade" "dismissOverlay" ViewerController.java
must "editar no lightroom (editor do aparelho)" "Editar no Lightroom" ViewerController.java
must "lightroom direto sem seletor (pacote)" "com.adobe.lrmobile" ViewerController.java
must "lightroom visivel no manifest" "com.adobe.lrmobile" ../../../../AndroidManifest.xml
must "pdf direto leitor xiaomi (Mi Doc Viewer)" "cn.wps.xiaomi.abroad.lite" PdfOpenPolicy.java
must "pdf direto explorador hyperos" "com.android.fileexplorer" PdfOpenPolicy.java
must "pdf direto mi file manager" "com.mi.android.globalFileexplorer" PdfOpenPolicy.java
check "editor interno removido (sem photoEditorController)" "photoEditorController" MainActivity.java
check "editor interno removido no visualizador" "photoEditorController" ViewerController.java
check "sem importacao xmp do editor interno" "REQ_PICK_XMP" MainActivity.java
must "salvamento agrupado fora da tela" "flushSave" Store.java
must "teto de abas de site" "socialTabs.size() > 4" SocialBrowser.java
must "busca de aulas com cache" "lessonCache" NetUtil.java
must "backup sem recomprimir mídia" "zip.setLevel(0)" BackupUtil.java
must "adblock presente" "shouldBlock" AdBlock.java
must "tela de início presente" "showSplashScreen" MainActivity.java
check "sem cores rapidas na loja" "buildColorsSection" ThemeDialogs.java
must "tema claro escuro na loja" "buildUiMode" ThemeStore.java
check "sem temas do Victor na loja" "Temas do Victor" ThemeStore.java
check "sem gradiente como fonte de cor" "VictorGradients" ThemeStore.java
check "sem neon ciano na paleta" "0xFF0FFDFF" UiPalette.java
must "ui_modo persistido" "ui_modo" Appearance.java
must "modo escuro persistido" "modo_escuro" Appearance.java
must "desfoque janela persistido" "janela_desfoque" Appearance.java
must "loja como aba propria" "TAB_THEME_STORE = 11" MainActivity.java
must "loja despachada como aba" "ThemeStore.showTab(this)" MainActivity.java
must "loja na grade do menu" "🛍️  Loja de temas" MainMenuViews.java
must "ordem salva ganha a loja" "normalizeTabOrder" MainMenuViews.java
must "submenu da loja com funcoes" "case 11: // Loja de temas" MainMenuViews.java
check "loja fora do submenu das outras abas" "host::showThemePicker" MainMenuViews.java
check "loja sem dialogo proprio" "setTitle(\"Loja de temas\")" ThemeStore.java
must "voltar da secao da loja um nivel" "backToSectionList" MainActivity.java
must "retorno de download nao arranca do site" "if (host.socialWebOpen) return;" ThemeStore.java
must "aparência mesclável persistida" "victorcria_aparencia" Appearance.java
check "sem estampa brilho quente" "BACKDROP_WARM_GLOW" Appearance.java
check "sem estampa editorial" "BACKDROP_EDITORIAL" Appearance.java
check "sem estampa grade modular" "BACKDROP_GRID" Appearance.java
check "sem ThemeBackdrop no UiChrome" "ThemeBackdrop" UiChrome.java
check "loja sem brilho quente" "Brilho quente" ThemeStore.java
check "sem liso neutro na loja" "Liso neutro" ThemeStore.java
must "tema claro pastel na loja" "Tema claro" ThemeStore.java
check "sem preto amoled na loja" "Preto AMOLED" ThemeStore.java
must "tema escuro roxo na loja" "Tema escuro" ThemeStore.java
check "sem preset parse no ThemePack" "class Parsed" ThemePack.java
check "sem miniatura abstrata 86dp" "host.dp(86), host.dp(86)" ThemeStore.java
must "um so estilo embutido desenhado" "drawBuiltIn" AppIcons.java
must "um so estilo pre-instalado" "ICON_MAX = ICON_CURRENT" Appearance.java
must "legado de icone migra p/ o unico" "iconStyle = ICON_CURRENT; // legado" Appearance.java
check "clamp antigo do ícone 0..8" "clamp(value, 0, 8)" Appearance.java
must "icone embutido vidro colorido" "drawBuiltIn" AppIcons.java
check "sem brilho interno do estilo antigo" "innerLight" AppIcons.java
check "sem duplo tom do estilo antigo" "secondaryColor" AppIcons.java
must "loja padrao monocromatico" "VICTOR CRIA (monocromático branco/preto)" ThemeStore.java
check "sem estilos padrao repetidos na loja" "Pontilhado" ThemeStore.java
check "sem duplo tom na loja" "Duplo tom" ThemeStore.java
must "pacotes instalados continuam" "Pacotes instalados continuam abaixo" ThemeStore.java
must "fonte instalavel magic" "isFontMagic" ThemePack.java
must "fundo glow centro calmo" "GlassDrawable.SCREEN" UiChrome.java
check "sem tile elegante antigo" "iconTileBg" UiChrome.java
must "transição em gradiente nas capas de pasta" "GradientImageView" FolderAdapter.java
must "menu unificado com funções da tela" "contextualActions" MainMenuViews.java
must "abas após a linha no menu" "Abas do app" MainMenuViews.java
must "menu janela unica glasspopup" "applyGlassCard(host, drawer" MainMenuViews.java
check "sem forma pílula na loja" "SHAPE_PILL" Appearance.java
check "sem dimensao forma" "savedShape" Appearance.java
check "gradiente sem camada isolada (crash/OOM)" "canvas.saveLayer" GradientImageView.java
must "estilo de pasta reaplicado no bind" "applyStripStyle" FolderAdapter.java
must "menu inferior direito" "☰ inferior direito" UiChrome.java
check "cores sem secao de abas duplicada" "addTabsSection" ThemeDialogs.java
check "brilho de ícone sem alpha opaco" "setColor(0x2EFFFFFF)" AppIcons.java
must "glifo legivel pelo fundo real" "effectiveBg" AppIcons.java
must "capa de pasta proporcional sem margem negativa" "layoutCover" FolderAdapter.java
must "retorno de menu um nivel" "backMenuLevel" MainMenuViews.java
must "desfoque da imagem de fundo" "backdropBlurLevel" Appearance.java
must "transição da loja no deslize de imagens" "applySwipeStyle" ZoomImageView.java
must "PDF contínuo sem encaixar página" "rolagem livre no PDF" ZoomImageView.java
must "ícones sem moldura, glifo solto" "sem moldura" AppIcons.java
check "sem tile atrás do glifo" "corner = style" AppIcons.java
must "barra de desfoque do fundo" "backdropBlurLevel" ThemeStore.java
must "imagem da galeria como fundo" "pickBackgroundImage" ThemeStore.java
check "trocar tema não perde imagem de fundo" 'putBoolean("theme_photo", false)' ThemeApplier.java
must "PDF em faixa de páginas sem composto" "setPageStrip" ReaderController.java
must "PDF sem encaixe ao soltar zoom" "fitMatrixPreservingCenter" ZoomImageView.java
must "capa de pasta recortada no desenho" "CoverStripLayout" FolderAdapter.java
check "miniatura sem clipToOutline" "setClipToOutline" ImageGridAdapter.java
must "PDF avanço com deslocamento exato entre faixas" "pendingReaderOldOffset" ReaderController.java
check "PDF sem shift pela página anterior (repetia página)" "readerPrevSize + (this.readerPrevSize" ReaderController.java
must "ícone adaptativo à superfície real" "ensureContrast" AppIcons.java
check "ícone sem sombra/halo em volta do glifo" "setShadowLayer" AppIcons.java
must "icone adapta ao fundo" "icone adapta ao fundo real" UiChrome.java
must "botao so icone transparente" "transparente de verdade" UiChrome.java
check "mini player sem caixa atrás do ícone" "roundedBg(Ui.SURFACE_ALT, 22)" MiniPlayerViews.java
check "estrela de aula sem caixa atrás do ícone" "roundedBg(Ui.SURFACE_ALT, 14)" LessonsController.java
check "parar leitura sem caixa branca atrás do ícone" "roundedBg(-1, 20)" SocialBrowser.java
# borda clara fina de vidro em botao/submenu/dialogo:
# tile elegante translucido, sombra suave e glow:
must "botao de acao vidro fosco" "Vidro fosco unico" UiChrome.java
must "borda de vidro desenhada" "GLASS_BORDER_DP" Design.java
must "borda de vidro icone 1dp" "ICON_BORDER_DP = GLASS_BORDER_DP" Design.java
must "borda de vidro acao 1dp" "ACTION_BORDER_DP = GLASS_BORDER_DP" Design.java
must "fabrica botao grande estilo" "buttonBg(str, 18, z, false)" UiChrome.java
must "fabrica chip estilo" "buttonBg(str, 20, z, false)" UiChrome.java
must "dialogo botao so texto" "b.setBackground(null)" UiChrome.java
must "botao de acao icone e nome no tile" "sem listra de borda, sombra difusa" UiChrome.java
check "sem tile listra antiga" "tile sem listra" GlassDrawable.java
must "tile branco quente por baixo" "0xFFFFEFD8" GlassDrawable.java
check "sem tile sombra antiga" "sombra difusa embaixo" GlassDrawable.java
must "sem botao solto, tile elegante" "LOOSE_ACTION_BUTTON = false" Design.java
check "acao sem superficie atras" "return roundedBg(host, fill" UiChrome.java
check "manual sem caixa de destaque" "actionButtonBg(z2 ? Ui.SELECT" BoardViews.java
check "cores sem caixa de destaque" "actionButtonBg(sel ? Ui.ACCENT" ColorsController.java
check "recentes cartao sem superficie" "card.setBackground(host.roundedBg(Ui.SURFACE, 20))" HomeRecents.java
check "loja opcao sem caixa" "card.setBackground(host.roundedBg(active" ThemeStore.java
must "sombra suave do vidro" "FLOAT_ELEVATION_DP = 6" Design.java
must "submenu sem linha separadora" "separador é só respiro" MainMenuViews.java
check "submenu sem divisoria tingida" "withAlpha(UiChrome.popupInk(), 34)" MainMenuViews.java
check "recentes sem caixinha atras do icone" "Design.ICON_RECENT_DP, Ui.SURFACE_ALT" HomeRecents.java
check "conjunto vibrante sem cartao atras" "gradientDiag(shape" ArtisticGlyphsD.java
check "conjunto neon sem squircle atras" "rr(15, 13, 85, 83" ArtisticGlyphsD.java
must "conjuntos novos sem borda declarados" "SEM borda" ArtisticGlyphsD.java
must "versao desenho icones subiu" "VERSION = 6" ArtisticIconSets.java
# superficies/cartao/menu com borda clara fina de vidro,
# sombra macia, glow e desfoque:
check "sem fio de contorno na superficie" "hairline" ThemeApplier.java
check "sem stroke de borda na superficie" "setStroke(" ThemeApplier.java
check "sem alfa de fio no sistema visual" "hairlineAlpha" Design.java
check "popup sem linha de borda" "ThemeApplier.hairline" UiChrome.java
check "dialogo sem divisoria entre itens" "setDividerHeight(Math.max" UiChrome.java
must "vidro borda clara tema" "borda clara fina + glow" ThemeApplier.java
check "item de menu sem faixa/chip atrás do glifo" "glassGradient(selected" MainMenuViews.java
check "menu sem amostragem de cor por item (cartao fixo)" "sampleMenuBackdrop" MainMenuViews.java
must "contraste por razão WCAG contra o fundo real" "contrastRatio" ColorUtil.java
check "cabecalho sem gradiente morto duplicado" "headerFadeBg" UiChrome.java
check "cabeçalho sem cápsula atrás dos ícones" "barBg" UiChrome.java
must "cabeçalho sobreposto ao conteúdo rolável" "HeaderScreenLayout" UiChrome.java
must "conteúdo esmaece sob o cabeçalho (alpha real)" "esmaecendo de verdade" HeaderScreenLayout.java
must "gradiente do cabeçalho até transparente total" "applyTopFade(scrollable)" HeaderScreenLayout.java
must "pilha do cabeçalho sem auto-adição (crash abertura)" "super.addView(stack, -1," HeaderScreenLayout.java
check "cabeçalho sem alternar visibilidade no measure/layout" "header.setVisibility" HeaderScreenLayout.java
must "PDF inércia desacelera até pousar suave" "FlingPhysics.axisStep" ZoomImageView.java
must "PDF inércia atravessa avanço de faixa" "inertiaActive" ZoomImageView.java
# varredura completa 3.4.3: correções que não podem regredir
must "backup leva aparência da loja" "victorcria_aparencia" BackupUtil.java
must "store congelada na restauração" "freezeForRestore" Store.java
must "flush completo antes de exportar" "flushAllPendingSaves" MainActivity.java
must "capa via temporário validado" "profile-cover.tmp" MainActivity.java
must "latch da importação em finally" "finally { countDownLatch.countDown(); }" ImportController.java
must "mini player não ressuscita em 2º plano" "refresh atrasado não ressuscita" MiniPlayerController.java
check "pasta sem chips de ordenacao espalhados" "chipsRow" FolderDetailViews.java
must "lixeira definitiva poda prancheta" "pruneBoards();" Store.java
must "miniatura espera com entrega garantida" "finishThumbLoad" ThumbLoader.java
check "sem polling de miniatura com prazo" "waitForThumb" ThumbLoader.java
must "visualizador libera prévias ao fechar" "libera já: fechar evita render" ViewerController.java
must "prancheta imagem quebrada não redecodifica" "failedThumbs" BoardView.java
must "coleta cancela ao trocar de site" "trocar de site cancela coleta" SocialBrowser.java
check "adblock sem facebook.net (login)" "connect.facebook.net" AdBlock.java
must "importar livro falho não trava diálogo" "conta falha e segue o lote" ReaderController.java
must "varredura de livros erro não apaga biblioteca" "erro de leitura não é pasta vazia" BookScanner.java
must "aulas parcial fora do cache" "resultado parcial (um lado falhou) não entra no cache" NetUtil.java
must "menu alca so desarma rolagem apos lift" "requestDisallowInterceptTouchEvent(" MainMenuViews.java
must "voltar painel retorna ao hero e nao age atras" "nunca age atras da tela inicial" MainActivity.java
# voltar nunca fecha o app de tela interna (gesto/predictive back)
check "voltar sem super.onBackPressed" "super.onBackPressed" MainActivity.java
must "voltar unificado handleBack" "boolean handleBack()" MainActivity.java
must "predictive back mesmo caminho" "registerOnBackInvokedCallback" MainActivity.java
must "voltar consome DOWN e UP" "KEYCODE_BACK" MainActivity.java
must "espera de miniatura registrada por chave" "waiters" ThumbLoader.java
must "falha de miniatura tenta uma vez" "mayRetry" ThumbLoader.java
# um aperto do botão de retorno = um voltar (tecla+callback+onBackPressed)
must "voltar único por aperto (BackGuard)" "backGuard.onSystemBack" MainActivity.java
must "voltar tecla DOWN/UP no BackGuard" "backGuard.onKeyUp" MainActivity.java
must "confirmação de saída instância única" "exitDialog.isShowing" ProfileTab.java
must "bind de pasta com guarda de índice" "guarda de índice/nulo" FolderAdapter.java
must "bind de imagem com guarda de índice" "guarda de índice/nulo" ImageGridAdapter.java
must "miniatura sem bitmap reciclado" "isRecycled" GradientImageView.java
must "cabeçalho sem requestLayout no measure" "prepare(true)" HeaderScreenLayout.java
# bloco negro/piscada/rolagem resetando ao voltar de pasta (3.4.6)
must "cabecalho gradiente alfa" "screenBg" UiChrome.java
must "esmaecimento real sob o cabeçalho mantido" "drawFrost(canvas)" HeaderScreenLayout.java
check "respiro de barra fixa sem faixa vazia" "contentZonePx + fadePx - fadePx / 5" HeaderScreenLayout.java
# telas vivas retidas: voltar revela a MESMA vista, sem reconstruir
# nem restaurar rolagem (raiz do retorno bagunçado/tela vazia)
must "tela viva retida revelada sem reconstruir" "revealRetained" MainActivity.java
must "pastas retidas vivas" "revealRetained(\"pastas\"" FolderImageTabs.java
must "imagens retidas vivas" "revealRetained(\"imagens\"" FolderImageTabs.java
must "pasta aberta retida viva" "revealRetained(\"pasta:\"" FolderDetailViews.java
must "livros retidos vivos" "revealRetained(\"livros\"" ReaderController.java
must "assinatura invalida tela retida" "retainedSignature" MainActivity.java
must "dados atualizam no lugar ao revelar" "s.refresh.run()" MainActivity.java
check "sem grade invisível na restauração" "gridView.setAlpha(0" MainActivity.java
check "sem scrollview invisível na restauração" "scrollView.setAlpha(0" MainActivity.java
check "loja sem nascer invisível" "scroll.setAlpha(0" ThemeStore.java
check "restauração sem smoothScrollToPositionFromTop" "smoothScrollToPositionFromTop" MainActivity.java
must "rolagem por contexto de tela" "scrollByKey" MainActivity.java
must "transição só com tela nova montada" "transição só com a tela nova já montada" MainActivity.java
check "sem loop de GIF incondicional" "^        postInvalidateDelayed(40);" GifView.java
# auditoria estrutural: ponteiros/assinatura/memória/dados
must "fechar visualizador restaura ponteiros da tela viva" "restoreRetainedPointers" ViewerController.java
must "assinatura cobre largura/colunas" "folderColumns() + \",\" + imageColumns()" MainActivity.java
must "pressão de memória solta telas retidas" "dropRetainedScreens(true)" MainActivity.java
must "prévia do deslize reaproveitada" "enterBitmapId.equals(previewKey(image))" ViewerController.java
must "menu consome toque ao fechar" "setOnTouchListener((v, e) -> true)" MainMenuViews.java
must "goTab limpa seleção/reorganizar" "host.exitSelection();" MainMenuViews.java
must "save tenta de novo em mutação concorrente" "ConcurrentModificationException cme" Store.java
must "load tenta data.json.tmp antes de zerar" "o .tmp pode ser a cópia boa" Store.java
must "exclusão persiste antes de apagar arquivo" "remoção persistida ANTES de apagar o arquivo" Store.java
check "sem allowBackup com tokens/mídia" 'android:allowBackup="true"' ../../../../AndroidManifest.xml
must "mini player posição fracionária" "(float) layoutParams.leftMargin / max" MiniPlayerController.java
must "rascunho Pinterest não se perde" "host.store.pinterestUrl = s.toString().trim()" ProfileTab.java
# página do site congelada atrás da janela: sem ir ao topo e voltar
must "congelamento de rolagem do site" "startScrollGuard" SocialBrowser.java
must "janela congela página ao abrir" "popupScrollGuardGen = startScrollGuard" SocialBrowser.java
must "captura resiste a site zerar rolagem" "SocialScrollGuard.captureKeepY" SocialBrowser.java
must "revela página já assentada" "janela ainda opaca" SocialBrowser.java
check "sem barragem de retorno da janela" "0L, 350L, 900L}" SocialBrowser.java
check "sem barragem de retorno da grade" "0L, 600L, 1500L" SocialBrowser.java
# Instagram/sites: abrir imagem/baixar não perde onde parou.
# Reset do site não apaga posição salva; voltar SPA restaura;
# congelamento atravessa picker->pasta->progresso->fim e a
# grade densa volta à origem (não a onde carregar mais parou)
must "reset do site nao apaga posicao salva" "shouldRecordScroll" SocialBrowser.java
must "lembrar aba nao apaga posicao" "effectiveRememberY" SocialSessionStore.java
must "voltar SPA restaura posicao" "isHistoryTraversal" SocialBrowser.java
must "restauracao suprime gravacao clamp" "suppressScrollSave" SocialBrowser.java
must "grade de download congela página" "holdPagePosition(host);" SocialBrowser.java
must "escolher pasta congela pagina" "SocialBrowser.holdPagePosition(host);" ImportController.java
must "origem exata da leitura" "collectOriginY" SocialBrowser.java
must "grade densa volta a origem" "restoreDenseOrigin(host);" SocialBrowser.java
must "abrir pasta lembra site" "SocialBrowser.leaveSocialToFolder(host);" ImportController.java
must "toque solta congelamento" "stopActiveScrollGuard(host);" SocialBrowser.java
check "sem guard local do picker que soltava no dismiss" "pickerGuardGen" SocialBrowser.java
check "sem sair do site sem lembrar" "host.socialWebOpen = false;" ImportController.java

# lote final de profissionalização (3.5.1+): telas vivas, Drive,
# PDF/prancheta/popup, fontes livres embutidas
must "perfil retido vivo" 'revealRetained("perfil"' ProfileTab.java
must "aulas retidas vivas" 'revealRetained("aulas"' LessonsController.java
must "cores retidas vivas" 'revealRetained("cores"' ColorsController.java
must "assinatura core tema/fonte/acessibilidade/largura" "retainedSignatureCore" MainActivity.java
must "abas fixas protegidas do despejo" "isProtectedKey" RetainedScreen.java
must "busca de aulas não duplica" "não duplica rede" LessonsController.java
must "drive single-flight" "OPERATION_LOCK" DriveBackup.java
must "drive cancelamento" "cancelCurrentOperation" DriveBackup.java
must "upload retomada por Range" "Content-Range" DriveBackup.java
must "upload checksum md5" "md5Checksum" DriveBackup.java
must "backup lock single-flight" "BACKUP_LOCK" BackupUtil.java
must "zip whitelist" "classifyBackupEntry" BackupUtil.java
check "zip-slip nunca pula calado" "startsWith(tmpCanon)) continue" BackupUtil.java
must "auto-backup valida zip" "validateBackupZip" BackupUtil.java
must "download atomico .part" '".part"' NetUtil.java
must "importacao com teto" "MAX_IMPORT_ITEMS" ImportController.java
must "restauracao single-flight" "RESTORING" BackupRestore.java
check "prancheta sem ScaleGestureDetector amortecido" "ScaleGestureDetector" BoardView.java
must "pinça 1:1 da prancheta" "pinchTransform" BoardView.java
must "pilha de popups de login" "POPUP_STACK" SocialBrowser.java
must "popunder de anúncio fecha sozinho" "shouldAutoClosePopup" SocialBrowser.java
must "auth fora do adblock" "isAuthUrl" SocialBrowser.java
must "diálogo sem salto de largura" "showSmooth" NotesDialog.java
must "pdf detalhe com zoom" "renderRegion" PdfUtil.java
must "pdf detalhe teto de pixels" "DETAIL_MAX_PIXELS" ReaderPageCache.java
must "grade densa trunca percentual" "Math.floor" DenseGridCss.java
must "fontes embutidas ligadas" "FONT_CAVEAT = 9" Appearance.java
must "clamp da fonte cobre embutidas" "0, FONT_MAX)" Appearance.java
check "clamp antigo da fonte" "clamp(value, 0, 5)" Appearance.java
must "opções embutidas na loja" "Caveat manuscrita (embutida)" ThemeStore.java
must "créditos das fontes" "SIL Open Font License" ../../../../../../../FONTES-LICENCAS.md
# zoom do PDF: pinça contínua, detalhe acompanhando sem corte seco
must "pinça por ID de dedo" "pinchId0" ZoomImageView.java
must "pinça avisa a cada movimento (detalhe acompanha)" "detalhe do PDF acompanha a geometria" ZoomImageView.java
must "gesto pinçado fora do toque duplo" "if (!pinchedThisGesture && !(swipeTracking" ZoomImageView.java
must "fator de pinça testável" "PinchZoom.factor" ZoomImageView.java
must "recorte some em fade, sem corte seco" "PinchZoom.detailAlpha" ReaderController.java
must "PDF desliza dentro da faixa sem reinstalar" "slideWithinStrip(slot" ReaderController.java
check "sem detector de escala morto" "ScaleGestureDetector" ZoomImageView.java
# "+ fontes": instalar fonte/tema do celular e online, com validação
must "botão + fontes na loja" '"+ fontes"' ThemeStore.java
check "sem botão + temas (rótulo antigo)" '"+ temas"' ThemeStore.java
must "instalar do celular na loja" "Instalar do celular" ThemeStore.java
must "buscar online Google Fonts" "fonts.google.com" InstalledThemes.java
must "download cai no instalar validado" "downloadAndInstall" SocialBrowser.java
must "google fonts download sem extensão" "fonts.googleapis.com" ThemePack.java
must "host google fonts exato" "isGoogleFontsHost" ThemePack.java
must "zip farejado pelo conteúdo" "isZipMagic" InstalledThemes.java
must "disposition do download aproveitado" "downloadAndInstall(host, str, str3)" SocialBrowser.java
must "fonte instalada manda na aparência" "installedFontId" Appearance.java
must "validação magic de fonte" "isFontMagic" InstalledThemes.java
check "sem pacote de tema preset" "victor-cria-tema" ThemePack.java
must "zip instala fontes" "installFontsFromZip" InstalledThemes.java
check "sem preset instalado" "InstalledPreset" InstalledThemes.java
must "remover fonte volta ao sistema" "FONT_SYSTEM" InstalledThemes.java
must "backup leva temas instalados" "addInstalledThemes" BackupUtil.java
must "whitelist themes no backup" 'startsWith("themes/")' FileUtil.java
must "restauração valida registro de temas" "validateInstalledThemes" BackupUtil.java
must "prefs fonte/tema instalado" "font_installed_id" BackupUtil.java
# "+ ícones": pacote instalável isolado, dimensão independente do tema
must "botão + ícones na loja" '"+ ícones"' ThemeStore.java
must "pacote de ícones parse estrito" "victor-cria-icones" IconPack.java
must "zip de ícones whitelist" "isIconPackEntry" InstalledIconPacks.java
must "validação magic PNG do ícone" "isPngMagic" InstalledIconPacks.java
must "glifo do pacote sem moldura" "glyphPixelsOk" IconPack.java
must "pacote manda no glifo central" "drawableForGlyph" AppIcons.java
must "trocar UI invalida retidas" "Appearance.uiMode" MainActivity.java
must "download .vcicones desvia p/ ícones" "looksLikeIconDownload" SocialBrowser.java
must "zip com icones.json delega" "isIconPackZip" InstalledThemes.java
must "página congelada no download de ícones" "página fica congelada onde parou" SocialBrowser.java
must "backup leva pacotes de ícones" "addInstalledIcons" BackupUtil.java
must "whitelist icons no backup" 'startsWith("icons/")' FileUtil.java
must "restauração valida pacotes de ícones" "validateInstalledIcons" BackupUtil.java
must "prefs pacote de ícones" "icon_pack_installed_id" BackupUtil.java
must "remover pacote volta aos desenhados" "clearPack" InstalledIconPacks.java
must "catálogo de funções com semântica" "termsPt" IconCatalog.java
must "conjuntos livres pré-configurados" "phosphoricons.com" IconCatalog.java
must "fechar é X nunca exclamação" "nunca exclamação" IconCatalog.java
must "baixar conjunto pronto do catálogo" "downloadCatalogSet" InstalledIconPacks.java
must "download do catálogo só Iconify" "isAllowedDownloadUrl" InstalledIconPacks.java
must "buscar por função nos sites" "showFunctionCatalog" ThemeStore.java
must "buscar online ícones abre sites livres" "showFreeIconSites" ThemeStore.java
check "sem busca genérica pelo formato de ícones" "victor-cria-icones%22" InstalledIconPacks.java
check "sem opção buscar pacote online" "Buscar pacote .vcicones online" ThemeStore.java
must "svg do catálogo com whitelist" "fora da whitelist" SvgIcon.java
must "Solar conjunto pronto com atribuição" "480 Design" IconCatalog.java
must "Solar mapeado por função" "SET_SOLAR" IconCatalog.java
must "site de ícones orienta conjunto pronto" "isIconSiteUrl" SocialBrowser.java
must "baixar imagens mesmo assim em site de ícones" "collectImagesFromPageForce" SocialBrowser.java
must "svg recusa script" "lower.contains(\"<script\")" SvgIcon.java
must "Fluent Color artístico mapeado" "SET_FLUENT_COLOR" IconCatalog.java
must "Fluent Emoji artístico mapeado" "SET_FLUENT_EMOJI" IconCatalog.java
must "svg gradiente local artístico" "parseGradients" SvgIcon.java
must "loja de temas com glifo próprio" "THEME = 75" AppIcons.java
must "loja de temas pelo rótulo" "loja de temas" AppIcons.java
must "tema no catálogo de funções" '"tema", "Loja de temas"' IconCatalog.java
# favicon real dos sites salvos: cache por host, sem filtro, letra de reserva
must "favicon candidatos declarados" "parseIconLinks" SiteFavicon.java
must "favicon só https" "resolveHttps" SiteFavicon.java
must "favicon fareja formato" "sniffFormat" SiteFavicon.java
must "favicon cache por host" "site-favicons" SiteFavicons.java
must "favicon sem filtro de conteúdo" "Sem filtro de conteúdo" SiteFavicons.java
must "favicon da WebView guardado" "onReceivedIcon" SocialBrowser.java
must "favicon não sobrescreve outro domínio" "não sobrescreve o" SocialBrowser.java
must "selo do site no Perfil" "SiteFavicons.badgeView" MainActivity.java
must "favicon respeita adblock" "AdBlock.shouldBlock(candidate" SiteFavicons.java
must "backup leva favicons" "addSiteFavicons" BackupUtil.java
must "whitelist favicons no backup" 'startsWith("favicons/")' FileUtil.java
must "favicon segue redirect do encurtador" "resolveFinalUrl" SiteFavicons.java
must "favicon URL exata p/ redirect" "httpsExactUrl" SiteFavicon.java
must "favicon destino real aceito" "acceptResolvedSite" SiteFavicon.java
must "favicon login não vira ícone" "accounts." SiteFavicon.java
must "favicon WebView destino do encurtador" "receivedIconAccepted" SocialBrowser.java
must "favicon círculo preenchendo selo" "circularBitmap" SiteFavicons.java
must "favicon geometria do círculo" "circleScale" SiteFavicon.java
must "favicon falha antiga não bloqueia" "fail-v2" SiteFavicons.java
check "favicon sem padding no selo" "img.setPadding" SiteFavicons.java
# mascote animado: emoções, escalada de paciência, pacote validado
must "catálogo de emoções do mascote" "PAUSA_INTERROMPIDA" MascotEmotions.java
must "escalada de paciência por ignorado" "reminderEmotion" MascotEmotions.java
must "lembrete usa emoção escalada" "mascotCardHeaderEmotion" StudyController.java
must "pausa feita comemora" "COMEMORANDO" StudyController.java
must "pacote mascote exige GIF transparente" "gifOk" MascotPack.java
must "sites GIF sem fundo conhecidos" "isTransparentGifSite" MascotPack.java
must "download mascote isolado" "looksLikeMascotDownload" SocialBrowser.java
must "instalar mascote transacional" "tmp-install" InstalledMascotPacks.java
must "fallback mascote atual por emoção" "emotionFile" MascotCard.java
must "botão + mascotes no Perfil" "+ mascotes" ProfileTab.java
must "backup leva mascotes" "addInstalledMascots" BackupUtil.java
# criador de mascotes: emoção por emoção da galeria, nome, apagar
must "criador toca emoção e abre galeria GIF" "REQ_PICK_MASCOT_GIF" ProfileTab.java
must "galeria filtrando GIF" '"image/gif"' ProfileTab.java
must "criar novo mascote no fim das emoções" "Criar novo mascote" ProfileTab.java
must "nome do novo mascote" "Nome do novo mascote" ProfileTab.java
must "rascunho fora do backup" "mascot-creator-draft" InstalledMascotPacks.java
must "rascunho só GIF transparente validado" "saveDraftGif" InstalledMascotPacks.java
must "criado salvo como pacote usável" "createCreated" InstalledMascotPacks.java
must "criado marcado no registro (backup leva)" '"created"' InstalledMascotPacks.java
must "botão apagar mascotes no Perfil" "apagar mascotes" ProfileTab.java
must "apagar só criados, com confirmação" "confirmDeleteMascot" ProfileTab.java
must "embutido nunca apagável" "canDelete" MascotCreator.java
must "apagar ativo volta o atual antes" "migração segura" InstalledMascotPacks.java
must "criado ao lado dos embutidos no Perfil" "InstalledMascotPacks.packs(host)" ProfileTab.java
# mascote criado/selecionado aparece: carimbo do Perfil retido
must "carimbo leva mascote ativo" "host.store.mascotPackId," ProfileTab.java
must "carimbo leva lista de mascotes" "InstalledMascotPacks.stamp(host)" ProfileTab.java
must "stamp dos pacotes de mascote" "static synchronized String stamp" InstalledMascotPacks.java
must "fileira nasce no mascote em uso" "revealBtn.getLeft()" ProfileTab.java
must "ações do mascote inteiras embaixo" "mascotActions" ProfileTab.java
# limite de 4 mascotes do usuário, embutidos fora da conta
must "teto de 4 mascotes do usuário" "MAX_USER_MASCOTS = 4" MascotCreator.java
must "5o mascote orienta apagar" "apagar mascotes" MascotCreator.java
must "registro respeita o teto" "canAddUserMascot" InstalledMascotPacks.java
must "criador respeita o teto" "canAddUserMascot" ProfileTab.java
must "backup antigo acima do teto restaura" "MAX_PACKS_RESTORE" BackupUtil.java
must "contagem de mascotes no Perfil" "MAX_USER_MASCOTS" ProfileTab.java
must "volta da galeria reabre o criador" "onCreatorGifPicked" MainActivity.java
must "whitelist mascotes no backup" 'startsWith("mascotes/")' FileUtil.java
for who in xereka patoncio; do
  for emo in feliz cansado chamando-atencao comemorando dormindo pausa-interrompida impaciente bravo; do
    if [ -s "app/src/main/assets/mascotes/$who/$emo.gif" ]; then echo "ok: GIF $who/$emo"; else echo "FALHOU: GIF $who/$emo ausente"; FAIL=1; fi
  done
done
# diálogo sem saída: setMessage + setItems juntos escondem a lista
must "GIFs sem fundo com botões dos sites" "giphy.com/stickers" ProfileTab.java
must "GIFs sem fundo abre dentro do app" "openSocialUrl(names\[which\], urls\[which\])" ProfileTab.java
if python3 - <<'PYEOF'
import glob, re, sys
bad = 0
for f in glob.glob('app/src/main/java/com/victor/victorcria/*.java'):
    if f.endswith('/UiChrome.java'): continue  # definicao do builder: grade 2x2 mostra mensagem+opcoes
    s = open(f, encoding='utf-8').read()
    for m in re.finditer(r'setMessage\(', s):
        chunk = s[m.start():m.start()+900]
        ends = [x for x in (chunk.find('themedDialog()', 10),
                            chunk.find('.show()')) if x > 0]
        if 'setItems(' in chunk[:min(ends + [900])]:
            bad += 1
sys.exit(1 if bad else 0)
PYEOF
then echo "ok: nenhum diálogo setMessage+setItems sem saída"; else echo "FALHOU: diálogo setMessage+setItems esconde a lista"; FAIL=1; fi
# pacotes de ícones sem limite e downloads em paralelo sem se apagar
check "sem teto de pacotes de ícones" "MAX_INSTALLED_PACKS" InstalledIconPacks.java
check "sem teto de pacotes no backup" "MAX_INSTALLED_PACKS" BackupUtil.java
check "sem constante de teto de pacotes" "MAX_INSTALLED_PACKS" IconPack.java
must "staging único por download de ícones" "uniqueSuffix" InstalledIconPacks.java
check "staging compartilhado de catálogo" '"catalog.tmp-install"' InstalledIconPacks.java
must "falha de ícone contada e mostrada" "falharam ao baixar/validar" InstalledIconPacks.java
must "resultado do conjunto em diálogo visível" "Ícones não instalados" ThemeStore.java
must "lista de pacotes sem limite de mostragem" "sem limite de pacotes: lista mostra todos" InstalledIconPacks.java
# padrão único de espaçamento/alinhamento de botões (todas as abas/menus)
must "padrão de botões definido" "STACK_GAP_DP = Design.ITEM_GAP_DP" ButtonLayoutStandard.java
must "respiro de fileira definido" "ROW_GAP_DP = Design.ROW_GAP_DP" ButtonLayoutStandard.java
must "altura mínima botão grande" "BIG_MIN_HEIGHT_DP = 68" ButtonLayoutStandard.java
must "altura mínima chip" "CHIP_MIN_HEIGHT_DP = 56" ButtonLayoutStandard.java
must "botão da fábrica garante o padrão ao entrar" "applyStandardSpacing(this)" UiChrome.java
must "respiro da pilha aplicado" "stackTopMargin" UiChrome.java
must "respiro da fileira aplicado" "rowLeftMargin" UiChrome.java
must "fileira sem deslocamento vertical" "rowVerticalMargin" UiChrome.java
must "fileira alinhada pelo centro" "CENTER_VERTICAL" UiChrome.java
must "texto do botão quebra sem cortar" "standardButtonText" UiChrome.java
must "botões do diálogo no padrão" "dialog.getButton(which)" UiChrome.java
must "menu com respiro padrão" "ButtonLayoutStandard.STACK_GAP_DP" MainMenuViews.java
check "menu com respiro antigo de 5" "bottomMargin = host.dp(5)" MainMenuViews.java
check "toolbar prancheta linha única cortando" "setSingleLine(true)" BoardController.java
if python3 - <<'PYEOF'
import glob, re, sys
bad = []
for f in glob.glob('app/src/main/java/com/victor/victorcria/*.java'):
    if f.endswith('/UiChrome.java'): continue  # definicao do builder: grade 2x2 mostra mensagem+opcoes
    if f.endswith('ColorsController.java'):
        continue  # amostra de cor: grade apertada de propósito
    s = open(f, encoding='utf-8').read()
    if 'new Button(' in s:
        bad.append(f)
    # padding vertical zerado em botão de ação corta o texto
    if re.search(r'\b(item|rb|store|b|bigButton|chip|more|drawn|moreIcons|gallery|saved)\.setPadding\(host\.dp\(\d+\), 0,', s):
        bad.append(f + ' padding')
print('fora do padrão:', bad) if bad else None
sys.exit(1 if bad else 0)
PYEOF
then echo "ok: nenhum botão fora da fábrica/padrão"; else echo "FALHOU: botão fora da fábrica/padrão"; FAIL=1; fi
# lojinha Geração por IA (fundos sob medida, sem chave/API no app)
must "seção Geração por IA na loja" "Geração por IA" ThemeStore.java
must "pasta GERAÇÃO POR IA nomeada" "GERAÇÃO POR IA" AiBackgrounds.java
must "pedido ao Muse montado" "requestText" AiBackgrounds.java
must "pedir com referência" "REQ_PICK_AI_REF" MainActivity.java
must "instalar gerada do celular" "REQ_INSTALL_AI_BG" MainActivity.java
must "staging único fundo IA" "staging-" InstalledAiBackgrounds.java
must "aplicar IA mesmo desfoque galeria" "applyAiBackground" ThemePhotoController.java
must "download IA desviado" "looksLikeAiBackgroundDownload" SocialBrowser.java
must "backup leva geracao-ia" "addAiBackgrounds" BackupUtil.java
must "whitelist geracao-ia" "ENTRY_AI_BG" FileUtil.java
for f in petroleo-noturno pastel-azul-roxo mono-preto vidro-escuro; do
  if [ -f "app/src/main/assets/geracao-ia/$f.webp" ]; then echo "ok: fundo pré-instalado $f"; else echo "FALHOU: fundo pré-instalado $f ausente"; FAIL=1; fi
done
must "loja por secoes reduzidas" "buildSectionList" ThemeStore.java
must "secao IA propria na loja" "geracao-ia" ThemeStore.java
must "menu secoes reduzidas" "MenuNavigation" MainMenuViews.java
must "menu grade ocupa o meio" "new LinearLayout.LayoutParams(-1, 0, 1.0f)" MainMenuViews.java
must "menu rodape data nome versao" "footerDate" MainMenuViews.java
must "menu rodape nome do app" "footerName" MainMenuViews.java
must "menu rodape versao" "footerVersion" MainMenuViews.java
must "menu botoes lado a lado" "addGrid" MainMenuViews.java
must "abertura cai no hero" "vc-start-hero" SplashScreen.java
must "tela de navegacao uma vez por abertura" "homeMenuShownOnOpen" MainActivity.java
must "menu abre direto na grade de abas" "new MenuNavigation(MenuNavigation.TABS)" MainMenuViews.java
must "menu sempre presente tela cheia" "vc-menu" UiChrome.java
must "prancheta cheia usa menu global" "GlassNavBar" MainActivity.java
must "dots sempre presente visualizador" "dotsButton" ViewerController.java
must "menu sempre presente leitor" "readerMenu" ReaderController.java
must "trocar aba fecha leitor salvando pagina" "closeReaderForNavigation" ReaderController.java
must "menu voltar e avancar" "Avançar ›" MainMenuViews.java
must "menu rodape versao nomeada" "versão " MainMenuViews.java
must "velocidades configuraveis categorias" "CAT_JANELAS" Motion.java
must "velocidade padrao 1x opcoes" "SPEED_OPTIONS = {50, 75, 100, 150, 200}" Motion.java
check "sem velocidade fixa unica" "static final float SPEED" Motion.java
must "transicoes restauradas na loja" "Subir suave" ThemeStore.java
must "dimensao transicao restaurada" "TRANS_EXPAND" Appearance.java
must "transicao atual deslize fade" "deslize+fade" Motion.java
must "estilo pastas na loja" "Panorâmicas (fotos dentro)" ThemeStore.java
must "estilo pastas nas funcoes" "Estilo das pastas" MainMenuViews.java
must "chave folder volta a valer" "getInt(\"folder\"" Appearance.java
must "chave transition volta a valer" "getInt(\"transition\"" Appearance.java
must "atualizacao pop-up interno" "maybeShowUpdatePopup" UpdateUtil.java
must "atualizacao em uso periodica" "updateTicker" MainActivity.java
must "download atualizacao sem navegador" "DownloadManager" UpdateUtil.java
must "download atualizacao em Downloads" "DIRECTORY_DOWNLOADS" UpdateUtil.java
must "instalador do Android apos download" "application/vnd.android.package-archive" UpdateUtil.java
must "permissao instalar atualizacao" "canRequestPackageInstalls" UpdateUtil.java
must "pop-up informes do que mudou" "O que mudou:" UpdateUtil.java
must "pop-up pergunta pelo nome" "deseja baixar e instalar a atualização?" UpdateUtil.java
must "pop-up deixar pra depois" "Deixar pra depois" UpdateUtil.java
check "atualizacao sem abrir navegador" "ACTION_VIEW, Uri.parse(url)" UpdateUtil.java
check "sem cores rapidas recolhiveis" "colorsBox" ThemeDialogs.java
check "sem cor personalizada HSV" "showCustomTheme" ThemeDialogs.java
must "prompt IA focavel com teclado" "showPromptKeyboard" ThemeStore.java
must "dialogo janela unica" "GlassPopup.applyDialogWindow" UiChrome.java
must "referencia sem prompt nao trava" "showAiImageSource" ThemeStore.java
must "referencia da galeria" "pickAiReferenceImage" ThemeStore.java
must "referencia das pastas do app" "askAiFolder" ThemeStore.java
must "instalar das pastas do app" "installFromFile" InstalledAiBackgrounds.java
must "referencia pasta via provedor" "novo.pdf/img/" ThemeStore.java
check "sem chave de API no app" "api_key" AiBackgrounds.java
# versionCode nunca menor que a última versão registrada
VC=$(grep -o "versionCode [0-9]*" app/build.gradle | grep -o "[0-9]*")
LAST=$(cat tools/ultima-versao.txt 2>/dev/null || echo 0)
if [ "${VC:-0}" -ge "$LAST" ]; then echo "ok: versionCode $VC >= $LAST"; else echo "FALHOU: versionCode $VC menor que $LAST"; FAIL=1; fi
# aba "mais ícones": todos os pacotes com amostra, aplicar/apagar/instalar/reordenar
must "botão mais ícones acima do + ícones" "mais ícones" ThemeStore.java
must "janela mais ícones" "showMoreIcons" ThemeStore.java
must "amostra visual do pacote" "amostra: até 8 glifos" ThemeStore.java
must "reordenar pacote persiste" "movePack" InstalledIconPacks.java
must "ordem salva no registro" "saveRegistry(host)" InstalledIconPacks.java
must "destino de reordenação preso às pontas" "movedIndex" IconPack.java

must "mapeia arquivo para função" "keyForFileName" IconCatalog.java
must "ZIP comum de ícones" "installGenericZip" InstalledIconPacks.java
must "SVG/PNG solto mapeado" "installLooseIcons" InstalledIconPacks.java
must "pasta de ícones" "installFolder" InstalledIconPacks.java
must "recusa sem função com motivo" "não casou com nenhuma função" InstalledIconPacks.java
must "busca online candidatos PNG da pagina" "iconCandidatesFromHtml" IconCatalog.java
must "PNG transparente prioridade na busca" "candidatePriority" IconCatalog.java
must "icone normalizado tamanho padrao" "writeNormalizedRasterIcon" InstalledIconPacks.java
must "tamanho padrao do icone" "STANDARD_ICON_PX = 192" IconPack.java
must "encaixe sem esticar" "fitStandardSize" IconPack.java
must "loja explica PNG transparente" "PNG de fundo transparente tem" ThemeStore.java
must "conjuntos artisticos predefinidos" "ArtisticIconSets" ThemeStore.java
must "artistico Samsung inspirado" "samsung-inspirado" ArtisticIconSets.java
must "artistico Xiaomi inspirado" "xiaomi-inspirado" ArtisticIconSets.java
must "artistico Apple inspirado" "apple-inspirado" ArtisticIconSets.java
must "artistico RedMagic inspirado" "redmagic-inspirado" ArtisticIconSets.java
must "artistico sem material proprietario" "desenho próprio" ArtisticIconSets.java
must "artistico instala PNG padrao" "installArtisticSet" InstalledIconPacks.java
must "desenho artistico proprio por funcao" "ArtisticGlyphs.draw" InstalledIconPacks.java
must "artistico parte A" "ArtisticGlyphsA" ArtisticGlyphs.java
must "artistico parte B" "ArtisticGlyphsB" ArtisticGlyphs.java
must "artistico parte C" "ArtisticGlyphsC" ArtisticGlyphs.java
must "artistico cartao vibrante" "cartao-vibrante-inspirado" ArtisticIconSets.java
must "artistico neon macinho" "neon-macinho-inspirado" ArtisticIconSets.java
must "artistico parte D" "ArtisticGlyphsD" ArtisticGlyphs.java
must "vibrante motivo solto sem cartao" "sem cartão/moldura atrás dele" ArtisticGlyphsD.java
must "vibrante duotone sem particulas" "silhueta gemea em acento deslocada atras (duotone)" ArtisticGlyphsD.java
check "sem sparkle solto nos conjuntos D" "sparkle(p" ArtisticGlyphsD.java
must "neon escuro composicao propria" "coreNeon(p, glyph)" ArtisticGlyphsD.java
must "neon escuro so contorno" "motifOutline" ArtisticGlyphsD.java
must "suave gradiente continuo" "motifGradient" ArtisticGlyphsD.java
check "neon escuro nao e apple" "|| set == ArtisticIconSets.CORE_NEON" ArtisticGlyphs.java
must "neon sombra macia sem squircle" "sombra macia deslocada atrás do motivo solto" ArtisticGlyphsD.java
must "neon motivo solto sem moldura" "sem squircle/moldura em volta" ArtisticGlyphsD.java
must "conjuntos novos na loja" "brilho vibrante — inspiração" ThemeStore.java
must "artistico vidro colorido" "vidro-colorido-inspirado" ArtisticIconSets.java
must "vidro cores analogas" "analogousColor" ArtisticIconSets.java
must "vidro faixas translucidas mescladas" "faixas diagonais translúcidas de cores análogas" ArtisticGlyphsD.java
must "vidro motivo rico grande" "motivo rico e grande, preenchendo a célula" ArtisticGlyphsD.java
must "vidro sem caixa declarada" "sem caixa/moldura atrás" ArtisticGlyphsD.java
must "artistico brilho vibrante" "brilho-vibrante-inspirado" ArtisticIconSets.java
must "artistico suave claro" "suave-claro-inspirado" ArtisticIconSets.java
must "artistico neon escuro" "neon-escuro-inspirado" ArtisticIconSets.java
check "icone padrao sem squircle suave" "ArtisticIconSets.SOFT" AppIcons.java
check "icone padrao sem neon" "ArtisticIconSets.CORE_NEON" AppIcons.java
must "halo neon" "neonGlow" ArtisticGlyphs.java
must "brilho gradiente tres analogas" "gradiente vibrante de três cores análogas" ArtisticGlyphsD.java
must "brilho colorido embaixo" "brilho colorido embaixo: poça de luz" ArtisticGlyphsD.java
must "brilho motivo rico grande" "motivo rico e grande, preenchendo a célula, em" ArtisticGlyphsD.java
must "brilho sem caixa declarada" "sem caixa, cartão ou squircle atrás" ArtisticGlyphsD.java
must "artistico versao do desenho" "VERSION = 6" ArtisticIconSets.java
must "artistico substitui pacote antigo" "replaceOlderArtisticPack" InstalledIconPacks.java
must "cartoon padrao ultravioleta" "cartoon-ultravioleta" CartoonIconSets.java
must "cartoon padrao rosa incandescente" "cartoon-rosa-incandescente" CartoonIconSets.java
must "cartoon padrao coral ameixa" "cartoon-coral-ameixa" CartoonIconSets.java
must "cartoon padrao sol laranja" "cartoon-sol-laranja" CartoonIconSets.java
must "cartoon instala do asset embutido" "installCartoonSet" InstalledIconPacks.java
must "cartoon validacao do embutido" "builtinCartoonPixelsOk" IconPack.java
must "cartoon na loja" "CartoonIconSets" ThemeStore.java
# pre-instalado gerado por modo (folhas validadas, 76 cada):
# claro Suave, escuro/AMOLED Neon, troca automatica; pacote
# aplicado do usuario continua mandando; cartoon instalado
# sem escolha nao e mais o padrao
must "gerado suave claro" "suave-claro-gerado" GeneratedIconSets.java
must "gerado neon escuro" "neon-escuro-gerado" GeneratedIconSets.java
must "gerado asset embutido" "icones-gerados/" GeneratedIconSets.java
must "gerado 76 funcoes" "ICON_COUNT = 76" GeneratedIconSets.java
must "gerado troca pelo modo" "setForMode" GeneratedIconSets.java
must "gerado claro e branco frio" "UI_BRANCO_FRIO" GeneratedIconSets.java
check "gerado fora do glifo" "useGeneratedPack(packId)" InstalledIconPacks.java
must "gerado cores preservadas" "preserveColors" InstalledIconPacks.java
must "gerado valida manifesto" "gerado incompleto" InstalledIconPacks.java
must "padrao canvas monocromatico" "ArtisticIconSets.MONO" AppIcons.java
must "loja explica monocromatico" "Padrão monocromático" ThemeStore.java
check "loja sem pacote gerado" "Suave/Neon gerado" ThemeStore.java
check "cartoon sem escolha nao e padrao" 'startsWith("Cartoon")' InstalledIconPacks.java
check "sem filtro sobre glifo padrao" "transformColor" InstalledIconPacks.java
# popup fosco na cor do tema (referencia Gemini): blur atras,
# divisorias de lista e nenhum dialogo fora do helper central
must "cartao popup neutro do modo" "lightenPopup(Ui.SURFACE)" UiChrome.java
must "blur atras do popup API31" "FLAG_BLUR_BEHIND" UiChrome.java
must "divisoria fina dos itens do menu" "list.setDivider" UiChrome.java
must "tinta legivel no cartao do tema" "recolorForPopupCard" UiChrome.java
must "desfoque proprio atras do dialogo" "attachDialogBackdrop" UiChrome.java
must "backdrop do dialogo sai ao fechar" "onViewDetachedFromWindow" UiChrome.java
check "sem creme fixo no cartao" "0xFFF4EEE7" UiChrome.java
check "sem tinta fixa do cartao" "POPUP_INK" UiChrome.java
# todos os menus no mesmo estilo: menu principal/gaveta tambem e
# cartao creme fosco com tinta escura sobre o fundo desfocado
must "menu principal tinta do tema no cartao" "UiChrome.popupInk()" MainMenuViews.java
must "janela sombra 50" "SHADOW_ALPHA = 0x80" GlassPopup.java
check "menu principal sem painel transparente" "drawer.setBackground(null)" MainMenuViews.java
if grep -rn "new AlertDialog.Builder(host)" app/src/main/java --include=*.java | grep -q .; then echo "FALHOU: dialogo fora do themedDialog"; FAIL=1; else echo "ok: nenhum dialogo fora do themedDialog"; fi
# animacoes: linguagem unica a 1x em todos os caminhos de uso
must "curvas unicas de movimento" "MotionCurves" Motion.java
must "pose das transicoes numa tabela so" "float.. pose" Motion.java
must "deslize de imagens na mesma tabela" "float.. swipeStyle" Motion.java
must "transicao diagonal na loja" "Deslize diagonal" ThemeStore.java
must "virar pagina na loja" "Virar página" ThemeStore.java
must "assentar na loja" "Assentar suave" ThemeStore.java
must "iris na loja" "Íris" ThemeStore.java
must "teto de transicao 12" "TRANS_MAX = TRANS_IRIS" Appearance.java
must "pose recebe transicao" "pose(int transition" Motion.java
must "caso 0 alfa 3483" "soft ? 0.92f : 0.85f" Motion.java
must "caso 0 tx 3483" "soft ? 14f : 18f" Motion.java
must "sem animacao respeitado" "TRANS_NONE" TransitionAnim.java
check "sem transicao em pacote" "transition" ThemePack.java
must "splash a 1x" "TransitionAnim.applyExit(host, splash" SplashScreen.java
must "visualizador na velocidade de imagens" "Motion.CAT_IMAGEM" ViewerAnimation.java
must "retorno do visualizador revela o feed junto" "overlay.setBackgroundColor(0)" ViewerAnimation.java
must "fundo do visualizador esmaece no fechamento" "child.animate().alpha(0f)" ViewerAnimation.java
must "fechamento do visualizador nao reinicia" "if (closing) return" ViewerController.java
check "sem fundo opaco segurando o retorno" "fundo NÃO esmaece" ViewerAnimation.java
must "secao recolhivel anima" "animateSectionToggle" UiChrome.java
must "loja troca de secao desliza" "shownSection" ThemeStore.java
check "sem duracao crua no visualizador" "setDuration(340L)" ViewerAnimation.java
check "sem duracao crua em caminho nenhum" "setDuration(1" MascotCard.java
check "sem curva propria no zoom" "new DecelerateInterpolator" ZoomImageView.java
check "sem curva propria na prancheta" "new DecelerateInterpolator" BoardView.java
check "sem curva propria no mascote" "new OvershootInterpolator" MascotCard.java
# textos: explicacao mora na Ajuda; tela fica objetiva
must "ajuda cobre loja e geracao IA" "Loja de temas e Geração por IA" TabsController.java
must "ajuda cobre atualizacao interna" "pasta Downloads, sem navegador" TabsController.java
check "sem explicacao longa de sites no perfil" "extensor, sem filtro" ProfileTab.java
check "sem explicacao longa de backup" "100% do app: foto/capa" BackupViews.java
check "sem explicacao longa da lojinha IA" "Fundo sob medida gerado pelo Muse para você" ThemeStore.java
must "mascote como secao da prancheta" "addStudySection" BoardViews.java
must "tempo de estudo na prancheta" "Tempo de estudo" BoardViews.java
check "perfil sem bloco do mascote" "pv.breakBox" ProfileTab.java
check "perfil sem bloco do tempo" "pv.studyTimeBox" ProfileTab.java
must "tela de carregamento do download" "Baixando VICTOR CRIA" UpdateUtil.java
must "progresso do download na tela" "downloadPercent" UpdateUtil.java
must "erro do download com motivo" "downloadErrorMessage" UpdateUtil.java
must "tentar de novo no erro" "Tentar de novo" UpdateUtil.java
must "nome unico evita arquivo existente" "yyyyMMdd-HHmmss" UpdateUtil.java
must "reabre tela do download em andamento" "watchingId" UpdateUtil.java
check "download sem toast de erro calado" "Não consegui iniciar o download da atualização.\");" UpdateUtil.java
# submenu da aba: folha de vidro de baixo, desfoque atras
must "submenu da aba existe" "showTabSubmenu" MainMenuViews.java
must "submenu so funcoes da aba" "contextualActions(host)" MainMenuViews.java
must "folha submenu altura regra pura" "sheetHeightDp(screenHDp)" MainMenuViews.java
check "sem popup quadrado submenu" "popupSquareSideDp" MainMenuViews.java
check "popup sem largura antiga" "submenuWidthDp" MainMenuViews.java
must "folha grade 2x2 rolavel" "addGrid2x2" MainMenuViews.java
check "sem grade 3x3 funcoes" "addGrid3x3" MainMenuViews.java
must "folha titulo e fechar" "sheetHeader" MainMenuViews.java
check "popup sem altura alta antiga" "submenuMaxHeightDp" MainMenuViews.java
must "popup mantem abas do app" "Abas do app" MainMenuViews.java
must "menu inferior abre submenu" "host.showTabSubmenu()" GlassNavBar.java
must "submenu nome falado" "Abrir submenu da aba" UiChrome.java
must "abertura continua tela cheia" "openHomeMenuOnce" MainActivity.java
# prancheta em paisagem: botao canto superior esquerdo, trava so nela
must "botao rodar prancheta canto esquerdo" "Gravity.START" BoardController.java
must "botao rodar chama alternancia" "host.toggleBoardLandscape()" BoardController.java
must "icone celular com setas" "ROTATE_PHONE = 76" AppIcons.java
must "paisagem sensor dos dois lados" "SCREEN_ORIENTATION_SENSOR_LANDSCAPE" MainActivity.java
must "retrato sensor dos dois lados" "SCREEN_ORIENTATION_SENSOR_PORTRAIT" MainActivity.java
must "sair da prancheta libera orientacao" "SCREEN_ORIENTATION_UNSPECIFIED" MainActivity.java
must "sincroniza orientacao no render" "syncBoardOrientation();" MainActivity.java
must "centro guardado antes de girar" "prepareForOrientationChange" BoardView.java
must "centro reaplicado no novo tamanho" "translationForCenter" BoardView.java
must "regra pura de orientacao" "modeFor" BoardOrientation.java
must "funcao rodar catalogada" "rodar_paisagem" IconCatalog.java
# abertura rastreavel ao menu atual, sem piscar antes da escolha
must "menu atual atras da splash" "prepareHomeMenuBehindSplash" MainActivity.java
must "fundo abertura com menu vigente" "captureSplashBackdrop" MainActivity.java
must "captura exclui so a splash" "captureBlurredExcluding" BlurUtil.java
must "menu abaixo da splash" "addMenuOverlay" MainMenuViews.java
must "menu abertura assentado" "menuSettledOnce" MainMenuViews.java
must "splash captura apos layout" "OnGlobalLayoutListener" SplashScreen.java
must "splash recaptura capa foto" "Motion.SPLASH_RECAPTURE_DELAY_MS" SplashScreen.java
must "splash fundo atual ao girar" "refreshBackdrop" SplashScreen.java
must "abertura captura home vigente" "host.captureSplashBackdrop()" SplashScreen.java
must "hub captura tela atual sem menu" "host.captureBlurredBackdrop()" SplashScreen.java
must "splash acima do menu na ordem Z" "SPLASH_ELEVATION_DP" SplashScreen.java
must "splash na frente ao nascer" "splash.bringToFront()" SplashScreen.java
must "menu reafirma splash na frente" "host.splashView.bringToFront()" MainMenuViews.java
must "elevacao do menu numa constante so" "MENU_OVERLAY_ELEVATION_DP" MainMenuViews.java
check "menu sem elevacao crua sobre a splash" "overlay.setElevation(host.dp(24))" MainMenuViews.java
must "splash uma vez por abertura" "splashShownOnce" MainActivity.java
must "regra pura splash acima do menu" "splashAboveMenu" MenuNavigation.java
# pilha menu/submenu/escolha + telas: voltar um nivel, tela limpa
must "camadas do menu empilhadas" "pushFrame" MainMenuViews.java
must "voltar desce um nivel do menu" "backMenuLevel" MainMenuViews.java
must "escolha empilhada com atual" "showChoice" MainMenuViews.java
must "acao fica no menu p/ dialogo" "MenuAction.stay" MainMenuViews.java
must "dialogo sobre menu rastreado" "trackMenuDialog" UiChrome.java
must "pilha de telas do app" "NavStack" NavStack.java
must "voltar de aba vai a tela inicial" "goHome();" MainActivity.java
must "voltar da raiz sustenta tela inicial nova" "showStartHubBase();" MainActivity.java
check "abas do submenu sem menu antigo padrao" "toTabs.setOnClickListener(v -> showMainMenu(host))" MainMenuViews.java
must "menu antigo so camada interna reordenar" "Reordenar abas" SplashScreen.java
must "hub reutiliza tela inicial" "showHub" SplashScreen.java
must "saida so do menu-base" "frame.base" MainMenuViews.java
must "saida sem mascote" "Tem certeza que quer sair?" ProfileTab.java
must "alca reordenar 3 tracinhos" "Segurar para reordenar" MainMenuViews.java
must "segurar 4s reordenar" "REORDER_HOLD_MS = 4000L" MenuNavigation.java
must "reordenar tempo real" "preview(target)" MainMenuViews.java
check "sem toggle flutuante antigo" "addFloatingToggle(frameLayout" BoardController.java
check "sem toggle flutuante leitor" "addFloatingToggle(frameLayout" ReaderController.java
check "pastas sem chips espalhados" "chipsRow" FolderImageTabs.java
check "livros sem chips espalhados" "chipsRow" ReaderController.java
check "cabecalho sem paleta duplicada" "Button palette" UiChrome.java
must "busca pelo submenu pastas" "Buscar nas suas pastas" MainMenuViews.java
must "ordenacao escolha com atual" "MenuAction.choice" MainMenuViews.java
# transicao menu<->aba sincronizada, sem piscada/fantasma
must "relogio unico troca de aba" "TAB_BASE_MS = 660L" Motion.java
must "troca de imagem mais lenta" "IMAGE_BASE_MS = 780L" Motion.java
must "deslize de imagem na base de imagem" "Motion.IMAGE_BASE_MS" ZoomImageView.java
must "curva de entrada macia" "0.33f, 0.0f, 0.20f, 1.0f" Motion.java
check "deslize de imagem fora do retorno curto" "animateSwipeTo(-dir * getWidth(), Motion.TAB_SOFT_BASE_MS" ZoomImageView.java
must "fechar menu no relogio da aba" "CLOSE_BASE_MS = Motion.TAB_BASE_MS" MenuNavigation.java
must "troca embaixo do menu opaco" "REVEAL_AFTER_MS = 0L" MenuNavigation.java
check "sem troca no meio da saida do menu" "postDelayed(after, Motion.delay(210L))" MainMenuViews.java
must "todas camadas saem juntas" "List<MenuFrame> leaving" MainMenuViews.java
must "conteudo recua e volta com menu" "animateContentForMenu" MainActivity.java
must "retrato tela anterior crossfade" "captureTransitionSnapshot" MainActivity.java
must "menu fechando anima junto da aba" "mesmo relógio da saída dele" MainActivity.java
# download de atualizacao velho/preso nunca reaparece
must "descarte download versao velha" "shouldDiscardDownload" UpdateCheckPolicy.java
must "retomada so download valido" "shouldResumeDownload" UpdateUtil.java
must "cancelar download apaga registro" "discardDownload" UpdateUtil.java
must "instalar revalida versao" "discardIfStale(activity, version)" UpdateUtil.java
# cabecalho foto/titulo/VICTOR CRIA so no Perfil; resto so o necessario
must "regra cabecalho so no Perfil" "showProfileHeader" MenuNavigation.java
must "cabecalho enxuto fora do Perfil" "HEADER_COMPACT_TAG" UiChrome.java
must "compacto sem respiro sobre conteudo" "headerCompact && scrollable" HeaderScreenLayout.java
check "sem avatar fora do Perfil no cabecalho" "avatarView(42" BoardController.java
# camadas da prancheta: segurar abre opcoes, ordem persiste
must "segurar imagem abre opcoes" "onItemOptions" BoardView.java
must "opcoes notas e camadas" "showItemOptions" BoardController.java
must "trazer para frente" "bringToFront" BoardLayers.java
must "jogar para tras" "sendToBack" BoardLayers.java
check "tocar nao traz p/ frente sozinho" "this.board.items.remove(hitItem)" BoardView.java
# sistema visual moderno/minimalista: degraus, respiro e vidro
must "sistema visual unico" "ICON_OPTICAL_SCALE" Design.java
must "raio em degraus do sistema" "Design.radiusTier(baseDp)" Appearance.java
check "raio-bolha antigo" "baseDp + (baseDp >= 14 ? 6 : 3)" Appearance.java
check "superficie sem fio de vidro" "hairline(host" ThemeApplier.java
must "gradiente suave do sistema" "reflectiveSurfaceBg" ThemeApplier.java
check "gradiente pesado antigo" "0.045f" ThemeApplier.java
must "botao sombra suave do vidro" "sombra suave vem do botão de vidro" UiChrome.java
must "tipografia em degraus" "Design.typeSize(f)" UiChrome.java
must "janela raio 36" "RADIUS_DP = 36" GlassPopup.java
must "popup largura 88" "WIDTH_PCT = 88" GlassPopup.java
must "icone artistico com respiro na grade" "grade 0..100" ArtisticGlyphs.java
check "icone enchendo a caixa" "s / 100f * 1.30f" AppIcons.java
must "menu respiro de janela" "Design.WINDOW_PAD_DP" MainMenuViews.java
# mascotes de perfil e detalhe vivo REMOVIDOS: so a foto comum
# parada; campo legado preservado e ignorado; mascote de pausas
# continua na Prancheta
check "sem mascote de perfil no avatar" "ProfileMascot" ProfileTab.java
check "sem mascote de perfil na abertura" "ProfileMascot" SplashScreen.java
check "sem mascote de perfil na loja" "buildProfileMascotsSection" ThemeStore.java
check "sem mascotes de perfil no submenu" "Mascotes de perfil" MainMenuViews.java
check "sem detalhe vivo no Perfil" "LivingDetail" ProfileTab.java
check "sem detalhe vivo na abertura" "LivingDetail" SplashScreen.java
check "sem detalhe vivo no menu" "LivingDetail" MainMenuViews.java
check "sem detalhe vivo na espera" "LivingDetail" ImportProgressViews.java
check "sem detalhe vivo no download" "LivingDetail" UpdateUtil.java
must "campo legado preservado e ignorado" "legado: mascotes de perfil removidos" Store.java
must "foto quadrada parada na abertura" "foto de perfil quadrada de cantos arredondados, no" SplashScreen.java
must "saida confirmacao comum" "saída: confirmação comum" ProfileTab.java
must "mascote de pausas continua na prancheta" "addStudySection" BoardViews.java
if [ -e "$SRC/ProfileMascots.java" ] || [ -e "$SRC/ProfileMascotView.java" ] || [ -e "$SRC/LivingDetail.java" ] || [ -e "$SRC/LivingDetailView.java" ]; then echo "FALHOU: arquivo de mascote de perfil/detalhe vivo voltou"; FAIL=1; else echo "ok: arquivos de mascote de perfil removidos"; fi
# transicao escolhida em TODOS os caminhos, sincronizada 1x
must "ajudante unico de transicao" "static void applyEnter" TransitionAnim.java
must "folha expande do rodape" "footerOriginFraction" MainMenuViews.java
must "folha desce deslizando" "backMenuLevel" MainMenuViews.java
must "pagina do menu na transicao escolhida" "TransitionAnim.applyEnter(host, listBox" MainMenuViews.java
must "secao da loja na transicao escolhida" "TransitionAnim.applyEnter(host, box" ThemeStore.java
must "popup na transicao escolhida" "TransitionAnim.applyEnter(host, view, 1, true)" UiChrome.java
must "dialogo estilo por transicao" "dialogAnimationStyle" UiChrome.java
must "dialogo transicao atual" "VcDialogTrans0" UiChrome.java
must "dialogo iris restaurado" "VcDialogTrans12" UiChrome.java
if [ -e app/src/main/res/anim/vc_trans_12_enter.xml ] && [ -e app/src/main/res/anim/vc_trans_1_exit.xml ] && [ ! -e app/src/main/res/anim/vc_trans_4_enter.xml ]; then echo "ok: xml vc_trans restaurados sem o 4"; else echo "FALHOU: xml vc_trans"; FAIL=1; fi
must "render anima toda troca de contexto" "currentTransitionKey" MainActivity.java
must "render sem excluir menu da transicao" "com o menu fechando (mesmo relógio" MainActivity.java
check "menu sem suprimir pose da aba" "suppressNextTransition = true" MainMenuViews.java
must "heavy anima so o retrato" "heavy: só o retrato anima" MainActivity.java
must "previa colada borda com borda" "previewOffset(dx, direction, width)" ViewerViews.java
check "previa sem fracao descolada" "style\[3\]" ViewerViews.java
must "entrada de imagem no estilo escolhido" "applyIncomingStyle" ZoomImageView.java
must "deslize sem transicao dupla no render" "passagem imagem→imagem já animou" ViewerController.java
must "fechar visualizador sem vazar supressao" "sem suprimir a próxima transição" ViewerController.java
must "janela do site na transicao escolhida" "TransitionAnim.applyEnter(host, linearLayout" SocialBrowser.java
must "mini player na transicao escolhida" "TransitionAnim.applyEnter(host, host.miniPlayerView" MiniPlayerController.java
must "splash sai na transicao escolhida" "TransitionAnim.applyExit(host, splash" SplashScreen.java
must "abrir fechar menu um relogio so" "OPEN_BASE_MS = Motion.TAB_BASE_MS" MenuNavigation.java

# auditoria de ponta a ponta 2026-12-23: achados nao podem voltar
# navegacao
must "busca limpa ao trocar de aba" "clearSearchState" MainMenuViews.java
must "cartao do menu consome toque" "card.setClickable(true)" MainMenuViews.java
must "drawer do menu consome toque" "drawer.setClickable(true)" MainMenuViews.java
must "girar com menu reseta conteudo" "resetContentAfterMenuClose" MainMenuViews.java
must "corrida STAY com geracao" "menuStayGeneration" MainMenuViews.java
must "goTab reescreve pilha p/ inicio" "resetToHome" MainMenuViews.java
must "voltar segurado ignorado" "getRepeatCount()" MainActivity.java
must "refs de pagina do menu limpas" "pageRefs" MainMenuViews.java
must "popup notas preso na tela" "clampPopup" NotesDialog.java
# midia
must "swipeTo guarda fechado" "if (!open) return" ViewerController.java
check "sem open=false direto fora do viewer" "viewerController.open = false" BoardController.java
check "sem open=false direto nas pastas" "viewerController.open = false" FolderImageDialogs.java
must "importar prancheta via placeImages" "placeImages" BoardController.java
must "invalidacao unica de thumb" "invalidateImage" ThumbLoader.java
must "viewer idempotente mesma imagem" "shownImageId" ViewerController.java
must "pinca antes do hi-res preservada" "keepZoom" ZoomImageView.java
must "pinca terceiro dedo nao encerra" "pinchShouldEnd" BoardView.java
must "pdf fecha fora da UI" "requestCloseAsync" ReaderController.java
# dados/backup/drive
must "backup exige midia referenciada" "collectReferencedMedia" BackupUtil.java
must "freeze dentro do save" "frozenForRestore" Store.java
must "restoring resetado" "RESTORING.set(false)" BackupRestore.java
must "saveNow retorna sucesso" "boolean saveNow" Store.java
must "export confere referenciados" "TrackingZip" BackupUtil.java
must "zip validado regra unica" "validatedEntries" BackupUtil.java
must "journal de restauracao" "restore-journal.json" BackupUtil.java
must "recuperacao na abertura" "recoverInterruptedRestore" Store.java
must "exclusao livro no mesmo save" "preparePermanentDeleteBook" Store.java
must "id seguro nome chapado" "isSafeFlatId" FileUtil.java
must "thumb nunca vira caminho" "safeThumbFileName" Store.java
must "float finito na serializacao" "finiteFloat" Store.java
must "corrupcao sinalizada" "dataCorruptedOnLoad" Store.java
must "reset completo de estado" "resetStateToDefaults" Store.java
must "pref fundo IA conhecida" "ai_bg_id" BackupUtil.java
must "pref pdf externo conhecida" "pdf_externo" BackupUtil.java
must "drive confere size e md5" "remoteBackupMatches" DriveBackup.java
must "drive 308 sem progresso falha" "uploadMadeNoProgress" DriveBackup.java
must "scanner de livros com teto" "MAX_SCAN_BOOKS" BookScanner.java
must "criterio vazio inclui instalados" "isEmptyApp" BackupRestore.java
must "flush retorna sucesso" "boolean flushAllPendingSaves" MainActivity.java
# sites/update/temas
must "instalador nao reabre em loop" "install_launched" UpdateUtil.java
must "apk conferido antes de instalar" "getPackageArchiveInfo" UpdateUtil.java
must "popup fecha forcado no destroy" "forceCloseAllPopups" MainActivity.java
must "todos popups pausam" "pauseAllPopups" MainActivity.java
must "so popup topo retoma" "resumeTopPopup" MainActivity.java
must "frame de aba removido no trim" "removeTabFrame" MainActivity.java
check "sem staging fixo de fonte" "font.tmp-install" InstalledThemes.java
check "sem staging fixo de download tema" "download.tmp-install" InstalledThemes.java
if grep -q "AuditDataTest" tools/testar.sh && grep -q "AuditSitesThemesTest" tools/testar.sh && grep -q "AuditNavMediaTest" tools/testar.sh; then echo "ok: testes de auditoria ligados"; else echo "FALHOU: testes de auditoria fora do testar.sh"; FAIL=1; fi
# mesclar completo: roda inteira + possibilidades da paleta
must "mesclar fonte roda completa" "Roda completa" ColorsController.java
must "mesclar roda todas as cores" "MixColors.wheelColors" ColorsController.java
must "mesclar fonte tabela 800" "__800" ColorsController.java
must "mesclar fonte kits de material" "__kits" ColorsController.java
must "mesclar grade quadrados arredondados" "MixGridView" ColorsController.java
must "grade mesclar cantos arredondados" "drawRoundRect" MixGridView.java
must "mesclar camadas com intensidade" "mixWeights" ColorsController.java
must "mesclar soma de pigmento" "MixColors.pigmentColor" ColorsController.java
must "mesclar sobreposicao na ordem" "MixColors.overlayColor" ColorsController.java
must "mesclar quatro possibilidades" "Quatro possibilidades desta mistura" ColorsController.java
must "mesclar ajustes de previa" "applyMixAdjust" ColorsController.java
must "mesclar salvar como paleta" "saveMixResult" ColorsController.java
must "roda completa 72 matizes" "WHEEL_HUES = 72" MixColors.java
check "mesclar sem teto de 240 cores" "allColors.size() >= 240" ColorsController.java
check "mesclar sem excluir paletas do usuario" "senão viram centenas de botões" ColorsController.java
if grep -q "MixColorsTest" tools/testar.sh; then echo "ok: teste do mesclar ligado"; else echo "FALHOU: MixColorsTest fora do testar.sh"; FAIL=1; fi
# pdf abre direto no leitor Xiaomi, sem precisar voltar
must "leitor externo no proximo quadro" "getDecorView().post" ReaderController.java
must "leitor externo permissao explicita da uri" "grantUriPermission" ReaderController.java
must "dialogo dispensado antes de abrir livro" "dialogInterface.dismiss" ReaderController.java
check "sem lancar leitor dentro do clique" "host.startActivity(direct)" ReaderController.java
# pdf pesado: entrega igual a abertura fora do app, sem copia
must "pdf pesado uri mediastore do arquivo real" "mediaStoreUri(book)" ReaderController.java
must "pdf caminho real do documentid" "realPathFromDocumentId" PdfOpenPolicy.java
must "provedor pdf informa tamanho sem ler" "OpenableColumns.SIZE" PdfFileProvider.java
must "provedor pdf informa nome" "OpenableColumns.DISPLAY_NAME" PdfFileProvider.java
must "leitor externo em cache" "lastExternalReaderPkg" ReaderController.java
must "pdf pesado retorno imediato" "PdfOpenPolicy.isHeavy(book.fileSize)" ReaderController.java
if grep -q "PdfOpenPolicyTest" tools/testar.sh; then echo "ok: teste pdf pesado ligado"; else echo "FALHOU: PdfOpenPolicyTest fora do testar.sh"; FAIL=1; fi
# nova navegacao: icones no rodape + tela inicial com recentes
must "menu rodape icone maior" "ICON_NAV_DP = 54" Design.java
must "reordenar segurar 4s no painel" "REORDER_HOLD_MS" MainMenuViews.java
must "cascata salva ordem no painel" "saveMenuOrder" MainMenuViews.java
must "abertura cai na tela inicial" "goHome();" MainActivity.java
must "inicio capa foto nome foco" "whoRow" ProfileTab.java
check "ultimos acessos fora do Perfil" "HomeRecents" ProfileTab.java
must "pilha raiz tela inicial" "resetToHome" NavStack.java
# vidro fosco: cabecalho/abertura/menu na cor do fundo, desfoque real
must "cabecalho faixa desfocada real" "captureBlurredTopStrip" HeaderScreenLayout.java
must "cabecalho veu neutro do modo" "veu neutro do modo" HeaderScreenLayout.java
check "cabecalho sem tinta da imagem" "tintFor" HeaderScreenLayout.java
must "cabecalho vidro entre conteudo e titulo" "drawFrost" HeaderScreenLayout.java
check "cabecalho sem fundo chapado opaco" "bar.setBackground(headerFadeBg" UiChrome.java
must "cabecalho conteudo esmaece sob barra" "applyTopFade(scrollable)" HeaderScreenLayout.java
must "cabecalho config frost fixa" "HEADER_FROST_ALPHA = 96" FrostedGlass.java
must "cabecalho config veu fixa" "HEADER_VEIL_ALPHA = 16" FrostedGlass.java
must "cabecalho config fade fixa" "HEADER_FADE_DP = 72" UiChrome.java
must "tinta baseada na imagem de fundo" "backgroundTint" UiChrome.java
must "superficie vidro sobre desfoque" "GlassDrawable" UiChrome.java
must "menu inicial fallback tingido pelo fundo" "UiChrome.backgroundTint(host)" MainMenuViews.java
check "abertura sem veu tingido" "SPLASH_VEIL" SplashScreen.java
check "abertura sem botao iniciar" "\"Iniciar\"" SplashScreen.java
must "nova abertura capa gradiente transparente real" "PorterDuff.Mode.DST_IN" SplashScreen.java
check "hero sem picos de luz" "peakShaders" SplashScreen.java
check "tela inicial sem botoes duplicados do rodape" "heroLabels" SplashScreen.java
check "tela inicial sem rodape proprio duplicado" "vc-start-footer" SplashScreen.java
must "nova abertura painel desce de cima" "surge de cima para baixo" SplashScreen.java
must "nova abertura voltar um nivel do painel" "startBackAction" MainActivity.java
must "nova abertura entra na aba escolhida" "enterFromStartScreen" MainActivity.java
must "nova abertura regra pura" "StartScreenPolicy" StartScreenPolicy.java
must "nova abertura painel quase tela cheia" "PANEL_FRACTION = 0.93f" StartScreenPolicy.java
must "capa mescla em todas as bordas" "coverAlphaY" StartScreenPolicy.java
must "capa fade horizontal e vertical" "fadeY" SplashScreen.java
must "painel abas lista textos" "lista de abas do painel" SplashScreen.java
check "painel sem respiro que cortava ultima fileira" "host.dp(150)" SplashScreen.java
if grep -q "StartScreenPolicyTest" tools/testar.sh; then echo "ok: teste nova tela inicial ligado"; else echo "FALHOU: StartScreenPolicyTest fora do testar.sh"; FAIL=1; fi
if grep -q "CoverFadePolicyTest" tools/testar.sh; then echo "ok: teste fade capa ligado"; else echo "FALHOU: CoverFadePolicyTest fora do testar.sh"; FAIL=1; fi
must "foto abertura sem moldura" "canto sobre a capa, sem moldura nenhuma" SplashScreen.java
check "abertura sem veu preto fixo" "0x59000000" SplashScreen.java
check "foto abertura sem caixa surface" "roundedBg(Ui.SURFACE_ALT, 28)" SplashScreen.java
if grep -q "FrostedGlassTest" tools/testar.sh; then echo "ok: teste vidro fosco ligado"; else echo "FALHOU: FrostedGlassTest fora do testar.sh"; FAIL=1; fi
# icones maiores: selecionado maior que o normal, sem sobrar borda
must "icone grande maior" "ICON_BIG_DP = 42" Design.java
must "icone grande selecionado maior" "ICON_BIG_SELECTED_DP = 50" Design.java
must "icone chip selecionado maior" "ICON_CHIP_SELECTED_DP = 40" Design.java
must "icone so-icone maior" "ICON_ONLY_DP = 50" Design.java
must "icone rodape grande" "ICON_NAV_DP = 54" Design.java
must "icone rodape selecionada maior" "ICON_NAV_SELECTED_DP = 72" Design.java
must "fabrica icone pela escala selecionado" "Design.iconDp(true, iconOnly, z," UiChrome.java
must "fabrica chip icone pela escala" "Design.iconDp(false, iconOnly, z," UiChrome.java
check "sem barra de rodape no design" "NAV_BAR_HEIGHT_DP" Design.java
check "icone chip pequeno antigo fora" "iconOnly ? 28" UiChrome.java
# interface viva: saturacao sobe, midia fiel
must "vivacidade pura existe" "class VividColor" VividColor.java
check "tema sem paleta derivada" "VisualTuning.palette" ThemeApplier.java
must "paleta central das 4 UIs" "UiPalette.palette" ThemeApplier.java
must "escuro roxo profundo paleta" "BG_DARK = 0xFF0D0218" UiPalette.java
must "icone saturado na fabrica" "ColorUtil.vivid(baseColorFor(glyph)" AppIcons.java
check "sem filtro de saturacao em midia" "setSaturation" ViewerController.java
if grep -q "VividColorTest" tools/testar.sh; then echo "ok: teste vivacidade ligado"; else echo "FALHOU: VividColorTest fora do testar.sh"; FAIL=1; fi
# tamanho/saturacao configuraveis: ajustes separados + simulacao
must "ajuste puro existe" "class VisualTuning" VisualTuning.java
must "slider abas separado" "Ícones das abas e menus" ThemeStore.java
must "persistir rodape" "nav_icon_percent" Appearance.java
must "persistir abas" "tab_icon_percent" Appearance.java
must "abas ajuste proprio" "Appearance.tabIconPercent" UiChrome.java
check "recentes nao mistura abas" "Appearance.tabIconPercent" HomeRecents.java
if grep -q "VisualTuningTest" tools/testar.sh; then echo "ok: teste ajustes visuais ligado"; else echo "FALHOU: VisualTuningTest fora do testar.sh"; FAIL=1; fi
check "sem desfoque tela inteira menu" "captureMenuBackdrop(host)" MainMenuViews.java
must "popup so fecha voltar ou gesto" "tocar fora NÃO fecha" MainMenuViews.java
check "recentes sem botao atras do icone" "Button icon = host.chip" HomeRecents.java
check "recentes sem ripple oval atras" "iconOnlyBg" HomeRecents.java
# rodape vidro fosco igual ao cabecalho, espelhado
must "casinha glifo tela inicial" "HOME = 77" AppIcons.java
check "sem captura de faixa de rodape" "captureBlurredBottomStrip" BlurUtil.java
must "casinha canto inferior direito popup" "canto" MainMenuViews.java
must "casinha canto inferior direito popup" "canto inferior direito" MainMenuViews.java
check "sem botao voltar popup" "chip(\"‹\"" MainMenuViews.java
check "sem acao voltar submenu" "‹  Voltar" MainMenuViews.java
check "sem voltar pasta" "bigButton(\"‹\"" FolderDetailViews.java
check "sem voltar prancheta" "‹ Pranchetas" BoardController.java
check "sem voltar loja secao" "‹ Loja de temas" ThemeStore.java
check "sem voltar painel" "\"Voltar\", \"Menu\"" SplashScreen.java
check "casinha nao flutua no topo das abas" "compactHome" UiChrome.java
check "casinha nao flutua tela cheia" "homeOff" UiChrome.java
check "casinha nao no cabecalho perfil" "homeBtn" UiChrome.java
must "casinha volta tela inicial" "showStartHubBase()" MainMenuViews.java
must "voltar seta girando esquerda" "seta girando para a esquerda" ArtisticGlyphsD.java
must "um toque entra direto na aba" "um toque" StartScreenPolicy.java
check "sem dois toques p/ aba" "Toque para selecionar" SplashScreen.java
must "icone embutido monocromatico" "monocromatico branco/preto" AppIcons.java
must "cache bitmap icones" "ICON_CACHE" ArtisticGlyphs.java
must "cache bitmap vidro" "CACHE" GlassDrawable.java
check "sem segundo blur no popup" "boxBlur(bd.bmp" MainMenuViews.java
# icone da Loja de temas nao some: resgate de legibilidade de
# pacote instalado preserva o motivo (matriz), nunca achata
# tile+motivo numa cor so (quadrado roxo vazio)
must "resgate icone detecta detalhe" "hasColorDetail" IconPack.java
must "resgate icone matriz preserva motivo" "rescueMatrix" IconPack.java
must "mono icone preserva luminancia" "monoMatrix" IconPack.java
must "pacote icone usa matriz com detalhe" "IconPack.rescueMatrix(" InstalledIconPacks.java
must "pacote icone mono usa matriz com detalhe" "IconPack.monoMatrix(tint)" InstalledIconPacks.java
must "chave tema do glifo 75" '"anime", "anterior", "proximo", "chevron", "tema"' IconPack.java
must "glifo tema pincel nos conjuntos" "case AppIcons.THEME:" ArtisticGlyphsC.java
must "glifo tema pincel vibrante neon" "case AppIcons.THEME:" ArtisticGlyphsD.java
# hero: recentes no espaco vazio, textos adaptativos,
# animacoes encaixadas, capa mesclada, ondas e tetrade
must "nome app adaptativo abertura" "vc-start-appname" SplashScreen.java
must "saida mesma curva da entrada" "mesma curva da entrada" TransitionAnim.java
must "conteudo mesmo quadro do retrato" "mesmo quadro do retrato" MainActivity.java
must "painel pose antes de visivel" "pose ANTES de ficar visivel" SplashScreen.java
must "capa copia desfocada mescla" "makeBlurred" SplashScreen.java
must "capa fade multi-paradas" "fadeX" SplashScreen.java
check "capa sem recorte arredondado" "addRoundRect" SplashScreen.java
must "ondas paralelas divisao" "drawParallelWaves" SplashScreen.java
must "ondas monocromaticas capa" "variacao monocromatica da cor dominante da" SplashScreen.java
must "ondas cor dominante capa" "dominantColors(coverBmp" SplashScreen.java
check "sem tetrade no tema" "TetradicColor" ThemeApplier.java
check "sem paleta tetradica" "TetradicColor" VisualTuning.java
check "sem acento complementar" "ACCENT_COMP" ThemeApplier.java
if grep -q "TetradicColorTest" tools/testar.sh; then echo "FALHOU: teste tetrade voltou"; FAIL=1; else echo "ok: tetrade fora dos testes"; fi
# ondas subidas/grossas sobre a capa + icones maiores, teto alto
must "ondas camada acima da capa" "vc-start-waves" SplashScreen.java
must "ondas centros acima da divisao" "WAVE_CENTER_FRACTIONS = {-0.052f, -0.020f}" StartScreenPolicy.java
must "ondas grossas" "WAVE_THICKNESS_FRACTIONS = {0.046f, 0.058f}" StartScreenPolicy.java
must "ondas alfa ate as pontas" "waveEdgeAlpha" SplashScreen.java
must "icone teto slider alto" "ICON_MAX_PERCENT = 220" VisualTuning.java
must "icone padrao maior" "ICON_DEFAULT_PERCENT = 115" VisualTuning.java
check "sem celula painel antiga" "panelCellHeightDp" SplashScreen.java
# popup estreito/longo e cores mescladas do fundo
must "folha regra pura" "sheetHeightDp" MenuNavigation.java
check "sem popup quadrado regra" "popupSquareSideDp" MenuNavigation.java
must "janela suspensa fracao design" "SHEET_HEIGHT_FRACTION" MenuNavigation.java
must "celula quadrada regra pura" "functionCellDp" MenuNavigation.java
check "popup sem altura 92 antiga" "0.92f" MenuNavigation.java
check "popup sem frase confusa" "aba vai direto, sem fechar" MainMenuViews.java
check "popup sem mescla de cantos" "backgroundBlendColors" UiChrome.java
check "popup sem regioes da imagem" "averageColorRegion" UiChrome.java
check "popup sem superficie mesclada antiga" "BlendedPopupDrawable" UiChrome.java
check "popup sem picos de luz" "picos de luz em blur, como na tela inicial" UiChrome.java
must "casinha desenho conjuntos antigos" "case AppIcons.HOME: home(p)" ArtisticGlyphsC.java
check "sem grading analogico" "AnalogousGrading" ThemeApplier.java
check "papel de parede nao gera paleta" "gradePaletteFromImage" ThemeApplier.java
check "sem splashes analogos" "fourPoints" ThemeApplier.java
must "imagem chegou reaplica paleta" "as cores da interface" ThemePhotoController.java
must "superficie reflexiva mesclada" "reflectiveSurfaceBg" UiChrome.java
check "superficie sem reflexo especular" "reflexo especular" UiChrome.java
check "mono sem reflexivo colorido" "superficie reflexiva, nada chapado" ThemeApplier.java
# paletas automaticas fixas + menu 2o toque + desempenho
must "paleta slots fixos" "SWATCH_SLOTS = 5" PaletteLayoutPolicy.java
must "paleta quadros mescla fixos" "MIX_CARDS = 4" PaletteLayoutPolicy.java
must "paleta slots reutilizados" "ensurePaletteSwatchSlots" ColorsController.java
must "mescla quadros reutilizados" "ensureHarmonyMixCards" ColorsController.java
must "mescla atualiza no lugar" "updateHarmonyMixCard" ColorsController.java
check "paleta sem recompor no arrasto" "harmonyMixCard(" ColorsController.java
must "menu fecha painel no 2o toque" "closePanel.run()" SplashScreen.java
check "menu nao entra aba selecionada" "dismiss.accept(selected[0], false)" SplashScreen.java
must "vidro assa limitado" "bakeDim" GlassDrawable.java
must "vidro teto assar" "bakeDim" GlassDrawable.java
must "captura fundo barata" "src.getWidth() / 24" BlurUtil.java
must "cabecalho captura coalescida" "frostRefreshScheduled" HeaderScreenLayout.java
must "cabecalho alfa assado" "bakeFrostAlpha" HeaderScreenLayout.java
must "cabecalho alfa real translucido" "HEADER_FROST_ALPHA" HeaderScreenLayout.java
must "cabecalho teto alfa combinado" "HEADER_COMBINED_MAX" FrostedGlass.java
must "cabecalho alfa combinado testado" "combinedAlpha" ../../../../../test/java/com/victor/victorcria/FrostedGlassTest.java
must "cabecalho gradiente desde o topo" "HEADER_FADE_START" FrostedGlass.java
check "cabecalho sem faixa opaca" "t <= fadeStart ? 255" HeaderScreenLayout.java
check "cabecalho sem saveLayer por quadro" "canvas.saveLayer" HeaderScreenLayout.java
must "transicao camada hardware" "LAYER_TYPE_HARDWARE" TransitionAnim.java
must "menu desfoque so dentro" "GlassPopup.applyCard" MainMenuViews.java
check "menu sem backdrop adiado" "deferredBackdrop" MainMenuViews.java
check "menu sem blur atrasado" "TAB_BASE_MS) + 90L" MainMenuViews.java
check "sem overlay desfoque tela inteira" "captureBlurredExcluding" UiChrome.java
check "dialogo sem blur adiado" "attachDialogBackdropNow(host, dialog), 140L" UiChrome.java
must "capa pre-renderizada" "renderedKey" SplashScreen.java
must "ondas faixa limitada" "postInvalidateDelayed(33L" SplashScreen.java
# icones contidos na celula/layout em qualquer escala
must "politica encaixe icone" "fitDp" IconFitPolicy.java
check "submenu sem desenho fit" "fitBesideLabelDp" MainMenuViews.java
must "titulo grande a esquerda" "TYPE_HEADLINE" UiChrome.java
must "busca icone limitado campo" "IconFitPolicy.fitDp(Design.tabIconDp(30" UiChrome.java
must "tela cheia celula cresce icone" "eyeCell" UiChrome.java
check "painel sem desenho icone" "panelIconDp" SplashScreen.java
# previa ao vivo na loja: opcoes a direita, simulacao a
# esquerda em todas as configuracoes, sem atraso
check "loja sem simulacao embutida na secao" "host.dp(400)" ThemeStore.java
# desfoque sem atraso em todos os menus
must "hub painel desfoque sincrono" "sincrono primeiro" SplashScreen.java
must "hub desfoque alpha cheio" "desfoque e veu em alpha cheio" SplashScreen.java
check "hub sem post p/ desfoque" "splash.post(() -> scheduleBackdrop" SplashScreen.java
check "hub sem esmaecer desfoque" "backdropView.animate().alpha(1f)" SplashScreen.java
must "dialogo desfoque na criacao" "desfoque ja na criacao" UiChrome.java
check "sem dim atras dialogo" "FLAG_DIM_BEHIND" UiChrome.java
must "foto tema previa sem espera" "coalesce so dentro do" ThemeDialogs.java
check "foto tema previa sem 90ms" "postDelayed(pendingRefresh[0], 90L)" ThemeDialogs.java
# deslize de imagens responsivo e sincronizado (2026-12-23)
must "deslize politica pura" "shouldCommit" ViewerSwipePolicy.java
must "deslize reconhecimento cedo" "recognitionPx" ViewerSwipePolicy.java
must "deslize dedo 1:1 no evento" "applySwipeOffset(offset)" ZoomImageView.java
check "deslize sem suavizacao atrasando dedo" "exp(-dt / 45f)" ZoomImageView.java
check "deslize sem esperar quadro" "postOnAnimation(swipeFrame)" ZoomImageView.java
must "deslize pegar assentando" "interruptSwipeSettling()" ZoomImageView.java
must "deslize assentamento proporcional" "exitDurationMs(" ZoomImageView.java
must "deslize volta proporcional" "returnDurationMs(" ZoomImageView.java
check "deslize sem 660ms sempre" "animateSwipeTo(-dir * getWidth(), Motion.IMAGE_BASE_MS" ZoomImageView.java
must "troca imagem no lugar camada viva" "swapInPlace(direction)" ViewerController.java
must "previas duas vizinhas cada lado" "preloadOffsets(" ViewerController.java
must "previas dedupe decode" "previewLoading.add(key)" ViewerController.java
must "viewer fila propria decode" "viewerPool().execute" ViewerController.java
check "viewer decode fora thumbPool" "host.thumbPool.execute" ViewerController.java
must "previa miniatura segura lugar" "cachedThumb(ref.item)" ViewerController.java
must "estilo deslize sem alocar quadro" "swipeStyleInto(" ZoomImageView.java
must "previa opaca em identidade" "preview.setAlpha(1f)" ViewerViews.java
must "chrome some com deslize" "chromeAlpha(" ViewerController.java
must "entrada progresso pela posicao" "enteringProgress(value, getWidth())" ZoomImageView.java
must "saida sem encolher identidade" "out\[0\] = 1f; out\[1\] = 1f" Motion.java
must "previa escondida nao invalida gesto" "shownPreview != preview" ViewerViews.java
if grep -q "ViewerSwipePolicyTest" tools/testar.sh; then echo "ok: teste deslize ligado"; else echo "FALHOU: ViewerSwipePolicyTest fora do testar.sh"; FAIL=1; fi
# varredura total 2026-12-23: seguranca/dados
must "link compartilhado confirma dominio" "Link compartilhado" MainActivity.java
must "pacote do site confirma instalar" "confirmSocialDownload" SocialBrowser.java
must "restaurar local confirma" "Restaurar este backup?" MainActivity.java
must "update confere assinatura" "sameSigningCert(archive, installed)" UpdateUtil.java
must "backup sem token na query" "stripSensitiveParams" BackupUtil.java
must "tokens drive cifrados keystore" "SecretBox.seal" DriveBackup.java
must "cofre aes gcm keystore" "AndroidKeyStore" SecretBox.java
must "livro provider somente leitura" "somente leitura sempre" PdfFileProvider.java
must "provider contencao canonica" "getCanonicalPath" PdfFileProvider.java
must "rede paleta teto leitura" "512" ColorsController.java
must "rede update teto leitura" "readLimited" UpdateUtil.java
must "gif webp callback" "setCallback(this)" GifView.java
# varredura: navegacao/comandos
must "voltar raiz limpa detalhe" "ficava aberto atras do hero" MainActivity.java
must "menu voltar pendente fechamento" "pendingMenuBack = true" MainMenuViews.java
must "menu fechar tudo promovido" "promoteCloseAll = true" MainMenuViews.java
must "menu watchdog fechamento" "watchdog: se o fim da animacao" MainMenuViews.java
must "reveal mantem frame site" "vc-social:" MainActivity.java
must "entrada pilha normalizada" "normalizada: prancheta so conta" MainActivity.java
must "suppress consome sem render" "consome a supressao" MainMenuViews.java
must "openBoard limpa lixeira pasta" "host.trashOpen = false;" BoardController.java
check "sig pastas sem query" "pastas|\" + host.query" FolderImageTabs.java
check "sig livros sem lista" "bookListSignature(host.store.books)" ReaderController.java
must "notas popup unico dismiss" "setOnDismissListener" NotesDialog.java
must "dialogo menu listener unico" "MENU_DIALOG_TRACKED" UiChrome.java
must "grade retida esconde teclado" "host::hideKeyboard" FolderImageTabs.java
# varredura: bateria/memoria/desempenho
must "reader pool desliga" "readerController.shutdownPool()" MainActivity.java
must "store executor desliga" "store.shutdown()" MainActivity.java
must "onpause flush so se mudou" "flushAllPendingSaves(false)" MainActivity.java
must "gradiente capas alfa continuo DST_IN" "PorterDuff.Mode.DST_IN" GradientImageView.java
check "gradiente capas sem bandas de alfa" "STEPS" GradientImageView.java
must "fade capa largura unica" "CoverFadePolicy.FADE_DP" FolderAdapter.java
check "backup hero sem abrir painel" "openPanel.accept(MainActivity.TAB_BACKUP)" SplashScreen.java
must "onda tela inicial assenta" "45000L" SplashScreen.java
must "cabecalho oculto sem captura" "tela retida oculta nao captura" HeaderScreenLayout.java
must "polling download teto" "sem polling eterno" UpdateUtil.java
must "trim caches estaticos" "InstalledIconPacks.trimCache()" MainActivity.java
must "viewer trim previas pressao" "trimPreviews" ViewerController.java
must "thumb obsoleta nao decodifica" "stillWanted(key, imageView" ThumbLoader.java
must "hires obsoleto nao decodifica" "hi-res de imagem ja passada" ViewerController.java
must "icone pacote decode tamanho uso" "decode ja no tamanho de uso" InstalledIconPacks.java
must "prancheta chave sem stat quadro" "chave conhecida vale mesmo sem bitmap" BoardView.java
must "assinatura lista hash fnv" "Hash incremental (FNV)" FolderImageSelection.java
# varredura: erros/crashes
must "listas modelo copy on write" "CopyOnWriteArrayList" Store.java
must "dialogo guarda destruida backup" "isDestroyed()) return" BackupViews.java
must "foto perfil copia teto atomica" "profile-photo.tmp" MainActivity.java
check "foto perfil sem apagar antes" "profilePhotoFile.delete()" MainActivity.java
must "prancheta import teto valida" "sem orfao parcial" BoardController.java
must "favicon dimensao antes decode" "decodeCacheFile" SiteFavicons.java
check "cores sem startActivity cru" "host.startActivity(new android.content.Intent" ColorsController.java
check "sem permanentDeleteBook morto" "permanentDeleteBook" Store.java
# limpeza de codigo morto (3.41.0+): so o novo/corrigido ligado
for morto in EditEngine.java PhotoAdjust.java PhotoEditorController.java ToneCurveView.java WhiteBalancePadView.java XmpPreset.java UpdateBootReceiver.java UpdateCheckService.java BottomNav.java "MainActivity\$\$ExternalSyntheticLambda15.java" "MainActivity\$\$ExternalSyntheticLambda56.java" "MainActivity\$\$ExternalSyntheticLambda88.java" PoseMesh.class; do
  if [ -e "$SRC/$morto" ]; then echo "FALHOU: codigo morto voltou ($morto)"; FAIL=1; else echo "ok: morto fora $morto"; fi
done
# gif velho: o CI restaura as imagens do zip base (APP_VIC) antes
# do verificar, entao os patoncio-*.gif sempre existem no runner;
# a trava certa e nenhum codigo referenciar esses arquivos
if grep -rn "patoncio-bravo\|patoncio-cafe\|patoncio-impaciente\|patoncio-sair\|patoncio-timer" app/src/main/java --include=*.java | grep -q .; then echo "FALHOU: codigo referencia gif velho"; FAIL=1; else echo "ok: nenhum codigo referencia gif velho"; fi
check "sem campo da barra do rodape" "bottomNavView" MainActivity.java
check "sem sync da barra do rodape" "BottomNav" MainActivity.java
check "glifo embutido so vidro colorido" "drawGlyph" AppIcons.java
# compartilhamento direto sobre qualquer tela (2026-12-25)
must "share opcoes diretas" "ShareOptions.LABELS" MainActivity.java
must "share baixar imagens opcao" "DOWNLOAD_IMAGES" MainActivity.java
must "share salvar nos sites opcao" "saveSharedSite(normalized, domain)" MainActivity.java
must "share sem duplicar site" "sameSiteUrl(link.url, normalized)" MainActivity.java
must "share sobre tela inicial" "opcoes direto, sobre a" MainActivity.java
must "share sai do hero na acao" "dismissStartForShare()" MainActivity.java
must "share coleta ao assentar" "pendingCollectMatches(" SocialBrowser.java
check "share nao espera pos-abertura" "handleShareIntent(getIntent())" MainActivity.java
if grep -q "ShareOptionsTest" tools/testar.sh; then echo "ok: teste share ligado"; else echo "FALHOU: ShareOptionsTest fora do testar.sh"; FAIL=1; fi
# feed pasta/imagens (2026-12-25): fileira horizontal de pastas
# so para trocar sem retornar; layouts existentes mantidos
check "feed sem dots por imagem" "Opções da imagem" ImageFeedAdapter.java
# menu sem cascata + dots unico + estilo popup (2026-12-25)
check "sem cascata no popup" "cascade.removeAllViews" MainMenuViews.java
check "sem coluna cascata" "cascadeWidthDp" MenuNavigation.java
must "popup so submenus" "submenus da tela em uso (sem cascata)" MainMenuViews.java
check "sem botao menu centro inferior" "buildBottomMenuButton" MainActivity.java
check "sem sync menu centro inferior" "syncBottomMenuButton" MainActivity.java
check "sem regra menu centro inferior" "bottomMenuVisible" MenuChromePolicy.java
must "retorno inicio folha submenus" "Voltar à tela inicial" MainMenuViews.java
must "menu visualizador inferior direito" "Funções da imagem" ViewerController.java
must "dots muda funcao com tela" "dotsAction(open)" ViewerController.java
must "viewer sem menu topo" "sem botão no topo" ViewerController.java
must "folha vidro fio de luz" "sheetBg" UiChrome.java
check "slider sem nome cascata" "Ícones do menu cascata" ThemeStore.java
if grep -q "MenuChromePolicyTest" tools/testar.sh; then echo "ok: teste menu chrome ligado"; else echo "FALHOU: MenuChromePolicyTest fora do testar.sh"; FAIL=1; fi
# auditoria de detalhes antes de fechar lote (regra
# permanente, 2026-12-25): conferir cada tela contra os
# pedidos — botao duplicado, funcao ja coberta por outro
# caminho, elemento flutuando sem sumir, dots duplicado —
# e so entregar depois dessa passada, para nao acumular
# versoes por coisinha
# revista geral de caminhos fechados (regra permanente,
# 2026-12-25): toda analise futura repete esta limpeza —
# estilo/funcao descartada sai do codigo (cascata, rodape,
# pilula, mascotes de perfil, foto animada, bordas/caixas,
# botoes de voltar, menu antigo como navegacao), restando
# so migracao de dado salvo e o nome na trava/comentario
check "revista sem cascata" "cascade.removeAllViews" MainMenuViews.java
check "revista sem barra rodape" "BottomNav" MainActivity.java
check "revista sem mascote perfil" "ProfileMascots" ThemeStore.java
check "revista sem foto animada" "LivingDetail" ProfileTab.java
check "revista sem hairline" "hairline" UiChrome.java
check "revista sem secao abas dialogo" "addTabsSection" MainMenuViews.java
check "revista sem refill pdf morto" "refillReaderStrip" ReaderController.java
check "revista sem veu rodape morto" "navAlpha" FrostedGlass.java
check "revista sem dots por imagem" "h.dots" ImageFeedAdapter.java
check "revista sem menu centro inferior" "bottomMenuButton" MainActivity.java
# VICTOR 001: estilo de menu rodape ondulado (2026-12-25)
# nomeacao dele: tema/estilo que ele pede para adicionar
# chama VICTOR + numero em sequencia (001, 002...)
check "icones rodape sem tingir paleta" "monoMatrix(tint)" WaveMenuBar.java
check "previa sem resumo montado" "TabPreviewContent" SplashScreen.java
check "VICTOR 001 sem circulo atras selecionada" "bubbleDrawable" WaveMenuBar.java
# rolagem otimizada em todo o app (2026-12-25): sem saveLayer
# de fading edge, sem clipPath por celula, fundos assados,
# previa viva pausada durante a rolagem, sem overdraw na raiz
check "sem fading edge cabecalho" "FadingEdgeEnabled" HeaderScreenLayout.java
check "sem fading edge perfil" "FadingEdgeEnabled" ProfileTab.java
must "topo rolavel esmaece" "setTopFadePx" ElasticScroll.java
must "lateral rolavel esmaece" "setSideFadePx" ElasticScroll.java
must "rolagem marca atividade" "markScrolling" ElasticScroll.java
check "miniatura sem clipPath por quadro" "canvas.clipPath" GradientImageView.java
must "miniatura cantos assados" "cantos arredondados assados" GradientImageView.java
check "capa pasta sem clipPath por quadro" "canvas.clipPath" FolderAdapter.java
must "capa pasta recorte outline" "setClipToOutline" FolderAdapter.java
must "vidro assado cache" "GlassDrawable" GlassDrawable.java
check "sem estampa no UiChrome" "ThemeBackdrop" UiChrome.java
must "vidro assado cache" "CACHE" GlassDrawable.java
must "cache miniaturas folgado" "thumbBytesForHeap(heapMb)" MainActivity.java
must "raiz solida sem overdraw" "raiz so cor solida" MainActivity.java
# cabecalho sem corte duro (2026-12-25): conteudo sob barra
# fixa some em gradiente de transparencia real (DST_OUT so na
# faixa), nunca veu de cor unica que nao casa com o fundo
must "transparencia real sob cabecalho" "DST_OUT" ElasticScroll.java
must "curva esmaecimento conteudo" "contentFadeAlpha" FrostedGlass.java
check "sem veu cor unica no rolavel" "FadeVeil" ElasticScroll.java
must "rolavel aninhado alcancado" "findScrollable" HeaderScreenLayout.java
# rodape/mini tela (2026-12-25): gradiente do rodape com alfa
# zero na borda do corpo e conteudo atras da faixa transparente;
# mini tela por tempo decorrido, sem salto ao pausar rolando,
# camera smoothstep e cena reutilizada nos arrastos
check "sem sqrt no gradiente rodape" "Math.sqrt(smooth)" MenuChromePolicy.java
# transicao previa+rodape sincronizada (2026-12-25): um relogio
# so, captura fora da animacao, cache+vizinhas, expansao por
# recorte sem layout por quadro, easing unico
check "sem easing duplo na previa" "waveExpandFraction(t)" SplashScreen.java
check "sem captura sincrona na troca" "fill.run()" SplashScreen.java
# previas vazias/cache envenenado + linhas do rodape (2026-12-25)
check "sem recycle do retrato em tela" "old.recycle()" WaveMenuBar.java
check "sem linhas acima dos icones do rodape" "WAVE_ALPHAS" WaveMenuBar.java
check "mockup rodape sem linhas" "WAVE_ALPHAS" ThemeStore.java
# cor do rodape da mescla analoga, sem lilas (2026-12-25)
check "rodape sem branco mais acento" "blend(0xFFFFFFFF," WaveMenuBar.java
# regresso a selecao de onde parou (2026-12-25): previa
# inicial e a aba de retorno e mesma selecao nao recentraliza
# animacoes calmas/sutis + mini tela natural + capas Livros
# aquecidas (2026-12-25): bases longas, poses curtas, estado
# da mini tela preservado, crossfade de cena, sem congelar
# rolando, capas prontas na selecao
must "retorno suave calmo" "TAB_SOFT_BASE_MS = 540L" Motion.java
check "sem base rapida de aba" "TAB_BASE_MS = 560L" Motion.java
check "sem overshoot forte" "OvershootInterpolator(1.0f)" MotionCurves.java
must "capas livros aquecidas" "warmBookCovers" ReaderController.java
must "hero aquece capas" "warmBookCovers" SplashScreen.java
must "aquecimento sem vista" "beginWarmLoad" ThumbLoader.java
# 4 UIs + Temas do Victor (2026-12-26): Estilo A padrao,
# sem VICTOR 001, sem ultimos acessos no hero
must "ui_modo persistido 4 UIs" "ui_modo" Appearance.java
must "sem ui_modo cai Estilo A" "UI_ESTILO_A" Appearance.java
must "amoled preto puro paleta" "UI_PRETO_AMOLED" UiPalette.java
check "escuro sem tinta do acento" "rawAccent" ThemeApplier.java
must "claro lavanda paleta" "BG_LIGHT = 0xFFFBF7FF" UiPalette.java
check "sem branco quente paleta" "0xFFFFF9F2" UiPalette.java
must "rodape vidro centro mais" "Funções desta aba" GlassNavBar.java
check "sem card data duplicado hero" "metaFmt" SplashScreen.java
check "sem heroRecents card" "heroRecents" SplashScreen.java
check "sem temas prontos na loja" "Temas prontos" ThemeStore.java
check "sem estilo menu na loja" "estilo-menu" ThemeStore.java
check "sem estilo popup na loja" "estilo-popup" ThemeStore.java
check "sem presets no Appearance" "PRESETS" Appearance.java
for dead in WaveMenuBar.java HomeRecents.java RecentAccess.java; do
  if [ -e "$SRC/$dead" ]; then echo "FALHOU: arquivo morto voltou $dead"; FAIL=1; else echo "ok: morto fora $dead"; fi
done
# caixas hero/rodape sem recorte (2026-12-25): vidro com
# gradiente de transparencia real esmaecendo nas bordas
check "sem tile elegante vidro antigo" "iconTileBg" UiChrome.java
must "vidro borda clara fina" "GLASS_BORDER_DP" Design.java
check "rodape hero sem caixa dura" "popupBg" SplashScreen.java
must "menu inferior botao estilo" "UiChrome.stripesButton" GlassNavBar.java
check "rodape hero sem caixa dura" "footer.setBackground(UiChrome.popupBg" SplashScreen.java
check "sem card data caixa dura" "vc-hero-recents" SplashScreen.java
check "rodape abas sem caixa dura" "pill.setBackground(UiChrome.popupBg" GlassNavBar.java
# folha vidro referencia + previa nos cartoes (2026-12-26):
# rolando por dentro, borda clara fina em caixa/folha
must "popup vidro neutro claro escuro" "lightenPopup(Ui.SURFACE)" UiChrome.java
check "popup sem tinta do fundo" "lightenPopup(backgroundTint" UiChrome.java
must "folha borda clara vidro" "borda clara fina" UiChrome.java
check "popup sem stroke contorno" "strokePx" UiChrome.java
check "painel abas sem 90 antigo" "screenWDp2 \* 0.90f" MainMenuViews.java
must "menu item sem caixa" "nenhuma caixa/tile/pilula atras" MainMenuViews.java
check "sem painel quadrado" "drawerSide" MainMenuViews.java
check "painel submenu sem 88 antigo" "screenHDp \* 0.88f" MainMenuViews.java
must "loja previa no cartao aplica direto" "previewCard" ThemeStore.java
must "loja previa no cartao sem janela" "previa mora nos cartoes" ThemeStore.java
for dead in VisualTuningPreview.java StorePreviewLayout.java; do
  if [ -e "$SRC/$dead" ]; then echo "FALHOU: previa ao vivo voltou $dead"; FAIL=1; else echo "ok: previa ao vivo fora $dead"; fi
done
# popup/submenu sem desenhos + sem botao Submenus (2026-12-25)
check "popup item com icone (sem so texto)" "textOnlyItem" MainMenuViews.java
check "submenu sem desenho cap" "capButtonIcon" MainMenuViews.java
check "painel sem botao Submenus" '"Submenus"' SplashScreen.java
check "sem previa gradiente victor" "gradientCard" ThemeStore.java
# miniaturas rapidas + cores vivas/texto legivel (2026-12-25)
must "pool miniatura prioridade visivel" "class ThumbPool" ThumbPool.java
must "pool LIFO visivel primeiro" "mais novo primeiro" ThumbPool.java
must "prefetch livros a frente" "prefetchBookThumb" BookGridAdapter.java
must "prefetch imagens a frente" "prefetchImage" ImageGridAdapter.java
must "aquecimento baixa prioridade" "executeLow" ReaderController.java
must "estilo A glow gradiente" "GLOW_A" ThemeApplier.java
check "sem base arroxeada antiga" "0xFF17122E" ThemeApplier.java
check "sem base pastel arroxeada" "0xFFF6F1FA" ThemeApplier.java
check "pool FIFO antigo fora" "thumbPool = Executors.newFixedThreadPool" MainActivity.java
# rodape oculto em site/PDF/tela cheia (2026-12-25)
must "rodape oculto site aberto" "host.socialWebOpen" GlassNavBar.java
must "barra telegram reserva respiro" "host.contentFrame.setPadding(0, 0, 0, pad)" GlassNavBar.java
must "barra telegram destinos" "goTabFromBar" GlassNavBar.java
must "barra telegram todas abas" "host.showMainMenu()" GlassNavBar.java
must "barra telegram regra pura" "telegramBarVisible" MenuChromePolicy.java

# varredura completa 3.46.6 (pedido por pedido, anti-retorno)
# 1 UI vidro claro pastel/noturno roxo-azul, splashes
# mescla analoga 4 cores do fundo, cores vivas nao chapadas
must "claro texto preto paleta" "TEXT_LIGHT = 0xFF000000" UiPalette.java
must "imagem fundo derivadas" "deriveThemeColors" ThemePhotoController.java
must "ui imagem garante derivadas" "ensureDerivedColors" ThemePhotoController.java
check "splash sem mescla analoga" "gradePaletteFromImage" ThemeApplier.java
check "sem splashes 4 cores" "AnalogousGrading" ThemeApplier.java
check "sem paleta viva derivada" "VividColor" VisualTuning.java
# 2 saturacao fora; texto/icone adaptativos com contraste
check "sem secao saturacao loja" "Saturação da interface" ThemeStore.java
check "sem saturacao persistida" "interface_saturation_percent" Appearance.java
check "sem saturacao backup" "interface_saturation_percent" BackupUtil.java
check "sem ajuste saturacao codigo" "clampSaturationPercent" VisualTuning.java
must "texto adaptativo contraste central" "adjustToContrast" UiPalette.java
must "contraste wcag central" "contrastRatio" UiPalette.java
must "icone adaptativo contraste" "UiPalette.adjustToContrast" AppIcons.java
check "sem recalcular texto fundo" "recolorStartTexts" SplashScreen.java
must "tinta adaptativa extremos" "INK_LIGHT" Ui.java
must "tinta adaptativa splash" "applyFixedStartInk" SplashScreen.java
# 3 popup referencia: menor, submenus dentro, rolavel,
# folha de vidro com borda clara, sem Submenus
check "popup sem janela alta" "screenHDp \* 0.88f" MainMenuViews.java
must "folha deslizavel de baixo" "Gravity.BOTTOM" MainMenuViews.java
must "popup rolavel submenus" "listScroll" MainMenuViews.java
must "popup fundo neutro do modo" "lightenPopup(Ui.SURFACE)" UiChrome.java
must "popup borda clara vidro" "borda clara fina" UiChrome.java
check "popup com icones grandes" "textOnlyItem" MainMenuViews.java
check "popup sem botao Submenus" '"Submenus"' SplashScreen.java
must "popup inicio com icone" '"Início"' MainMenuViews.java
check "popup sem desenho casinha" "applyAppIconRaw(host, home" MainMenuViews.java
check "menu sem capa desenho" "loadCoverInto(host, coverImg)" MainMenuViews.java
# 4 Perfil caixas vidro sem faixa/recorte
must "caixa vidro referencia" "glassBoxBg" UiChrome.java
must "perfil nome foco vidro" "glassBoxBg(host)" ProfileViews.java
must "gestual vidro sem faixa" "glassBoxBg(host)" StudyController.java
check "gestual sem faixa prioridade" "PRIORITY_COLORS[studyItem.priority], host.TAB_LESSONS" StudyController.java
# 5 grade 3x3 brechinha, zoom+fade, retorno exato
must "grade 3 colunas fixa" "gridView.setNumColumns(3)" MainActivity.java
must "grade brechinha horizontal" "setHorizontalSpacing(dp(2))" MainActivity.java
must "grade brechinha vertical" "setVerticalSpacing(dp(2))" MainActivity.java
must "imagens alvenaria pinterest" "imagens-alvenaria2" FolderImageTabs.java
must "pasta alvenaria pinterest" "pasta-alvenaria2" FolderDetailViews.java
must "feed alvenaria lotes" "MasonryPolicy.batchEnd" MasonryFeedView.java
must "feed alvenaria coluna curta" "MasonryPolicy.nextColumn" MasonryFeedView.java
must "proporcao imagem persistida" "optInt(\"w\"" Store.java
must "relacionadas visualizador" "Mais desta pasta" ViewerController.java
must "salto relacionada" "jumpToRelated" ViewerController.java
must "celula quadrada grade" "celula quadrada da grade 3x3" ImageGridAdapter.java
must "viewer zoom in fade" "zoom in + fade sincronizados" ViewerAnimation.java
must "viewer zoom out fade" "zoom out + fade sincronizados" ViewerAnimation.java
must "viewer mesmo relogio" "mesmo relogio da abertura" ViewerAnimation.java
must "retorno posicao exata ancora" "captureGridAnchor" FolderDetailViews.java
for dead in ImageFeedAdapter.java FeedPolicy.java; do
  if [ -e "$SRC/$dead" ]; then echo "FALHOU: feed voltou $dead"; FAIL=1; else echo "ok: feed fora $dead"; fi
done
check "sem feed imagens" "ImageFeedAdapter" FolderImageTabs.java
check "sem fileira pastas feed" "fillFolderRow" FolderDetailViews.java
# 6 rodape recolhe, 3 listras, casinha zoom+fade, hero
must "3 listras canto inferior direito" "vc-stripes" GlassNavBar.java
must "3 listras abre submenus aba" "host.showTabSubmenu()" GlassNavBar.java
must "rodape recolhido selecao submenu" "host.mainMenuOverlay != null" GlassNavBar.java
must "rodape oculto site pdf imagem" "host.readerController.readerOpen" GlassNavBar.java
check "sem card data duplicado hero" "metaFmt" SplashScreen.java
check "sem heroRecents card" "heroRecents" SplashScreen.java
check "hero sem recentes" "HomeRecents" SplashScreen.java
must "casinha zoom in fade inicio" "zoom in + fade sincronizados" SplashScreen.java
must "escolher aba recolhe zoom out" "zoom out + fade e o rodape some" SplashScreen.java
check "sem rodape pill nas abas" "openThemeStoreTab" GlassNavBar.java
# 7 prancheta mesma animacao zoom+fade
must "prancheta zoom fade abrir fechar" "boardToggle" MainActivity.java
must "prancheta zoom out fechar" "this.boardOpen ? 0.92f : 1.08f" MainActivity.java
# 8 demais UI nova e personalizacoes preservadas
check "sem temas prontos loja" "Temas prontos" ThemeStore.java
must "previa ui cartao loja" "previewCard" ThemeStore.java
must "loja largura toda acima listras" "largura toda, acima das 3 listras" ThemeStore.java
check "rodape inicial sem caixa dura" "glassFadeBg(host)" SplashScreen.java
must "miniaturas rapidas pool" "class ThumbPool" ThumbPool.java
must "foto fundo preservada" "theme_photo" ThemeApplier.java
must "blur fundo preservado" "backdropBlurLevel" ThemeStore.java
must "fonte preservada" "installedFontId" Appearance.java
must "icones preservados" "installedIconPackId" Appearance.java
must "tamanho icones preservado" "tamanho-icones" ThemeStore.java
# codigo removido nao volta: VICTOR 001/previa/estilos
check "sem VICTOR 001 codigo" "VICTOR 001" SplashScreen.java
check "sem previa aba capa" "TabPreviewView" SplashScreen.java
check "sem estilo menu codigo" "menuStyle" Appearance.java
check "sem estilo popup codigo" "popupStyle" Appearance.java
check "sem wave footer politica" "waveFooter" MenuChromePolicy.java
check "sem snapshot previa" "liveTabPreviewSnapshot" MainActivity.java

# sem neblina arroxeada (2026-12-25): fundo mesclado por baixo
must "fundo predominante veu minimo" "themePhotoOn(host) ? 40 : 24" UiChrome.java
check "sem veu splash" "SPLASH_VEIL" FrostedGlass.java
must "escuro texto branco paleta" "TEXT_DARK = 0xFFFFFFFF" UiPalette.java
must "texto branco escuro" "INK_DARK = Color.parseColor(\"#FFFFFF\")" Ui.java
# folha 2x2 deslizavel + vidro (3.48.5)
must "dialogo opcoes grade 2x2" "itemsGridView" UiChrome.java
must "dialogo opcoes folha de baixo" "applySheetDialogWindow" UiChrome.java
check "sem janela quadrada dialogo" "applySquareDialogWindow" UiChrome.java
must "dialogo opcoes marcado folha" "vc-items-grid" UiChrome.java
must "submenu folha largura toda" "Gravity.BOTTOM" MainMenuViews.java
check "sem brilho radial ui" "RadialGradient" UiChrome.java
check "sem brilho radial hero" "RadialGradient" SplashScreen.java
must "glow topo base fundo" "GLOW_B" GlassDrawable.java
check "sem tetrade no Ui" "ACCENT_COMP" Ui.java
check "sem mescla cantos imagem" "backgroundBlendColors" UiChrome.java
check "sem amostragem regioes" "averageColorRegion" BlurUtil.java
check "sem largura popup antiga regra" "submenuWidthDp" MenuNavigation.java
check "sem altura popup antiga regra" "submenuMaxHeightDp" MenuNavigation.java
check "sem veu forte fundo" "withAlpha(Ui.BG, 120)" UiChrome.java
must "identidade fundo embutido" "fundo-claro.jpg.b64" ThemeIdentity.java
must "identidade fundo escuro embutido" "fundo-escuro.jpg.b64" ThemeIdentity.java
for dead in AnalogousGrading.java TetradicColor.java; do
  if [ -e "$SRC/$dead" ]; then echo "FALHOU: mescla colorida voltou $dead"; FAIL=1; else echo "ok: mescla colorida fora $dead"; fi
done
# reconstrucao 3.48.0: mortos nao voltam, backup migra
for dead in ThemeBackdrop.java TabPreviewContent.java; do
  if [ -e "$SRC/$dead" ]; then echo "FALHOU: morto voltou $dead"; FAIL=1; else echo "ok: morto fora $dead"; fi
done
must "backup whitelist ui_modo" "ui_modo" BackupUtil.java
must "backup whitelist tema victor" "tema_victor_gradiente" BackupUtil.java
must "backup chaves antigas ignoradas" "glass_mode" BackupUtil.java
check "sem showSocialMenu morto" "showSocialMenu" SocialBrowser.java
check "sem relogio splash opcao" "splashClock" Appearance.java
if grep -q "UiPaletteTest" tools/testar.sh; then echo "ok: teste contraste 4 UIs ligado"; else echo "FALHOU: UiPaletteTest fora do testar.sh"; FAIL=1; fi
# temas separados 3.48.3: uma escolha ativa, sem mescla
must "caminho unico paleta" "paletteFor(boolean dark" UiPalette.java
check "sem layout gradiente victor" "glowTop" UiPalette.java
must "foto predomina grading dela" "photoPalette" UiPalette.java
must "foto grading caminho unico" "Appearance.darkMode," ThemeApplier.java
check "sem bases de interface na loja" "Bases de interface" ThemeStore.java
must "loja foto propria predomina" "Foto de fundo própria" ThemeStore.java
must "ajuda temas separados" "uma escolha ativa por vez" TabsController.java
must "backup whitelist tema_fonte" "tema_fonte" BackupUtil.java
must "janela suspensa menor" "SHEET_HEIGHT_FRACTION = 0.56f" Design.java
must "janela largura 88 design" "WINDOW_WIDTH_FRACTION = 0.88f" Design.java
must "grade funcoes 2 colunas" "FUNCTION_GRID_COLUMNS = 2" Design.java
must "painel suspenso margens" "floatingSheetLp" MainMenuViews.java
check "sem folha gigante 82" "0.82f" MenuNavigation.java
check "sem celula gigante 112 menu" "cellH = 112" MainMenuViews.java
# restauradas 3.48.4: pastas/transicoes/grade distribuida
must "panorama 4 miniaturas" "holder.extra1}" FolderAdapter.java
must "panorama faixa" "folderPanorama() ? 0.36f" FolderAdapter.java
must "panorama uma coluna" "folderPanorama()) return 1" MainActivity.java
must "panorama alfa real continuo" "stopAlphas" GradientImageView.java
must "raio por estilo pasta" "folderRadiusDp" FolderAdapter.java
must "backup round-trip folder" "key.equals(\"folder\")" BackupUtil.java
must "backup round-trip transition" "key.equals(\"transition\")" BackupUtil.java
check "sem grade antiga painel" "panelRowGapDp" SplashScreen.java
must "grade abas sem teto 92" "PANEL_CELL_MAX_DP = 136" StartScreenPolicy.java
check "sem tile grade abas painel" "panelTileDp" SplashScreen.java
must "abas em lista icone ao lado" "addGrid(host, listBox, buttons, 64, 1)" MainMenuViews.java
check "sem shape ressuscitado" "SHAPE_CURRENT" Appearance.java
check "sem glass_mode ressuscitado" "glassMode" Appearance.java
check "sem backdrop procedural ressuscitado" "BACKDROP_SPHERES" Appearance.java
# 3.48.5: download sites inteiro, menu sempre presente, 2x2
must "site botao download coleta" "dl.setOnClickListener(v -> collectImagesFromPage(host))" SocialBrowser.java
must "site ponte coleta registrada" "addJavascriptInterface(new ImageCollectorBridge(host), \"VictorCriaImages\")" SocialBrowser.java
must "coleta abre grade download" "showWebImagePicker" ImageCollectorBridge.java
must "grade baixa selecionadas" "pickerDownload" SocialBrowser.java
must "download salva na pasta" "downloadWebImages" ImportController.java
must "menu site acima mascote" "menu.setElevation(host.dp(20))" SocialBrowser.java
must "download site acima mascote" "dl.setElevation(host.dp(20))" SocialBrowser.java
must "stripes icone solto sem tile" "b.setBackground(iconOnlyBg())" UiChrome.java
must "stripes volta fechar imediato" "GlassNavBar.sync(host)" MainMenuViews.java
must "stripes volta onResume" "GlassNavBar.sync(this)" MainActivity.java
must "funcoes lista rolavel" "functionRow(host, label" MainMenuViews.java
must "escolha grade 2x2" "addGrid2x2(host, listBox, optionButtons, cell)" MainMenuViews.java
must "dialogo opcoes so textos lista" "so textos em lista (ref-15)" UiChrome.java
must "abas lista de textos" "lista de textos (ref-15), nao grade de caixas" MainMenuViews.java
must "painel abas ultima fileira sem recorte" "grid.setPadding(0, 0, 0, host.dp(12))" SplashScreen.java
# 3.48.6: janela centrada inteira, quadradinhos, nome abaixo
must "janela altura 64 design" "WINDOW_HEIGHT_FRACTION = 0.64f" Design.java
must "janela largura regra pura" "windowWidthDp" Design.java
must "caixa altura regra pura" "windowHeightDp" Design.java
must "icone expandido caixa" "FUNCTION_ICON_DP = 64" Design.java
must "texto expandido caixa" "FUNCTION_TEXT_SP = 16f" Design.java
must "celula fabrica unica" "styleFunctionCell" UiChrome.java
must "funcao texto icone ao lado" "applyAppIcon(host, item, label, 24)" UiChrome.java
must "janela centrada submenu" "centeredWindowLp(host, screenWDp," MainMenuViews.java
must "janela centrada escolha" "centeredWindowLp(host, screenWDp," MainMenuViews.java
must "dialogo janela centrada" "android.view.Gravity.CENTER" UiChrome.java
must "previa botoes controles largura" "ButtonStyle.cellWidthDp(baseCell," ThemeStore.java
must "previa botoes controles altura" "ButtonStyle.cellHeightDp(baseCell," ThemeStore.java
must "caixa pura sem sombreado" "PURE_SHEET" GlassDrawable.java
check "sem tile caixa antigo" "pureTileBg" UiChrome.java
must "submenu janela unica" "applyGlassCard(host, card" MainMenuViews.java
check "sem sombra caixa antiga" "janela inteira: sombra DIFUSA" GlassDrawable.java
check "sem celula retangulo 76" "FUNCTION_CELL_DP = 76" Design.java
check "sem janela espremida baixo dialogo" "lp.y = host.dp(Design.SHEET_BOTTOM_DP)" UiChrome.java
# 3.48.9: estilos de botoes, icone direto sem tile, controles
check "sem estilo vidro claro" "VIDRO_CLARO" ButtonStyle.java
check "sem estilo neon" "NEON_ESCURO" ButtonStyle.java
check "sem desenho vidro claro" "BUTTON_GLASS_LIGHT" GlassDrawable.java
check "sem botao neon desenho" "BUTTON_NEON" GlassDrawable.java
check "sem desenho botao sobrevivente" "drawButtonStyle" GlassDrawable.java
must "fabrica unica botao estilo" "static Drawable buttonBg" UiChrome.java
check "sem celula botao antiga" "buttonCellBg" UiChrome.java
check "pacote ignorado estilo botao" "directIcon" AppIcons.java
must "pacote manda todos estilos" "pacote manda em TODOS os estilos" AppIcons.java
check "padrao nao e cartoon sem escolha" "padrão do app = cartoon aprovado" InstalledIconPacks.java
must "padrao monocromatico sem pacote" "padrao monocromatico" InstalledIconPacks.java
must "sem particulas glifo" "sem partículas" ArtisticGlyphs.java
must "secao estilos botoes loja" "buildButtonStyles" ThemeStore.java
must "controle tamanho botoes" "Tamanho dos botões" ThemeStore.java
must "controle largura botoes" "Largura do botão" ThemeStore.java
must "forma botoes loja" "SHAPE_NAMES" ThemeStore.java
must "botao estilo persistido" "botao_estilo" Appearance.java
must "backup round-trip botao estilo" "key.equals(\"botao_estilo\")" BackupUtil.java
must "menu abas lista sem fundo" "item.setBackground(null)" SplashScreen.java
must "submenu loja tamanho botoes" "Tamanho dos botões" MainMenuViews.java
# 3.49.0: graficos botoes, tema do usuario, paletas por referencia, fundos claro
must "grafico exemplos topo botoes" "updatePreview" ThemeStore.java
must "controle altura botao" "Altura do botão" ThemeStore.java
must "controle transparencia botao" "Transparência do botão" ThemeStore.java
must "controle icone botao" "Tamanho do ícone no botão" ThemeStore.java
must "botao altura persistido" "botao_altura" Appearance.java
must "botao transparencia persistido" "botao_transparencia" Appearance.java
must "botao icone persistido" "botao_icone" Appearance.java
must "backup round-trip botao altura" "key.equals(\"botao_altura\")" BackupUtil.java
check "sem estilo pastel" "PASTEL_CLARO" ButtonStyle.java
check "sem desenho pastel" "BUTTON_PASTEL" GlassDrawable.java
must "botao estilo unico migra" "buttonStyle = ButtonStyle.ATUAL" Appearance.java
check "sem barras neon" "NEON" UiPalette.java
check "sem corredor neon amoled" "corredor" UiPalette.java
must "fundos extras foto propria" "Fundos extras pastel" ThemeStore.java
must "fundo claro embutido" "LightBackgrounds" ThemeStore.java
must "blur fundos claro" "addBlurBar(host, box)" ThemeStore.java
if [ -f app/src/main/assets/tema-claro/fundo-claro-01.b64 ] && [ -f app/src/main/assets/tema-claro/fundo-claro-02.b64 ]; then echo "ok: duas imagens fundo claro embutidas"; else echo "FALHOU: fundos claro ausentes"; FAIL=1; fi
# 3.49.1: nenhuma forma quadrada fora do botao, todo o app
check "sem tile moldura botao" "BUTTON_FROSTED" GlassDrawable.java
must "glow dentro da forma" "glow dentro da forma, recortado nela" GlassDrawable.java
must "contorno arredondado vidro" "getOutline" GlassDrawable.java
must "botoes tons homogeneos" "smoothVertical" GlassDrawable.java
check "sem faixa meio botao radial largura" "Math.max(w, h) * 0.92f" GlassDrawable.java
check "sem brilho cortado meio botao" "h * 0.42f" GlassDrawable.java
must "ripple recortado forma botao" "rippleMask" UiChrome.java
if [ "$(grep -c rippleMask $SRC/UiChrome.java)" -ge 4 ]; then echo "ok: ripple mascarado nas fabricas unicas"; else echo "FALHOU: ripple sem mascara"; FAIL=1; fi
# 3.49.3: deslize imagem colado opaco + velocidades na loja
must "entrada imagem identidade opaca" "out\[3\] = 1f; out\[4\] = 0f" Motion.java
check "entrada imagem sem alpha transicao" "alpha = 0.25f" Motion.java
check "entrada imagem sem escala transicao" "scale = 0.88f" Motion.java
must "secao velocidade loja" "buildMotionSpeeds" ThemeStore.java
must "velocidade persistida" "mov_janelas" Appearance.java
must "backup round-trip velocidade" "key.equals(\"mov_prancheta\")" BackupUtil.java
must "submenu loja velocidade" "Velocidade das animações" MainMenuViews.java
must "dialogo velocidade janelas" "dialogSpeedBucket" UiChrome.java
must "abas velocidade telas" "Motion.CAT_TELAS" MainActivity.java
must "prancheta velocidade propria" "Motion.CAT_PRANCHETA" BoardView.java
must "imagem velocidade propria" "Motion.CAT_IMAGEM" ZoomImageView.java
must "janelas velocidade propria" "Motion.CAT_JANELAS" MainMenuViews.java
check "sem animate alpha 300ms menu" "below.drawer.animate().alpha(0.55f);" MainMenuViews.java
check "sem animate alpha 300ms conteudo" "this.contentFrame.animate().alpha(0.94f);" MainActivity.java
for dead in AnalogousGradingTest.java TetradicColorTest.java FeedPolicyTest.java RecentAccessTest.java; do
  if [ -e "app/src/test/java/com/victor/victorcria/$dead" ]; then echo "FALHOU: teste morto voltou $dead"; FAIL=1; else echo "ok: teste morto fora $dead"; fi
done
for dead in vc_dialog_enter.xml vc_dialog_exit.xml; do
  if [ -e "app/src/main/res/anim/$dead" ]; then echo "FALHOU: anim orfa voltou $dead"; FAIL=1; else echo "ok: anim orfa fora $dead"; fi
done
if [ -f app/src/main/res/anim/vc_trans_0_enter_s200.xml ] && [ -f app/src/main/res/anim/vc_trans_12_exit_s50.xml ]; then echo "ok: variantes velocidade dialogo"; else echo "FALHOU: variantes velocidade dialogo ausentes"; FAIL=1; fi
# deslize segurar parado (video 2026-12-26): sem placa opaca
# redesenhada por quadro (invalidateSelf nas camadas de tela
# cheia = imagem pirando no hold + faixa escura de veu
# dobrado); previa recortada a faixa exposta sobre o backdrop
# estacionario, deadband sub-pixel, sem previa na ponta
check "deslize sem placa redesenhada por quadro" "PageSlabDrawable" ViewerViews.java
must "deslize previa recortada faixa exposta" "preview.setClipBounds(new Rect(" ViewerViews.java
must "vizinha so no assentamento troca" "!revealNeighbor" ViewerViews.java
must "arrasto sem revelar vizinha" "onSwipeProgress(offset, false)" ZoomImageView.java
must "troca revela vizinha colada" "target != 0f && enteringDirection == 0" ZoomImageView.java
must "deslize recorte pela politica pura" "previewClipLeft" ViewerViews.java
must "deslize sem previa sem vizinha" "host.canSwipe(1)" ViewerViews.java
must "hold deadband sub-pixel" "shouldApplyOffset" ZoomImageView.java
must "hold deadband na politica" "HOLD_DEADBAND_PX" ViewerSwipePolicy.java
must "chrome cancela animador uma vez" "chromeAnimCancelled" ViewerController.java
must "previa ponta sem bitmap velho" "ponta da lista: previa sem vizinha" ViewerController.java
# otimizacao medida: tetos reais, trim por nivel, icones
# gerados fora da UI, frost espacado na rolagem
must "teto cache total real" "TOTAL_BYTES" CacheLimits.java
must "trim por nivel real" "CacheLimits.trimTier(level)" MainActivity.java
must "trim vidro assado" "GlassDrawable.trimCache()" MainActivity.java
must "trim previas IA" "ThemeStore.trimAiPreviewCache()" MainActivity.java
must "icones gerados decode fora UI" "requestGenerated" InstalledIconPacks.java
must "icones gerados pre-carga fundo" "prewarmGeneratedAsync" Appearance.java
must "frost espacado rolando" "frostMinIntervalMs" HeaderScreenLayout.java
must "frost bucket rolagem" "scrollBucket" HeaderScreenLayout.java
must "flushSave grava dirty sem pending" "if (dirty) return saveNowLocked" Store.java
must "renderer webview nao derruba app" "onRenderProcessGone" SocialBrowser.java
must "casinha glifo inicio" "return HOME" AppIcons.java
must "watchdog menu respeita velocidade" "dur + 900L" MainMenuViews.java
must "icones gerados cache dois conjuntos" "generatedPngsBySet" InstalledIconPacks.java
for dead in TabLabels.java StorePreviewLayoutTest.java ThemePresetsTest.java; do
  if [ -e "app/src/main/java/com/victor/victorcria/$dead" ] || [ -e "app/src/test/java/com/victor/victorcria/$dead" ]; then echo "FALHOU: morto voltou $dead"; FAIL=1; else echo "ok: morto fora $dead"; fi
done
must "deslize backdrop estacionario" "addBackdrop" ViewerController.java
# seguranca: backup com senha opcional (cifra de verdade, antigo
# sem senha continua restaurando) + CI pinada (SHA ou versao maior)
must "backup senha AES-GCM" "AES/GCM/NoPadding" BackupCrypto.java
must "backup senha PBKDF2 SHA256" "PBKDF2WithHmacSHA256" BackupCrypto.java
must "backup senha iteracoes OWASP" "ITERATIONS = 600_000" BackupCrypto.java
must "backup senha magic proprio" "VCBKENC" BackupCrypto.java
must "backup senha quadro final amarrado" "só assim a flag" BackupCrypto.java
must "export com senha valida antes de cifrar" "validateBackupZip(tmp);" BackupUtil.java
must "import cifrado pede senha" "PasswordRequiredException" BackupUtil.java
must "import decifra antes de validar" "BackupCrypto.decrypt(encIn, plainOut, password, plainCap)" BackupUtil.java
must "restauracao pede senha e repete" "askRestorePassword" BackupRestore.java
must "senha nova com confirmacao" "Repita a senha" BackupViews.java
must "drive sobe cifrado opcional" "exportBackup(ctx, out, scope, leve, password)" DriveBackup.java
check "backup sem senha guardada em prefs" "backup_password" BackupUtil.java
check "senha nao vai em log" "Log\..*password" BackupCrypto.java
# Pin aceito: SHA completo OU versao maior (@v4). Branch
# (@main/@master) ou action sem pin continua falhando: a
# trava so por SHA derrubava todo CI (workflow usa @v4 e
# 3.49.10/3.49.11 nao geraram APK por isso).
if grep -E "uses: " .github/workflows/build-apk.yml | grep -vqE "uses: [^ ]+@([0-9a-f]{40}|v[0-9]+(\.[0-9]+)*)( |$)"; then echo "FALHOU: action do CI sem pin (SHA ou versao maior)"; FAIL=1; else echo "ok: actions do CI pinadas (SHA ou versao maior)"; fi
if [ -f SEGURANCA-ASSINATURA.md ]; then echo "ok: instrucoes copia segura da chave"; else echo "FALHOU: SEGURANCA-ASSINATURA.md ausente"; FAIL=1; fi
if grep -q '^\*\.keystore$' .gitignore && grep -q '^\*\.jks$' .gitignore; then echo "ok: keystore fora do repo (gitignore)"; else echo "FALHOU: gitignore sem trava de keystore"; FAIL=1; fi
# camadas/fonte unica/comportamento pinado (2026-12-26)
must "popup paisagem fracao altura" "WINDOW_LANDSCAPE_HEIGHT_FRACTION = 0.92f" Design.java
must "popup paisagem celula pela altura" "functionCellDp(int screenWidthDp," Design.java
must "submenu janela paisagem" "MenuNavigation.windowWidthDp(screenWDp," MainMenuViews.java
must "janela teto altura" "MAX_HEIGHT_PCT = 72" GlassPopup.java
must "grade 2x2 unica" "addFunctionGrid" UiChrome.java
must "submenu grade delega unica" "UiChrome.addFunctionGrid" MainMenuViews.java
check "sem grade duplicada dialogo" "cellLp" UiChrome.java
check "sem regra morta altura popup" "popupFrameHeightDp" MenuChromePolicy.java
must "cor popup regra pura" "popupCardColor(int surface)" UiPalette.java
must "cor popup delega pura" "UiPalette.popupCardColor(base)" UiChrome.java
must "nome aba fonte unica" "static String tabName(int tab)" UiChrome.java
must "submenu nome aba fonte unica" "UiChrome.tabName(host.tab)" MainMenuViews.java
check "sem nomes aba duplicados cabecalho" "tabNames" UiChrome.java
must "cabecalho zona titulo pinada" "HEADER_CONTENT_DP = 60" UiChrome.java
must "listras fabrica unica" "static Button stripesButton" UiChrome.java
must "listras aba fabrica unica" "UiChrome.stripesButton" GlassNavBar.java
must "listras leitor fabrica unica" "UiChrome.stripesButton" ReaderController.java
must "listras assinatura estilo loja" "Appearance.buttonStyle" GlassNavBar.java
must "listras assinatura icone loja" "Appearance.buttonIconPercent" GlassNavBar.java
must "loja respiro listras fonte unica" "Design.STRIPES_CLEARANCE_DP" ThemeStore.java
check "ajuda sem feed antigo" "mesmo feed" TabsController.java
check "ajuda sem dots antigo" "único ⋮" TabsController.java
must "ajuda alvenaria atual" "feed de alvenaria estilo Pinterest" TabsController.java
must "motion bases dialogo pinadas" "DIALOG_ENTER_BASE_MS = 560L" Motion.java
must "deslize valores pinados" "COMMIT_FRACTION = 0.16f" ViewerSwipePolicy.java
must "deslize total em coordenadas cruas" "e.getRawX() - swipeDownRawX" ZoomImageView.java
must "deslize origem crua no toque" "swipeDownRawX = e.getRawX()" ZoomImageView.java
check "deslize sem total local realimentando" "e.getX() - swipeDownX" ZoomImageView.java
check "deslize sem origem local morta" "swipeDownX" ZoomImageView.java
must "velocidade deslize referencial tela" "addVelocityMovement" ZoomImageView.java
if grep -rnE 'Motion\.(duration|delay)\([0-9]' "$SRC" --include='*.java' | grep -v '/Motion.java:' >/dev/null; then echo "FALHOU: base de animacao literal fora do Motion"; FAIL=1; else echo "ok: sem base de animacao literal fora do Motion"; fi
if grep -rnE 'setDuration\([0-9]|setStartDelay\([0-9]' "$SRC" --include='*.java' >/dev/null; then echo "FALHOU: duracao literal solta"; FAIL=1; else echo "ok: sem duracao literal solta"; fi
python3 - <<'PYEOF'
import pathlib, re, sys
bad = []
for f in sorted(pathlib.Path("app/src/main/res/anim").glob("*.xml")):
    m = re.match(r"vc_trans_(\d+)_(enter|exit)(?:_s(\d+))?\.xml", f.name)
    if not m:
        bad.append(f.name); continue
    base = 560 if m.group(2) == "enter" else 430
    want = str(round(base * 100 / int(m.group(3) or 100)))
    if set(re.findall(r'duration="(\d+)"', f.read_text())) != {want}:
        bad.append(f.name)
print("ok: dialogo XML nas bases do Motion" if not bad
      else "FALHOU: dialogo XML fora das bases " + ",".join(bad))
sys.exit(1 if bad else 0)
PYEOF
if [ $? -ne 0 ]; then FAIL=1; fi
must "rodape casa menu inicio" "homeItem" GlassNavBar.java
must "rodape backup loja perfil" "profileItem" GlassNavBar.java
must "rodape identidade claro" "darkMode" GlassNavBar.java
must "pastas detalhada fileira" "showFoldersDetalhada" FolderImageTabs.java
must "pastas posicao gravada" "pastas_detalhada_scroll" FolderImageTabs.java
must "engrenagem topo direito" "gearButton" UiChrome.java
must "funcoes lista icone nome" "functionRow" MainMenuViews.java
must "inserir midia contextual" "insertMediaContextual" MainMenuViews.java
must "expandir origem rodape" "footerOriginFraction" MainMenuViews.java
must "alvenaria estilingue" "extends ElasticScrollView" MasonryFeedView.java
must "perfil borda cor loja" "Borda da foto de perfil" ThemeStore.java
must "tema foto opacidade" "addOpacityBar" ThemeStore.java
must "claro acento caminho unico" "PALETTE_LIGHT" UiPalette.java
must "escuro acento caminho unico" "PALETTE_DARK" UiPalette.java
# 3.51.1 correcao literal: mono branco/preto, rodape presente,
# menu so textos, sem neon/pilula gradiente antiga
must "mono branco escuro preto claro" "colorForSurface" MonoIconPolicy.java
must "mono desenho contorno uma cor" "motifOutline(p, glyph, p.monoColor)" ArtisticGlyphsD.java
must "gerado nao pre-carrega" "nada pre-carrega" InstalledIconPacks.java
must "rodape presente tela inicial menu" "telegramBarVisible" MenuChromePolicy.java
must "rodape icone grande legivel" "FOOTER_ICON_DP = 34" MenuChromePolicy.java
must "rodape nunca coberto" "FOOTER_ELEVATION_DP = 40" MenuChromePolicy.java
must "rodape casa lista segurar inicio" "Menu de abas; segurar volta a tela inicial" GlassNavBar.java
must "rodape mais funcoes segurar midia" "Funcoes extras da aba; segurar insere midia" GlassNavBar.java
must "menu linha sem fundo" "item.setBackground(null)" MainMenuViews.java
must "funcoes linha sem fundo" "item.setBackground(null)" UiChrome.java
must "loja secoes lista textos" "lista de textos, sem pilula" ThemeStore.java
must "perfil funcoes so texto" "funcoes do perfil so texto" ProfileTab.java
must "botao vidro caminho unico" "frostedBg(radiusDp, selected)" UiChrome.java
must "neon migra vidro fosco" "migrateStyle" ButtonStyle.java
must "botao unico sem neon" "STYLE_NAMES" ButtonStyle.java
check "sem pilula gradiente loja" "colorForLabel(label)" UiChrome.java
if grep -q "MonoIconPolicyTest" tools/testar.sh; then echo "ok: teste mono ligado"; else echo "FALHOU: MonoIconPolicyTest fora do testar.sh"; FAIL=1; fi
# 3.51.2: interface antiga apagada, mono manda, backup restaura
must "migracao mono desativa pacote salvo" "icones_mono_v3512" Appearance.java
must "backup round-trip flag mono" "icones_mono_v3512" BackupUtil.java
check "sem tile desenho antigo" "GlassDrawable.TILE" UiChrome.java
check "sem tile nav antigo" "GlassDrawable.TILE" GlassNavBar.java
check "sem iconTileBg antigo" "iconTileBg" UiChrome.java
must "rodape rotulo loja inteiro" "\"Loja\"" GlassNavBar.java
must "restaurar backup dados links midias" "Restaurar este backup?" MainActivity.java
must "restauracao valida pacotes" "validateInstalledIcons" BackupUtil.java
# meta-trava: nada pode ficar depois do exit final (codigo morto)
if [ "$(grep -v '^[[:space:]]*$' tools/verificar.sh | tail -n 1)" = 'exit $FAIL' ]; then echo "ok: exit final e a ultima linha do verificar"; else echo "FALHOU: codigo depois do exit final no verificar.sh"; FAIL=1; fi

# 3.52.0 transplante DRAWING V: caminho unico de cor em
# toda pagina; identidade antiga nao volta em nenhuma
must "janelas flutuantes regulador loja" "Janelas flutuantes" ThemeStore.java
must "janela desfoque padrao 70" "popupBlur = 70" Appearance.java
must "capa alfa real perfil" "CoverFadeView" ProfileTab.java
check "capa sem veu cor" "coverShade" ProfileTab.java
must "capa hi-res 2560" "decodeSampled(coverFile, 2560)" ProfileTab.java
must "foto perfil hi-res 768" "PROFILE_MAX = 768" ProfileViews.java
must "janela sem dim" "dimAmount = 0f" GlassPopup.java
must "janela sombra 50 glasspopup" "SHADOW_ALPHA = 0x80" GlassPopup.java
must "notas janela unica" "GlassPopup.applyCard" NotesDialog.java
must "articulacao janela unica" "GlassPopup.applyCard" TabsController.java
check "sem neon loja" "Neon escuro" ThemeStore.java
check "sem tile icone loja" "Suave/Neon" ThemeStore.java
must "backup modo escuro" "modo_escuro" BackupUtil.java
must "backup desfoque janela" "janela_desfoque" BackupUtil.java
exit $FAIL
