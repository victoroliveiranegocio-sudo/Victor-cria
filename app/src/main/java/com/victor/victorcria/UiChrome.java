package com.victor.victorcria;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.RoundRectShape;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.Consumer;

/** Chrome da UI: helpers de construção (texto, botões, chips, busca,
 *  fundo da tela) e animações de popup/barras. Extraído da
 *  MainActivity sem mudar comportamento; ela mantém delegações com
 *  os nomes antigos. */
final class UiChrome {
    private UiChrome() { }

    /** Pop-up entra na transição escolhida na loja, a 1x. */
    static void animatePopupIn(MainActivity host, View view) {
        TransitionAnim.applyEnter(host, view, 1, true);
    }

    static void dismissPopupAnimated(MainActivity host, android.widget.PopupWindow popup, View content, Runnable after) {
        if (popup == null || !popup.isShowing() || content == null) {
            if (popup != null) popup.dismiss();
            if (after != null) after.run();
            return;
        }
        TransitionAnim.applyExit(host, content, -1, true, () -> {
            popup.dismiss();
            TransitionAnim.reset(content);
            if (after != null) after.run();
        });
    }

    /** Seção recolhível: abre e fecha na transição escolhida,
     *  a 1x (fechar antes era corte seco). */
    static void animateSectionToggle(MainActivity host, View view, boolean open) {
        if (view == null) return;
        if (open) {
            view.setVisibility(View.VISIBLE);
            TransitionAnim.applyEnter(host, view, 1, true);
        } else if (view.getVisibility() == View.VISIBLE) {
            TransitionAnim.applyExit(host, view, -1, true, () -> {
                view.setVisibility(View.GONE);
                TransitionAnim.reset(view);
            });
        } else {
            view.setVisibility(View.GONE);
            TransitionAnim.reset(view);
        }
    }

    static void animateBarVisibility(MainActivity host, View view, boolean show) {
        if (view == null) return;
        if (show) {
            if (view.getVisibility() == View.VISIBLE && view.getAlpha() >= 1.0f) return;
            view.setVisibility(View.VISIBLE);
            TransitionAnim.applyEnter(host, view, -1, true);
        } else {
            if (view.getVisibility() != View.VISIBLE) return;
            TransitionAnim.applyExit(host, view, -1, true, () -> {
                view.setVisibility(View.GONE);
                TransitionAnim.reset(view);
            });
        }
    }

    /** Botão só de ícone: nenhuma borda/caixa/forma visível em volta
     *  do desenho, em nenhum tema/aba/menu — só o glifo solto e
     *  maior, adaptativo ao fundo. Era esse fundo arredondado do
     *  botão (cabeçalho, chips, flutuantes) que prendia o ícone
     *  dentro de uma segunda forma. Ripple só aparece ao tocar. */
    static boolean iconOnly(String label) {
        return AppIcons.clean(label).isEmpty() && AppIcons.glyphFor(label) >= 0;
    }

    static Drawable iconOnlyBg() {
        return buttonBg(null, Design.TILE_RADIUS_DP, false, false);
    }

    /** Máscara do ripple na forma do botão: sem ela o toque
     *  pintava o retângulo inteiro da célula, a forma quadrada
     *  fora do botão que o Victor mandou remover de todo o
     *  app (2026-12-26). Recorta na forma arredondada, com o
     *  mesmo respiro que o GlassDrawable reserva em volta. */
    private static Drawable rippleMask(float radiusPx,
                                       float insetFraction) {
        float[] radii = new float[8];
        java.util.Arrays.fill(radii, radiusPx);
        ShapeDrawable mask = new ShapeDrawable(
                new RoundRectShape(radii, null, null));
        mask.getPaint().setColor(0xFFFFFFFF);
        return insetFraction > 0f
                ? new InsetDrawable(mask, insetFraction)
                : mask;
    }

    private static float dpPx(int dp) {
        return dp * android.content.res.Resources
                .getSystem().getDisplayMetrics().density;
    }

    /** Tile elegante de vidro do ícone (fábrica única: menu,
     *  submenu, loja, atalhos, flutuantes): base translúcida
     *  arredondada, sombra difusa embaixo e glow por baixo
     *  (branco quente no branco frio; colorimetria ativa nas
     *  outras escolhas), SEM listra de borda — sem tile
     *  quadrado chapado, sem moldura dura. Adapta à UI ativa. */
    static Drawable iconTileBg(int radiusDp, boolean selected) {
        return new RippleDrawable(
                ColorStateList.valueOf(
                        ColorUtil.withAlpha(Ui.ACCENT, 48)),
                new GlassDrawable(GlassDrawable.TILE,
                        dpPx(radiusDp),
                        Ui.SURFACE_ALT, Math.min(235, buttonAlpha()), selected),
                rippleMask(dpPx(radiusDp), 0.045f));
    }

    /** Tile da caixa de menus: puro, sem sombra nem
     *  glow por baixo (pedido do Victor 2026-12-26). */
    static Drawable pureTileBg(int radiusDp, boolean selected) {
        return new RippleDrawable(
                ColorStateList.valueOf(
                        ColorUtil.withAlpha(Ui.ACCENT, 48)),
                new GlassDrawable(GlassDrawable.PURE_TILE,
                        dpPx(radiusDp),
                        Ui.SURFACE_ALT, Math.min(235, buttonAlpha()), selected),
                rippleMask(dpPx(radiusDp), 0f));
    }

    /** Fundo do botão no estilo escolhido na loja (fábrica
     *  única, todo o app): atual = tile/cartão de vidro da
     *  escala ativa; vidro claro/neon = botão das referências
     *  do Victor, ícone direto sem tile, glow da cor do ícone.
     *  pure = contexto da caixa de menus pura (sem sombreado
     *  sob a caixa; o glow dos estilos mora dentro do botão). */
    private static int buttonMode(int style) {
        switch (style) {
            case ButtonStyle.VIDRO_CLARO:
                return GlassDrawable.BUTTON_GLASS_LIGHT;
            case ButtonStyle.PASTEL_CLARO:
                return GlassDrawable.BUTTON_PASTEL;
            default:
                return GlassDrawable.BUTTON_NEON;
        }
    }

    private static int buttonAlpha() {
        return ButtonStyle.alphaForTransparency(
                Appearance.buttonTransparencyPercent);
    }

    static Drawable buttonBg(String label, int radiusDp,
                             boolean selected, boolean pure) {
        int style = Appearance.buttonStyle;
        if (!ButtonStyle.directIcon(style)) {
            return pure ? pureTileBg(radiusDp, selected)
                    : iconTileBg(radiusDp, selected);
        }
        int mode = buttonMode(style);
        int radius = ButtonStyle.radiusForButtonDp(
                Appearance.buttonShape, radiusDp);
        int glow = label == null ? 0
                : AppIcons.colorForLabel(label);
        return new RippleDrawable(
                ColorStateList.valueOf(
                        ColorUtil.withAlpha(Ui.ACCENT, 48)),
                new GlassDrawable(mode,
                        dpPx(radius),
                        Ui.SURFACE_ALT, buttonAlpha(),
                        selected, glow),
                rippleMask(dpPx(radius), 0.045f));
    }

    /** Fundo do quadradinho da grade (lado conhecido): raio
     *  pela forma escolhida proporcional ao lado da célula. */
    static Drawable buttonCellBg(String label, int cellDp,
                                 boolean selected) {
        int style = Appearance.buttonStyle;
        if (!ButtonStyle.directIcon(style)) {
            return pureTileBg(Design.TILE_RADIUS_DP, selected);
        }
        int mode = buttonMode(style);
        int radius = ButtonStyle.radiusDp(
                Appearance.buttonShape, cellDp);
        int glow = label == null ? 0
                : AppIcons.colorForLabel(label);
        return new RippleDrawable(
                ColorStateList.valueOf(
                        ColorUtil.withAlpha(Ui.ACCENT, 48)),
                new GlassDrawable(mode,
                        dpPx(radius),
                        Ui.SURFACE_ALT, buttonAlpha(),
                        selected, glow),
                rippleMask(dpPx(radius), 0.045f));
    }

    /** Tinta do texto do botão pelo estilo escolhido. */
    static int buttonInk(boolean selected) {
        if (!ButtonStyle.directIcon(Appearance.buttonStyle)) {
            return selected ? Ui.ACCENT : Ui.TEXT;
        }
        boolean dark = ButtonStyle.darkInk(
                Appearance.buttonStyle, Ui.LIGHT);
        if (selected) {
            return dark ? 0xFF10202E : 0xFFFFFFFF;
        }
        return dark ? 0xFF1B2433 : 0xFFF2F5F9;
    }

    /** Cartão/folha de vidro da fábrica única. */
    static Drawable glassCardBg(int radiusDp, boolean selected) {
        return new RippleDrawable(
                ColorStateList.valueOf(
                        ColorUtil.withAlpha(Ui.ACCENT, 40)),
                new GlassDrawable(GlassDrawable.CARD,
                        dpPx(radiusDp),
                        Ui.SURFACE, 232, selected),
                rippleMask(dpPx(radiusDp), 0.012f));
    }

    static Drawable looseButtonBg(int radiusDp) {
        return buttonBg(null, radiusDp, false, false);
    }

    /** Tinta fixa do botao solto: comum = tinta do modo;
     *  selecionado = acento vivo + negrito. Sem adaptacao
     *  a cor do fundo. */
    static int looseInk(MainActivity host, boolean selected) {
        return buttonInk(selected);
    }

    static int looseInk(boolean selected) {
        return looseInk(null, selected);
    }

    /** Botão da fábrica comum: ao entrar numa pilha/fileira ele
     *  mesmo garante o padrão de espaçamento/alinhamento
     *  (ButtonLayoutStandard), sem cada tela precisar lembrar de
     *  margem — era a ausência de margem na pilha que deixava os
     *  botões colados/sobrepostos no Perfil/Backup e nas outras
     *  abas. Só ajusta para cima: margem maior de propósito fica. */
    static final class VcButton extends Button {
        final MainActivity host;
        boolean big;
        boolean iconOnlyBtn;
        boolean selectedBtn;
        int iconBaseDp;
        int iconCapDp; // teto da celula (0 = sem teto proprio)
        VcButton(MainActivity host) { super(host); this.host = host; }
        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            applyStandardSpacing(this);
        }
    }

    /** Padrão único em qualquer LinearLayout (aba, menu, diálogo,
     *  lista): respiro entre vizinhos, mesma linha na fileira
     *  (ninguém mais abaixo que o outro, sem corte nas bordas) e
     *  altura mínima que não corta o texto. */
    static void applyStandardSpacing(VcButton button) {
        if (!(button.getParent() instanceof LinearLayout)) return;
        LinearLayout parent = (LinearLayout) button.getParent();
        if (!(button.getLayoutParams() instanceof LinearLayout.LayoutParams)) return;
        LinearLayout.LayoutParams lp =
                (LinearLayout.LayoutParams) button.getLayoutParams();
        int index = parent.indexOfChild(button);
        View prev = null;
        for (int i = index - 1; i >= 0; i--) {
            View sib = parent.getChildAt(i);
            if (sib.getVisibility() != View.GONE) { prev = sib; break; }
        }
        int prevBottom = 0, prevRight = 0;
        if (prev != null && prev.getLayoutParams()
                instanceof android.view.ViewGroup.MarginLayoutParams) {
            android.view.ViewGroup.MarginLayoutParams plp =
                    (android.view.ViewGroup.MarginLayoutParams) prev.getLayoutParams();
            prevBottom = plp.bottomMargin;
            prevRight = plp.rightMargin;
        }
        boolean changed = false;
        if (parent.getOrientation() == LinearLayout.VERTICAL) {
            if (prev != null) {
                int top = ButtonLayoutStandard.stackTopMargin(lp.topMargin,
                        prevBottom, button.host.dp(ButtonLayoutStandard.STACK_GAP_DP));
                if (top != lp.topMargin) { lp.topMargin = top; changed = true; }
            }
            // botão grande de ação ocupa a largura da pilha, alinhado
            // com os vizinhos (chip continua no tamanho do conteúdo)
            if (button.big && !button.iconOnlyBtn
                    && lp.width == LinearLayout.LayoutParams.WRAP_CONTENT) {
                lp.width = LinearLayout.LayoutParams.MATCH_PARENT;
                changed = true;
            }
        } else {
            if (prev != null) {
                int left = ButtonLayoutStandard.rowLeftMargin(lp.leftMargin,
                        prevRight, button.host.dp(ButtonLayoutStandard.ROW_GAP_DP));
                if (left != lp.leftMargin) { lp.leftMargin = left; changed = true; }
            }
            // mesma fileira, mesma linha: sem margem de topo/fundo
            // deslocando um botão para baixo dos outros
            if (lp.topMargin != ButtonLayoutStandard.rowVerticalMargin()) {
                lp.topMargin = ButtonLayoutStandard.rowVerticalMargin();
                changed = true;
            }
            if (lp.bottomMargin != ButtonLayoutStandard.rowVerticalMargin()) {
                lp.bottomMargin = ButtonLayoutStandard.rowVerticalMargin();
                changed = true;
            }
            if ((lp.gravity & android.view.Gravity.VERTICAL_GRAVITY_MASK) == 0) {
                lp.gravity |= android.view.Gravity.CENTER_VERTICAL;
                changed = true;
            }
        }
        int iconDp = button.iconBaseDp > 0
                ? Design.tabIconDp(button.iconBaseDp,
                        Appearance.tabIconPercent) : 0;
        if (!button.iconOnlyBtn) {
            int needed = Math.max(
                    ButtonLayoutStandard.minHeightDp(button.big),
                    iconDp + (button.big
                            ? ButtonLayoutStandard.BIG_PAD_V_DP * 2
                            : ButtonLayoutStandard.CHIP_PAD_V_DP * 2)
                            + Design.SPACE_XS);
            int h = ButtonLayoutStandard.standardHeight(lp.height,
                    button.host.dp(needed));
            if (h != lp.height) { lp.height = h; changed = true; }
        } else if (iconDp > 0) {
            // só-ícone em pilha/fileira: célula acompanha o
            // tamanho escolhido, sem cortar o glifo nem
            // desenhar por cima do vizinho
            int cell = button.host.dp(
                    IconFitPolicy.cellDp(iconDp, 4, 48));
            if (lp.height > 0 && lp.height < cell) {
                lp.height = cell; changed = true;
            }
            if (lp.width > 0 && lp.width < cell) {
                lp.width = cell; changed = true;
            }
            button.setMinWidth(cell);
            button.setMinHeight(cell);
        }
        if (changed) button.setLayoutParams(lp);
    }

    /** Texto do botão no padrão: nunca cortado — quebra em até 3
     *  linhas com padding vertical, sem linha única forçada nem
     *  reticências, ícone e texto centrados na mesma linha. */
    static void standardButtonText(MainActivity host, Button button,
                                   boolean big, boolean iconOnly) {
        button.setSingleLine(false);
        button.setMaxLines(iconOnly ? 1 : ButtonLayoutStandard.MAX_LINES);
        button.setEllipsize(null);
        button.setIncludeFontPadding(true);
        button.setLineSpacing(0f, 1.05f);
        button.setGravity(android.view.Gravity.CENTER);
        button.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        // controles da loja: tamanho escala o respiro vertical,
        // largura escala o respiro horizontal do botão
        int sizePct = Appearance.buttonSizePercent;
        int widthPct = Appearance.buttonWidthPercent;
        if (iconOnly) {
            button.setPadding(0, 0, 0, 0);
        } else if (big) {
            int padH = host.dp(Math.round(
                    ButtonLayoutStandard.BIG_PAD_H_DP
                            * widthPct / 100f));
            int padV = host.dp(Math.round(ButtonStyle.scaledDp(
                    ButtonLayoutStandard.BIG_PAD_V_DP, sizePct)
                    * Appearance.buttonHeightPercent / 100f));
            button.setPadding(padH, padV, padH, padV);
        } else {
            int padH = host.dp(Math.round(
                    ButtonLayoutStandard.CHIP_PAD_H_DP
                            * widthPct / 100f));
            int padV = host.dp(Math.round(ButtonStyle.scaledDp(
                    ButtonLayoutStandard.CHIP_PAD_V_DP, sizePct)
                    * Appearance.buttonHeightPercent / 100f));
            button.setPadding(padH, padV, padH, padV);
        }
    }

    static Button bigButton(MainActivity host, String str, boolean z) {
        VcButton button = new VcButton(host);
        button.big = true;
        boolean iconOnly = iconOnly(str);
        button.iconOnlyBtn = iconOnly;
        button.selectedBtn = z;
        button.iconBaseDp = Design.iconBaseDp(true, iconOnly, z);
        // ícone adaptativo à superfície real do botão (selecionado =
        // destaque, que pode ser claro: glifo branco sumiria nele);
        // só ícone não tem superfície: adapta ao fundo da tela
        // tile de vidro: icone adapta ao fundo real da UI
        applyAppIcon(host, button, str,
                Design.iconBaseDp(true, iconOnly, z), 0);
        button.setTextSize(16.0f * Appearance.fontScaleFactor(false));
        button.setTypeface(Appearance.typeface(z));
        button.setAllCaps(false);
        button.setTextColor(looseInk(host, z));
        button.setBackground(buttonBg(str, 18, z, false));
        button.setElevation(0); // sombra suave vem do botão de vidro
        button.setStateListAnimator(null);
        button.setMinHeight(host.dp(ButtonStyle.scaledDp(Math.max(
                ButtonLayoutStandard.BIG_MIN_HEIGHT_DP,
                Design.iconDp(true, iconOnly, z,
                        Appearance.tabIconPercent)
                        + ButtonLayoutStandard.BIG_PAD_V_DP * 2
                        + Design.SPACE_XS),
                Appearance.buttonSizePercent)));
        standardButtonText(host, button, true, iconOnly);
        return button;
    }

    static CharSequence iconText(MainActivity host, String label, int iconDp) {
        return iconText(host, label, iconDp, 0);
    }

    static CharSequence iconText(MainActivity host, String label, int iconDp, int bg) {
        return iconTextRaw(host, label,
                ButtonStyle.iconDp(Design.tabIconDp(iconDp,
                        Appearance.tabIconPercent),
                        Appearance.buttonIconPercent), bg);
    }

    static CharSequence iconTextRaw(MainActivity host, String label,
                                    int iconDp, int bg) {
        String clean = AppIcons.clean(label);
        android.graphics.drawable.Drawable icon =
                AppIcons.forLabel(label, host.dp(iconDp), bg);
        if (icon == null) return clean;
        android.text.SpannableString ss =
                new android.text.SpannableString("\uFFFC" + clean);
        ss.setSpan(new IconSpan(icon, clean.isEmpty() ? 0 : host.dp(Design.ICON_TEXT_GAP_DP)),
                0, 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return ss;
    }

    static void applyAppIcon(MainActivity host, Button button, String label, int iconDp) {
        applyAppIcon(host, button, label, iconDp, 0);
    }

    /** bg = fundo real da superfície do botão (0 = fundo da tela):
     *  a cor do glifo se adapta a ele para nunca sumir. O tamanho
     *  recebido é a base das ABAS: a escala das abas/menus é
     *  aplicada aqui, na fábrica comum. Rodapé usa a variante
     *  crua com a escala própria dele, sem misturar os ajustes. */
    static void applyAppIcon(MainActivity host, Button button, String label,
                             int iconDp, int bg) {
        if (bg == 0 && ButtonStyle.directIcon(
                Appearance.buttonStyle)) {
            bg = ButtonStyle.surfaceColor(
                    Appearance.buttonStyle, Ui.SURFACE_ALT);
        }
        applyAppIconRaw(host, button, label,
                ButtonStyle.iconDp(Design.tabIconDp(iconDp,
                        Appearance.tabIconPercent),
                        Appearance.buttonIconPercent), bg);
        // tag guarda a BASE: refresh de fundo reaplica a escala
        // uma vez só, sem crescer a cada troca de superfície
        button.setTag(R.id.vc_icon_dp, iconDp);
        button.setTag(R.id.vc_icon_raw, Boolean.FALSE);
        button.setTag(R.id.vc_icon_above, Boolean.FALSE);
        if (button instanceof VcButton) {
            ((VcButton) button).iconBaseDp = iconDp;
        }
    }

    static void applyAppIconRaw(MainActivity host, Button button,
                                String label, int iconDp, int bg) {
        button.setCompoundDrawables(null, null, null, null);
        button.setGravity(android.view.Gravity.CENTER);
        button.setTag(R.id.vc_icon_label, label);
        button.setTag(R.id.vc_icon_dp, iconDp);
        button.setTag(R.id.vc_icon_raw, Boolean.TRUE);
        button.setTag(R.id.vc_icon_above, Boolean.FALSE);
        // tamanho cru já vem na escala própria (rodapé,
        // últimos acessos): o espaçamento não pode reaplicar
        // a escala das abas e misturar os ajustes
        if (button instanceof VcButton) {
            ((VcButton) button).iconBaseDp = 0;
        }
        button.setText(iconTextRaw(host, label, iconDp, bg));
        // Acessibilidade: leitor de tela anuncia a ação, não o emoji.
        // Botão com texto usa o texto limpo; só ícone ganha o nome da ação.
        if (host.accessibilityOn()) {
            String clean = AppIcons.clean(label);
            button.setContentDescription(clean.isEmpty()
                    ? iconActionName(label) : clean);
        } else {
            button.setContentDescription(null);
        }
    }

    /** So o icone desenhado no botao, sem o nome ao lado:
     *  celula estreita com icone+nome
     *  estourava a largura e o desenho nascia cortado em
     *  fatia. O rotulo mora fora do botao, embaixo dele. */
    static void applyAppIconOnlyRaw(MainActivity host,
            Button button, String label, int iconDp, int bg) {
        button.setCompoundDrawables(null, null, null, null);
        button.setGravity(android.view.Gravity.CENTER);
        button.setPadding(0, 0, 0, 0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setTag(R.id.vc_icon_label, label);
        button.setTag(R.id.vc_icon_dp, iconDp);
        button.setTag(R.id.vc_icon_raw, Boolean.TRUE);
        button.setTag(R.id.vc_icon_above, Boolean.FALSE);
        if (button instanceof VcButton) {
            ((VcButton) button).iconBaseDp = 0;
            ((VcButton) button).iconOnlyBtn = true;
        }
        android.graphics.drawable.Drawable icon =
                AppIcons.forLabel(label, host.dp(iconDp), bg);
        if (icon == null) {
            button.setText(AppIcons.clean(label));
            return;
        }
        android.text.SpannableString ss =
                new android.text.SpannableString("\uFFFC");
        ss.setSpan(new IconSpan(icon, 0), 0, 1,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        button.setText(ss);
    }

    /** Ícone centrado ACIMA do nome, igual em todo card da
     *  grade de abas: o span inline ao lado do texto quebrava
     *  ("Loja de / temas") e desalinhava ícone/nome entre
     *  cards conforme o tamanho do nome. */
    static void applyAppIconAboveLabel(MainActivity host,
            Button button, String label, int iconDp) {
        applyAppIconAboveLabel(host, button, label, iconDp, 0);
    }

    static void applyAppIconAboveLabel(MainActivity host,
            Button button, String label, int iconDp, int bg) {
        button.setCompoundDrawables(null, null, null, null);
        button.setGravity(android.view.Gravity.CENTER);
        button.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        button.setTag(R.id.vc_icon_label, label);
        button.setTag(R.id.vc_icon_dp, iconDp);
        button.setTag(R.id.vc_icon_raw, Boolean.FALSE);
        button.setTag(R.id.vc_icon_above, Boolean.TRUE);
        if (button instanceof VcButton) {
            ((VcButton) button).iconBaseDp = iconDp;
        }
        if (bg == 0 && ButtonStyle.directIcon(
                Appearance.buttonStyle)) {
            bg = ButtonStyle.surfaceColor(
                    Appearance.buttonStyle, Ui.SURFACE_ALT);
        }
        String clean = AppIcons.clean(label);
        android.graphics.drawable.Drawable icon = AppIcons.forLabel(
                label, host.dp(ButtonStyle.iconDp(
                        Design.tabIconDp(iconDp,
                                Appearance.tabIconPercent),
                        Appearance.buttonIconPercent)), bg);
        if (icon == null) {
            button.setText(clean);
            return;
        }
        android.text.SpannableString ss =
                new android.text.SpannableString("\uFFFC\n" + clean);
        ss.setSpan(new IconSpan(icon, 0), 0, 1,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        button.setText(ss);
        if (host.accessibilityOn()) {
            button.setContentDescription(clean);
        }
    }

    /** Reaplica o ícone adaptando a cor a uma nova superfície
     *  (ex.: item de menu translúcido sobre o desfoque). */
    static void refreshIconBg(MainActivity host, Button button, int bg) {
        Object label = button.getTag(R.id.vc_icon_label);
        Object dp = button.getTag(R.id.vc_icon_dp);
        Object raw = button.getTag(R.id.vc_icon_raw);
        if (label instanceof String && dp instanceof Integer) {
            if (Boolean.TRUE.equals(
                    button.getTag(R.id.vc_icon_above))) {
                applyAppIconAboveLabel(host, button,
                        (String) label, (Integer) dp, bg);
            } else if (Boolean.TRUE.equals(raw)) {
                applyAppIconRaw(host, button, (String) label,
                        (Integer) dp, bg);
            } else {
                applyAppIcon(host, button, (String) label,
                        (Integer) dp, bg);
            }
            // célula da janela padrão: teto do ícone vale
            // também no refresh, quadrado não estica (na
            // paisagem o teto e o da celula menor)
            if (button instanceof VcButton
                    && ((VcButton) button).iconCapDp > 0) {
                capButtonIcon(host, button,
                        ((VcButton) button).iconCapDp);
            } else if ((Integer) dp == Design.FUNCTION_ICON_DP
                    && Boolean.TRUE.equals(
                            button.getTag(R.id.vc_icon_above))) {
                capButtonIcon(host, button,
                        Design.FUNCTION_ICON_MAX_DP);
            }
        }
    }

    /** Limita o icone ja aplicado ao espaco real da celula:
     *  em celula de largura/altura fixa (popup estreito, grade
     *  de meia tela, cabecalho) o desenho nao vaza por cima
     *  do vizinho nem do rotulo, em qualquer escala do slider. */
    static void capButtonIcon(MainActivity host, Button button,
                              int maxDp) {
        Object label = button.getTag(R.id.vc_icon_label);
        Object dp = button.getTag(R.id.vc_icon_dp);
        Object raw = button.getTag(R.id.vc_icon_raw);
        if (!(label instanceof String) || !(dp instanceof Integer)) {
            return;
        }
        int shown = Boolean.TRUE.equals(raw) ? (Integer) dp
                : ButtonStyle.iconDp(Design.tabIconDp(
                        (Integer) dp, Appearance.tabIconPercent),
                        Appearance.buttonIconPercent);
        if (shown <= maxDp) return;
        applyAppIconRaw(host, button, (String) label,
                Math.max(1, maxDp), 0);
    }

    /** Nome falado de botões que só têm ícone. */
    static String iconActionName(String label) {
        if (label == null) return "Botão";
        String l = label.trim();
        if (l.contains("🔃")) return "Rodar prancheta para paisagem";
        if (l.contains("☰")) return "Abrir submenu da aba";
        if (l.contains("👁")) return "Tela cheia";
        if (l.contains("🎨")) return "Tema do app";
        if (l.contains("🚪")) return "Sair do app";
        if (l.contains("✕") || l.contains("×")) return "Fechar";
        if (l.contains("＋") || l.equals("+")) return "Abrir opções";
        if (l.contains("⋮") || l.contains("⋯")) return "Mais opções";
        if (l.contains("⌖")) return "Enquadrar";
        if (l.contains("⬇")) return "Baixar imagens";
        if (l.contains("⬆")) return "Enviar";
        if (l.contains("⟳") || l.contains("↻")) return "Recarregar";
        if (l.contains("←") || l.contains("‹")) return "Voltar";
        if (l.contains("→") || l.contains("›")) return "Avançar";
        if (l.contains("⏸")) return "Pausar";
        if (l.contains("▶")) return "Tocar";
        if (l.contains("⏮")) return "Anterior";
        if (l.contains("⏭")) return "Próxima";
        if (l.contains("★") || l.contains("☆")) return "Favoritar";
        if (l.contains("✓") || l.contains("✔")) return "Confirmar";
        if (l.contains("🔍") || l.contains("⌕")) return "Buscar";
        if (l.contains("🗑")) return "Excluir";
        if (l.contains("✎") || l.contains("✏")) return "Editar";
        if (l.contains("▦")) return "Grade";
        if (l.contains("🚫")) return "Parar";
        if (l.contains("▾")) return "Recolher";
        if (l.contains("▴")) return "Expandir";
        return "Botão";
    }

    /** Botao de 3 listras: uma fabrica so p/ aba
     *  (GlassNavBar), imagem e leitor — mesmo tile,
     *  padding zero e icone contido no tile (antes cada
     *  tela montava o seu: 64/60/52dp com icone de 58dp
     *  vazando do tile menor e estilo fora de sincronia
     *  com a loja). Tamanho/posicao seguem de cada tela. */
    static Button stripesButton(MainActivity host, int tileDp,
                                String description) {
        Button b = bigButton(host, "☰", false);
        b.setTextSize(26.0f);
        b.setPadding(0, 0, 0, 0);
        b.setBackground(buttonBg(null,
                Design.TILE_RADIUS_DP + 4, false, false));
        capButtonIcon(host, b, Design.stripesIconCapDp(tileDp));
        b.setElevation(host.dp(Design.STRIPES_ELEVATION_DP));
        b.setContentDescription(description);
        return b;
    }

    static Button chip(MainActivity host, String str, boolean z) {
        VcButton button = new VcButton(host);
        button.big = false;
        boolean iconOnly = iconOnly(str);
        button.iconOnlyBtn = iconOnly;
        button.selectedBtn = z;
        button.iconBaseDp = Design.iconBaseDp(false, iconOnly, z);
        applyAppIcon(host, button, str,
                Design.iconBaseDp(false, iconOnly, z), 0);
        button.setTextSize(Design.TYPE_SECONDARY * Appearance.fontScaleFactor(false));
        button.setTypeface(Appearance.typeface(z));
        button.setAllCaps(false);
        button.setTextColor(looseInk(host, z));
        button.setBackground(buttonBg(str, 20, z, false));
        button.setElevation(0);
        button.setStateListAnimator(null);
        button.setMinHeight(host.touchDp(ButtonStyle.scaledDp(Math.max(
                ButtonLayoutStandard.CHIP_MIN_HEIGHT_DP,
                Design.iconDp(false, iconOnly, z,
                        Appearance.tabIconPercent)
                        + ButtonLayoutStandard.CHIP_PAD_V_DP * 2
                        + Design.SPACE_XS),
                Appearance.buttonSizePercent)));
        standardButtonText(host, button, false, iconOnly);
        return button;
    }

    static View chipsRow(MainActivity host, String[] strArr, int i, final Consumer<Integer> consumer) {
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(0);
        linearLayout.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(Design.SPACE_S), host.dp(Design.PAGE_PAD_DP), host.dp(Design.SPACE_S));
        int i2 = 0;
        while (i2 < strArr.length) {
            Button chip = chip(host, strArr[i2], i2 == i);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, host.touchDp(Math.max(ButtonLayoutStandard.CHIP_MIN_HEIGHT_DP, Design.iconDp(false, false, true, Appearance.tabIconPercent) + ButtonLayoutStandard.CHIP_PAD_V_DP * 2 + Design.SPACE_XS)));
            layoutParams.rightMargin = host.dp(Design.ROW_GAP_DP);
            chip.setLayoutParams(layoutParams);
            final int fi2 = i2;
            chip.setOnClickListener(new View.OnClickListener() {
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    consumer.accept(Integer.valueOf(fi2));
                }
            });
            linearLayout.addView(chip);
            i2++;
        }
        HorizontalScrollView horizontalScrollView = new ElasticHorizontalScrollView(host);
        horizontalScrollView.setHorizontalScrollBarEnabled(false);
        horizontalScrollView.addView(linearLayout);
        return horizontalScrollView;
    }

    static TextView emptyMessage(MainActivity host, String str) {
        TextView text = text(host, str, 15.0f, Ui.TEXT_DIM, false);
        text.setGravity(17);
        text.setPadding(host.dp(Design.SPACE_XXXL), host.dp(Design.SPACE_XXXL), host.dp(Design.SPACE_XXXL), host.dp(Design.SPACE_XXXL));
        return text;
    }

    static boolean themePhotoOn(MainActivity host) {
        return host.themePhotoActive && !host.themePhotoLoadFailed;
    }

    static Drawable screenBg(MainActivity host) {
        // imagem de fundo (galeria/IA/foto) aparece por baixo
        // com véu da base ativa: na UI Imagem o véu/vidro é
        // tingido pela escala derivada dela (ambientado)
        if (themePhotoOn(host)) {
            return new GlassDrawable(GlassDrawable.SCREEN, 0, Ui.BG,
                    host.themePhotoBlur <= 0 ? 120 : 96, false);
        }
        // fundo da UI ativa: base monocromática + glow contido
        return new GlassDrawable(GlassDrawable.SCREEN, 0, Ui.BG,
                255, false);
    }

    /** Fundo do botão de ação: tile/cartão de vidro fosco
     *  translúcido sem listra de borda, sombra difusa e glow
     *  do gradiente; selecionado tingido pelo acento. */
    static Drawable actionButtonBg(MainActivity host, int fill,
                                   int baseRadiusDp,
                                   boolean selected) {
        // botão de ação sobre tile/cartão de vidro elegante;
        // selecionado ganha tinta do acento + glow mais vivo
        int radius = Math.max(Design.TILE_RADIUS_DP,
                Appearance.radiusFor(baseRadiusDp));
        if (ButtonStyle.directIcon(Appearance.buttonStyle)) {
            return buttonBg(null, radius, selected, false);
        }
        return baseRadiusDp >= 24
                ? glassCardBg(radius, selected)
                : iconTileBg(radius, selected);
    }

    static Drawable roundedBg(MainActivity host, int i, int i2) {
        // forma dos botões/cartões conforme a loja de temas
        // (padrão = cantos contínuos generosos estilo iOS recente)
        int radius = Appearance.radiusFor(i2);
        // superfícies do tema ganham gradiente monocromático; amostras de
        // cor/prioridade (outras cores) continuam chapadas para não
        // distorcer o tom mostrado
        if (i == Ui.BG || i == Ui.SURFACE || i == Ui.SURFACE_ALT
                || i == Ui.SEARCH_BG || i == Ui.ACCENT || i == Ui.SELECT) {
            // superfícies translúcidas sobre a foto do tema (vidro iOS);
            // destaque continua opaco para o botão principal não sumir
            if (i == Ui.ACCENT || i == Ui.SELECT) {
                return new GlassDrawable(GlassDrawable.CARD,
                        host.dp(radius), i, 255, true);
            }
            // superfície do tema = vidro fosco translúcido
            return new GlassDrawable(GlassDrawable.CARD,
                    host.dp(radius), i,
                    themePhotoOn(host) ? 205 : 232, false);
        }
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(host.dp(radius));
        return gradientDrawable;
    }

    /** Alturas do cabeçalho comum: zona do título/avatar/ícones e
     *  zona de esmaecimento abaixo dela, onde o conteúdo rolável
     *  passa por baixo do gradiente e some de verdade. */
    static final int HEADER_CONTENT_DP = 60;
    static final int HEADER_FADE_DP = 72;

    /** Nome de cada aba por indice: fonte unica do
     *  cabecalho (compacto e Perfil) e do titulo do
     *  submenu; menu de abas mantem rotulo com icone. */
    private static final String[] TAB_NAMES = {
            "Imagens", "Pastas", "Prancheta", "Livros",
            "Aulas", "Cores", "Perfil", "Inspiração",
            "Ajuda", "Histórico de links", "Backup",
            "Loja de temas"};

    static String tabName(int tab) {
        return (tab >= 0 && tab < TAB_NAMES.length)
                ? TAB_NAMES[tab] : "VICTOR CRIA";
    }

    static LinearLayout screenLayout(MainActivity host) {
        // cabeçalho sobreposto ao conteúdo (HeaderScreenLayout):
        // sem isso o gradiente era simulação sobre o fundo e a
        // rolagem mostrava o corte duro sob a borda do cabeçalho
        HeaderScreenLayout linearLayout = new HeaderScreenLayout(host,
                host.dp(HEADER_CONTENT_DP), host.dp(HEADER_FADE_DP));
        linearLayout.setBackground(screenBg(host));
        return linearLayout;
    }

    static LinearLayout searchRow(MainActivity host, String str, final Runnable runnable, final Consumer<String> consumer) {
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(Design.SPACE_M), host.dp(Design.PAGE_PAD_DP), host.dp(Design.SPACE_S));
        EditText editText = new EditText(host);
        editText.setTag("vc-search");
        editText.setHint(str);
        editText.setCompoundDrawables(AppIcons.forGlyph(AppIcons.SEARCH, host.dp(IconFitPolicy.fitDp(Design.tabIconDp(30, Appearance.tabIconPercent), 52, 52, 8)), Ui.SEARCH_BG), null, null, null);
        editText.setCompoundDrawablePadding(host.dp(Design.ICON_TEXT_GAP_DP));
        editText.setHintTextColor(Ui.TEXT_DIM);
        editText.setTextColor(Ui.TEXT);
        editText.setTextSize(16.0f);
        editText.setSingleLine(true);
        editText.setBackground(new GlassDrawable(GlassDrawable.TILE, host.dp(999), Ui.SURFACE_ALT, 225, false));
        editText.setPadding(host.dp(Design.CARD_PAD_H_DP + 18), host.dp(Design.SPACE_M + 10), host.dp(Design.CARD_PAD_H_DP + 18), host.dp(Design.SPACE_M + 10));
        if (!host.query.isEmpty()) {
            editText.setText(host.query);
        }
        editText.addTextChangedListener(new TextWatcher() { // from class: com.victor.victorcria.MainActivity.5
            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
                host.query = editable.toString();
                consumer.accept(host.query);
            }

            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }
        });
        linearLayout.addView(editText, new LinearLayout.LayoutParams(0, host.dp(52), 1.0f));
        if (host.focusSearchPending) {
            // aberta pela acao do submenu: foco + teclado ja
            editText.post(host::focusPendingSearchField);
        }
        // sem botão + ao lado: adicionar/nova mora no submenu ☰,
        // a busca aberta é só o campo (modo ativo)
        return linearLayout;
    }

    static TextView text(MainActivity host, String str, float f, int i, boolean z) {
        TextView textView = new TextView(host);
        if (f >= 14.5f && AppIcons.hasLeadingIcon(str)) {
            textView.setText(iconText(host, str, Math.round(f * 1.55f),
                    AppIcons.effectiveBg()));
        } else {
            textView.setText(str);
        }
        float size = Design.typeSize(f);
        textView.setTextSize(size * host.uiScale()
                * Appearance.fontScaleFactor(z));
        textView.setLetterSpacing(Design.letterSpacing(size));
        textView.setLineSpacing(0f, Design.LINE_SPACING);
        // tinta adaptativa da UI ativa
        if (i == Ui.TEXT) textView.setTextColor(Ui.TEXT);
        else if (i == Ui.TEXT_DIM) textView.setTextColor(Ui.TEXT_DIM);
        else textView.setTextColor(i);
        textView.setTypeface(Appearance.typeface(z));
        return textView;
    }

    static Button floatingMenuToggle(MainActivity host, String key) {
        boolean open = host.openMenus.contains(key);
        Button b = bigButton(host, open ? "✕" : "＋", true);
        if (key.equals("livro")) refreshIconBg(host, b, 0xFFFFFFFF); // página branca: glifo escuro, sem caixa
        b.setTextSize(20.0f);
        final float[] down = new float[4];
        final boolean[] moved = {false};
        b.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    down[0] = e.getRawX(); down[1] = e.getRawY();
                    down[2] = v.getX(); down[3] = v.getY();
                    moved[0] = false;
                    v.animate().cancel();
                    v.animate().scaleX(0.92f).scaleY(0.92f).alpha(0.92f)
                            .setDuration(Motion.duration(Motion.PRESS_BASE_MS)).setInterpolator(MotionCurves.STANDARD).start();
                    return true;
                case android.view.MotionEvent.ACTION_MOVE:
                    float dx = e.getRawX() - down[0], dy = e.getRawY() - down[1];
                    if (Math.hypot(dx, dy) > 14) moved[0] = true;
                    if (moved[0]) {
                        float maxX = v.getParent() instanceof View
                                ? Math.max(0, ((View) v.getParent())
                                        .getWidth() - v.getWidth())
                                : down[2] + dx;
                        float maxY = v.getParent() instanceof View
                                ? Math.max(0, ((View) v.getParent())
                                        .getHeight() - v.getHeight())
                                : down[3] + dy;
                        v.setX(Math.max(0, Math.min(maxX, down[2] + dx)));
                        v.setY(Math.max(0, Math.min(maxY, down[3] + dy)));
                    }
                    return true;
                case android.view.MotionEvent.ACTION_CANCEL:
                    v.animate().cancel();
                    v.animate().scaleX(1.0f).scaleY(1.0f).alpha(1.0f)
                            .setDuration(Motion.duration(Motion.TOGGLE_CANCEL_BASE_MS)).setInterpolator(MotionCurves.OUT).start();
                    return true;
                case android.view.MotionEvent.ACTION_UP:
                    v.animate().cancel();
                    v.animate().scaleX(1.0f).scaleY(1.0f).alpha(1.0f)
                            .setDuration(Motion.duration(Motion.TOGGLE_RELEASE_BASE_MS)).setInterpolator(MotionCurves.OUT).start();
                    if (moved[0]) {
                        // Guarda onde o usuário deixou o botão, para ele não voltar ao canto ao abrir/fechar.
                        host.getSharedPreferences("victorcria_ui", android.content.Context.MODE_PRIVATE).edit()
                                .putFloat("toggle_" + key + "_x", Math.max(0, v.getX()))
                                .putFloat("toggle_" + key + "_y", Math.max(0, v.getY()))
                                .apply();
                    } else {
                        if (host.openMenus.contains(key)) host.openMenus.remove(key);
                        else host.openMenus.add(key);
                        applyAppIcon(host, (Button) v, host.openMenus.contains(key) ? "✕" : "＋", Design.ICON_ONLY_SELECTED_DP, key.equals("livro") ? 0xFFFFFFFF : 0);
                        if (key.equals("livro") && host.readerController.readerOpen) {
                            // host.render() retorna cedo com readerBuilt: alterna a
                            // visibilidade das barras sem reabrir a sessão do PDF
                            boolean showBars = host.openMenus.contains(key);
                            animateBarVisibility(host, host.readerController.readerTopBar, showBars);
                            animateBarVisibility(host, host.readerController.readerBottomBar, showBars);
                            animateBarVisibility(host, host.readerController.readerHint, showBars);
                        } else {
                            host.render();
                        }
                    }
                    return true;
            }
            return false;
        });
        return b;
    }

    static void addFloatingToggle(MainActivity host, FrameLayout parent, String key) {
        Button b = floatingMenuToggle(host, key);
        int cellDp = Design.iconDp(true, true, true,
                Appearance.tabIconPercent) + Design.SPACE_S;
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                host.dp(cellDp), host.dp(cellDp));
        android.content.SharedPreferences prefs = host.getSharedPreferences("victorcria_ui", android.content.Context.MODE_PRIVATE);
        if (prefs.contains("toggle_" + key + "_x")) {
            lp.gravity = android.view.Gravity.TOP | android.view.Gravity.START;
            int maxX = Math.max(0, host.getResources().getDisplayMetrics().widthPixels - host.dp(cellDp));
            int maxY = Math.max(0, host.getResources().getDisplayMetrics().heightPixels - host.dp(cellDp));
            lp.setMargins(Math.min(maxX, (int) prefs.getFloat("toggle_" + key + "_x", 0)),
                    Math.min(maxY, (int) prefs.getFloat("toggle_" + key + "_y", 0)), 0, 0);
        } else {
            lp.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.END;
            lp.setMargins(0, 0, host.dp(14), host.dp(24)); // sem rodape: tela total
        }
        parent.addView(b, lp);
    }

    // tinta do vidro fosco derivada da imagem de fundo vigente
    // (foto do tema/geração IA/galeria), cacheada pelo carimbo dela
    /** Base da UI ativa (Estilo A/Branco frio/Preto AMOLED/
     *  Imagem de fundo): véu da folha sobre o desfoque. */
    static int backgroundTint(MainActivity host) {
        return Ui.BG;
    }

    /** Engrenagem no topo direito (ref-13): configuracoes
     *  e funcoes da aba atual, junto das ja existentes. */
    static View gearButton(MainActivity host) {
        android.widget.ImageView gear =
                new android.widget.ImageView(host);
        gear.setImageDrawable(AppIcons.forLabel(
                "⚙ Configurações", host.dp(28)));
        gear.setContentDescription("Configurações da aba");
        gear.setPadding(host.dp(8), host.dp(8),
                host.dp(8), host.dp(8));
        gear.setClickable(true);
        gear.setFocusable(true);
        gear.setOnClickListener(v -> host.showTabSubmenu());
        gear.setLayoutParams(new LinearLayout.LayoutParams(
                host.dp(44), host.dp(44)));
        return gear;
    }

    static LinearLayout tabsHeader(MainActivity host) {
        if (host.appFullscreen) {
            // sem barra: o 🙈 flutua sobre o conteúdo (prancheta em 100% da tela)
            host.root.post(() -> {
                if (!host.appFullscreen) return; // desligou antes do post rodar
                // mesmo 👁️, na mesma posição, com 50% de opacidade no tela cheia
                for (int i = host.root.getChildCount() - 1; i >= 0; i--) {
                    Object tag = host.root.getChildAt(i).getTag();
                    if ("vc-eye".equals(tag) || "vc-menu".equals(tag) || "vc-home".equals(tag)) {
                        host.root.removeViewAt(i);
                    }
                }
                Button eyeOff = chip(host, "👁️", true);
                eyeOff.setTag("vc-eye");
                eyeOff.setAlpha(0.5f);
                int eyeCell = IconFitPolicy.cellDp(
                        Design.iconDp(false, true, true,
                                Appearance.tabIconPercent), 4, 54);
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(host.dp(eyeCell), host.dp(eyeCell),
                        android.view.Gravity.TOP | android.view.Gravity.END);
                lp.setMargins(0, host.dp(10), host.dp(12), 0);
                eyeOff.setLayoutParams(lp);
                eyeOff.setOnClickListener(v -> host.toggleAppFullscreen());
                host.root.addView(eyeOff);
                // ☰ mora no canto inferior direito (GlassNavBar),
                // também em tela cheia
                // casinha NAO flutua no topo das abas (feia e mal
                // colocada ali, pedido dele): ela mora no rodape
                // dos popups, no meio, ao lado da seta de voltar
            });
            LinearLayout empty = new LinearLayout(host);
            empty.setTag(HeaderScreenLayout.HEADER_TAG);
            empty.setLayoutParams(new LinearLayout.LayoutParams(-1, 0));
            return empty;
        }
        if (!MenuNavigation.showProfileHeader(host.tab,
                MainActivity.TAB_PROFILE)) {
            // título grande à esquerda; ☰ inferior direito
            // (GlassNavBar) em todas as abas
            LinearLayout compact = new LinearLayout(host);
            compact.setTag(HeaderScreenLayout.HEADER_COMPACT_TAG);
            compact.setOrientation(0);
            compact.setGravity(android.view.Gravity.CENTER_VERTICAL);
            compact.setPadding(host.dp(Design.PAGE_PAD_DP),
                    host.dp(Design.SPACE_M), host.dp(Design.PAGE_PAD_DP), 0);
            compact.setOnTouchListener((v, e) -> false);
            String tabTitle = host.trashOpen ? "Lixeira"
                    : host.currentTopic != null ? host.currentTopic.name
                    : tabName(host.tab);
            TextView bigTitle = text(host, tabTitle, 28.0f,
                    Ui.TEXT, true);
            bigTitle.setSingleLine(true);
            bigTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
            compact.addView(bigTitle,
                    new LinearLayout.LayoutParams(0, -2, 1.0f));
            compact.addView(gearButton(host));
            return compact;
        }
        // Perfil: foto + título grande da aba + VICTOR CRIA (☰ fica inferior direito)
        LinearLayout bar = new LinearLayout(host);
        bar.setTag(HeaderScreenLayout.HEADER_TAG);
        bar.setOrientation(0);
        bar.setGravity(android.view.Gravity.CENTER_VERTICAL);
        // zona do título (8 + 52) + zona de esmaecimento embaixo:
        // o cabeçalho é camada sobre o conteúdo (HeaderScreenLayout)
        // e o gradiente de alpha real faz o conteúdo sumir ao
        // passar sob a borda, sem corte seco nem sombra
        bar.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(Design.SPACE_S),
                host.dp(Design.PAGE_PAD_DP), host.dp(HEADER_FADE_DP));
        // sem fundo chapado: o vidro fosco (faixa desfocada +
        // veu neutro) e desenhado pelo
        // HeaderScreenLayout atras desta camada
        bar.setBackground(null);
        bar.setElevation(0f);
        // toque na zona do título não vaza para o conteúdo de baixo;
        // na zona do gradiente (sem botão) o toque cai para o
        // conteúdo e a rolagem pode começar dali
        bar.setOnTouchListener((v, e) -> e.getY() < host.dp(HEADER_CONTENT_DP));
        FrameLayout avatar = host.avatarView(42, 18.0f);
        avatar.setContentDescription(host.accessibilityOn() ? "Abrir perfil" : null);
        avatar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        avatar.setOnClickListener(v -> {
            host.clearSearchState();
            host.trashOpen = false;
            host.tab = MainActivity.TAB_PROFILE;
            host.currentTopic = null;
            host.render();
        });
        bar.addView(avatar);
        String title = tabName(host.tab);
        LinearLayout titleBox = new LinearLayout(host);
        titleBox.setOrientation(1);
        titleBox.setPadding(host.dp(Design.SPACE_M), 0, 0, 0);
        TextView titleView = text(host, title, Design.TYPE_HEADLINE, Ui.TEXT, true);
        titleView.setSingleLine(true);
        titleView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        titleBox.addView(titleView);
        TextView subView = text(host, "VICTOR CRIA", 11.0f, Ui.TEXT_DIM, true);
        subView.setSingleLine(true);
        subView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        titleBox.addView(subView);
        bar.addView(titleBox, new LinearLayout.LayoutParams(0, -2, 1.0f));
        titleView.setTextColor(Ui.TEXT);
        subView.setTextColor(Ui.TEXT_DIM);
        bar.addView(gearButton(host));
        // ☰ inferior direito (GlassNavBar), sem duplicar no topo
        return bar;
    }

    /** Célula padrão da janela de funções/opções (todo o
     *  app): quadradinho de cantos arredondados, ícone
     *  EXPANDIDO com o NOME ABAIXO dele, texto expandido
     *  encaixado, tile puro sem listra e sem sombreado
     *  por baixo. Uma fábrica só: ☰, escolha e diálogos. */
    static void styleFunctionCell(MainActivity host, Button item,
                                  String label, boolean selected) {
        android.util.DisplayMetrics dm =
                host.getResources().getDisplayMetrics();
        int screenWDp = Math.round(dm.widthPixels / dm.density);
        int screenHDp = Math.round(dm.heightPixels / dm.density);
        styleFunctionCell(host, item, label, selected,
                Design.functionCellDp(screenWDp, screenHDp));
    }

    static void styleFunctionCell(MainActivity host, Button item,
                                  String label, boolean selected,
                                  int cellDp) {
        item.setBackground(buttonCellBg(label, cellDp, selected));
        item.setElevation(0f);
        item.setStateListAnimator(null);
        item.setSelected(selected);
        item.setTypeface(Appearance.typeface(selected));
        item.setTextColor(buttonInk(selected));
        applyAppIconAboveLabel(host, item, label,
                Design.functionIconDp(cellDp));
        // teto acompanha o controle de ícone do botão e
        // o tamanho da célula, sem esticar o quadrado
        int cap = Design.functionIconCapDp(cellDp,
                ButtonStyle.iconDp(Design.FUNCTION_ICON_MAX_DP,
                        Appearance.buttonIconPercent));
        if (item instanceof VcButton) {
            ((VcButton) item).iconCapDp = cap;
        }
        capButtonIcon(host, item, cap);
        item.setGravity(android.view.Gravity.CENTER);
        item.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        item.setSingleLine(false);
        item.setMaxLines(3);
        item.setEllipsize(null);
        item.setLineSpacing(0f, 1.05f);
        item.setTextSize(Design.FUNCTION_TEXT_SP
                * Appearance.fontScaleFactor(false));
        item.setPadding(host.dp(8), host.dp(8),
                host.dp(8), host.dp(8));
        item.setMinWidth(0);
        item.setMinimumWidth(0);
        item.setMinHeight(0);
        item.setMinimumHeight(0);
    }

    /** Diálogos de opções na MESMA janela padrão: painel
     *  único de vidro CENTRADO flutuando com folga em
     *  volta, altura pelo conteúdo, sem vazado nas
     *  extremidades nem corte. */
    static void applySheetDialogWindow(MainActivity host,
                                        AlertDialog dialog) {
        try {
            if (dialog == null || dialog.getWindow() == null) return;
            android.util.DisplayMetrics dm =
                    host.getResources().getDisplayMetrics();
            int screenWDp = Math.round(dm.widthPixels / dm.density);
            int screenHDp = Math.round(dm.heightPixels / dm.density);
            Object tag = dialog.getWindow().getDecorView()
                    .getTag(R.id.vc_items_count);
            int count = tag instanceof Integer ? (Integer) tag : 4;
            Object resTag = dialog.getWindow().getDecorView()
                    .getTag(R.id.vc_items_reserved);
            int reserved = resTag instanceof Integer
                    ? (Integer) resTag : 64;
            dialog.getWindow().setGravity(
                    android.view.Gravity.CENTER);
            dialog.getWindow().setLayout(
                    host.dp(Design.windowWidthDp(screenWDp,
                            screenHDp)),
                    host.dp(Design.windowHeightDp(screenWDp,
                            screenHDp)));
            android.view.WindowManager.LayoutParams lp =
                    dialog.getWindow().getAttributes();
            lp.x = 0;
            lp.y = 0;
            dialog.getWindow().setAttributes(lp);
            dialog.getWindow().setBackgroundDrawable(sheetBg(host));
            // pura: sem sombra de elevação por baixo da caixa
            dialog.getWindow().getDecorView().setElevation(0f);
        } catch (Exception ignored) { }
    }

    static boolean isItemsGridDialog(AlertDialog dialog) {
        try {
            return dialog != null && dialog.getWindow() != null
                    && "vc-items-grid".equals(dialog.getWindow()
                            .getDecorView().getTag());
        } catch (Exception e) {
            return false;
        }
    }

    /** Grade 2x2 unica da janela de funcoes/opcoes:
     *  submenu, escolha e dialogo montam por aqui (antes
     *  submenu e dialogo tinham o laco duplicado, com
     *  celula/controles podendo divergir). Quadradinhos
     *  centrados, controles de tamanho/largura da loja
     *  sem estourar a caixa, resto rolando. */
    static void addFunctionGrid(MainActivity host,
            LinearLayout listBox,
            java.util.List<? extends View> buttons, int cellDp) {
        listBox.setGravity(android.view.Gravity.CENTER);
        listBox.setClipChildren(false);
        listBox.setClipToPadding(false);
        android.util.DisplayMetrics dm =
                host.getResources().getDisplayMetrics();
        int screenWDp = Math.round(dm.widthPixels / dm.density);
        int screenHDp = Math.round(dm.heightPixels / dm.density);
        int innerW = Design.windowWidthDp(screenWDp, screenHDp)
                - Design.WINDOW_PAD_DP * 2;
        for (int i = 0; i < buttons.size();
                i += Design.FUNCTION_GRID_COLUMNS) {
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(0);
            row.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
            row.setClipChildren(false);
            row.setClipToPadding(false);
            LinearLayout.LayoutParams rowLp =
                    new LinearLayout.LayoutParams(-2, -2);
            rowLp.bottomMargin = host.dp(Design.WINDOW_GAP_DP);
            row.setLayoutParams(rowLp);
            int inRow = Math.min(Design.FUNCTION_GRID_COLUMNS,
                    buttons.size() - i);
            for (int j = i; j < i + inRow; j++) {
                int cellW = ButtonStyle.cellWidthDp(cellDp,
                        Appearance.buttonSizePercent,
                        Appearance.buttonWidthPercent, innerW);
                int cellH = ButtonStyle.cellHeightDp(cellDp,
                        Appearance.buttonSizePercent,
                        Appearance.buttonWidthPercent,
                        Appearance.buttonHeightPercent);
                LinearLayout.LayoutParams cell =
                        new LinearLayout.LayoutParams(
                                host.dp(cellW), host.dp(cellH));
                if (j < i + inRow - 1) {
                    cell.rightMargin = host.dp(Design.WINDOW_GAP_DP);
                }
                buttons.get(j).setLayoutParams(cell);
                row.addView(buttons.get(j));
            }
            listBox.addView(row);
        }
    }

    /** Grade 2x2 rolável das opções: quadradinhos menores
     *  de cantos arredondados, nome abaixo do ícone
     *  expandido, duas fileiras visíveis e o resto
     *  rolando dentro da janela centrada. */
    private static View itemsGridView(MainActivity host,
            CharSequence[] items,
            DialogInterface.OnClickListener listener,
            AlertDialog[] holder, int reservedDp) {
        android.util.DisplayMetrics dm =
                host.getResources().getDisplayMetrics();
        int screenWDp = Math.round(dm.widthPixels / dm.density);
        int screenHDp = Math.round(dm.heightPixels / dm.density);
        int cell = Design.functionCellDp(screenWDp, screenHDp);
        android.widget.ScrollView scroll =
                new ElasticScrollView(host);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(true);
        LinearLayout listBox = new LinearLayout(host);
        listBox.setOrientation(1);
        // grade encaixada no centro da caixa, folga
        // dividida em cima/embaixo, nada espremido
        listBox.setGravity(android.view.Gravity.CENTER);
        listBox.setPadding(host.dp(Design.WINDOW_PAD_DP),
                host.dp(6), host.dp(Design.WINDOW_PAD_DP),
                host.dp(Design.WINDOW_PAD_DP));
        listBox.setClipChildren(false);
        listBox.setClipToPadding(false);
        scroll.setClipChildren(false);
        scroll.setClipToPadding(false);
        scroll.addView(listBox);
        java.util.List<Button> buttons =
                new java.util.ArrayList<>();
        for (int i = 0; i < items.length; i++) {
            final int which = i;
            String label = items[i] == null ? ""
                    : items[i].toString();
            Button item = bigButton(host, label, false);
            styleFunctionCell(host, item, label, false, cell);
            item.setOnClickListener(v -> {
                AlertDialog dialog = holder[0];
                if (listener != null) {
                    listener.onClick(dialog, which);
                }
                if (dialog != null && dialog.isShowing()) {
                    dialog.dismiss();
                }
            });
            buttons.add(item);
        }
        addFunctionGrid(host, listBox, buttons, cell);
        return scroll;
    }

    static AlertDialog.Builder themedDialog(MainActivity host) {
        // vidro da UI ativa; o tema do sistema acompanha
        // para título/mensagem/botões nascerem legíveis.
        // Diálogo de opções (setItems) vira folha deslizável
        // de baixo com grade 2x2 rolável, igual ao submenu.
        return new AlertDialog.Builder(host,
                    ColorUtil.luminance(popupCardColor()) > 0.5f
                            ? android.R.style.Theme_Material_Light_Dialog_Alert
                            : android.R.style.Theme_Material_Dialog_Alert) {
            private CharSequence[] pendingItems;
            private DialogInterface.OnClickListener pendingListener;
            private boolean hasTitle;
            private boolean hasMessage;
            private boolean hasButtons;

            @Override
            public AlertDialog.Builder setTitle(CharSequence title) {
                hasTitle = title != null;
                return super.setTitle(title == null ? null : AppIcons.clean(title.toString()));
            }

            @Override
            public AlertDialog.Builder setMessage(CharSequence message) {
                hasMessage = message != null;
                return super.setMessage(message);
            }

            @Override
            public AlertDialog.Builder setView(View view) {
                // vista explicita depois das opcoes vence
                pendingItems = null;
                pendingListener = null;
                return super.setView(view);
            }

            @Override
            public AlertDialog.Builder setItems(CharSequence[] items,
                    DialogInterface.OnClickListener listener) {
                CharSequence[] clean = new CharSequence[items.length];
                for (int i = 0; i < items.length; i++) {
                    clean[i] = items[i] == null ? null : AppIcons.clean(items[i].toString());
                }
                pendingItems = clean;
                pendingListener = listener;
                return this;
            }

            @Override
            public AlertDialog.Builder setPositiveButton(CharSequence text,
                    DialogInterface.OnClickListener listener) {
                hasButtons = true;
                return super.setPositiveButton(
                        text == null ? null : AppIcons.clean(text.toString()), listener);
            }

            @Override
            public AlertDialog.Builder setNegativeButton(CharSequence text,
                    DialogInterface.OnClickListener listener) {
                hasButtons = true;
                return super.setNegativeButton(
                        text == null ? null : AppIcons.clean(text.toString()), listener);
            }

            @Override
            public AlertDialog.Builder setNeutralButton(CharSequence text,
                    DialogInterface.OnClickListener listener) {
                hasButtons = true;
                return super.setNeutralButton(
                        text == null ? null : AppIcons.clean(text.toString()), listener);
            }

            @Override
            public AlertDialog show() {
                AlertDialog d = create();
                d.show();
                stylePopup(host, d);
                return d;
            }

            @Override
            public AlertDialog create() {
                final AlertDialog[] holder = new AlertDialog[1];
                boolean itemsGrid = pendingItems != null;
                if (itemsGrid) {
                    int reserved = (hasTitle ? 64 : 12)
                            + (hasMessage ? 56 : 0)
                            + (hasButtons ? 56 : 0);
                    super.setView(itemsGridView(host, pendingItems,
                            pendingListener, holder, reserved));
                }
                AlertDialog d = super.create();
                holder[0] = d;
                if (itemsGrid && d.getWindow() != null) {
                    d.getWindow().getDecorView()
                            .setTag("vc-items-grid");
                    d.getWindow().getDecorView().setTag(
                            R.id.vc_items_count,
                            pendingItems.length);
                    int reserved = (hasTitle ? 64 : 12)
                            + (hasMessage ? 56 : 0)
                            + (hasButtons ? 56 : 0);
                    d.getWindow().getDecorView().setTag(
                            R.id.vc_items_reserved, reserved);
                }
                prepareDialogWindow(host, d);
                // desfoque ja na criacao, antes da janela
                // aparecer: anexar so no OnShow deixava o
                // primeiro quadro com o fundo nitido atras
                attachDialogBackdrop(host, d);
                d.setOnShowListener(dlg -> {
                    // guarda idempotente (ex.: criado sem raiz
                    // pronta e mostrado depois)
                    attachDialogBackdrop(host, d);
                    trackMenuDialog(host, d);
                    stylePopup(host, d);
                });
                return d;
            }
        };
    }

    /** Cor base do cartão/folha de vidro: superfície da UI
     *  ativa um pouco clareada; borda clara fina e sombra
     *  suave desenham o limite do vidro. */
    static int lightenPopup(int base) {
        // regra pura unica no UiPalette (valores pinados
        // em teste); aqui so a delegacao
        return UiPalette.popupCardColor(base);
    }

    static int popupCardColor() {
        // vidro neutro do modo: superficie clara no claro,
        // quase preta no escuro, sem tinta da imagem/acento
        return lightenPopup(Ui.SURFACE);
    }

    static int popupCardColor(MainActivity host) {
        return popupCardColor();
    }

    /** Tinta principal legivel sobre o cartao do tema. */
    static int popupInk() {
        return Ui.TEXT;
    }

    /** Tinta secundaria legivel sobre o cartao do tema. */
    static int popupInkDim() {
        return Ui.TEXT_DIM;
    }

    /** Fundo meio desfocado atras do dialogo, feito pelo app:
     *  snapshot da tela em 1/8 + blur (mesmo caminho da gaveta do
     *  menu), com veu leve tingido pelo tema. FLAG_BLUR_BEHIND
     *  sozinho nao resolve: ele so desfoca atras da janela do
     *  dialogo (quase opaca), nao a tela ao redor, e o HyperOS
     *  pode desligar blur entre janelas. O overlay sai sozinho
     *  quando a janela do dialogo desanexa (fechar/cancelar/
     *  voltar), sem depender do OnDismissListener de cada tela. */
    /** Diálogo aberto com o menu embaixo é um nível acima dele
     *  na pilha: voltar/cancelar fecha só o diálogo e revela o
     *  menu; concluir navegando fecha a pilha (ver
     *  MainMenuViews.onMenuStayDialogClosed). */
    private static final java.util.WeakHashMap<AlertDialog, Boolean>
            MENU_DIALOG_TRACKED = new java.util.WeakHashMap<>();

    static void trackMenuDialog(MainActivity host, AlertDialog dialog) {
        if (host.menuFrames.isEmpty()) return;
        // dialogo reutilizado nao acumula listener nem conta
        // duas vezes na mesma exibicao
        synchronized (MENU_DIALOG_TRACKED) {
            if (MENU_DIALOG_TRACKED.containsKey(dialog)) return;
            MENU_DIALOG_TRACKED.put(dialog, Boolean.TRUE);
        }
        // dialogo novo cancela o fechamento STAY agendado do
        // anterior (corrida dos 180ms)
        host.menuStayGeneration++;
        host.menuStayDialogs++;
        dialog.getWindow().getDecorView()
                .addOnAttachStateChangeListener(
                        new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { }
            @Override public void onViewDetachedFromWindow(View v) {
                v.removeOnAttachStateChangeListener(this);
                synchronized (MENU_DIALOG_TRACKED) {
                    MENU_DIALOG_TRACKED.remove(dialog);
                }
                host.menuStayDialogs =
                        Math.max(0, host.menuStayDialogs - 1);
                host.onMenuStayDialogClosed();
            }
        });
    }

    // dialogos com desfoque ja anexado (create + OnShow nao
    // duplicam overlay nem recapturam)
    private static final java.util.WeakHashMap<AlertDialog, Boolean>
            DIALOG_BACKDROP_ATTACHED = new java.util.WeakHashMap<>();

    static void attachDialogBackdrop(MainActivity host, AlertDialog dialog) {
        // desfoque ja no primeiro quadro: captura barata
        // sincrona antes de mostrar, sem adiamento
        attachDialogBackdropNow(host, dialog);
    }

    private static void attachDialogBackdropNow(
            MainActivity host, AlertDialog dialog) {
        try {
            if (dialog.getWindow() == null) return;
            if (DIALOG_BACKDROP_ATTACHED.containsKey(dialog)) return;
            if (host.root == null || host.socialWebOpen) return;
            // fundo é o conteúdo, sem as camadas do menu por cima
            java.util.List<View> excluded = new java.util.ArrayList<>();
            for (MainMenuViews.MenuFrame f : host.menuFrames) {
                if (f.overlay != null) excluded.add(f.overlay);
            }
            android.graphics.Bitmap bmp =
                    BlurUtil.captureBlurredExcluding(host.root, Ui.BG,
                            excluded.toArray(new View[0]));
            if (bmp == null) return;
            // sem segundo blur: a captura ja desfoca
            android.widget.FrameLayout overlay =
                    new android.widget.FrameLayout(host);
            android.widget.ImageView blurBg = new android.widget.ImageView(host);
            blurBg.setImageBitmap(bmp);
            blurBg.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);
            overlay.addView(blurBg, new android.widget.FrameLayout.LayoutParams(-1, -1));
            View veil = new View(host);
            veil.setBackgroundColor(ColorUtil.withAlpha(
                    backgroundTint(host), 28));
            overlay.addView(veil, new android.widget.FrameLayout.LayoutParams(-1, -1));
            overlay.setClickable(false);
            DIALOG_BACKDROP_ATTACHED.put(dialog, Boolean.TRUE);
            host.root.addView(overlay,
                    new android.widget.FrameLayout.LayoutParams(-1, -1));
            // criado e nunca mostrado nao deixa desfoque preso:
            // some sozinho e o OnShow reanexa se mostrar depois
            overlay.postDelayed(() -> {
                if (!dialog.isShowing()
                        && overlay.getParent()
                                instanceof android.view.ViewGroup) {
                    DIALOG_BACKDROP_ATTACHED.remove(dialog);
                    ((android.view.ViewGroup) overlay.getParent())
                            .removeView(overlay);
                    try { bmp.recycle(); }
                    catch (Exception ignored) { }
                }
            }, 2000L);
            // alpha cheio ja no primeiro quadro: esmaecer o
            // desfoque deixava o fundo nitido atras do dialogo
            overlay.setAlpha(1.0f);
            dialog.getWindow().getDecorView()
                    .addOnAttachStateChangeListener(
                            new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View v) { }
                @Override public void onViewDetachedFromWindow(View v) {
                    DIALOG_BACKDROP_ATTACHED.remove(dialog);
                    overlay.animate().cancel();
                    if (!TransitionAnim.enabled(host)) {
                        if (overlay.getParent()
                                instanceof android.view.ViewGroup) {
                            ((android.view.ViewGroup) overlay
                                    .getParent()).removeView(overlay);
                        }
                        try { bmp.recycle(); }
                        catch (Exception ignored) { }
                        return;
                    }
                    overlay.animate().alpha(0.0f).setDuration(Motion.duration(Motion.TAB_SOFT_BASE_MS,
                            Motion.CAT_JANELAS))
                            .setInterpolator(MotionCurves.IN)
                            .withEndAction(() -> {
                                if (overlay.getParent()
                                        instanceof android.view.ViewGroup) {
                                    ((android.view.ViewGroup) overlay
                                            .getParent()).removeView(overlay);
                                }
                                try { bmp.recycle(); }
                                catch (Exception ignored) { }
                            }).start();
                }
            });
        } catch (Throwable ignored) { }
    }

    /** Fundo de cartão/diálogo: vidro fosco translúcido
     *  da UI ativa, borda clara fina, cantos generosos,
     *  sombra suave e glow do gradiente por baixo. */
    static Drawable popupBg(MainActivity host) {
        return new GlassDrawable(GlassDrawable.CARD,
                host.dp(Design.POPUP_RADIUS_DP), Ui.SURFACE, 238,
                false);
    }

    /** Caixa de menus das abas: forma quadrada de
     *  cantos arredondados, pura sem sombreados por
     *  baixo, painel único inteiro. */
    static Drawable sheetBg(MainActivity host) {
        // janela de funcoes (ref-18): painel de vidro fosco
        // flutuante, borda fina clara, cores derivadas do
        // tema (nunca a foto como fundo da janela, item 10)
        return new GlassDrawable(GlassDrawable.PURE_SHEET,
                host.dp(Design.SHEET_RADIUS_DP), Ui.SURFACE, 216,
                false);
    }

    /** Caixa de vidro (Perfil Nome/Foco/Gestual, busca):
     *  cartão fosco translúcido com borda clara fina. */
    static Drawable glassBoxBg(MainActivity host) {
        return new GlassDrawable(GlassDrawable.CARD,
                host.dp(Design.CARD_LARGE_DP), Ui.SURFACE, 232,
                false);
    }

    /** Superfície de vidro da UI ativa (fundo com glow
     *  topo/base e centro calmo; cartão translúcido com
     *  borda clara). Amostras de cor/paleta nao passam por
     *  aqui: a cor mostrada continua fiel. */
    static Drawable reflectiveSurfaceBg(MainActivity host,
            int base, float radiusPx, int alpha) {
        if (radiusPx <= 0 && base == Ui.BG) {
            return new GlassDrawable(GlassDrawable.SCREEN, 0,
                    base, alpha, false);
        }
        return new GlassDrawable(GlassDrawable.CARD, radiusPx,
                base, alpha, false);
    }

    /** Tinta adaptativa da UI ativa em toda folha/diálogo. */
    static void recolorForPopupCard(View v) {
        if (v == null) return;
        if (v instanceof TextView) {
            TextView tv = (TextView) v;
            boolean plainButton = v instanceof Button
                    && !(v instanceof VcButton
                            && ((VcButton) v).selectedBtn)
                    && (v.getBackground() == null
                        || v.getBackground() instanceof RippleDrawable);
            if (!(v instanceof Button) || plainButton) {
                tv.setTextColor(tv.getCurrentTextColor()
                        == Ui.TEXT_DIM ? Ui.TEXT_DIM : Ui.TEXT);
            }
            if (v instanceof EditText) {
                ((EditText) v).setHintTextColor(Ui.TEXT_DIM);
            }
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                recolorForPopupCard(g.getChildAt(i));
            }
        }
    }

    /** Aplica o cartao popup (fundo + tinta) num conteudo customizado
     *  (PopupWindow de notas/articulacao). */
    static void applyPopupCard(MainActivity host, View content) {
        if (content == null) return;
        content.setBackground(popupBg(host));
        content.setElevation(0f);
        recolorForPopupCard(content);
    }

    static void prepareDialogWindow(MainActivity host, AlertDialog dialog) {
        try {
            if (dialog.getWindow() != null) {
                // fundo vidro já antes do primeiro frame (sem flash)
                dialog.getWindow().setBackgroundDrawable(popupBg(host));
                if (isItemsGridDialog(dialog)) {
                    applySheetDialogWindow(host, dialog);
                }
                // entrada e saída na transição escolhida na loja
                // (animação de janela por transição, a 1x):
                // vale para botão, toque fora e voltar, sem cada
                // tela precisar lembrar. Sem animação = direto.
                dialog.getWindow().setWindowAnimations(
                        dialogAnimationStyle());
                // sem sombra: ela desenhava a linha de borda
                // que ele mandou remover de todo popup
                dialog.getWindow().setElevation(0f);
                // campo de texto em dialogo (prompt da lojinha IA,
                // colar link, nome do mascote): a janela encolhe com
                // o teclado em vez de o teclado nascer atras/nao
                // nascer e o campo parecer morto ao toque
                dialog.getWindow().setSoftInputMode(
                        android.view.WindowManager.LayoutParams
                                .SOFT_INPUT_ADJUST_RESIZE);
                // fundo meio desfocado atras do popup (fosco de verdade):
                // API 31+ usa o blur-behind da janela (RenderEffect do
                // sistema, sem custo de cache do app); abaixo disso, ou
                // se o aparelho desligar blur entre janelas, fica o
                // fallback translucido + dim, sem crash
                dialog.getWindow().addFlags(
                        android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                dialog.getWindow().setDimAmount(0.12f); // veu principal e o backdrop proprio
                if (android.os.Build.VERSION.SDK_INT >= 31) {
                    dialog.getWindow().addFlags(
                            android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                    // blurBehindRadius via reflexão: o android.jar do build
                    // manual não expõe o campo, mas ele existe no aparelho
                    try {
                        android.view.WindowManager.LayoutParams attrs =
                                dialog.getWindow().getAttributes();
                        attrs.getClass().getField("blurBehindRadius")
                                .setInt(attrs, host.dp(32));
                        dialog.getWindow().setAttributes(attrs);
                    } catch (Exception ignored2) { }
                }
            }
        } catch (Exception ignored) { }
    }

    /** Estilo de janela do diálogo p/ a transição escolhida
     *  na loja e a velocidade de janelas (geral x janelas,
     *  balde mais próximo entre 0,5x e 2x: XML de janela não
     *  escala em tempo de execução); sem animação = 0. */
    static int dialogAnimationStyle() {
        int bucket = Motion.dialogSpeedBucket(Motion.CAT_JANELAS);
        switch (Appearance.transition) {
            case 0:
                switch (bucket) {
                    case 50: return R.style.VcDialogTrans0_S50;
                    case 75: return R.style.VcDialogTrans0_S75;
                    case 150: return R.style.VcDialogTrans0_S150;
                    case 200: return R.style.VcDialogTrans0_S200;
                    default: return R.style.VcDialogTrans0;
                }
            case 1:
                switch (bucket) {
                    case 50: return R.style.VcDialogTrans1_S50;
                    case 75: return R.style.VcDialogTrans1_S75;
                    case 150: return R.style.VcDialogTrans1_S150;
                    case 200: return R.style.VcDialogTrans1_S200;
                    default: return R.style.VcDialogTrans1;
                }
            case 2:
                switch (bucket) {
                    case 50: return R.style.VcDialogTrans2_S50;
                    case 75: return R.style.VcDialogTrans2_S75;
                    case 150: return R.style.VcDialogTrans2_S150;
                    case 200: return R.style.VcDialogTrans2_S200;
                    default: return R.style.VcDialogTrans2;
                }
            case 3:
                switch (bucket) {
                    case 50: return R.style.VcDialogTrans3_S50;
                    case 75: return R.style.VcDialogTrans3_S75;
                    case 150: return R.style.VcDialogTrans3_S150;
                    case 200: return R.style.VcDialogTrans3_S200;
                    default: return R.style.VcDialogTrans3;
                }
            case 5:
                switch (bucket) {
                    case 50: return R.style.VcDialogTrans5_S50;
                    case 75: return R.style.VcDialogTrans5_S75;
                    case 150: return R.style.VcDialogTrans5_S150;
                    case 200: return R.style.VcDialogTrans5_S200;
                    default: return R.style.VcDialogTrans5;
                }
            case 6:
                switch (bucket) {
                    case 50: return R.style.VcDialogTrans6_S50;
                    case 75: return R.style.VcDialogTrans6_S75;
                    case 150: return R.style.VcDialogTrans6_S150;
                    case 200: return R.style.VcDialogTrans6_S200;
                    default: return R.style.VcDialogTrans6;
                }
            case 7:
                switch (bucket) {
                    case 50: return R.style.VcDialogTrans7_S50;
                    case 75: return R.style.VcDialogTrans7_S75;
                    case 150: return R.style.VcDialogTrans7_S150;
                    case 200: return R.style.VcDialogTrans7_S200;
                    default: return R.style.VcDialogTrans7;
                }
            case 8:
                switch (bucket) {
                    case 50: return R.style.VcDialogTrans8_S50;
                    case 75: return R.style.VcDialogTrans8_S75;
                    case 150: return R.style.VcDialogTrans8_S150;
                    case 200: return R.style.VcDialogTrans8_S200;
                    default: return R.style.VcDialogTrans8;
                }
            case 9:
                switch (bucket) {
                    case 50: return R.style.VcDialogTrans9_S50;
                    case 75: return R.style.VcDialogTrans9_S75;
                    case 150: return R.style.VcDialogTrans9_S150;
                    case 200: return R.style.VcDialogTrans9_S200;
                    default: return R.style.VcDialogTrans9;
                }
            case 10:
                switch (bucket) {
                    case 50: return R.style.VcDialogTrans10_S50;
                    case 75: return R.style.VcDialogTrans10_S75;
                    case 150: return R.style.VcDialogTrans10_S150;
                    case 200: return R.style.VcDialogTrans10_S200;
                    default: return R.style.VcDialogTrans10;
                }
            case 11:
                switch (bucket) {
                    case 50: return R.style.VcDialogTrans11_S50;
                    case 75: return R.style.VcDialogTrans11_S75;
                    case 150: return R.style.VcDialogTrans11_S150;
                    case 200: return R.style.VcDialogTrans11_S200;
                    default: return R.style.VcDialogTrans11;
                }
            case 12:
                switch (bucket) {
                    case 50: return R.style.VcDialogTrans12_S50;
                    case 75: return R.style.VcDialogTrans12_S75;
                    case 150: return R.style.VcDialogTrans12_S150;
                    case 200: return R.style.VcDialogTrans12_S200;
                    default: return R.style.VcDialogTrans12;
                }
            default: return 0; // sem animação
        }
    }
    static void stylePopup(MainActivity host, AlertDialog dialog) {
        try {
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(popupBg(host));
                if (isItemsGridDialog(dialog)) {
                    applySheetDialogWindow(host, dialog);
                }
                // conteudo customizado pensado p/ fundo do tema:
                // tinta legivel sobre o cartao do tema
                recolorForPopupCard(dialog.getWindow().getDecorView());
            }
            // itens de menu espacados, sem linha divisoria entre eles
            android.widget.ListView list = dialog.getListView();
            if (list != null) {
                list.setDivider(new ColorDrawable(0x00000000));
                list.setDividerHeight(0);
                list.setPadding(0, host.dp(6), 0, host.dp(6));
            }
            // botões do diálogo no mesmo padrão: altura mínima,
            // padding e texto que quebra em vez de cortar
            for (int which : new int[]{DialogInterface.BUTTON_POSITIVE,
                    DialogInterface.BUTTON_NEGATIVE, DialogInterface.BUTTON_NEUTRAL}) {
                Button b = dialog.getButton(which);
                if (b != null) {
                    b.setMinHeight(host.touchDp(ButtonLayoutStandard.CHIP_MIN_HEIGHT_DP));
                    boolean positive =
                            which == DialogInterface.BUTTON_POSITIVE;
                    b.setTextColor(ButtonStyle.directIcon(
                            Appearance.buttonStyle)
                            ? buttonInk(positive)
                            : positive ? Ui.ACCENT : popupInk());
                    b.setTypeface(Appearance.typeface(positive));
                    b.setElevation(0);
                    b.setStateListAnimator(null);
                    b.setBackground(actionButtonBg(host, 0, 20, positive));
                    standardButtonText(host, b, false, false);
                }
            }
        } catch (Exception ignored) { }
    }

    static Button smallIconButton(MainActivity host, String str, boolean z) {
        VcButton button = new VcButton(host);
        button.iconOnlyBtn = true;
        button.iconBaseDp = 44;
        applyAppIcon(host, button, str, 44, 0);
        button.setTextSize(16.0f);
        button.setTextColor(buttonInk(false));
        button.setBackground(buttonBg(str,
                Design.TILE_RADIUS_DP, false, false));
        button.setElevation(0);
        button.setPadding(0, 0, 0, 0);
        int smallCell = Design.tabIconDp(44,
                Appearance.tabIconPercent) + Design.SPACE_S;
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                host.touchDp(Math.max(48, smallCell)),
                host.touchDp(Math.max(52, smallCell)));
        layoutParams.leftMargin = host.dp(MainActivity.TAB_PROFILE);
        button.setLayoutParams(layoutParams);
        button.setEnabled(z);
        button.setAlpha(z ? 1.0f : 0.35f);
        return button;
    }

    static EditText profileInput(MainActivity host, String str, String str2) {
        return ProfileViews.input(host, str, str2);
    }
}
