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
must "cores do app como secao da loja" "buildColorsSection" ThemeDialogs.java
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
must "presets inspirados nas referências" "Vidro preto" Appearance.java
must "tema dark premium vidro coral" "Vidro coral" Appearance.java
must "tema dark premium editorial grafite" "Editorial grafite" Appearance.java
must "tema dark premium dashboard modular" "Dashboard modular" Appearance.java
must "tema dark premium estudio artistico" "Estúdio artístico" Appearance.java
must "tema dark premium hub neomorfico" "Hub neomórfico" Appearance.java
must "tema dark premium grade criativa" "Grade visual criativa" Appearance.java
must "tema dark premium tinta e coral" "Tinta e coral" Appearance.java
must "tema dark premium noite ambar" "Noite âmbar" Appearance.java
must "estampa brilho quente" "BACKDROP_WARM_GLOW = 5" Appearance.java
must "estampa editorial fosco" "BACKDROP_EDITORIAL = 6" Appearance.java
must "estampa grade modular" "BACKDROP_GRID = 7" Appearance.java
must "fundo desenha brilho quente" "BACKDROP_WARM_GLOW" ThemeBackdrop.java
must "loja oferece brilho quente" "Brilho quente" ThemeStore.java
must "tema instalavel aceita fundo 7" "!in(backdrop, 0, 7)" ThemePack.java
must "previa tema mockup celular" "Mockup de celular do tema pronto" ThemeStore.java
must "previa tema grade 2 colunas" "PRESET_GRID_COLUMNS = 2" ThemeStore.java
must "previa tema mockup grande" "PRESET_PREVIEW_ASPECT = 1.52f" ThemeStore.java
check "sem miniatura abstrata 86dp" "host.dp(86), host.dp(86)" ThemeStore.java
must "previa tema capa olho" "drawEyeCover" ThemeStore.java
must "previa tema capa foto reais" "profileCoverFile()" ThemeStore.java
must "previa tema cartao estudo" "Estudando agora" ThemeStore.java
must "um so estilo embutido desenhado" "drawBuiltIn" AppIcons.java
must "um so estilo pre-instalado" "ICON_MAX = ICON_CURRENT" Appearance.java
must "legado de icone migra p/ o unico" "iconStyle = ICON_CURRENT; // legado" Appearance.java
check "clamp antigo do ícone 0..8" "clamp(value, 0, 8)" Appearance.java
must "icone embutido vidro colorido" "drawBuiltIn" AppIcons.java
check "sem brilho interno do estilo antigo" "innerLight" AppIcons.java
check "sem duplo tom do estilo antigo" "secondaryColor" AppIcons.java
must "loja um so estilo embutido" "VICTOR CRIA (desenho próprio)" ThemeStore.java
check "sem estilos padrao repetidos na loja" "Pontilhado" ThemeStore.java
check "sem duplo tom na loja" "Duplo tom" ThemeStore.java
must "pacotes instalados continuam" "Pacotes instalados continuam abaixo" ThemeStore.java
must "tema instalável aceita ícone até 13" "!in(icon, 0, 13)" ThemePack.java
must "fundo procedural de tema" "ThemeBackdrop" UiChrome.java
must "transição em gradiente nas capas de pasta" "GradientImageView" FolderAdapter.java
must "miniaturas sem espaçamento" "setHorizontalSpacing(0)" MainActivity.java
must "menu unificado com funções da tela" "contextualActions" MainMenuViews.java
must "abas após a linha no menu" "Abas do app" MainMenuViews.java
must "menu principal cartao fosco do tema" "drawer.setBackground(UiChrome.popupBg(host))" MainMenuViews.java
check "sem forma pílula na loja" "SHAPE_PILL" Appearance.java
must "migração da forma pílula removida" "savedShape == 3" Appearance.java
check "gradiente sem camada isolada (crash/OOM)" "canvas.saveLayer" GradientImageView.java
must "estilo de pasta reaplicado no bind" "applyStripStyle" FolderAdapter.java
must "loja sem render repetido no tema ativo" "já ativo: sem render" ThemeStore.java
must "menu ☰ no canto superior direito" "☰ no canto superior direito" UiChrome.java
check "cores sem secao de abas duplicada" "addTabsSection" ThemeDialogs.java
check "brilho de ícone sem alpha opaco" "setColor(0x2EFFFFFF)" AppIcons.java
must "glifo legivel pelo fundo real" "effectiveBg" AppIcons.java
must "capa de pasta proporcional sem margem negativa" "layoutCover" FolderAdapter.java
must "retorno de menu um nivel" "backMenuLevel" MainMenuViews.java
must "desfoque da estampa de fundo" "backdropBlur" ThemeBackdrop.java
must "transição da loja no deslize de imagens" "applySwipeStyle" ZoomImageView.java
must "PDF contínuo sem encaixar página" "rolagem livre no PDF" ZoomImageView.java
must "texto adaptativo ao fundo" "dimText" ColorUtil.java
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
must "botao solto icone adapta ao fundo" "sem caixa: icone adapta ao fundo real" UiChrome.java
must "botão só de ícone sem borda/caixa em volta do glifo" "iconOnlyBg" UiChrome.java
check "mini player sem caixa atrás do ícone" "roundedBg(Ui.SURFACE_ALT, 22)" MiniPlayerViews.java
check "estrela de aula sem caixa atrás do ícone" "roundedBg(Ui.SURFACE_ALT, 14)" LessonsController.java
check "parar leitura sem caixa branca atrás do ícone" "roundedBg(-1, 20)" SocialBrowser.java
# SEM contorno em nenhum botao/submenu/dialogo (nem a antiga
# borda fina de acao): separacao so por tom, sombra e desfoque:
must "botao de acao sem contorno" "SEM caixa, SEM cartão e SEM" UiChrome.java
check "sem stroke de borda no botao" "setStroke(" UiChrome.java
must "politica borda icone zero" "ICON_BORDER_DP = 0" Design.java
must "politica borda acao zero" "ACTION_BORDER_DP = 0" Design.java
must "fabrica botao grande sem caixa" "actionButtonBg(host, 0, 18, z)" UiChrome.java
must "fabrica chip sem caixa" "actionButtonBg(host, 0, 20, z)" UiChrome.java
must "dialogo botao sem caixa" "b.setBackground(actionButtonBg(host, 0, 20, positive))" UiChrome.java
must "botao de acao so icone e nome" "SEM caixa, SEM cartão e SEM" UiChrome.java
must "politica botao solto" "LOOSE_ACTION_BUTTON = true" Design.java
check "acao sem superficie atras" "return roundedBg(host, fill" UiChrome.java
check "manual sem caixa de destaque" "actionButtonBg(z2 ? Ui.SELECT" BoardViews.java
check "cores sem caixa de destaque" "actionButtonBg(sel ? Ui.ACCENT" ColorsController.java
must "recentes sem caixa" "sem caixa/cartao: icone ou miniatura" HomeRecents.java
check "recentes cartao sem superficie" "card.setBackground(host.roundedBg(Ui.SURFACE, 20))" HomeRecents.java
check "loja opcao sem caixa" "card.setBackground(host.roundedBg(active" ThemeStore.java
must "sem sombra desenhando borda" "FLOAT_ELEVATION_DP = 0" Design.java
must "submenu sem linha separadora" "separador é só respiro" MainMenuViews.java
check "submenu sem divisoria tingida" "withAlpha(UiChrome.popupInk(), 34)" MainMenuViews.java
check "recentes sem caixinha atras do icone" "Design.ICON_RECENT_DP, Ui.SURFACE_ALT" HomeRecents.java
must "recentes icone solto no cartao" "sem caixinha, sem" HomeRecents.java
check "conjunto vibrante sem cartao atras" "gradientDiag(shape" ArtisticGlyphsD.java
check "conjunto neon sem squircle atras" "rr(15, 13, 85, 83" ArtisticGlyphsD.java
must "conjuntos novos sem borda declarados" "SEM borda" ArtisticGlyphsD.java
must "versao desenho icones subiu" "VERSION = 4" ArtisticIconSets.java
# superficies/cartao/menu continuam sem linha de borda: separacao
# por tom, sombra macia e desfoque:
check "sem fio de contorno na superficie" "hairline" ThemeApplier.java
check "sem stroke de borda na superficie" "setStroke(" ThemeApplier.java
check "sem alfa de fio no sistema visual" "hairlineAlpha" Design.java
check "popup sem linha de borda" "ThemeApplier.hairline" UiChrome.java
check "dialogo sem divisoria entre itens" "setDividerHeight(Math.max" UiChrome.java
must "separacao por tom sem borda" "sem linha de borda" ThemeApplier.java
check "item de menu sem faixa/chip atrás do glifo" "glassGradient(selected" MainMenuViews.java
check "menu sem amostragem de cor por item (cartao fixo)" "sampleMenuBackdrop" MainMenuViews.java
must "contraste por razão WCAG contra o fundo real" "contrastRatio" ColorUtil.java
must "cabeçalho some em gradiente na borda inferior" "headerFadeBg" UiChrome.java
check "cabeçalho sem cápsula atrás dos ícones" "barBg" UiChrome.java
must "cabeçalho sobreposto ao conteúdo rolável" "HeaderScreenLayout" UiChrome.java
must "conteúdo esmaece sob o cabeçalho (alpha real)" "esmaecendo de verdade" HeaderScreenLayout.java
must "gradiente do cabeçalho até transparente total" "totalmente transparente na borda" UiChrome.java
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
must "texto sobre destaque por contraste" "ACCENT_TEXT = ColorUtil.contrastText" ThemeApplier.java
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
must "cabeçalho sem bloco negro (cor do fundo)" "backgroundTint(host)" UiChrome.java
must "esmaecimento real sob o cabeçalho mantido" "transparencia real sumindo" UiChrome.java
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
check "sem allowBackup com tokens/mídia" 'android:allowBackup="true"' ../../../AndroidManifest.xml
must "mini player posição fracionária" "(float) layoutParams.leftMargin / max" MiniPlayerController.java
must "rascunho Pinterest não se perde" "host.store.pinterestUrl = s.toString().trim()" ProfileTab.java
# página do site congelada atrás da janela: sem ir ao topo e voltar
must "congelamento de rolagem do site" "startScrollGuard" SocialBrowser.java
must "janela congela página ao abrir" "popupScrollGuardGen = startScrollGuard" SocialBrowser.java
must "captura resiste a site zerar rolagem" "SocialScrollGuard.captureKeepY" SocialBrowser.java
must "revela página já assentada" "janela ainda opaca" SocialBrowser.java
check "sem barragem de retorno da janela" "0L, 350L, 900L" SocialBrowser.java
check "sem barragem de retorno da grade" "0L, 600L, 1500L" SocialBrowser.java
must "grade de download congela página" "pickerGuardGen" SocialBrowser.java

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
must "gesto pinçado fora do toque duplo" "if (!pinchedThisGesture) gestureDetector" ZoomImageView.java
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
must "pacote de tema parse estrito" "victor-cria-tema" ThemePack.java
must "zip de tema whitelist" "isThemeZipEntry" InstalledThemes.java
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
must "pacote independente do tema" "installedIconPackId fica" Appearance.java
must "tema instalado preserva pacote" "installedIconPackId fica" InstalledThemes.java
must "trocar ícone não desmonta tema" "which != 1" Appearance.java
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
must "menu tela cheia por padrao" "MATCH_PARENT," MainMenuViews.java
must "menu grade ocupa o meio" "new LinearLayout.LayoutParams(-1, 0, 1.0f)" MainMenuViews.java
must "menu cabecalho capa do perfil" "ProfileTab.loadCoverInto" MainMenuViews.java
must "menu cabecalho foto sobre a capa" "avatarView(128" MainMenuViews.java
must "menu rodape data nome versao" "footerDate" MainMenuViews.java
must "menu rodape nome do app" "footerName" MainMenuViews.java
must "menu rodape versao" "footerVersion" MainMenuViews.java
must "menu botoes lado a lado" "addGrid" MainMenuViews.java
must "abertura cai no hero" "vc-start-hero" SplashScreen.java
must "tela de navegacao uma vez por abertura" "homeMenuShownOnOpen" MainActivity.java
must "menu abre direto na grade de abas" "new MenuNavigation(MenuNavigation.TABS)" MainMenuViews.java
must "menu sempre presente tela cheia" "vc-menu" UiChrome.java
must "menu sempre presente prancheta cheia" "boardMenu" BoardController.java
must "dots sempre presente visualizador" "dotsButton" ViewerController.java
must "menu sempre presente leitor" "readerMenu" ReaderController.java
must "trocar aba fecha leitor salvando pagina" "closeReaderForNavigation" ReaderController.java
must "menu voltar e avancar" "Avançar ›" MainMenuViews.java
must "menu rodape versao nomeada" "versão " MainMenuViews.java
must "animacoes velocidade 1x" "SPEED = 1.0f" Motion.java
check "animacoes sem velocidade 0.80" "SPEED = 0.80" Motion.java
check "animacoes sem velocidade 0.50" "SPEED = 0.50" Motion.java
must "transicoes novas na loja" "Subir suave" ThemeStore.java
must "transicao expandir" "TRANS_EXPAND" Appearance.java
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
must "cores rapidas recolhiveis" "colorsBox" ThemeDialogs.java
must "prompt IA focavel com teclado" "showPromptKeyboard" ThemeStore.java
must "dialogo encolhe com teclado" "SOFT_INPUT_ADJUST_RESIZE" UiChrome.java
must "referencia sem prompt nao trava" "showAiImageSource" ThemeStore.java
must "referencia da galeria" "pickAiReferenceImage" ThemeStore.java
must "referencia das pastas do app" "askAiFolder" ThemeStore.java
must "instalar das pastas do app" "installFromFile" InstalledAiBackgrounds.java
must "referencia pasta via provedor" "novo.pdf/img/" ThemeStore.java
check "sem chave de API no app" "api_key" AiBackgrounds.java
# versionCode sempre maior que a última versão entregue
VC=$(grep -o "versionCode [0-9]*" app/build.gradle | grep -o "[0-9]*")
LAST=$(cat tools/ultima-versao.txt 2>/dev/null || echo 0)
if [ "${CI:-}" = "true" ]; then
  if [ "${VC:-0}" -ge "$LAST" ]; then echo "ok: versionCode $VC >= $LAST (CI)"; else echo "FALHOU: versionCode $VC menor que $LAST"; FAIL=1; fi
elif [ "${VC:-0}" -gt "$LAST" ]; then echo "ok: versionCode $VC > $LAST"; else echo "FALHOU: versionCode $VC não é maior que $LAST"; FAIL=1; fi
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
must "vibrante brilhos de acento" "brilhos \"+\" e pontinhos de acento" ArtisticGlyphsD.java
must "neon sombra macia sem squircle" "sombra macia deslocada atrás do motivo solto" ArtisticGlyphsD.java
must "neon motivo solto sem moldura" "sem squircle/moldura em volta" ArtisticGlyphsD.java
must "conjuntos novos na loja" "brilho vibrante — inspiração" ThemeStore.java
must "artistico vidro colorido" "vidro-colorido-inspirado" ArtisticIconSets.java
must "vidro cores analogas" "analogousColor" ArtisticIconSets.java
must "vidro faixas translucidas mescladas" "faixas diagonais translúcidas de cores análogas" ArtisticGlyphsD.java
must "vidro motivo rico grande" "motivo rico e grande, preenchendo a célula" ArtisticGlyphsD.java
must "vidro sem caixa declarada" "sem caixa/moldura atrás" ArtisticGlyphsD.java
must "vidro na ajuda" "vidro colorido de cores análogas" TabsController.java
must "artistico brilho vibrante" "brilho-vibrante-inspirado" ArtisticIconSets.java
must "brilho gradiente tres analogas" "gradiente vibrante de três cores análogas" ArtisticGlyphsD.java
must "brilho colorido embaixo" "brilho colorido embaixo: poça de luz" ArtisticGlyphsD.java
must "brilho motivo rico grande" "motivo rico e grande, preenchendo a célula, em" ArtisticGlyphsD.java
must "brilho sem caixa declarada" "sem caixa, cartão ou squircle atrás" ArtisticGlyphsD.java
must "brilho na ajuda" "brilho vibrante de três cores análogas" TabsController.java
must "artistico versao do desenho" "VERSION = 4" ArtisticIconSets.java
must "artistico substitui pacote antigo" "replaceOlderArtisticPack" InstalledIconPacks.java
must "cartoon padrao ultravioleta" "cartoon-ultravioleta" CartoonIconSets.java
must "cartoon padrao rosa incandescente" "cartoon-rosa-incandescente" CartoonIconSets.java
must "cartoon padrao coral ameixa" "cartoon-coral-ameixa" CartoonIconSets.java
must "cartoon padrao sol laranja" "cartoon-sol-laranja" CartoonIconSets.java
must "cartoon instala do asset embutido" "installCartoonSet" InstalledIconPacks.java
must "cartoon validacao do embutido" "builtinCartoonPixelsOk" IconPack.java
must "cartoon na loja" "CartoonIconSets" ThemeStore.java
check "sem filtro sobre glifo padrao" "transformColor" InstalledIconPacks.java
# popup fosco na cor do tema (referencia Gemini): blur atras,
# divisorias de lista e nenhum dialogo fora do helper central
must "cartao popup acompanha o tema" "blend(Ui.SURFACE, Ui.BG" UiChrome.java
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
must "menu tela cheia sem sombra de cartao" "drawer.setElevation(0f)" MainMenuViews.java
must "secao de abas tinta do cartao" "UiChrome.popupCardColor()" MainMenuViews.java
check "menu principal sem painel transparente" "drawer.setBackground(null)" MainMenuViews.java
if grep -rn "new AlertDialog.Builder(host)" app/src/main/java --include=*.java | grep -q .; then echo "FALHOU: dialogo fora do themedDialog"; FAIL=1; else echo "ok: nenhum dialogo fora do themedDialog"; fi
# animacoes: linguagem unica a 1x em todos os caminhos de uso
must "curvas unicas de movimento" "MotionCurves" Motion.java
must "pose das transicoes numa tabela so" "float.. pose" Motion.java
must "deslize de imagens na mesma tabela" "float.. swipeStyle" Motion.java
must "transicao diagonal na loja" "Deslize diagonal" ThemeStore.java
must "transicao virar pagina na loja" "Virar página" ThemeStore.java
must "transicao assentar na loja" "Assentar suave" ThemeStore.java
must "transicao iris na loja" "Íris" ThemeStore.java
must "teto de transicao 12" "TRANS_MAX = 12" Appearance.java
must "tema instalavel aceita transicao 12" "in(transition, 0, 12)" ThemePack.java
must "splash a 1x" "TransitionAnim.applyExit(host, splash" SplashScreen.java
must "visualizador abre a 1x" "Motion.duration(Motion.TAB_BASE_MS)" ViewerAnimation.java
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
# submenu da aba: pop-up de canto no superior direito, desfoque atras
must "submenu da aba existe" "showTabSubmenu" MainMenuViews.java
must "submenu so funcoes da aba" "contextualActions(host)" MainMenuViews.java
must "popup de canto superior direito" "Gravity.TOP | android.view.Gravity.END" MainMenuViews.java
must "popup largura de canto" "submenuWidthDp" MainMenuViews.java
must "popup altura com rolagem interna" "submenuMaxHeightDp" MainMenuViews.java
must "popup mantem abas do app" "Abas do app" MainMenuViews.java
must "botao 3 tracinhos abre submenu" "host.showTabSubmenu()" UiChrome.java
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
must "splash recaptura capa foto" "Motion.delay(550L)" SplashScreen.java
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
must "previa do tema sem borda no cartao" "linha de borda, separada do fundo" ThemeStore.java
must "gradiente suave do sistema" "reflectiveSurfaceBg" ThemeApplier.java
check "gradiente pesado antigo" "0.045f" ThemeApplier.java
must "botao sem sombra dura" "button.setElevation(0); // vidro fosco, sem contorno nenhum" UiChrome.java
must "tipografia em degraus" "Design.typeSize(f)" UiChrome.java
must "popup raio do sistema" "Design.RADIUS_XL" UiChrome.java
must "icone artistico com respiro na grade" "grade 0..100" ArtisticGlyphs.java
check "icone enchendo a caixa" "s / 100f * 1.30f" AppIcons.java
must "menu respiro de cartao" "Design.CARD_PAD_H_DP" MainMenuViews.java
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
must "menu camada na transicao escolhida" "TransitionAnim.applyEnter(host, frame.drawer" MainMenuViews.java
must "menu saida na transicao escolhida" "TransitionAnim.applyExit(host, f.drawer" MainMenuViews.java
must "pagina do menu na transicao escolhida" "TransitionAnim.applyEnter(host, listBox" MainMenuViews.java
must "secao da loja na transicao escolhida" "TransitionAnim.applyEnter(host, box" ThemeStore.java
must "popup na transicao escolhida" "TransitionAnim.applyEnter(host, view, 1, true)" UiChrome.java
must "dialogo estilo por transicao" "dialogAnimationStyle" UiChrome.java
must "dialogo transicao iris" "VcDialogTrans12" UiChrome.java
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
must "retrocesso hierarquico unico" "hierarchicalBack" FolderDetailViews.java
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
must "tela total sem menu centro inferior" "sem botao de menu no centro inferior" TabLabels.java
check "rotulos sem barra rolavel" "HorizontalScrollView" TabLabels.java
must "menu rodape icone maior" "ICON_NAV_DP = 54" Design.java
must "reordenar segurar 4s no painel" "REORDER_HOLD_MS" MainMenuViews.java
must "cascata salva ordem no painel" "saveMenuOrder" MainMenuViews.java
must "abertura cai na tela inicial" "goHome();" MainActivity.java
must "inicio capa foto nome foco" "whoRow" ProfileTab.java
must "ultimos acessos so no hero" "HomeRecents.fillHeroSection" SplashScreen.java
check "ultimos acessos fora do Perfil" "HomeRecents" ProfileTab.java
must "ultimos acessos limite 4" "MAX = 4" RecentAccess.java
must "ultimos acessos registra no render" "HomeRecents.recordCurrent(this)" MainActivity.java
must "ultimos acessos reabre caminho" "static void open(MainActivity host, RecentAccess.Entry e)" HomeRecents.java
must "pilha raiz tela inicial" "resetToHome" NavStack.java
check "rotulos sem borda desenhada" "setStroke" TabLabels.java
if grep -q "RecentAccessTest" tools/testar.sh; then echo "ok: teste ultimos acessos ligado"; else echo "FALHOU: RecentAccessTest fora do testar.sh"; FAIL=1; fi
# vidro fosco: cabecalho/abertura/menu na cor do fundo, desfoque real
must "cabecalho faixa desfocada real" "captureBlurredTopStrip" HeaderScreenLayout.java
must "cabecalho tinta da cor media do fundo" "FrostedGlass.tintFor" HeaderScreenLayout.java
must "cabecalho vidro entre conteudo e titulo" "drawFrost" HeaderScreenLayout.java
check "cabecalho sem fundo chapado opaco" "bar.setBackground(headerFadeBg" UiChrome.java
must "tinta baseada na imagem de fundo" "backgroundTint" UiChrome.java
must "menu inicial cartao translucido sobre desfoque" "BlendedPopupDrawable" UiChrome.java
must "menu inicial fallback tingido pelo fundo" "UiChrome.backgroundTint(host)" MainMenuViews.java
must "abertura veu tingido pelo fundo desfocado" "SPLASH_VEIL_ALPHA" SplashScreen.java
check "abertura sem botao iniciar" "\"Iniciar\"" SplashScreen.java
must "nova abertura capa gradiente transparente real" "PorterDuff.Mode.DST_IN" SplashScreen.java
must "nova abertura forma dividida picos de luz" "picos de luz em blur" SplashScreen.java
must "nova abertura rodape loja menu backup" "heroLabels" SplashScreen.java
must "nova abertura painel desce de cima" "surge de cima para baixo" SplashScreen.java
must "nova abertura rodape transformado" "Submenus" SplashScreen.java
must "nova abertura voltar um nivel do painel" "startBackAction" MainActivity.java
must "nova abertura entra na aba escolhida" "enterFromStartScreen" MainActivity.java
must "nova abertura regra pura" "StartScreenPolicy" StartScreenPolicy.java
must "nova abertura painel quase tela cheia" "PANEL_FRACTION = 0.93f" StartScreenPolicy.java
must "capa mescla em todas as bordas" "coverAlphaY" StartScreenPolicy.java
must "capa fade horizontal e vertical" "fadeY" SplashScreen.java
must "painel celula cabe sem cortar" "panelCellHeightDp" SplashScreen.java
check "painel sem respiro que cortava ultima fileira" "host.dp(150)" SplashScreen.java
must "rodape inicial botoes grandes menu maior" "footerIconDp" SplashScreen.java
must "politica rodape menu maior" "footerButtonHeightDp" StartScreenPolicy.java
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
must "icone recentes preenche miniatura" "ICON_RECENT_DP = 104" Design.java
must "fabrica icone pela escala selecionado" "Design.iconDp(true, iconOnly, z," UiChrome.java
must "fabrica chip icone pela escala" "Design.iconDp(false, iconOnly, z," UiChrome.java
check "sem barra de rodape no design" "NAV_BAR_HEIGHT_DP" Design.java
must "recentes icone grande" "Design.recentIconDp(" HomeRecents.java
check "icone rodape pequeno antigo fora" "ICON_DP = 36" TabLabels.java
check "icone chip pequeno antigo fora" "iconOnly ? 28" UiChrome.java
# interface viva: saturacao sobe, midia fiel
must "vivacidade pura existe" "class VividColor" VividColor.java
must "acento saturado ao aplicar tema" "VisualTuning.palette" ThemeApplier.java
must "superficie tingida e saturada" "Ui.SURFACE = palette" ThemeApplier.java
must "fundo tingido e saturado" "Ui.BG = palette" ThemeApplier.java
must "icone saturado na fabrica" "ColorUtil.vivid(baseColorFor(glyph)" AppIcons.java
check "sem filtro de saturacao em midia" "setSaturation" ViewerController.java
if grep -q "VividColorTest" tools/testar.sh; then echo "ok: teste vivacidade ligado"; else echo "FALHOU: VividColorTest fora do testar.sh"; FAIL=1; fi
# tamanho/saturacao configuraveis: ajustes separados + simulacao
must "ajuste puro existe" "class VisualTuning" VisualTuning.java
must "simulacao tempo real existe" "class VisualTuningPreview" VisualTuningPreview.java
must "secao tamanho saturacao" "tamanho-saturacao" ThemeStore.java
must "slider abas separado" "Ícones das abas e menus" ThemeStore.java
must "slider recentes separado" "Ícones dos últimos acessos" ThemeStore.java
must "slider saturacao" "Saturação da interface" ThemeStore.java
must "simulacao atualiza no arrasto" "preview.setValues" ThemeStore.java
must "persistir rodape" "nav_icon_percent" Appearance.java
must "persistir abas" "tab_icon_percent" Appearance.java
must "persistir recentes" "recent_icon_percent" Appearance.java
must "persistir saturacao" "interface_saturation_percent" Appearance.java
must "backup recentes" "recent_icon_percent" BackupUtil.java
must "backup saturacao" "interface_saturation_percent" BackupUtil.java
must "recentes ajuste proprio" "Appearance.recentIconPercent" HomeRecents.java
must "abas ajuste proprio" "Appearance.tabIconPercent" UiChrome.java
must "saturacao padrao viva" "SATURATION_DEFAULT_PERCENT = 160" VisualTuning.java
must "recentes nome embaixo" "title" HomeRecents.java
check "simulacao sem filtro em midia" "setSaturation" VisualTuningPreview.java
check "recentes nao mistura abas" "Appearance.tabIconPercent" HomeRecents.java
if grep -q "VisualTuningTest" tools/testar.sh; then echo "ok: teste ajustes visuais ligado"; else echo "FALHOU: VisualTuningTest fora do testar.sh"; FAIL=1; fi
must "popup fundo desfocado atras" "captureMenuBackdrop(host)" MainMenuViews.java
must "popup so fecha voltar ou gesto" "tocar fora NÃO fecha" MainMenuViews.java
must "recentes icone solto sem botao" "ImageView icon = new ImageView(host)" HomeRecents.java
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
must "icone embutido vidro reflexivo" "ArtisticIconSets.GLASS" AppIcons.java
must "cache bitmap icones" "ICON_CACHE" ArtisticGlyphs.java
must "cache bitmap superficies" "BG_CACHE" UiChrome.java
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
must "recentes hero so icone e nome" "fillHeroSection" HomeRecents.java
must "recentes hero reabre caminho" "openRecent" SplashScreen.java
must "texto adaptativo ambiente real" "environmentBg" UiChrome.java
must "texto adaptativo tinta" "adaptiveInk" UiChrome.java
must "nome app adaptativo abertura" "vc-start-appname" SplashScreen.java
must "textos abertura recalculam fundo" "recolorStartTexts" SplashScreen.java
must "saida mesma curva da entrada" "mesma curva da entrada" TransitionAnim.java
must "conteudo mesmo quadro do retrato" "mesmo quadro do retrato" MainActivity.java
must "painel pose antes de visivel" "pose ANTES de ficar visivel" SplashScreen.java
must "capa copia desfocada mescla" "makeBlurred" SplashScreen.java
must "capa fade multi-paradas" "fadeX" SplashScreen.java
check "capa sem recorte arredondado" "addRoundRect" SplashScreen.java
must "ondas paralelas divisao" "drawParallelWaves" SplashScreen.java
must "ondas cor complementar" "Ui.ACCENT_COMP" SplashScreen.java
must "tetrade offsets" "HUE_OFFSETS" TetradicColor.java
must "paleta tetradica interface" "TetradicColor.tetrad" VisualTuning.java
must "tetrade aplicada tema" "Ui.ACCENT_COMP = palette" ThemeApplier.java
if grep -q "TetradicColorTest" tools/testar.sh; then echo "ok: teste tetrade ligado"; else echo "FALHOU: TetradicColorTest fora do testar.sh"; FAIL=1; fi
# ondas subidas/grossas sobre a capa + icones maiores, teto alto
must "ondas camada acima da capa" "vc-start-waves" SplashScreen.java
must "ondas atras da foto e textos" "acima da capa e atras da foto/textos" SplashScreen.java
must "ondas centros acima da divisao" "WAVE_CENTER_FRACTIONS = {-0.052f, -0.020f}" StartScreenPolicy.java
must "ondas grossas" "WAVE_THICKNESS_FRACTIONS = {0.046f, 0.058f}" StartScreenPolicy.java
must "ondas alfa ate as pontas" "waveEdgeAlpha" SplashScreen.java
must "icone teto slider alto" "ICON_MAX_PERCENT = 220" VisualTuning.java
must "icone padrao maior" "ICON_DEFAULT_PERCENT = 115" VisualTuning.java
must "painel celula acompanha teto" "Appearance.tabIconPercent, screenWDp);" SplashScreen.java
must "recentes hero teto pela celula" "screenDp / 4 - 12" HomeRecents.java
must "popup pe acompanha icone" "footHomeCell" MainMenuViews.java
# popup estreito/longo e cores mescladas do fundo
must "popup largura total estreita" "0.82f" MenuNavigation.java
must "popup mais longo" "0.92f" MenuNavigation.java
check "popup sem frase confusa" "aba vai direto, sem fechar" MainMenuViews.java
must "popup pontos de mescla do fundo" "backgroundBlendColors" UiChrome.java
must "popup mescla regioes da imagem" "averageColorRegion" UiChrome.java
must "popup sem base chapada" "BlendedPopupDrawable" UiChrome.java
must "popup picos de luz mesclados" "picos de luz em blur, como na tela inicial" UiChrome.java
must "popup ondas complementares" "duas ondas paralelas suaves" UiChrome.java
must "casinha desenho conjuntos antigos" "case AppIcons.HOME: home(p)" ArtisticGlyphsC.java
must "grading analogico 4 pontos" "HUE_OFFSETS = {-45f, -15f, 15f, 45f}" AnalogousGrading.java
must "grading tema pronto mescla tela inicial" "readyThemeGrading" ThemeApplier.java
must "grading previa tema pronto" "AnalogousGrading.gradePalette" ThemeStore.java
must "grading instalado tambem" "readyThemeGrading = true" InstalledThemes.java
must "papel de parede gera cores" "gradePaletteFromImage" ThemeApplier.java
must "papel de parede sem cinza chapado" "nada de cinza chapado" AnalogousGrading.java
must "imagem chegou reaplica paleta" "as cores da interface" ThemePhotoController.java
must "rodape pega cores da imagem" "corpo pega as cores da imagem" WaveMenuBar.java
must "previa tema paleta da imagem" "gradePaletteFromImage" ThemeStore.java
must "superficie reflexiva mesclada" "reflectiveSurfaceBg" UiChrome.java
must "reflexo especular superficie" "reflexo especular diagonal" UiChrome.java
must "mono reflexivo nada chapado" "superficie reflexiva, nada chapado" ThemeApplier.java
# paletas automaticas fixas + menu 2o toque + desempenho
must "paleta slots fixos" "SWATCH_SLOTS = 5" PaletteLayoutPolicy.java
must "paleta quadros mescla fixos" "MIX_CARDS = 4" PaletteLayoutPolicy.java
must "paleta slots reutilizados" "ensurePaletteSwatchSlots" ColorsController.java
must "mescla quadros reutilizados" "ensureHarmonyMixCards" ColorsController.java
must "mescla atualiza no lugar" "updateHarmonyMixCard" ColorsController.java
check "paleta sem recompor no arrasto" "harmonyMixCard(" ColorsController.java
must "menu segundo toque volta hero" "MENU_TAP_CLOSE_TO_HERO" StartScreenPolicy.java
must "menu fecha painel no 2o toque" "closePanel.run()" SplashScreen.java
check "menu nao entra aba selecionada" "dismiss.accept(selected[0], false)" SplashScreen.java
must "superficie assa limitada" "bakeDim" UiChrome.java
must "superficie teto assar" "Math.min(dim, 384)" UiChrome.java
must "captura fundo barata" "src.getWidth() / 24" BlurUtil.java
must "cabecalho captura coalescida" "frostRefreshScheduled" HeaderScreenLayout.java
must "cabecalho alfa assado" "bakeFrostAlpha" HeaderScreenLayout.java
check "cabecalho sem saveLayer por quadro" "canvas.saveLayer" HeaderScreenLayout.java
must "transicao camada hardware" "LAYER_TYPE_HARDWARE" TransitionAnim.java
must "menu desfoque primeiro quadro" "captureMenuBackdrop(host)" MainMenuViews.java
check "menu sem backdrop adiado" "deferredBackdrop" MainMenuViews.java
check "menu sem blur atrasado" "TAB_BASE_MS) + 90L" MainMenuViews.java
must "dialogo desfoque primeiro quadro" "attachDialogBackdropNow(host, dialog);" UiChrome.java
check "dialogo sem blur adiado" "attachDialogBackdropNow(host, dialog), 140L" UiChrome.java
must "capa pre-renderizada" "renderedKey" SplashScreen.java
must "ondas faixa limitada" "postInvalidateDelayed(33L" SplashScreen.java
# icones contidos na celula/layout em qualquer escala
must "politica encaixe icone" "fitDp" IconFitPolicy.java
must "submenu icone limitado coluna" "fitBesideLabelDp" MainMenuViews.java
must "cabecalho icone limitado zona" "HEADER_CONTENT_DP - 16" UiChrome.java
must "busca icone limitado campo" "IconFitPolicy.fitDp(Design.tabIconDp(30" UiChrome.java
must "tela cheia celula cresce icone" "eyeCell" UiChrome.java
must "painel icone limitado meia tela" "panelIconDp" SplashScreen.java
must "simulacao escala p/ caber" "totalUnits()" VisualTuningPreview.java
# previa ao vivo na loja: opcoes a direita, simulacao a
# esquerda em todas as configuracoes, sem atraso
must "previa layout regra pura" "previewWidthDp" StorePreviewLayout.java
must "previa opcoes minimo legivel" "OPTIONS_MIN_DP" StorePreviewLayout.java
must "loja previa coluna esquerda" "previewWidthDp(screenWDp)" ThemeStore.java
must "loja opcoes coluna direita rola" "body.addView(scroll" ThemeStore.java
must "previa sincroniza aplicado" "livePreview.syncWithApplied()" ThemeStore.java
must "previa desfoque rascunho tempo real" "livePreview.setBlurDraft(prog)" ThemeStore.java
must "previa fundo foto desfoque" "tinyBlurBitmap" VisualTuningPreview.java
must "previa fundo estampa real" "new ThemeBackdrop()" VisualTuningPreview.java
must "previa pastas estilo" "FOLDER_PANORAMA" VisualTuningPreview.java
must "previa relogio tela inicio" "splashClock == 1" VisualTuningPreview.java
must "previa transicao nome pose" "transitionName(Appearance.transition)" VisualTuningPreview.java
must "previa cor personalizada rascunho" "updateLivePreviewColors" ThemeDialogs.java
must "mini tela cena assada" "cena parada assada" VisualTuningPreview.java
must "mini tela so elemento animado" "drawMode = 2" VisualTuningPreview.java
must "mini tela pula quadro parado" "animatedSegments(focus())" VisualTuningPreview.java
must "mini tela foto uma vez" "previewPhotoStamp" ThemeStore.java
check "loja sem simulacao embutida na secao" "host.dp(400)" ThemeStore.java
if grep -q "StorePreviewLayoutTest" tools/testar.sh; then echo "ok: teste layout previa ligado"; else echo "FALHOU: StorePreviewLayoutTest fora do testar.sh"; FAIL=1; fi
# desfoque sem atraso em todos os menus
must "hub painel desfoque sincrono" "sincrono primeiro" SplashScreen.java
must "hub desfoque alpha cheio" "desfoque e veu em alpha cheio" SplashScreen.java
check "hub sem post p/ desfoque" "splash.post(() -> scheduleBackdrop" SplashScreen.java
check "hub sem esmaecer desfoque" "backdropView.animate().alpha(1f)" SplashScreen.java
must "dialogo desfoque na criacao" "desfoque ja na criacao" UiChrome.java
must "dialogo desfoque idempotente" "DIALOG_BACKDROP_ATTACHED" UiChrome.java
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
must "backup hero entra direto" "BACKUP_TAP_ENTER_BACKUP" StartScreenPolicy.java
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
must "feed fileira pastas horizontal" "HorizontalScrollView" FolderDetailViews.java
must "feed fileira primeira imagem" "t.images.get(0)" FolderDetailViews.java
must "feed atual maior negrito" "folderThumbDp(isCurrent)" FolderDetailViews.java
must "feed troca pasta um nivel" "switchesFolder(" FolderDetailViews.java
must "feed imagens grandes" "ImageFeedAdapter" FolderDetailViews.java
must "feed aba imagens sem fileira" "imagens-feed1" FolderImageTabs.java
must "feed nota abaixo imagem" "noteVisible(ref.item.note)" ImageFeedAdapter.java
check "feed sem dots por imagem" "Opções da imagem" ImageFeedAdapter.java
must "feed submenus dots inferior" "dotsButton(host)" FolderDetailViews.java
must "feed carga tamanho grande" "loadFeedInto" ThumbLoader.java
if grep -q "FeedPolicyTest" tools/testar.sh; then echo "ok: teste feed ligado"; else echo "FALHOU: FeedPolicyTest fora do testar.sh"; FAIL=1; fi
# menu sem cascata + dots unico + estilo popup (2026-12-25)
check "sem cascata no popup" "cascade.removeAllViews" MainMenuViews.java
check "sem coluna cascata" "cascadeWidthDp" MenuNavigation.java
must "popup so submenus" "submenus da tela em uso (sem cascata)" MainMenuViews.java
check "sem botao menu centro inferior" "buildBottomMenuButton" MainActivity.java
check "sem sync menu centro inferior" "syncBottomMenuButton" MainActivity.java
check "sem regra menu centro inferior" "bottomMenuVisible" MenuChromePolicy.java
check "previa sem menu centro inferior" "AppIcons.MENU, pad" VisualTuningPreview.java
must "retorno inicio casinha submenus" "casinha no fim deste popup" MainMenuViews.java
must "dots unico feed opcoes aba" "Opções da aba" FolderDetailViews.java
must "dots visualizador opcoes imagem" "Opções da imagem" ViewerController.java
must "dots muda funcao com tela" "dotsAction(open)" ViewerController.java
must "viewer sem menu topo" "sem ☰ no topo" ViewerController.java
must "estilo popup loja" "Estilo do menu popup" ThemeStore.java
must "estilo popup vidro fosco" "Vidro fosco translúcido" MenuChromePolicy.java
must "popup vidro fio de luz" "GlassPopupDrawable" UiChrome.java
must "popup estilo persistido" "popup_style" Appearance.java
must "popup estilo backup" "popup_style" BackupUtil.java
must "previa popup estilo" "popupStyleName(Appearance.popupStyle)" VisualTuningPreview.java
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
must "VICTOR 001 nome do estilo" "VICTOR 001" MenuChromePolicy.java
must "VICTOR 001 secao loja" "Estilo do menu" ThemeStore.java
must "VICTOR 001 submenu loja" "estilo-menu" MainMenuViews.java
must "VICTOR 001 persistido" "menu_style" Appearance.java
must "VICTOR 001 backup" "menu_style" BackupUtil.java
must "VICTOR 001 rodape gradiente real" "footerGradientAlpha" WaveMenuBar.java
must "VICTOR 001 recorte desliza" "notchCenter" WaveMenuBar.java
must "VICTOR 001 nome aba topo esquerdo" "vc-wave-title" WaveMenuBar.java
must "VICTOR 001 sync render" "WaveMenuBar.sync(this)" MainActivity.java
must "VICTOR 001 hero desce esmaecendo" "acima das ondulacoes" SplashScreen.java
must "VICTOR 001 previa loja" "menuStyleName(Appearance.menuStyle)" VisualTuningPreview.java
must "popup enquadrado sem corte" "popupFrameHeightDp" MainMenuViews.java
must "VICTOR 001 icone contido na bolha" "waveIconDp" WaveMenuBar.java
must "VICTOR 001 bolha acompanha ajuste" "waveBubbleDp" WaveMenuBar.java
must "VICTOR 001 icone linha/branco bolha" "applyWaveIcon" WaveMenuBar.java
must "VICTOR 001 rodape visivel sobre hero" "SPLASH_ELEVATION_DP + 4" WaveMenuBar.java
must "VICTOR 001 corpo harmoniza com inferior" "harmonizando com inferior e ondas" AnalogousGrading.java
must "VICTOR 001 previa contida" "waveIconDp" VisualTuningPreview.java
must "VICTOR 001 casinha inicio rodape" "WAVE_HOME" WaveMenuBar.java
must "VICTOR 001 casinha politica" "WAVE_TAP_HOME" MenuChromePolicy.java
must "VICTOR 001 um relogio so rodape" "UM relogio so" WaveMenuBar.java
must "VICTOR 001 previa mesma tela da aba" "liveTabPreviewSnapshot" SplashScreen.java
must "previa monta tela real atras hero" "liveTabPreviewSnapshot" MainActivity.java
must "previa segunda foto miniaturas" "recaptureLiveTabPreview" SplashScreen.java
must "previa estaciona site pdf tras hub" "parkHeavyForPreview" MainActivity.java
must "previa restaura site pdf tras hub" "restoreParkedHeavy" MainActivity.java
must "icones rodape cores proprias" "CORES PROPRIAS do desenho" WaveMenuBar.java
check "icones rodape sem tingir paleta" "monoMatrix(tint)" WaveMenuBar.java
must "previa topo mesma escala expansao revela" "ScaleType.MATRIX" SplashScreen.java
must "previa cancelar volta perfil tras hero" "restoreHomeBehindPreview" SplashScreen.java
check "previa sem resumo montado" "TabPreviewContent" SplashScreen.java
must "VICTOR 001 expansao altura tela" "expansao de verdade" SplashScreen.java
must "VICTOR 001 reverso encolhe previa" "reverso da expansao" SplashScreen.java
must "VICTOR 001 substitui botoes hero" "substitui os 3 botoes do hero" SplashScreen.java
must "VICTOR 001 previa no espaco da capa" "vc-wave-tab-preview" SplashScreen.java
must "VICTOR 001 previa desfoque bordas" "TabPreviewView" SplashScreen.java
must "ondas descem borda previa" "wavePreviewOffsetFraction" StartScreenPolicy.java
must "ondas atras da previa" "setPreviewWaves" SplashScreen.java
must "desfoque borda atras das ondas" "vc-wave-preview-edge-blur" SplashScreen.java
must "ondas acompanham borda expansao reverso" "trackPreviewBottom" SplashScreen.java
must "previa sem retrato limpa desfoque anterior" "clearSource" SplashScreen.java
must "troca aba reafirma ondas desfoque" "setPreviewWaves(true, previewBottom" SplashScreen.java
must "mascara previa vista inteira" "PREVIEW_FADE_BOTTOM_START" SplashScreen.java
must "VICTOR 001 1o toque previa 2o entra" "waveTapAction" WaveMenuBar.java
must "VICTOR 001 deslize mostra previa" "scheduleSlidePreview" WaveMenuBar.java
must "VICTOR 001 expansao tela inteira" "expansao ate a tela inteira" SplashScreen.java
must "temas prontos seguem VICTOR 001" "temas prontos acompanham a estetica VICTOR 001" Appearance.java
must "temas instalados seguem VICTOR 001" "temas instalados acompanham a estetica VICTOR 001" InstalledThemes.java
must "mockup tema rodape VICTOR 001" "rodape VICTOR 001 do tema" ThemeStore.java
must "VICTOR 001 icone cresce sem borda" "waveIconGrowScale" WaveMenuBar.java
must "VICTOR 001 crescimento regra pura" "waveIconGrowScale" MenuChromePolicy.java
check "VICTOR 001 sem circulo atras selecionada" "bubbleDrawable" WaveMenuBar.java
check "previa loja sem circulo selecionada" "drawCircle(bubbleCx" VisualTuningPreview.java
must "previa viva segue secao" "setFocusSection" ThemeStore.java
must "previa viva foco por secao" "focusForSection" StorePreviewLayout.java
must "previa viva bolha desliza" "bubbleCx" VisualTuningPreview.java
must "previa viva transicao em laco" "transT" VisualTuningPreview.java
must "previa viva para fora da tela" "onDetachedFromWindow" VisualTuningPreview.java
must "rodape acompanha dedo na hora" "dedo deslizando" WaveMenuBar.java
must "previa troca sem espera metade" "crossfade, sem corte seco" SplashScreen.java
must "retrato nao invalida a cada sync" "captureScheduledTab" WaveMenuBar.java
must "rodape oculta rolando para baixo" "WAVE_FOOTER_HIDE" WaveMenuBar.java
must "rodape retorna pelo movimento" "WAVE_FOOTER_SHOW" WaveMenuBar.java
must "rodape ocultavel regra pura" "waveFooterScrollAction" MenuChromePolicy.java
must "botao retorno canto inferior esquerdo" "vc-wave-return" WaveMenuBar.java
must "rolagem conteudo avisa rodape" "onContentScroll" ElasticScroll.java
must "rodape oculto libera respiro" "footerHidden ? 0" WaveMenuBar.java
must "hero sempre com rodape voltando dos links" "aparece SEMPRE" MenuChromePolicy.java
must "hero cancela ocultar preso" "cancela ocultar em" WaveMenuBar.java
# rolagem otimizada em todo o app (2026-12-25): sem saveLayer
# de fading edge, sem clipPath por celula, fundos assados,
# previa viva pausada durante a rolagem, sem overdraw na raiz
check "sem fading edge cabecalho" "FadingEdgeEnabled" HeaderScreenLayout.java
check "sem fading edge perfil" "FadingEdgeEnabled" ProfileTab.java
must "topo rolavel esmaece" "setTopFadePx" ElasticScroll.java
must "lateral rolavel esmaece" "setSideFadePx" ElasticScroll.java
must "rolagem marca atividade" "markScrolling" ElasticScroll.java
must "previa viva pausa rolando" "scrollingRecently" VisualTuningPreview.java
check "miniatura sem clipPath por quadro" "canvas.clipPath" GradientImageView.java
must "miniatura cantos assados" "cantos arredondados assados" GradientImageView.java
check "capa pasta sem clipPath por quadro" "canvas.clipPath" FolderAdapter.java
must "capa pasta recorte outline" "setClipToOutline" FolderAdapter.java
must "estampa fundo assada cache" "BAKE_CACHE" ThemeBackdrop.java
must "vidro popup assado cache" "GLASS_CACHE" UiChrome.java
must "cache miniaturas folgado" "heapMb / 6" MainActivity.java
must "raiz solida sem overdraw" "raiz so cor solida" MainActivity.java
# cabecalho sem corte duro (2026-12-25): conteudo sob barra
# fixa some em gradiente de transparencia real (DST_OUT so na
# faixa), nunca veu de cor unica que nao casa com o fundo
must "transparencia real sob cabecalho" "DST_OUT" ElasticScroll.java
must "curva esmaecimento conteudo" "contentFadeAlpha" FrostedGlass.java
check "sem veu cor unica no rolavel" "FadeVeil" ElasticScroll.java
must "rolavel aninhado alcancado" "findScrollable" HeaderScreenLayout.java
must "fileira pastas borda esmaece" "rowScroll.setSideFadePx" FolderDetailViews.java
# rodape/mini tela (2026-12-25): gradiente do rodape com alfa
# zero na borda do corpo e conteudo atras da faixa transparente;
# mini tela por tempo decorrido, sem salto ao pausar rolando,
# camera smoothstep e cena reutilizada nos arrastos
must "gradiente rodape alfa zero na borda" "LinearGradient(0, top, 0," WaveMenuBar.java
must "conteudo atras faixa transparente" "barHeightDp())" WaveMenuBar.java
check "sem sqrt no gradiente rodape" "Math.sqrt(smooth)" MenuChromePolicy.java
must "mini tela fase por tempo" "phase += dt" VisualTuningPreview.java
must "mini tela camera por tempo" "camStartMs" VisualTuningPreview.java
check "mini tela sem lerp por quadro" "camCenter += (targetC" VisualTuningPreview.java
must "mini tela cena reutilizada" "bmp.eraseColor(0)" VisualTuningPreview.java
must "mini rodape gradiente continuo" "gradiente real continuo" VisualTuningPreview.java
# transicao previa+rodape sincronizada (2026-12-25): um relogio
# so, captura fora da animacao, cache+vizinhas, expansao por
# recorte sem layout por quadro, easing unico
must "relogio unico previa rodape" "WAVE_SWITCH_MS" Motion.java
must "previa no relogio unico" "Motion.WAVE_SWITCH_MS" SplashScreen.java
must "rodape no relogio unico" "Motion.WAVE_SWITCH_MS" WaveMenuBar.java
must "previa cache retrato" "cacheSnapshot" WaveMenuBar.java
must "previa vizinhas pre-carregadas" "prefetchNeighbors" SplashScreen.java
must "expansao por recorte" "clipHeightPx" SplashScreen.java
check "sem easing duplo na previa" "waveExpandFraction(t)" SplashScreen.java
check "sem captura sincrona na troca" "fill.run()" SplashScreen.java
# previas vazias/cache envenenado + linhas do rodape (2026-12-25)
must "retrato assentado separado do provisorio" "snapshotSettled" WaveMenuBar.java
must "provisorio nao encerra captura" "recaptureChain" SplashScreen.java
must "vizinhas so assentadas no cache" "nTab, again, true" SplashScreen.java
check "sem recycle do retrato em tela" "old.recycle()" WaveMenuBar.java
check "sem linhas acima dos icones do rodape" "WAVE_ALPHAS" WaveMenuBar.java
check "mini rodape sem linhas" "WAVE_ALPHAS" VisualTuningPreview.java
check "mockup rodape sem linhas" "WAVE_ALPHAS" ThemeStore.java
# cor do rodape da mescla analoga, sem lilas (2026-12-25)
must "rodape nasce do inferior mescla analoga" "footerBody" AnalogousGrading.java
must "rodape real usa corpo da mescla" "footerBodyColor" WaveMenuBar.java
must "mini rodape corpo da mescla" "AnalogousGrading.footerBody" VisualTuningPreview.java
must "mockup rodape corpo da mescla" "AnalogousGrading.footerBody" ThemeStore.java
check "rodape sem branco mais acento" "blend(0xFFFFFFFF," WaveMenuBar.java
must "previa pronta pre-carga hero" "pre-carga assentada de todas as abas" SplashScreen.java
must "assentado nunca rebaixado" "nunca e rebaixado por provisorio" WaveMenuBar.java
must "recorte sincronizado partida" "fromNotch" WaveMenuBar.java
# regresso a selecao de onde parou (2026-12-25): previa
# inicial e a aba de retorno e mesma selecao nao recentraliza
must "previa inicial aba de retorno" "waveInitialPreviewTab" SplashScreen.java
must "regra regresso onde parou" "waveInitialPreviewTab" MenuChromePolicy.java
must "fileira preservada mesma selecao" "waveKeepFooterScroll" WaveMenuBar.java
must "selecao centrada marcada" "selectionCentered = true" WaveMenuBar.java
# animacoes calmas/sutis + mini tela natural + capas Livros
# aquecidas (2026-12-25): bases longas, poses curtas, estado
# da mini tela preservado, crossfade de cena, sem congelar
# rolando, capas prontas na selecao
must "rodape troca calma" "WAVE_SWITCH_MS = 450L" Motion.java
must "retorno suave calmo" "TAB_SOFT_BASE_MS = 540L" Motion.java
check "sem base rapida de aba" "TAB_BASE_MS = 560L" Motion.java
check "sem overshoot forte" "OvershootInterpolator(1.0f)" MotionCurves.java
must "mini tela estado preservado" "savedPhase" VisualTuningPreview.java
must "mini tela crossfade cena" "fadeFromScene" VisualTuningPreview.java
must "mini tela viva rolando" "scrollFrameSkip" VisualTuningPreview.java
must "capas livros aquecidas" "warmBookCovers" ReaderController.java
must "hero aquece capas" "warmBookCovers" SplashScreen.java
must "aquecimento sem vista" "beginWarmLoad" ThumbLoader.java
must "livros espera capas assentarem" "TAB_BOOKS ? 1500L" SplashScreen.java
# meta-trava: nada pode ficar depois do exit final (codigo morto)
if [ "$(grep -v '^[[:space:]]*$' tools/verificar.sh | tail -n 1)" = 'exit $FAIL' ]; then echo "ok: exit final e a ultima linha do verificar"; else echo "FALHOU: codigo depois do exit final no verificar.sh"; FAIL=1; fi
exit $FAIL

