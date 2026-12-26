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
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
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
        return looseButtonBg(Design.RADIUS_OVAL);
    }

    /** Fundo de botao de acao SEM caixa/cartao/contorno: so o
     *  icone solto e o nome resumido sobre o fundo/desfoque.
     *  A mascara invisivel so recorta o ripple do toque; em
     *  repouso nao ha forma nenhuma em volta do glifo/rotulo. */
    static Drawable looseButtonBg(int radiusDp) {
        GradientDrawable mask = new GradientDrawable();
        if (radiusDp >= Design.RADIUS_OVAL) {
            mask.setShape(GradientDrawable.OVAL);
        } else {
            mask.setCornerRadius(radiusDp);
        }
        mask.setColor(Color.WHITE);
        return new RippleDrawable(
                ColorStateList.valueOf(ColorUtil.withAlpha(Ui.TEXT, 36)),
                new ColorDrawable(Color.TRANSPARENT), mask);
    }

    /** Cor legivel derivada de uma cor de destaque/prioridade
     *  sobre o fundo real, sem precisar de caixa colorida atras:
     *  clareia/escurece o tom ate contrastar com o fundo. */
    static int readableOn(int bg, int color) {
        int out = color;
        for (int i = 0; i < 12
                && ColorUtil.contrastRatio(out, bg) < 4.5f; i++) {
            out = ColorUtil.toneOf(out,
                    ColorUtil.luminance(bg) > 0.55f ? -0.06f : 0.06f);
        }
        return ColorUtil.contrastRatio(out, bg) >= 3.0f ? out
                : ColorUtil.contrastText(bg);
    }

    /** Fundo real do ambiente onde o texto solto vive: com foto
     *  de tema, a cor media dela sob o veu da tela (nao so o BG
     *  do tema, que ignorava a imagem e deixava texto ilegivel
     *  sobre trecho claro/escuro); sem foto, fundo/estampa. */
    static int environmentBg(MainActivity host) {
        if (host != null && themePhotoOn(host)) {
            float veil = host.themePhotoBlur <= 0 ? 180f / 255f
                    : 150f / 255f;
            return ColorUtil.blend(backgroundTint(host), Ui.BG, veil);
        }
        return AppIcons.effectiveBg();
    }

    /** Texto adaptativo ao fundo/ambiente: principal e
     *  secundario sempre com contraste legivel sobre o fundo
     *  real (tema, estampa ou imagem escolhida). */
    static int adaptiveInk(MainActivity host, boolean dim) {
        int bg = environmentBg(host);
        return dim ? ColorUtil.dimText(bg)
                : ColorUtil.contrastText(bg);
    }

    /** Tinta do botao solto: comum legivel sobre o fundo real;
     *  selecionado na cor de destaque legivel + negrito. */
    static int looseInk(MainActivity host, boolean selected) {
        int bg = environmentBg(host);
        return selected ? readableOn(bg, Ui.ACCENT)
                : ColorUtil.contrastText(bg);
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
        if (iconOnly) {
            button.setPadding(0, 0, 0, 0);
        } else if (big) {
            button.setPadding(host.dp(ButtonLayoutStandard.BIG_PAD_H_DP),
                    host.dp(ButtonLayoutStandard.BIG_PAD_V_DP),
                    host.dp(ButtonLayoutStandard.BIG_PAD_H_DP),
                    host.dp(ButtonLayoutStandard.BIG_PAD_V_DP));
        } else {
            button.setPadding(host.dp(ButtonLayoutStandard.CHIP_PAD_H_DP),
                    host.dp(ButtonLayoutStandard.CHIP_PAD_V_DP),
                    host.dp(ButtonLayoutStandard.CHIP_PAD_H_DP),
                    host.dp(ButtonLayoutStandard.CHIP_PAD_V_DP));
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
        // sem caixa: icone adapta ao fundo real, nao a superficie
        applyAppIcon(host, button, str,
                Design.iconBaseDp(true, iconOnly, z), 0);
        button.setTextSize(16.0f * Appearance.fontScaleFactor(false));
        button.setTypeface(Appearance.typeface(z));
        button.setAllCaps(false);
        button.setTextColor(looseInk(host, z));
        button.setBackground(actionButtonBg(host, 0, 18, z));
        button.setElevation(0); // vidro fosco, sem contorno nenhum
        button.setStateListAnimator(null);
        button.setMinHeight(host.dp(Math.max(
                ButtonLayoutStandard.BIG_MIN_HEIGHT_DP,
                Design.iconDp(true, iconOnly, z,
                        Appearance.tabIconPercent)
                        + ButtonLayoutStandard.BIG_PAD_V_DP * 2
                        + Design.SPACE_XS)));
        standardButtonText(host, button, true, iconOnly);
        return button;
    }

    static CharSequence iconText(MainActivity host, String label, int iconDp) {
        return iconText(host, label, iconDp, 0);
    }

    static CharSequence iconText(MainActivity host, String label, int iconDp, int bg) {
        return iconTextRaw(host, label,
                Design.tabIconDp(iconDp, Appearance.tabIconPercent), bg);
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
        applyAppIconRaw(host, button, label,
                Design.tabIconDp(iconDp, Appearance.tabIconPercent), bg);
        // tag guarda a BASE: refresh de fundo reaplica a escala
        // uma vez só, sem crescer a cada troca de superfície
        button.setTag(R.id.vc_icon_dp, iconDp);
        button.setTag(R.id.vc_icon_raw, Boolean.FALSE);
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
     *  celula estreita (rodape VICTOR 001) com icone+nome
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

    /** Reaplica o ícone adaptando a cor a uma nova superfície
     *  (ex.: item de menu translúcido sobre o desfoque). */
    static void refreshIconBg(MainActivity host, Button button, int bg) {
        Object label = button.getTag(R.id.vc_icon_label);
        Object dp = button.getTag(R.id.vc_icon_dp);
        Object raw = button.getTag(R.id.vc_icon_raw);
        if (label instanceof String && dp instanceof Integer) {
            if (Boolean.TRUE.equals(raw)) {
                applyAppIconRaw(host, button, (String) label,
                        (Integer) dp, bg);
            } else {
                applyAppIcon(host, button, (String) label,
                        (Integer) dp, bg);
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
                : Design.tabIconDp((Integer) dp,
                        Appearance.tabIconPercent);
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
        button.setBackground(actionButtonBg(host, 0, 20, z));
        button.setElevation(0);
        button.setStateListAnimator(null);
        button.setMinHeight(host.touchDp(Math.max(
                ButtonLayoutStandard.CHIP_MIN_HEIGHT_DP,
                Design.iconDp(false, iconOnly, z,
                        Appearance.tabIconPercent)
                        + ButtonLayoutStandard.CHIP_PAD_V_DP * 2
                        + Design.SPACE_XS)));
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
        // com foto de tema, o fundo da tela vira um véu translúcido na
        // cor derivada da foto: a foto aparece atrás e o texto continua
        // legível (véu mais forte se a foto está nítida, mais leve se
        // está desfocada, porque o borrão já suaviza o contraste).
        // Alphas 180/150: com 168/118 o texto direto no fundo sumia
        // sobre trecho claro da foto (tema escuro) ou escuro (claro).
        if (themePhotoOn(host)) {
            return host.glassGradient(Ui.BG, 0, host.themePhotoBlur <= 0 ? 180 : 150);
        }
        // fundo procedural da loja (esferas/gradiente/geométrico/ondas/
        // brilho quente/editorial/grade modular),
        // desenhado das cores do tema; padrão continua o gradiente atual
        if (Appearance.backdrop != Appearance.BACKDROP_CURRENT) {
            return new ThemeBackdrop();
        }
        return host.monoGradient(Ui.BG, 0);
    }

    /** Fundo do botão de ação: SEM caixa, SEM cartão e SEM
     *  contorno — só ícone solto e nome resumido sobre o
     *  fundo/desfoque. O preenchimento antigo (superfície/
     *  destaque) nao desenha mais forma nenhuma; selecao se
     *  le por icone maior, negrito e tinta de destaque. */
    static Drawable actionButtonBg(MainActivity host, int fill,
                                   int baseRadiusDp,
                                   boolean selected) {
        return looseButtonBg(host.dp(Appearance.radiusFor(baseRadiusDp)));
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
            if (themePhotoOn(host) && i != Ui.ACCENT && i != Ui.SELECT) {
                return host.glassGradient(i, radius, 226);
            }
            return host.monoGradient(i, radius);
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
    static final int HEADER_FADE_DP = 22;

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
        editText.setHintTextColor(ColorUtil.dimText(Ui.SEARCH_BG));
        editText.setTextColor(ColorUtil.contrastText(Ui.SEARCH_BG));
        editText.setTextSize(16.0f);
        editText.setSingleLine(true);
        editText.setBackground(roundedBg(host, Ui.SEARCH_BG, Design.RADIUS_OVAL));
        editText.setPadding(host.dp(Design.CARD_PAD_H_DP), host.dp(Design.SPACE_M), host.dp(Design.CARD_PAD_H_DP), host.dp(Design.SPACE_M));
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
        // adaptatividade: texto principal/secundário contrasta com o
        // fundo efetivo (tema + estampa), não com um cinza fixo
        // texto adaptativo ao fundo/ambiente em todo o app:
        // principal/secundario contrastam com o fundo real
        // (imagem escolhida incluida), nunca cinza fixo
        if (i == Ui.TEXT) textView.setTextColor(adaptiveInk(host, false));
        else if (i == Ui.TEXT_DIM) textView.setTextColor(adaptiveInk(host, true));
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
                            .setDuration(Motion.duration(180L)).setInterpolator(MotionCurves.STANDARD).start();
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
                            .setDuration(Motion.duration(260L)).setInterpolator(MotionCurves.OUT).start();
                    return true;
                case android.view.MotionEvent.ACTION_UP:
                    v.animate().cancel();
                    v.animate().scaleX(1.0f).scaleY(1.0f).alpha(1.0f)
                            .setDuration(Motion.duration(300L)).setInterpolator(MotionCurves.OUT).start();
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
    private static int frostTintCache;
    private static long frostTintStamp = Long.MIN_VALUE;

    /** Cor do vidro fosco baseada na imagem de fundo: média da
     *  faixa superior da foto do tema puxada para a base do tema;
     *  sem foto, a cor efetiva do fundo/estampa. Vale para
     *  cabeçalho, menu inicial e cartões popup. */
    static int backgroundTint(MainActivity host) {
        long stamp = host.themePhotoStamp * 31L + host.themePhotoBlur;
        stamp = stamp * 31L + Ui.BG;
        stamp = stamp * 31L + (themePhotoOn(host) ? 1 : 0);
        stamp = stamp * 31L + Appearance.backdrop;
        if (stamp == frostTintStamp) return frostTintCache;
        int avg;
        if (themePhotoOn(host) && host.themePhotoBase != null) {
            avg = BlurUtil.averageColor(host.themePhotoBase, Ui.BG, 0.22f);
        } else if (themePhotoOn(host) && host.themePhotoDisplay != null) {
            avg = BlurUtil.averageColor(host.themePhotoDisplay, Ui.BG, 0.22f);
        } else {
            avg = AppIcons.effectiveBg();
        }
        frostTintCache = FrostedGlass.tintFor(avg,
                ColorUtil.blend(Ui.SURFACE, Ui.BG, 0.22f));
        frostTintStamp = stamp;
        return frostTintCache;
    }

    /** Gradiente de alpha real do cabeçalho sobreposto: opaco em
     *  toda a zona do título/avatar/ícones (conteúdo rolando por
     *  baixo não vaza atrás deles) e sumindo em curva suave até
     *  totalmente transparente na borda inferior — é nessa zona
     *  que o conteúdo esmaece de verdade ao passar sob o
     *  cabeçalho, sem linha de corte em nenhum tema/fundo. */
    static GradientDrawable headerFadeBg(MainActivity host) {
        // vidro fosco: o HeaderScreenLayout desenha a faixa de
        // tras capturada e desfocada; este gradiente e so o veu
        // tingido pela cor media da imagem de fundo, com
        // transparencia real sumindo em curva suave ate
        // totalmente transparente na borda inferior, sem linha
        // de corte em nenhum tema/fundo
        int base = backgroundTint(host);
        int stops = 25;
        int[] colors = new int[stops];
        float fadeStart = (float) HEADER_CONTENT_DP
                / (HEADER_CONTENT_DP + HEADER_FADE_DP);
        for (int i = 0; i < stops; i++) {
            float t = i / (float) (stops - 1);
            colors[i] = FrostedGlass.withAlpha(base,
                    FrostedGlass.headerAlpha(t, fadeStart,
                            FrostedGlass.HEADER_VEIL_ALPHA));
        }
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM, colors);
        gd.setCornerRadius(0f);
        return gd;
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
                // ☰ sempre presente, mesmo em tela cheia: submenu da
                // aba em pop-up de canto, com as abas do app dentro
                Button menuOff = chip(host, "☰", false);
                menuOff.setTag("vc-menu");
                menuOff.setAlpha(0.85f);
                menuOff.setTextSize(20.0f);
                int menuCellFs = IconFitPolicy.cellDp(
                        Design.iconDp(false, true, false,
                                Appearance.tabIconPercent), 4, 54);
                FrameLayout.LayoutParams menuLp =
                        new FrameLayout.LayoutParams(host.dp(menuCellFs), host.dp(menuCellFs),
                                android.view.Gravity.TOP
                                        | android.view.Gravity.END);
                menuLp.setMargins(0, host.dp(10),
                        host.dp(12 + eyeCell + 8), 0);
                menuOff.setLayoutParams(menuLp);
                menuOff.setOnClickListener(v -> host.showTabSubmenu());
                host.root.addView(menuOff);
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
            // Fora do Perfil, sem bloco foto/título/VICTOR CRIA:
            // só o ☰ no canto superior direito flutuando sobre o
            // conteúdo (voltar/rodar são das próprias telas). A
            // barra é transparente e não rouba toque fora do botão.
            LinearLayout compact = new LinearLayout(host);
            compact.setTag(HeaderScreenLayout.HEADER_COMPACT_TAG);
            compact.setOrientation(0);
            compact.setGravity(android.view.Gravity.CENTER_VERTICAL);
            compact.setPadding(host.dp(Design.PAGE_PAD_DP), host.dp(Design.SPACE_S), host.dp(Design.PAGE_PAD_DP), 0);
            compact.setOnTouchListener((v, e) -> false);
            View spacer = new View(host);
            compact.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1.0f));
            // sem casinha flutuando no topo da aba: so o ☰ no
            // canto; a casinha fica no rodape do popup, no meio
            int compactBg = backgroundTint(host);
            Button compactMenu = chip(host, "☰", false);
            capButtonIcon(host, compactMenu,
                    HEADER_CONTENT_DP - 16);
            refreshIconBg(host, compactMenu, compactBg);
            compactMenu.setTextSize(20.0f);
            int compactCell = IconFitPolicy.cellDp(
                    IconFitPolicy.fitDp(
                            Design.iconDp(false, true, false,
                                    Appearance.tabIconPercent),
                            HEADER_CONTENT_DP, HEADER_CONTENT_DP, 8),
                    4, 48);
            compactMenu.setLayoutParams(new LinearLayout.LayoutParams(
                    host.dp(compactCell), host.dp(compactCell)));
            compactMenu.setOnClickListener(v -> host.showTabSubmenu());
            compact.addView(compactMenu);
            return compact;
        }
        // Perfil: foto + título da aba + VICTOR CRIA + ☰ (canto superior direito)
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
        // veu tingido, headerFadeBg) e desenhado pelo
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
        String[] names = {"Imagens", "Pastas", "Prancheta", "Livros", "Aulas", "Cores", "Perfil", "Inspiração", "Ajuda", "Histórico de links", "Backup", "Loja de temas"};
        String title = (host.tab >= 0 && host.tab < names.length) ? names[host.tab] : "VICTOR CRIA";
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
        int headerBg = backgroundTint(host);
        titleView.setTextColor(ColorUtil.contrastText(headerBg));
        subView.setTextColor(ColorUtil.dimText(headerBg));
        // cabecalho limpo: avatar, titulo e ☰ (casinha so no
        // rodape dos popups, nao flutuando no topo da aba)
        // ☰ no canto superior direito: submenu da aba em pop-up de canto
        Button menu = chip(host, "☰", false);
        capButtonIcon(host, menu, HEADER_CONTENT_DP - 16);
        refreshIconBg(host, menu, headerBg);
        menu.setTextSize(20.0f);
        int menuCell = IconFitPolicy.cellDp(
                IconFitPolicy.fitDp(
                        Design.iconDp(false, true, false,
                                Appearance.tabIconPercent),
                        HEADER_CONTENT_DP, HEADER_CONTENT_DP, 8),
                4, 48);
        LinearLayout.LayoutParams menuLp = new LinearLayout.LayoutParams(
                host.dp(menuCell), host.dp(menuCell));
        menuLp.leftMargin = host.dp(8);
        menu.setLayoutParams(menuLp);
        menu.setOnClickListener(v -> host.showTabSubmenu());
        bar.addView(menu);
        return bar;
    }

    static AlertDialog.Builder themedDialog(MainActivity host) {
        // cartao fosco translucido acompanhando o tema aplicado:
        // tema escuro = cartao escuro/tinta clara, tema claro =
        // cartao claro/tinta escura; o tema do sistema acompanha
        // para titulo/mensagem/itens/botoes nascerem legiveis
        return new AlertDialog.Builder(host,
                    ColorUtil.luminance(popupCardColor()) > 0.5f
                            ? android.R.style.Theme_Material_Light_Dialog_Alert
                            : android.R.style.Theme_Material_Dialog_Alert) {
            @Override
            public AlertDialog.Builder setTitle(CharSequence title) {
                return super.setTitle(title == null ? null : AppIcons.clean(title.toString()));
            }

            @Override
            public AlertDialog.Builder setItems(CharSequence[] items,
                    DialogInterface.OnClickListener listener) {
                CharSequence[] clean = new CharSequence[items.length];
                for (int i = 0; i < items.length; i++) {
                    clean[i] = items[i] == null ? null : AppIcons.clean(items[i].toString());
                }
                return super.setItems(clean, listener);
            }

            @Override
            public AlertDialog.Builder setPositiveButton(CharSequence text,
                    DialogInterface.OnClickListener listener) {
                return super.setPositiveButton(
                        text == null ? null : AppIcons.clean(text.toString()), listener);
            }

            @Override
            public AlertDialog.Builder setNegativeButton(CharSequence text,
                    DialogInterface.OnClickListener listener) {
                return super.setNegativeButton(
                        text == null ? null : AppIcons.clean(text.toString()), listener);
            }

            @Override
            public AlertDialog.Builder setNeutralButton(CharSequence text,
                    DialogInterface.OnClickListener listener) {
                return super.setNeutralButton(
                        text == null ? null : AppIcons.clean(text.toString()), listener);
            }

            @Override
            public AlertDialog show() {
                AlertDialog d = super.create();
                prepareDialogWindow(host, d);
                // desfoque proprio atras ANTES de mostrar (sem flash
                // de fundo nitido); FLAG_BLUR_BEHIND sozinho nao
                // desfoca fora da janela e o HyperOS pode desliga-lo
                attachDialogBackdrop(host, d);
                trackMenuDialog(host, d);
                d.show();
                stylePopup(host, d);
                return d;
            }

            @Override
            public AlertDialog create() {
                AlertDialog d = super.create();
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

    /** Cor do cartao de menu/dialogo: acompanha a estetica do tema
     *  aplicado (superficie + fundo do preset), nunca creme fixo. */
    static int popupCardColor() {
        // menu inicial/cartao popup na cor da imagem de fundo
        // (tinta do vidro fosco), nunca creme nem cor fixa
        return frostTintStamp != Long.MIN_VALUE ? frostTintCache
                : ColorUtil.blend(Ui.SURFACE, Ui.BG, 0.22f);
    }

    static int popupCardColor(MainActivity host) {
        return backgroundTint(host);
    }

    /** Tinta principal legivel sobre o cartao do tema. */
    static int popupInk() {
        return ColorUtil.contrastText(popupCardColor());
    }

    /** Tinta secundaria legivel sobre o cartao do tema. */
    static int popupInkDim() {
        return ColorUtil.dimText(popupCardColor());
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
                    backgroundTint(host), 72));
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
                    overlay.animate().alpha(0.0f).setDuration(Motion.duration(Motion.TAB_SOFT_BASE_MS))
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

    /** Pontos de mescla dos popups: cores amostradas de regioes
     *  da imagem de fundo do app (cantos e centro), como os
     *  picos de luz da tela inicial; sem foto, a tetrade do
     *  acento sobre fundo/superficie do tema. Nunca uma cor
     *  chapada so. */
    static boolean hasBackgroundImage(MainActivity host) {
        return themePhotoOn(host)
                && (host.themePhotoBase != null
                        || host.themePhotoDisplay != null);
    }

    private static int[] blendColorsCache;
    private static long blendColorsStamp = Long.MIN_VALUE;

    static int[] backgroundBlendColors(MainActivity host) {
        long stamp = host.themePhotoStamp * 31L + host.themePhotoBlur;
        stamp = stamp * 31L + Ui.BG;
        stamp = stamp * 31L + Ui.ACCENT;
        stamp = stamp * 31L + (hasBackgroundImage(host) ? 1 : 0);
        if (stamp == blendColorsStamp && blendColorsCache != null) {
            return blendColorsCache;
        }
        int[] colors = computeBackgroundBlendColors(host);
        blendColorsCache = colors;
        blendColorsStamp = stamp;
        return colors;
    }

    private static int[] computeBackgroundBlendColors(
            MainActivity host) {
        int tint = backgroundTint(host);
        android.graphics.Bitmap bmp = null;
        if (themePhotoOn(host)) {
            bmp = host.themePhotoBase != null
                    ? host.themePhotoBase : host.themePhotoDisplay;
        }
        if (bmp != null) {
            return new int[]{
                    BlurUtil.averageColorRegion(bmp, tint,
                            0f, 0f, 0.45f, 0.35f),
                    BlurUtil.averageColorRegion(bmp, tint,
                            0.55f, 0f, 1f, 0.35f),
                    BlurUtil.averageColorRegion(bmp, tint,
                            0.25f, 0.35f, 0.75f, 0.65f),
                    BlurUtil.averageColorRegion(bmp, tint,
                            0f, 0.65f, 0.45f, 1f),
                    BlurUtil.averageColorRegion(bmp, tint,
                            0.55f, 0.65f, 1f, 1f)};
        }
        return new int[]{Ui.ACCENT_COMP, Ui.ACCENT,
                Ui.ACCENT_PARTNER, Ui.ACCENT_PARTNER_COMP, tint};
    }

    /** Fundo de popup/submenu/dialogo nos tons do menu inicial:
     *  mescla translucida dos pontos de cor da imagem de fundo
     *  com a tetrade do acento, picos de luz em blur e ondas
     *  suaves, sobre o desfoque de tras — sem base de cor
     *  chapada, sem caixa nem borda. */
    static Drawable popupBg(MainActivity host) {
        // estilo escolhido na loja: vidro fosco translucido
        // (cartao arredondado sobre o desfoque de tras, fio
        // de luz sutil no contorno — excecao a extincao de
        // bordas so neste estilo), tingido pela cor/fundo e
        // tema atuais; fonte e icones seguem os em uso
        if (MenuChromePolicy.glassPopup(Appearance.popupStyle)) {
            return new GlassPopupDrawable(
                    host.dp(Design.RADIUS_XL),
                    popupCardColor(host),
                    backgroundBlendColors(host), host.dp(1));
        }
        return new BlendedPopupDrawable(host.dp(Design.RADIUS_XL),
                popupCardColor(host), backgroundBlendColors(host),
                255, 1.0f);
    }

    /** Caixa de vidro do hero/rodape: gradiente de
     *  transparencia real esmaecendo em TODAS as bordas
     *  (alfa zero na beirada, sem recorte duro nem fio de
     *  contorno), tingida pela mescla do fundo. A geometria
     *  interna ja reserva a faixa do esmaecido, entao nenhum
     *  canto nasce cortado. */
    static Drawable glassFadeBg(MainActivity host) {
        return new GlassFadeDrawable(host.dp(Design.RADIUS_XL),
                host.dp(18), popupCardColor(host),
                backgroundBlendColors(host));
    }

    static final class GlassFadeDrawable extends Drawable {
        private final float radiusPx;
        private final float fadePx;
        private final int base;
        private final int[] blends;
        private int alpha = 255;
        private final Paint blitPaint = new Paint(
                Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private static final java.util.LinkedHashMap<Long,
                android.graphics.Bitmap> FADE_CACHE =
                new java.util.LinkedHashMap<Long,
                        android.graphics.Bitmap>(16, 0.75f, true) {
                    @Override protected boolean removeEldestEntry(
                            java.util.Map.Entry<Long,
                                    android.graphics.Bitmap> e) {
                        return size() > 24;
                    }
                };

        GlassFadeDrawable(float radiusPx, float fadePx,
                int base, int[] blends) {
            this.radiusPx = radiusPx;
            this.fadePx = Math.max(1f, fadePx);
            this.base = base;
            this.blends = blends == null || blends.length == 0
                    ? new int[]{base} : blends;
        }

        private int blendAt(int i) {
            return blends[Math.min(i, blends.length - 1)];
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            int bakeW = BlendedPopupDrawable.bakeDim(b.width());
            int bakeH = BlendedPopupDrawable.bakeDim(b.height());
            long key = bakeW * 1000003L + bakeH;
            key = key * 1000003L + base;
            key = key * 31L + Math.round(radiusPx);
            key = key * 31L + Math.round(fadePx);
            for (int c : blends) key = key * 1000003L + c;
            key = key * 1000003L + Ui.ACCENT;
            android.graphics.Bitmap bmp;
            synchronized (FADE_CACHE) { bmp = FADE_CACHE.get(key); }
            if (bmp == null || bmp.isRecycled()) {
                bmp = android.graphics.Bitmap.createBitmap(
                        bakeW, bakeH,
                        android.graphics.Bitmap.Config.ARGB_8888);
                float sx = bakeW / (float) b.width();
                float sy = bakeH / (float) b.height();
                drawContent(new Canvas(bmp), bakeW, bakeH,
                        radiusPx * sx, fadePx * sx, fadePx * sy);
                synchronized (FADE_CACHE) {
                    FADE_CACHE.put(key, bmp);
                }
            }
            blitPaint.setAlpha(alpha);
            canvas.drawBitmap(bmp, null, b, blitPaint);
        }

        private void drawContent(Canvas canvas, int w, int h,
                float radius, float fadeX, float fadeY) {
            // corpo recuado pela faixa do esmaecido: a forma
            // inteira cabe nos limites, nada cortado
            RectF rect = new RectF(fadeX, fadeY,
                    w - fadeX, h - fadeY);
            float r = Math.min(radius,
                    Math.min(rect.width(), rect.height()) / 2f);
            int layer = canvas.saveLayer(0, 0, w, h, null);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{
                            ColorUtil.withAlpha(ColorUtil.blend(
                                    base, blendAt(0), 0.35f), 175),
                            ColorUtil.withAlpha(ColorUtil.blend(
                                    base, blendAt(2), 0.28f), 155),
                            ColorUtil.withAlpha(ColorUtil.blend(
                                    base, blendAt(4), 0.35f), 180)},
                    new float[]{0f, 0.52f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, r, r, paint);
            // brilho macio do vidro descendo do topo
            paint.setShader(new RadialGradient(w * 0.5f,
                    -h * 0.12f, Math.max(w, h) * 0.75f,
                    ColorUtil.withAlpha(0xFFFFFFFF, 64),
                    ColorUtil.withAlpha(0xFFFFFFFF, 0),
                    Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, r, r, paint);
            paint.setShader(null);
            // esmaecido de alfa real nas quatro bordas:
            // apaga a camada em gradiente ate transparencia
            // total na beirada (sem linha, sem recorte)
            Paint erase = new Paint(Paint.ANTI_ALIAS_FLAG);
            erase.setXfermode(new android.graphics
                    .PorterDuffXfermode(
                            android.graphics.PorterDuff.Mode.DST_OUT));
            float fx = fadeX * 2f, fy = fadeY * 2f;
            erase.setShader(new LinearGradient(0, 0, 0, fy,
                    0xFF000000, 0x00000000, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, fy, erase);
            erase.setShader(new LinearGradient(0, h, 0, h - fy,
                    0xFF000000, 0x00000000, Shader.TileMode.CLAMP));
            canvas.drawRect(0, h - fy, w, h, erase);
            erase.setShader(new LinearGradient(0, 0, fx, 0,
                    0xFF000000, 0x00000000, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, fx, h, erase);
            erase.setShader(new LinearGradient(w, 0, w - fx, 0,
                    0xFF000000, 0x00000000, Shader.TileMode.CLAMP));
            canvas.drawRect(w - fx, 0, w, h, erase);
            canvas.restoreToCount(layer);
        }

        @Override public void setAlpha(int alpha) {
            this.alpha = Math.max(0, Math.min(255, alpha));
            invalidateSelf();
        }

        @Override public void setColorFilter(
                android.graphics.ColorFilter colorFilter) {
            blitPaint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** Cartao de vidro fosco: veu translucido tingido pelos
     *  pontos da imagem de fundo/tema, brilho macio no topo
     *  e fio de luz no contorno, como a referencia. O
     *  desfoque de verdade vem da camada atras do popup. */
    static final class GlassPopupDrawable extends Drawable {
        private final float radiusPx;
        private final int base;
        private final int[] blends;
        private final float strokePx;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint blitPaint = new Paint(
                Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private int alpha = 255;

        /** Vidro assado em bitmap (mesma tecnica da superficie
         *  reflexiva): rolar a lista dentro do popup nao
         *  redesenha gradiente + brilho + clip a cada quadro. */
        private static final java.util.LinkedHashMap<Long,
                android.graphics.Bitmap> GLASS_CACHE =
                new java.util.LinkedHashMap<Long,
                        android.graphics.Bitmap>(16, 0.75f, true) {
                    @Override protected boolean removeEldestEntry(
                            java.util.Map.Entry<Long,
                                    android.graphics.Bitmap> e) {
                        return size() > 32;
                    }
                };

        GlassPopupDrawable(float radiusPx, int base,
                int[] blends, float strokePx) {
            this.radiusPx = radiusPx;
            this.base = base;
            this.blends = blends == null || blends.length == 0
                    ? new int[]{base} : blends;
            this.strokePx = Math.max(1f, strokePx);
        }

        private int blendAt(int i) {
            return blends[Math.min(i, blends.length - 1)];
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            int bakeW = BlendedPopupDrawable.bakeDim(b.width());
            int bakeH = BlendedPopupDrawable.bakeDim(b.height());
            long key = bakeW * 1000003L + bakeH;
            key = key * 1000003L + base;
            key = key * 31L + Math.round(radiusPx
                    * bakeW / Math.max(1, b.width()));
            key = key * 31L + Math.round(strokePx);
            for (int c : blends) key = key * 1000003L + c;
            key = key * 1000003L + Ui.ACCENT;
            android.graphics.Bitmap bmp;
            synchronized (GLASS_CACHE) { bmp = GLASS_CACHE.get(key); }
            if (bmp == null || bmp.isRecycled()) {
                bmp = android.graphics.Bitmap.createBitmap(
                        bakeW, bakeH,
                        android.graphics.Bitmap.Config.ARGB_8888);
                int saved = alpha;
                alpha = 255;
                try {
                    drawContent(new Canvas(bmp),
                            new Rect(0, 0, bakeW, bakeH),
                            radiusPx * bakeW
                                    / Math.max(1, b.width()));
                } finally {
                    alpha = saved;
                }
                synchronized (GLASS_CACHE) {
                    GLASS_CACHE.put(key, bmp);
                }
            }
            blitPaint.setAlpha(alpha);
            canvas.drawBitmap(bmp, null, b, blitPaint);
        }

        private void drawContent(Canvas canvas, Rect b,
                float bakeRadiusPx) {
            float w = b.width(), h = b.height();
            RectF rect = new RectF(b);
            Path clip = new Path();
            clip.addRoundRect(rect, bakeRadiusPx, bakeRadiusPx,
                    Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clip);
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{
                            ColorUtil.withAlpha(ColorUtil.blend(
                                    base, blendAt(0), 0.35f), 168),
                            ColorUtil.withAlpha(ColorUtil.blend(
                                    base, blendAt(2), 0.28f), 148),
                            ColorUtil.withAlpha(ColorUtil.blend(
                                    base, blendAt(4), 0.35f), 172)},
                    new float[]{0f, 0.52f, 1f},
                    Shader.TileMode.CLAMP));
            paint.setAlpha(alpha);
            canvas.drawRect(b, paint);
            // brilho do vidro: luz macia descendo do topo
            paint.setShader(new RadialGradient(w * 0.5f,
                    -h * 0.12f, Math.max(w, h) * 0.75f,
                    ColorUtil.withAlpha(0xFFFFFFFF, 72),
                    ColorUtil.withAlpha(0xFFFFFFFF, 0),
                    Shader.TileMode.CLAMP));
            paint.setAlpha(alpha);
            canvas.drawRect(b, paint);
            paint.setShader(null);
            canvas.restore();
            // fio de luz sutil no contorno do cartao
            float inset = strokePx / 2f;
            RectF edge = new RectF(b.left + inset,
                    b.top + inset, b.right - inset,
                    b.bottom - inset);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(strokePx);
            paint.setColor(ColorUtil.blend(0xFFFFFFFF,
                    Ui.ACCENT, 0.18f));
            paint.setAlpha(Math.round(alpha * 0.62f));
            canvas.drawRoundRect(edge,
                    Math.max(0f, bakeRadiusPx - inset),
                    Math.max(0f, bakeRadiusPx - inset), paint);
            paint.setAlpha(255);
        }

        @Override public void setAlpha(int alpha) {
            this.alpha = Math.max(0, Math.min(255, alpha));
            invalidateSelf();
        }

        @Override public void setColorFilter(
                android.graphics.ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** Superficie reflexiva do tema: mesma mescla dos popups
     *  (pontos da imagem de fundo + tetrade, picos de luz,
     *  ondas e reflexo especular), nada chapado. Amostras de
     *  cor/paleta nao passam por aqui: cor mostrada e fiel. */
    static Drawable reflectiveSurfaceBg(MainActivity host,
            int base, float radiusPx, int alpha) {
        // intensidade alta: textura reflexiva de verdade
        // (mescla analoga + picos + reflexo), nao cor chapada
        // com um veuzinho por cima
        return new BlendedPopupDrawable(radiusPx, base,
                backgroundBlendColors(host), alpha, 1.0f);
    }

    static final class BlendedPopupDrawable extends Drawable {
        private final float radiusPx;
        private final int base;
        private final int[] blends;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int alphaScale;
        private final float intensity;
        private int alpha = 255;

        BlendedPopupDrawable(float radiusPx, int base, int[] blends,
                             int alphaScale, float intensity) {
            this.radiusPx = radiusPx;
            this.base = base;
            this.blends = blends == null || blends.length == 0
                    ? new int[]{base} : blends;
            this.alphaScale = Math.max(0, Math.min(255, alphaScale));
            this.intensity = intensity;
        }

        private int blendAt(int i) {
            return blends[Math.min(i, blends.length - 1)];
        }

        private int mix(int color, float t, int a) {
            return ColorUtil.withAlpha(
                    ColorUtil.blend(base, color, t), a);
        }

        // cache do fundo pronto por tamanho/cores: redesenhar
        // 5 gradientes radiais + clip a cada quadro, em cada
        // superficie da lista, travava rolagem e animacoes
        private static final java.util.LinkedHashMap<Long,
                android.graphics.Bitmap> BG_CACHE =
                new java.util.LinkedHashMap<Long,
                        android.graphics.Bitmap>(32, 0.75f, true) {
                    @Override protected boolean removeEldestEntry(
                            java.util.Map.Entry<Long,
                                    android.graphics.Bitmap> e) {
                        return size() > 64;
                    }
                };
        private final Paint blitPaint = new Paint(
                Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            // assa SEMPRE em tamanho limitado e quantizado e
            // estica no blit: superficie grande (popup/painel/
            // tela) nao redesenha gradientes em tela cheia a
            // cada quadro, e tamanhos vizinhos reusam o cache
            // em vez de estourar ele durante rolagem/transicao
            int bakeW = bakeDim(b.width());
            int bakeH = bakeDim(b.height());
            long key = bakeW * 1000003L + bakeH;
            key = key * 1000003L + base;
            key = key * 31L + alphaScale;
            key = key * 31L + Math.round(intensity * 100f);
            key = key * 31L + Math.round(radiusPx
                    * bakeW / Math.max(1, b.width()));
            for (int c : blends) key = key * 1000003L + c;
            key = key * 1000003L + Ui.ACCENT;
            key = key * 1000003L + Ui.ACCENT_COMP;
            key = key * 1000003L + Ui.ACCENT_PARTNER;
            key = key * 1000003L + Ui.ACCENT_PARTNER_COMP;
            android.graphics.Bitmap bmp;
            synchronized (BG_CACHE) { bmp = BG_CACHE.get(key); }
            if (bmp == null || bmp.isRecycled()) {
                bmp = android.graphics.Bitmap.createBitmap(
                        bakeW, bakeH,
                        android.graphics.Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(bmp);
                // assa em alfa cheio; o alfa da animacao
                // entra so no blit, sem poluir o cache
                drawContent(c, new Rect(0, 0, bakeW, bakeH), 255,
                        radiusPx * bakeW / Math.max(1, b.width()));
                synchronized (BG_CACHE) {
                    BG_CACHE.put(key, bmp);
                }
            }
            blitPaint.setAlpha(alpha);
            canvas.drawBitmap(bmp, null, b, blitPaint);
        }

        /** Dimensao de assar: teto 384px, quantizada em
         *  degraus de 32 — reflexo/gradiente estica sem
         *  perda visivel e o cache acerta de verdade. */
        static int bakeDim(int dim) {
            int capped = Math.min(dim, 384);
            return Math.max(32, ((capped + 31) / 32) * 32);
        }

        private void drawContent(Canvas canvas, Rect b,
                                 int contentAlpha,
                                 float bakeRadiusPx) {
            float w = b.width(), h = b.height();
            Path clip = new Path();
            clip.addRoundRect(new RectF(b), bakeRadiusPx, bakeRadiusPx,
                    Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clip);
            canvas.translate(b.left, b.top);
            // veu translucido em gradiente diagonal entre os
            // pontos de mescla da imagem de fundo e o tema
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, 0, w, h,
                    new int[]{
                            mix(blendAt(0), 0.42f, Math.round(alphaScale * 214f / 255f)),
                            mix(blendAt(2), 0.30f, Math.round(alphaScale * 198f / 255f)),
                            mix(blendAt(4), 0.42f, Math.round(alphaScale * 214f / 255f))},
                    new float[]{0f, 0.52f, 1f},
                    Shader.TileMode.CLAMP));
            paint.setAlpha(contentAlpha);
            canvas.drawRect(0, 0, w, h, paint);
            // picos de luz em blur, como na tela inicial
            float[][] peaks = {
                    {0.10f, 0.06f, 0.62f}, {0.92f, 0.20f, 0.55f},
                    {0.48f, 0.52f, 0.70f}, {0.08f, 0.86f, 0.58f},
                    {0.90f, 0.96f, 0.62f}};
            int[] tetrad = {Ui.ACCENT_COMP, Ui.ACCENT,
                    Ui.ACCENT_PARTNER, Ui.ACCENT_PARTNER_COMP,
                    Ui.ACCENT_COMP};
            for (int i = 0; i < peaks.length; i++) {
                int color = ColorUtil.blend(blendAt(i),
                        tetrad[i], 0.38f);
                float cx = w * peaks[i][0];
                float cy = h * peaks[i][1];
                float r = Math.max(w, h) * peaks[i][2];
                paint.setShader(new RadialGradient(cx, cy, r,
                        ColorUtil.withAlpha(color, Math.round(128f * intensity)),
                        ColorUtil.withAlpha(color, 0),
                        Shader.TileMode.CLAMP));
                paint.setAlpha(contentAlpha);
                canvas.drawCircle(cx, cy, r, paint);
            }
            // duas ondas paralelas suaves nas complementares,
            // linguagem da divisao da tela inicial
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            int[] waveColors = {Ui.ACCENT_COMP,
                    Ui.ACCENT_PARTNER_COMP};
            for (int i = 0; i < waveColors.length; i++) {
                float y = h * (0.30f + i * 0.34f);
                Path wave = new Path();
                wave.moveTo(-w * 0.08f, y + h * 0.035f);
                wave.cubicTo(w * 0.24f, y - h * 0.055f,
                        w * 0.42f, y + h * 0.045f,
                        w * 0.62f, y - h * 0.012f);
                wave.cubicTo(w * 0.80f, y - h * 0.060f,
                        w * 0.92f, y + h * 0.020f,
                        w * 1.08f, y - h * 0.030f);
                paint.setStrokeWidth(Math.max(10f, h * 0.045f));
                paint.setColor(ColorUtil.blend(blendAt(i + 1),
                        waveColors[i], 0.45f));
                paint.setAlpha(Math.round(contentAlpha * 62f * intensity / 255f));
                canvas.drawPath(wave, paint);
            }
            // reflexo especular diagonal: faixa de luz macia
            // atravessando a superficie, como vidro sobre a
            // imagem de fundo — reflexo, nao cor chapada
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, 0, w, h,
                    new int[]{
                            ColorUtil.withAlpha(0xFFFFFFFF, 0),
                            ColorUtil.withAlpha(0xFFFFFFFF,
                                    Math.round(64f * intensity)),
                            ColorUtil.withAlpha(0xFFFFFFFF,
                                    Math.round(10f * intensity)),
                            ColorUtil.withAlpha(0xFFFFFFFF, 0)},
                    new float[]{0.08f, 0.34f, 0.52f, 0.78f},
                    Shader.TileMode.CLAMP));
            paint.setAlpha(Math.round(
                    contentAlpha * alphaScale / 255f));
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
            paint.setAlpha(contentAlpha);
            canvas.restore();
        }

        @Override public void setAlpha(int alpha) {
            this.alpha = Math.max(0, Math.min(255, alpha));
            invalidateSelf();
        }

        @Override public void setColorFilter(
                android.graphics.ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** Garante tinta legivel sobre o cartao do tema: texto cuja
     *  luminancia esta do mesmo lado da do cartao (claro sobre
     *  claro, escuro sobre escuro) vira a tinta do cartao; o resto
     *  (destaques, chips com fundo proprio) fica intacto. */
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
                int c = tv.getCurrentTextColor();
                float cardLum = ColorUtil.luminance(popupCardColor());
                float textLum = ColorUtil.luminance(c);
                if (Math.abs(textLum - cardLum) < 0.35f) {
                    tv.setTextColor(c == Ui.TEXT_DIM
                            ? popupInkDim() : popupInk());
                }
            }
            if (v instanceof EditText) {
                EditText et = (EditText) v;
                if (et.getHintTextColors() != null
                        && Math.abs(ColorUtil.luminance(et.getHintTextColors()
                                .getDefaultColor())
                                - ColorUtil.luminance(popupCardColor())) < 0.35f) {
                    et.setHintTextColor(popupInkDim());
                }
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
        content.setElevation(host.dp(Design.FLOAT_ELEVATION_DP));
        recolorForPopupCard(content);
    }

    static void prepareDialogWindow(MainActivity host, AlertDialog dialog) {
        try {
            if (dialog.getWindow() != null) {
                // fundo vidro já antes do primeiro frame (sem flash)
                dialog.getWindow().setBackgroundDrawable(popupBg(host));
                // entrada e saída na transição escolhida na loja
                // (animação de janela por transição, a 1x):
                // vale para botão, toque fora e voltar, sem cada
                // tela precisar lembrar. Sem animação = direto.
                dialog.getWindow().setWindowAnimations(
                        dialogAnimationStyle());
                // sombra suave do cartao flutuante
                dialog.getWindow().setElevation(host.dp(Design.FLOAT_ELEVATION_DP));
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

    /** Estilo de janela do diálogo p/ a transição escolhida. */
    static int dialogAnimationStyle() {
        switch (Appearance.transition) {
            case 0: return R.style.VcDialogTrans0;
            case 1: return R.style.VcDialogTrans1;
            case 2: return R.style.VcDialogTrans2;
            case 3: return R.style.VcDialogTrans3;
            case 5: return R.style.VcDialogTrans5;
            case 6: return R.style.VcDialogTrans6;
            case 7: return R.style.VcDialogTrans7;
            case 8: return R.style.VcDialogTrans8;
            case 9: return R.style.VcDialogTrans9;
            case 10: return R.style.VcDialogTrans10;
            case 11: return R.style.VcDialogTrans11;
            case 12: return R.style.VcDialogTrans12;
            default: return 0; // sem animação
        }
    }

    static void stylePopup(MainActivity host, AlertDialog dialog) {
        try {
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(popupBg(host));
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
                    b.setTextColor(positive
                            ? readableOn(popupCardColor(), Ui.ACCENT)
                            : popupInk());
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
        button.setTextColor(adaptiveInk(host, false));
        button.setBackground(iconOnlyBg());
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
