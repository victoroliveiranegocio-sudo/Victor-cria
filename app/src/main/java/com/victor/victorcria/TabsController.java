package com.victor.victorcria;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.ToLongFunction;

/** Abas Histórico, Perspectiva, Inspiração, Ajuda e Lixeira.
 *  Extraído da MainActivity sem mudar comportamento. */
final class TabsController {
    private final MainActivity host;
    TabsController(MainActivity host) { this.host = host; }

    boolean perspectiveControlsOpen = false;
    String inspirationTopic = "";

    PerspectiveView perspectiveView;
    android.widget.PopupWindow jointPopup;

    void showAppHelp() {
        host.themedDialog().setTitle("Como usar · offline").setMessage("Funciona 100% OFFLINE: Imagens, Pastas, Prancheta, Livros, Cores e Perfil. Suas imagens, notas, paletas, livros e perfil ficam salvos no celular.\n\nPrecisa de internet só para:\n• Aulas — pesquisar vídeos no YouTube (as aulas favoritas ficam listadas offline, mas assistir é no YouTube);\n• Trazer do Pinterest — baixar as imagens. Depois de baixadas, elas são imagens normais do app: offline, selecionáveis na pasta e enviáveis para a Prancheta;\n• Redes sociais (no Perfil) — abrir seu Pinterest/Instagram dentro do app, como um extensor, e baixar as imagens da tela para uma pasta do app (não para a galeria). Você pode logar aqui dentro, na página oficial da rede: a sessão fica salva pelos cookies, como num navegador, e cada rede reabre onde você estava — o app não guarda sua senha. Se o login com Google for bloqueado pelo próprio Google neste navegador embutido, entre com email e senha da rede aqui dentro.\n\nDownloads e importações não têm limite de quantidade: selecione uma, várias ou todas — a fila inteira baixa em paralelo, com progresso e sem duplicar. Na grade de seleção são 6 colunas em retrato e 8/10 em paisagem para caber mais por tela (botão \"Grade\" alterna para uma grade maior).\n\nMini player de música (no Perfil): com uma música tocando em outro app, um player discreto aparece aqui dentro para pausar e pular de faixa sem sair do VICTOR CRIA. Arraste pela capa/título para mover (ele lembra o lugar, inclusive ao girar a tela), ▾ recolhe numa pílula ♪ e ✕ fecha até a próxima faixa. Para ver título e capa, conceda o acesso que o Android pede em Perfil → Mini player — o app não lê suas notificações.\n\nO layout se adapta à orientação: girar o aparelho aproveita a tela larga (grades com mais colunas, Perfil e Cores em duas colunas) sem perder pasta, prancheta, página do livro nem login da rede social.\n\nMascote de pausas: ao abrir uma prancheta, a XEREKA anime pergunta em quanto tempo deve aparecer para lembrar da pausa (água, olhos, andar, alongar). Dá para adiar 5/10/20 min, aceitar a pausa de 5 min ou desativar em Prancheta → Mascote de pausas; em segundo plano ela avisa por notificação, se você permitir. O tempo com a prancheta aberta vira o gráfico em Prancheta → Tempo de estudo (hoje/7 dias/total), sem contar a pausa.\n\nLixeira de 30 dias (no Perfil): com ela ativada, excluir imagem, pasta, prancheta ou livro manda para a lixeira por 30 dias, com opção de excluir definitivamente na hora; dá para restaurar ou esvaziar em Perfil → Lixeira. Desativada, excluir apaga de vez na hora (o que já estava na lixeira continua lá até restaurar ou vencer o prazo).\n\nCompartilhar de outro app: envie uma imagem ou link para o VICTOR CRIA e ele pergunta em qual pasta guardar (dá para criar a pasta na hora).\n\nA aba Prancheta sempre pergunta qual prancheta abrir; dentro dela, \"‹ Pranchetas\" volta para a lista.\n\nAdicionar imagens abre a galeria padrão do seu aparelho. Se o seu Android mostrar o seletor de fotos do sistema, é o padrão dele; o botão \"Arquivos\" na pasta é a alternativa para selecionar várias de uma vez.\n\nVídeo gringo com áudio em português: abra o vídeo e toque na engrenagem ⚙ do YouTube → Faixa de áudio → Português, quando o vídeo tem a dublagem automática do YouTube. Nem todo vídeo tem; nesse caso, ative as legendas em português. O app já abre pedindo legenda em pt.").setPositiveButton("Entendi", (DialogInterface.OnClickListener) null).show();
    }

    void showHistoryTab() {
        host.clearContentFrame();
        LinearLayout screenLayout = host.screenLayout();
        screenLayout.addView(host.tabsHeader());
        ScrollView scroll = new ElasticScrollView(host);
        host.currentScrollView = scroll;
        host.applyPendingScroll(scroll);
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(1);
        box.setPadding(host.dp(16), host.dp(12), host.dp(16), host.dp(32));
        box.addView(host.text("🔗 Histórico de links", 22.0f, Ui.TEXT, true));
        TextView sub = host.text("Toque num link para abrir a fonte.", 13.0f, Ui.TEXT_DIM, false);
        sub.setPadding(0, host.dp(6), 0, host.dp(10));
        box.addView(sub);
        // coleta imagens com fonte web, agrupadas por tipo
        java.util.Map<String, java.util.List<String[]>> groups = new java.util.LinkedHashMap<>();
        for (Store.Topic topic : host.store.topics) {
            for (Store.ImageItem item : topic.images) {
                if (item.sourceOrigin == null || !item.sourceOrigin.startsWith("web:")) continue;
                String url = item.sourceOrigin.substring(4);
                String type = classifyLink(topic.name + " " + url);
                groups.computeIfAbsent(type, k -> new java.util.ArrayList<>())
                        .add(new String[]{url, topic.name});
            }
        }
        if (groups.isEmpty()) {
            box.addView(host.text("Nenhum link ainda. Baixe imagens pelos sites salvos e elas aparecem aqui, separadas por tipo.", 14.0f, Ui.TEXT_DIM, false));
        }
        String[] order = {"👗 Moda", "🔞 Nudez / gestual", "👩 Mulher", "👨 Homem", "🐾 Animais",
                          "🎌 Anime", "🎨 Arte", "🏛️ Arquitetura", "📦 Outros"};
        for (String type : order) {
            java.util.List<String[]> links = groups.get(type);
            if (links == null || links.isEmpty()) continue;
            java.util.Set<String> uniq = new java.util.HashSet<>();
            for (String[] l : links) uniq.add(l[0]);
            TextView h = host.text(type + "  (" + uniq.size() + ")", 17.0f, Ui.TEXT, true);
            h.setPadding(0, host.dp(16), 0, host.dp(6));
            box.addView(h);
            java.util.Set<String> seen = new java.util.HashSet<>();
            int shownLinks = 0;
            for (String[] link : links) {
                if (!seen.add(link[0])) continue;
                if (++shownLinks > 200) {
                    box.addView(host.text("… e mais " + (uniq.size() - 200) + " links deste tipo (mostrando os 200 primeiros).", 12.0f, Ui.TEXT_DIM, false));
                    break;
                }
                Button b = host.bigButton("🔗 " + shortUrl(link[0]) + "  ·  " + link[1], false);
                SiteFavicons.applyToButton(host, b, link[0], false);
                b.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
                b.setPadding(host.dp(14), host.dp(8), host.dp(14), host.dp(8));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, host.dp(50));
                lp.bottomMargin = host.dp(6);
                b.setLayoutParams(lp);
                final String url = link[0];
                b.setOnClickListener(v -> {
                    Store.SocialLink sl = new Store.SocialLink(
                            java.util.UUID.randomUUID().toString(), "Histórico", url);
                    host.openSocialLink(sl);
                });
                box.addView(b);
            }
        }
        scroll.addView(box);
        screenLayout.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        host.contentFrame.addView(screenLayout);
    }

    String shortUrl(String url) {
        try {
            java.net.URI uri = new java.net.URI(url);
            String host = uri.getHost() == null ? url : uri.getHost();
            String path = uri.getPath() == null ? "" : uri.getPath();
            if (path.length() > 28) path = path.substring(0, 28) + "…";
            return host + path;
        } catch (Exception e) {
            return url.length() > 42 ? url.substring(0, 42) + "…" : url;
        }
    }

    String classifyLink(String text) {
        String t = text.toLowerCase(java.util.Locale.ROOT);
        if (containsAny(t, "moda", "fashion", "roupa", "vestido", "outfit", "estilo")) return "👗 Moda";
        if (containsAny(t, "nudez", "nu ", "nude", "gestual", "anatomia", "pose", "corpo")) return "🔞 Nudez / gestual";
        if (containsAny(t, "mulher", "woman", "girl", "feminino", "ela")) return "👩 Mulher";
        if (containsAny(t, "homem", "man ", "boy", "masculino", "ele")) return "👨 Homem";
        if (containsAny(t, "animal", "gato", "cachorro", "cat", "dog", "cavalo", "passaro", "pássaro")) return "🐾 Animais";
        if (containsAny(t, "anime", "manga", "mangá", "otaku")) return "🎌 Anime";
        if (containsAny(t, "arquitetura", "architecture", "predio", "prédio", "casa", "cenario", "cenário", "perspectiva")) return "🏛️ Arquitetura";
        if (containsAny(t, "arte", "art", "desenho", "pintura", "ilustra")) return "🎨 Arte";
        return "📦 Outros";
    }

    boolean containsAny(String text, String... words) {
        for (String w : words) if (text.contains(w)) return true;
        return false;
    }

    void showPerspectiveTab() {
        host.clearContentFrame();
        LinearLayout screenLayout = host.screenLayout();
        screenLayout.addView(host.tabsHeader());
        if (perspectiveView == null) perspectiveView = new PerspectiveView(host);
        PerspectiveView pv = perspectiveView;
        if (pv.getParent() != null) ((android.view.ViewGroup) pv.getParent()).removeView(pv);
        screenLayout.addView(pv, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        // Funções recolhidas: botão + mostra, ✕ esconde (modelo ocupa a tela)
        LinearLayout controlsBar = new LinearLayout(host);
        controlsBar.setOrientation(0);
        controlsBar.setGravity(android.view.Gravity.END);
        Button toggleControls = host.chip(this.perspectiveControlsOpen ? "✕" : "＋", this.perspectiveControlsOpen);
        toggleControls.setOnClickListener(v -> { this.perspectiveControlsOpen = !this.perspectiveControlsOpen; host.render(); });
        controlsBar.addView(toggleControls);
        screenLayout.addView(controlsBar);
        LinearLayout controls = new LinearLayout(host);
        controls.setOrientation(1);
        controls.setVisibility(this.perspectiveControlsOpen ? android.view.View.VISIBLE : android.view.View.GONE);
        if (!host.appFullscreen) controls.addView(host.text("Arraste o fundo = girar câmera · pinça = zoom · toque num ponto de ancoragem e arraste para posar · arraste o sol para mover a luz", 12.0f, Ui.TEXT_DIM, false));
        LinearLayout row1 = new LinearLayout(host); row1.setOrientation(0);
        String[][] adds = {{"🧊 Cubo","cubo"},{"⚪ Esfera","esfera"},{"🛢️ Cilindro","cilindro"}};
        for (String[] a : adds) {
            Button b = host.chip(a[0], false);
            final String type = a[1];
            b.setOnClickListener(v -> pv.addShape(type));
            row1.addView(b);
        }
        controls.addView(row1);
        LinearLayout row2 = new LinearLayout(host); row2.setOrientation(0);
        String[][] mans = {{"🧍 Homem","manequim-homem"},{"🧍‍♀️ Mulher","manequim-mulher"},{"🧒 Garoto","manequim-garoto"},{"👧 Garota","manequim-garota"}};
        for (String[] a : mans) {
            Button b = host.chip(a[0], false);
            final String type = a[1];
            b.setOnClickListener(v -> pv.addShape(type));
            row2.addView(b);
        }
        controls.addView(row2);
        LinearLayout rowPoses = new LinearLayout(host); rowPoses.setOrientation(0);
        String[][] poses = {{"🏃 Correndo","correndo"},{"🥊 Lutando","lutando"},{"🤸 Pulando","pulando"},{"🪑 Sentado","sentado"}};
        for (String[] a : poses) {
            Button b = host.chip(a[0], false);
            final String pose = a[1];
            b.setOnClickListener(v -> pv.applyPose(pose));
            rowPoses.addView(b);
        }
        controls.addView(rowPoses);
        if (!host.appFullscreen) controls.addView(host.text("Toque numa articulação (ponto azul) para abrir o menu de movimento nos eixos X, Y e Z — os membros se movem sem esticar. A linha laranja é a linha de ação gestual.", 12.0f, Ui.TEXT_DIM, false));
        pv.jointListener = (shape, joint) -> showJointMenu(pv, shape, joint);
        LinearLayout row3 = new LinearLayout(host); row3.setOrientation(0);
        Button guides = host.chip("📐 Guias: " + (pv.showGuides ? "ligadas" : "desligadas"), pv.showGuides);
        guides.setOnClickListener(v -> { pv.showGuides = !pv.showGuides; pv.invalidate(); host.render(); });
        row3.addView(guides);
        Button vp = host.chip("Pontos de fuga: " + pv.vanishingPoints, false);
        vp.setOnClickListener(v -> { pv.vanishingPoints = pv.vanishingPoints % 3 + 1; pv.invalidate(); host.render(); });
        row3.addView(vp);
        Button lock = host.chip("🔒 Travar/destravar última", false);
        lock.setOnClickListener(v -> {
            if (!pv.shapes.isEmpty()) {
                PerspectiveView.Shape3D last = pv.shapes.get(pv.shapes.size() - 1);
                last.locked = !last.locked;
                host.toast(last.locked ? "Travado no lugar (amarelo)." : "Destravado.");
                pv.invalidate();
            }
        });
        row3.addView(lock);
        controls.addView(row3);
        LinearLayout row4 = new LinearLayout(host); row4.setOrientation(0);
        Button bigger = host.chip("＋ Maior", false);
        bigger.setOnClickListener(v -> { if (!pv.shapes.isEmpty()) { PerspectiveView.Shape3D l = pv.shapes.get(pv.shapes.size()-1); l.w *= 1.15f; l.h *= 1.15f; l.d *= 1.15f; pv.invalidate(); } });
        row4.addView(bigger);
        Button smaller = host.chip("－ Menor", false);
        smaller.setOnClickListener(v -> { if (!pv.shapes.isEmpty()) { PerspectiveView.Shape3D l = pv.shapes.get(pv.shapes.size()-1); l.w /= 1.15f; l.h /= 1.15f; l.d /= 1.15f; pv.invalidate(); } });
        row4.addView(smaller);
        Button wider = host.chip("↔ Largura", false);
        wider.setOnClickListener(v -> { if (!pv.shapes.isEmpty()) { pv.shapes.get(pv.shapes.size()-1).w *= 1.2f; pv.invalidate(); } });
        row4.addView(wider);
        Button taller = host.chip("↕ Altura", false);
        taller.setOnClickListener(v -> { if (!pv.shapes.isEmpty()) { pv.shapes.get(pv.shapes.size()-1).h *= 1.2f; pv.invalidate(); } });
        row4.addView(taller);
        Button remove = host.chip("🗑️ Remover última", false);
        remove.setOnClickListener(v -> { if (!pv.shapes.isEmpty()) { pv.shapes.remove(pv.shapes.size()-1); pv.invalidate(); } });
        row4.addView(remove);
        controls.addView(row4);
        LinearLayout rowLight = new LinearLayout(host); rowLight.setOrientation(0);
        Button lightToggle = host.chip("💡 Ponto de luz: " + (pv.showLight ? "ligado" : "desligado"), pv.showLight);
        lightToggle.setOnClickListener(v -> { pv.showLight = !pv.showLight; pv.invalidate(); host.render(); });
        rowLight.addView(lightToggle);
        Button lightFront = host.chip("☀️ Luz na frente", false);
        lightFront.setOnClickListener(v -> { pv.lightX = 0; pv.lightY = 2.2f; pv.lightZ = 3f; pv.invalidate(); });
        rowLight.addView(lightFront);
        Button lightSide = host.chip("🌗 Luz lateral", false);
        lightSide.setOnClickListener(v -> { pv.lightX = -3f; pv.lightY = 1.5f; pv.lightZ = 0.5f; pv.invalidate(); });
        rowLight.addView(lightSide);
        Button lightBack = host.chip("🌑 Contraluz", false);
        lightBack.setOnClickListener(v -> { pv.lightX = 0.5f; pv.lightY = 2.5f; pv.lightZ = -3f; pv.invalidate(); });
        rowLight.addView(lightBack);
        controls.addView(rowLight);
        if (!host.appFullscreen) controls.addView(host.text("💡 Arraste o sol amarelo para mover o ponto de luz — o sombreamento do corpo e das formas acompanha. Intensidade:", 12.0f, Ui.TEXT_DIM, false));
        android.widget.SeekBar intensity = new android.widget.SeekBar(host);
        intensity.setMax(200);
        intensity.setProgress((int) (pv.lightIntensity * 100));
        intensity.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(android.widget.SeekBar sb, int progress, boolean fromUser) {
                pv.lightIntensity = progress / 100f;
                pv.invalidate();
            }
            public void onStartTrackingTouch(android.widget.SeekBar sb) {}
            public void onStopTrackingTouch(android.widget.SeekBar sb) {}
        });
        controls.addView(intensity);
        screenLayout.addView(controls);
        host.contentFrame.addView(screenLayout);
    }

    void showJointMenu(PerspectiveView pv, PerspectiveView.Shape3D shape, int joint) {
        if (jointPopup != null && jointPopup.isShowing()) jointPopup.dismiss();
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(host.dp(16), host.dp(10), host.dp(16), host.dp(14));
        UiChrome.applyPopupCard(host, box);
        LinearLayout header = new LinearLayout(host);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(android.view.Gravity.CENTER_VERTICAL);
        TextView title = host.text("⠿  🦴 " + PerspectiveView.JOINT_NAMES[joint], 16.0f, Ui.TEXT, true);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button reset = host.chip("↺ Pose inicial", false);
        reset.setOnClickListener(v -> { pv.resetJoints(shape); pv.invalidate(); });
        header.addView(reset);
        Button close = host.chip("✕", false);
        header.addView(close);
        box.addView(header);
        String[][] axes = {
            {"↔ Direita / Esquerda (X)", "0"},
            {"↕ Cima / Baixo (Y)", "1"},
            {"⤢ Frente / Trás (Z)", "2"}
        };
        for (String[] a : axes) {
            final int axis = Integer.parseInt(a[1]);
            box.addView(host.text(a[0], 13.0f, Ui.TEXT, true));
            android.widget.SeekBar bar = new android.widget.SeekBar(host);
            bar.setMax(100);
            bar.setProgress(50);
            final int[] last = {50};
            bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(android.widget.SeekBar sb, int progress, boolean fromUser) {
                    if (!fromUser) return;
                    pv.moveJoint(shape, joint, axis, (progress - last[0]) * 0.02f);
                    last[0] = progress;
                }
                public void onStartTrackingTouch(android.widget.SeekBar sb) { last[0] = sb.getProgress(); }
                public void onStopTrackingTouch(android.widget.SeekBar sb) { sb.setProgress(50); last[0] = 50; }
            });
            box.addView(bar);
        }
        box.addView(host.text("Arraste pelo título para deixar a janela onde quiser. Toque no ✕ para fechar.", 12.0f, Ui.TEXT_DIM, false));
        UiChrome.recolorForPopupCard(box); // filhos ja montados
        int width = (int) (host.getResources().getDisplayMetrics().widthPixels * 0.92f);
        android.widget.PopupWindow popup = new android.widget.PopupWindow(
            box, width, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, false);
        popup.setOutsideTouchable(false);
        popup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
        popup.setElevation(host.dp(Design.FLOAT_ELEVATION_DP));
        close.setOnClickListener(v -> UiChrome.dismissPopupAnimated(host, popup, box, null));
        // arrastar a janela pelo cabeçalho
        final float[] drag = new float[4];
        header.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    drag[0] = e.getRawX(); drag[1] = e.getRawY();
                    break;
                case android.view.MotionEvent.ACTION_MOVE:
                    int dx = (int) (e.getRawX() - drag[0]);
                    int dy = (int) (e.getRawY() - drag[1]);
                    drag[0] = e.getRawX(); drag[1] = e.getRawY();
                    popup.update((int) drag[2] + dx, (int) drag[3] + dy, -1, -1);
                    drag[2] += dx; drag[3] += dy;
                    break;
            }
            return true;
        });
        int xOff = (host.getResources().getDisplayMetrics().widthPixels - width) / 2;
        int yOff = (int) (host.getResources().getDisplayMetrics().heightPixels * 0.55f);
        drag[2] = xOff;
        drag[3] = yOff;
        popup.showAtLocation(host.contentFrame, android.view.Gravity.TOP | android.view.Gravity.START, xOff, yOff);
        UiChrome.animatePopupIn(host, box);
        jointPopup = popup;
    }

    void showInspirationTab() {
        host.clearContentFrame();
        LinearLayout screenLayout = host.screenLayout();
        screenLayout.addView(host.tabsHeader());
        ScrollView scrollView = new ElasticScrollView(host);
        host.currentScrollView = scrollView;
        host.applyPendingScroll(scrollView);
        LinearLayout content = new LinearLayout(host);
        content.setOrientation(1);
        content.setPadding(host.dp(16), host.dp(16), host.dp(16), host.dp(32));
        content.addView(host.text("💡  Inspiração", 24.0f, Ui.TEXT, true));
        content.addView(host.text("Sugestões de busca para suas referências.", 14.0f, Ui.TEXT_DIM, false));
        final android.widget.EditText input = new android.widget.EditText(host);
        input.setHint("Ex.: poses de luta, armaduras, floresta mágica...");
        input.setText(this.inspirationTopic);
        input.setTextColor(Ui.TEXT);
        input.setHintTextColor(Ui.TEXT_DIM);
        content.addView(input);
        final LinearLayout results = new LinearLayout(host);
        results.setOrientation(1);
        Button search = host.bigButton("Buscar inspiração", true);
        search.setOnClickListener(v -> {
            String topic = input.getText().toString().trim();
            if (topic.isEmpty()) { host.toast("Digite um tópico primeiro."); return; }
            this.inspirationTopic = topic;
            results.removeAllViews();
            String[] ideas = {topic + " referência desenho", topic + " concept art", topic + " pose referência",
                topic + " character design", topic + " anatomia estudo", topic + " paleta de cores",
                topic + " manga referência", topic + " ilustração detalhada"};
            results.addView(host.text("Sugestões para \"" + topic + "\":", 16.0f, Ui.TEXT, true));
            for (String idea : ideas) {
                Button b = host.chip("🔍 " + idea, false);
                b.setOnClickListener(v2 -> {
                    String q = android.net.Uri.encode(idea);
                    host.openUrl("https://www.pinterest.com/search/pins/?q=" + q);
                });
                results.addView(b);
            }
            Button google = host.chip("🌐 Buscar no Google Imagens", false);
            google.setOnClickListener(v2 -> host.openUrl(
                "https://www.google.com/search?tbm=isch&q=" + android.net.Uri.encode(topic)));
            results.addView(google);
        });
        content.addView(search);
        content.addView(results);
        scrollView.addView(content);
        screenLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        host.contentFrame.addView(screenLayout);
    }

    void showHelpTab() {
        host.clearContentFrame();
        LinearLayout screenLayout = host.screenLayout();
        screenLayout.addView(host.tabsHeader());
        ScrollView scrollView = new ElasticScrollView(host);
        host.currentScrollView = scrollView;
        host.applyPendingScroll(scrollView);
        LinearLayout content = new LinearLayout(host);
        content.setOrientation(1);
        content.setPadding(host.dp(16), host.dp(16), host.dp(16), host.dp(32));
        String[][] sections = {
            {"🎨 O que é o VICTOR CRIA", "Seu estúdio de referências de desenho no celular. Funciona quase todo OFFLINE: imagens, pastas, prancheta, livros, cores e perfil ficam salvos no aparelho. Internet só para aulas do YouTube, baixar do Pinterest/redes sociais e verificar atualização."},
            {"🖼️ Aba Imagens", "Todas as suas imagens juntas. Toque para abrir em tela cheia com zoom; no visualizador, deslize o dedo para o lado para passar para a próxima ou anterior (na ordem da grade, também dentro das pastas) — com zoom, arrastar move a imagem. Segure para selecionar várias e enviar para uma pasta ou prancheta, ou excluir."},
            {"📁 Aba Pastas", "Organize referências por tema (anatomia, poses, roupas...). Dentro da pasta: adicione imagens da galeria ou de arquivos, importe uma pasta inteira do celular, baixe do Pinterest colando o link do perfil/álbum, reordene arrastando e selecione várias de uma vez. Grade de 6 colunas (botão Grade alterna o tamanho)."},
            {"📌 Aba Prancheta", "Seu quadro de estudos: monte colagens com as referências. Arraste para mover, pinça para redimensionar, conecte imagens com linhas, adicione notas de texto (toque duplo ou botão ✎ Notas abre uma janela popup embaixo, móvel pelo título e com ✕ para fechar, sem esconder a prancheta) e organize como quiser. O tempo com a prancheta aberta conta como tempo de estudo. Na lista de pranchetas ficam as seções recolhíveis Mascote de pausas e Tempo de estudo (hoje/7 dias/total)."},
            {"📚 Aba Livros", "Importe PDFs de desenho do celular (arquivos ou pasta inteira, sem limite) e leia dentro do app, com capa, número de páginas e marcador de onde parou. No leitor, o botão de leitura abre as opções: página inteira, uma abaixo da outra ou uma ao lado da outra — nos modos contínuos você arrasta e as páginas rolam sem corte, uma atrás da outra (vertical ou horizontal), ou selecionar a página pelo número. O app abre na aba Perfil e as trocas de tela/menu/pasta deslizam e esmaecem rapidinho, na direção de avançar/voltar; no menu ☰, segure um item e arraste para reordenar (fica salvo). Pinça dá zoom (arraste acompanha o dedo, com inércia) e o ＋ mostra/esconde os menus."},
            {"🎬 Aba Aulas", "Pesquise aulas de desenho no YouTube (em português primeiro), favorite as melhores e assista sem sair do app. Vídeo gringo: engrenagem do YouTube → faixa de áudio ou legendas em português."},
            {"🌈 Aba Cores", "Roda de cores com harmonias (complementar, análoga, tríade...), paletas salvas e extrair cores de uma imagem. Logo abaixo das cores da combinação ficam as 🧪 Mesclas desta combinação: quatro quadros com possibilidades de mistura daquelas cores (todas em partes iguais, primeira dobrada, última dobrada e primeira + última), cada um mostrando quais cores foram combinadas, acompanhando ao vivo quando você gira a roda, muda o brilho ou troca a combinação. Na monocromática os quadros não aparecem, pois é só variação tonal da mesma cor. Toque num quadro para copiar o HEX."},
            {"👤 Aba Perfil", "Foto de capa personalizável (botão 🖼️ Capa: galeria do celular, pastas do app ou sites salvos), seu nome e foto, redes sociais dentro do app (Pinterest/Instagram com login salvo, baixar imagens da tela para uma pasta), bancos de referência de desenho, mini player de música, lixeira de 30 dias e backup. O ☰ no canto superior direito abre o submenu da aba em pop-up de canto, com as funções da tela atual e o caminho para as abas do app; Sair do app fica nele, no Perfil (o mascote confirma antes)."},
            {"💾 Aba Backup", "Tudo de backup num lugar só (os botões também continuam no Perfil). Ao exportar ou salvar no Drive você escolhe o escopo: Todos os dados e configurações salva 100% do app (foto/capa de perfil, paletas, pranchetas com os arquivos, pastas, imagens, livros, aulas, sites salvos, tema, ordem do menu, posições dos botões, mascote e tempo de estudo), com as mídias ou na versão leve (ZIP pequeno só com dados e caminhos/URLs — na restauração o app reimporta e baixa as mídias de novo); Apenas mídias salva imagens, livros, pastas e pranchetas com os arquivos; Apenas sites e redes sociais salva links salvos, histórico de fontes, bancos de referência e aulas favoritas (login/senha dos sites não vão no arquivo). Restaurar respeita o escopo: backup parcial mexe só naquela parte e não apaga o resto; o de todos os dados substitui tudo. O botão da pasta do celular salva todos os dados (leve) em Download/VICTOR CRIA, que fica mesmo se desinstalar, e ao abrir o app vazio ele pergunta se quer reinstalar. Na mesma aba fica a nuvem: dá para adicionar VÁRIAS contas Google Drive, escolher em qual salvar e tocar em Salvar backup no Drive quando quiser (nada automático), listar os backups da conta e restaurar. A nuvem já está configurada neste app: é só adicionar sua conta Google e salvar quando quiser. Na mesma seção fica o botão Limpar cache: o cache (miniaturas, páginas de PDF, prancheta e capa) tem teto travado de ~100 MB e despeja o menos usado ao encher, sem perder nada seu; limpar apaga só essas cópias temporárias e avisa quanto liberou."},
            {"🔄 Atualização", "Ao abrir o app e durante o uso, ele procura versão nova e mostra um aviso com o que mudou, chamando você pelo nome. Aceitando, baixa direto para a pasta Downloads, sem navegador, e abre o instalador do Android — só a confirmação final é sua. Instala por cima, sem perder nada. Também dá para verificar na mão em Backup."},
            {"🎨 Loja de temas e Geração por IA", "A loja de temas é uma aba do menu, curta, um botão por função: temas prontos, cores do app, forma, ícones, fonte, pastas, transição de telas, fundo, tela de início e tamanho e saturação; o ☰ dela abre as mesmas funções em submenus e voltar retorna à lista. Em Tamanho e saturação você aumenta ou diminui, em separado, os ícones do menu cascata, os ícones das abas e menus, os ícones dos últimos acessos e a saturação da interface, vendo tudo numa simulação da tela do app em tempo real; imagens, capa, foto e PDF não recebem filtro. Cada escolha vale na hora e mescla com o resto; ícones são independentes do tema. Em Fundo da tela dá para usar imagem da galeria com barra de desfoque, valendo em qualquer tema. Na seção ✨ Geração por IA você escreve o que quer ou envia uma imagem de referência: o pedido vai para a conversa com o Muse, a imagem gerada você instala ali e ela fica guardada na pasta GERAÇÃO POR IA, aplicável como fundo com o mesmo desfoque da galeria. Já vêm fundos pré-instalados. Fontes, ícones e mascotes também podem ser instalados do celular ou de sites livres (só material de licença livre): tudo é validado antes de aplicar, entra no backup completo e pode ser removido. Nos ícones, PNG de fundo transparente tem prioridade e é normalizado para o tamanho padrão, sem moldura; há conjuntos artísticos predefinidos inspirados em Samsung, Xiaomi, Apple, RedMagic, cartão vibrante, neon macinho, vidro colorido de cores análogas mescladas e brilho vibrante de três cores análogas com brilho colorido embaixo. A transição escolhida vale para todas as abas, menus, submenus, diálogos e para a passagem de uma imagem para outra, sempre a 0,80x e sem piscada; em site e PDF quem anima é o retrato da tela anterior, sem mexer na página, que fica onde parou. O avatar é só a sua foto de perfil, parada."},
            {"📤 Compartilhar para o app", "Em qualquer outro app, compartilhe uma imagem ou link para o VICTOR CRIA e ele pergunta em qual pasta guardar (dá para criar a pasta na hora)."},
            {"🗑️ Lixeira", "Com a lixeira ativada (Perfil), excluir manda para lá por 30 dias. Dá para restaurar ou apagar de vez antes do prazo."},
            {"🐸 Mascotes de pausa", "Em Prancheta → Mascote de pausas você escolhe entre a XEREKA e o PATÔNCIO 🦆 — o nome muda junto em todo o app. Ao abrir uma prancheta, o mascote pergunta em quanto tempo lembrar da pausa (água, olhos, alongar), com animação própria para cada fase: setar o tempo, lembrar com café, impaciência ao prolongar e braveza ao adiar demais. Dá para adiar 5/10/20 min ou desativar na Prancheta."},
            {"💡 Aba Inspiração", "Digite um tópico e receba sugestões de busca como norte para procurar nas redes sociais/sites e baixar o que quiser."},
            {"✏️ Cores do meu material e Mesclar", "Na aba Cores, informe marca, modelo/linha e quantidade (busca online mais assertiva) ou fotografe seu material para extrair as cores reais da foto. A roda fica salva com nome e quantidade e funciona offline. No Mesclar: todas as cores da roda ficam em quadrados arredondados para selecionar (também dá para trocar a fonte para a Tabela 800, os kits de material ou qualquer paleta salva). As cores viram camadas com ordem e intensidade, como no simulador da paleta: o resultado mostra a soma de pigmento, a sobreposição na ordem, as quatro possibilidades (partes iguais, primeira dobrada, última dobrada e primeira + última), ajustes de contraste/brilho/saturação, a receita e salvar como paleta. Toque num quadro para copiar o HEX."},
            {"⛶ Gestos da prancheta", "Um dedo move a imagem de lugar. Pinça é só zoom (suave). Dois dedos arrastando juntos passeiam pela tela sem tirar as imagens do lugar. O botão ➕ adiciona imagens das pastas do app, do celular, do Pinterest (ao terminar o download você escolhe quais entram) ou dos sites salvos no Perfil. No canto superior esquerdo, o botão do celular com setas roda a prancheta para paisagem e de volta para retrato, mantendo centro, zoom e edição; sair da prancheta libera a orientação do aparelho."},
            {"🔀 Ordenar dentro da pasta", "Dentro de cada pasta há filtro: Minha ordem, A–Z, Z–A, criação crescente/decrescente e data crescente/decrescente."},
            {"👁️ Botão olho", "O olho ativa a tela cheia em todas as telas do app, escondendo abas e barras para visualizar melhor. Toque de novo para voltar. Janelas popup têm ✕ para fechar."},
            {"➕ Menus escondidos", "No leitor de PDF (Livros), na Prancheta, em Pastas e em Imagens, os menus ficam escondidos para o conteúdo ocupar a tela toda. Toque no botão flutuante ＋ para mostrar e no ✕ para esconder de novo. Arraste o botão para deixar onde quiser: ele fica guardado naquele lugar em cada tela."},
            {"📱 Layout e temas", "Ao abrir, a nova tela inicial mostra a capa esmaecendo sobre o fundo desfocado, a foto de perfil no canto e, no rodapé, Loja de temas à esquerda, menu no centro e Backup à direita: tocar em qualquer um faz o painel de abas descer de cima ocupando quase toda a tela, com o fim transparente mostrando o rodapé transformado em Voltar, Menu e Submenus — toque numa aba para selecionar, de novo (ou no menu) para entrar, e em Submenus para expandir as funções dela; voltar retorna um nível ao hero. Essa tela inicial é o centro do app: voltar da raiz de uma aba retorna a ela, e o ☰, em Abas do app, abre o mesmo painel — o menu antigo só aparece em Reordenar abas, dentro do painel. Dentro do app, a tela inicial continua com capa e foto de perfil, os últimos 4 caminhos acessados (aba, pasta, imagem, PDF, prancheta, cores ou site) para reabrir num toque, sem menu no rodapé: a tela é total, só com o ☰ flutuando no canto superior direito sobre o conteúdo. Ele abre o popup à direita com o fundo desfocado: os submenus da aba em uso à direita e, em paralelo, a cascata só de ícones das outras abas — tocar numa aba vai direto para ela ainda com o menu aberto, e o popup só fecha pelo botão de voltar no fim dele, à esquerda, ou pelo gesto nativo de retorno do aparelho. O ícone de paleta muda as cores do app inteiro (18 temas, cor personalizada com matiz/saturação/exposição e tema por foto: escolha uma foto da galeria ou das pastas do app, ela vira o fundo nítida ou desfocada com barra de nível do borrão, e as cores do app combinam com ela; fica salvo e entra no backup) e os popups e o menu ☰ acompanham o tema, arredondados. O layout se adapta ao tamanho da tela do aparelho."},
            {"🎡 Paletas do usuário e sub-abas de Cores", "Em Cores há sub-abas por tópico: Roda, Paletas salvas, Paletas do usuário, Meu material e Mesclar — tocar numa abre só ela em tela cheia. Em Paletas do usuário, envie a foto da tabela de cores/caixa/anúncio: o app lê e coleta até 800 cores (mesmo tons parecidos), monta a grade numerada estilo tabela de caixa de lápis, pede um nome e salva offline, sem limite de paletas. Também há uma Tabela 800 cores pronta, que dá para salvar como paleta. Tudo entra no backup."},
            {"🔢 Tabela numerada e simulador de mistura", "Em Cores → Paletas do usuário, a grade mostra as cores numeradas em colunas, como na tabela impressa da caixa (a numeração desce por cada coluna). Escolha a fonte: Tabela 800 cores ou uma paleta sua lida de foto. Toque numa ou várias cores para montar as camadas — o selo na grade mostra a ordem de sobreposição. Em Camadas da mistura você reordena com ↑/↓ (ou inverte tudo), remove com ✕ e regula a intensidade de cada camada. Os deslizadores de contraste, brilho e saturação ajustam a prévia. O resultado mostra dois quadros: a soma de pigmento da mistura e a sobreposição sequencial das camadas sobre o papel (a ordem muda o resultado), com a receita pelos números; toque num quadro para copiar o HEX com os ajustes, ou salve o resultado como paleta (entra no backup). É uma noção do resultado: no papel, marca, pressão e camada mudam o tom final."},
            {"🎵 Mini player", "Com música tocando em outro app, um player discreto aparece para pausar e pular de faixa sem sair do VICTOR CRIA. Arraste para mover, recolha na pílula ♪ ou feche no ✕."},
            {"🌐 Sites dentro do app e qualidade máxima", "Navegue nos sites salvos (Pinterest e outros) sem sair do app. Os botões ☰ e ⬇ ficam empilhados no canto inferior direito; o ☰ abre o submenu do site em pop-up de canto, com as funções dele e o caminho para as abas do app. Ao tocar em ⬇, o app rola a pasta/página inteira acumulando todas as imagens (pasta grande leva um tempinho lendo) e abre a grade para selecionar isoladamente ou todas de uma vez, baixando direto para a pasta escolhida. Durante a leitura aparece o botão 🚫 acima deles: tocar nele para a leitura na hora e abre a grade com o que já foi lido, voltando a página pra onde você estava. Ele força a melhor qualidade disponível (Pinterest original, sem cortes do Instagram/Facebook, original do WordPress) e não baixa duplicadas: se a imagem já está numa pasta, ela não entra de novo."},
            {"🔗 Histórico de links", "Guarda a fonte de cada imagem baixada pelos sites, separada por tipo (moda, nudez/gestual, mulher, homem, animais, anime, arte, arquitetura...). A classificação usa o nome da pasta + a URL, então nomear as pastas por tema deixa a separação mais certeira. Toque num link para voltar à fonte dentro do app."},
            {"🔆 Tela sempre ligada", "Com o app aberto, a tela não esmaece nem bloqueia pelo tempo do celular — só apaga quando você bloquear manualmente ou sair. Bom para desenhar com a referência aberta; lembre que gasta mais bateria."}
        };
        content.addView(host.text("❓  Guia de uso", 24.0f, Ui.TEXT, true));
        for (String[] section : sections) {
            TextView title = host.text(section[0], 18.0f, Ui.TEXT, true);
            title.setPadding(0, host.dp(22), 0, host.dp(6));
            content.addView(title);
            content.addView(host.text(section[1], 14.0f, Ui.TEXT_DIM, false));
        }
        scrollView.addView(content);
        screenLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        host.contentFrame.addView(screenLayout);
    }

    void showTrashScreen() {
        int purgeExpiredTrash = host.store.purgeExpiredTrash();
        if (purgeExpiredTrash > 0) {
            StringBuilder sb = new StringBuilder();
            sb.append(purgeExpiredTrash);
            sb.append(purgeExpiredTrash == 1 ? " item completou 30 dias e foi apagado de vez." : " itens completaram 30 dias e foram apagados de vez.");
            host.toast(sb.toString());
        }
        host.clearContentFrame();
        LinearLayout screenLayout = host.screenLayout();
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(host.dp(16), host.dp(14), host.dp(16), host.dp(8));
        Button bigButton = host.bigButton("‹", false);
        bigButton.setTextSize(26.0f);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(host.dp(52), host.dp(52));
        layoutParams.rightMargin = host.dp(10);
        bigButton.setLayoutParams(layoutParams);
        bigButton.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda65
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                m238lambda$showTrashScreen$146$comvictorvictorcriaMainActivity(view);
            }
        });
        linearLayout.addView(bigButton);
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(1);
        linearLayout2.addView(host.text("🗑  Lixeira", 22.0f, Ui.TEXT, true));
        final int trashCount = host.store.trashCount();
        StringBuilder sb2 = new StringBuilder();
        sb2.append(trashCount);
        sb2.append(trashCount == 1 ? " item" : " itens");
        sb2.append(" · apaga de vez depois de 30 dias");
        linearLayout2.addView(host.text(sb2.toString(), 13.0f, Ui.TEXT_DIM, false));
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button trashMenu = host.bigButton("☰", false);
        trashMenu.setTextSize(20.0f);
        LinearLayout.LayoutParams trashMenuLp = new LinearLayout.LayoutParams(host.dp(52), host.dp(52));
        trashMenuLp.leftMargin = host.dp(8);
        trashMenu.setLayoutParams(trashMenuLp);
        trashMenu.setOnClickListener(v -> host.showTabSubmenu());
        linearLayout.addView(trashMenu);
        screenLayout.addView(linearLayout);
        ScrollView scrollView = new ElasticScrollView(host);
        host.currentScrollView = scrollView;
        host.applyPendingScroll(scrollView);
        scrollView.setVerticalScrollBarEnabled(true);
        scrollView.setScrollbarFadingEnabled(false);
        LinearLayout linearLayout3 = new LinearLayout(host);
        linearLayout3.setOrientation(1);
        linearLayout3.setPadding(host.dp(16), host.dp(8), host.dp(16), host.dp(32));
        scrollView.addView(linearLayout3);
        screenLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        linearLayout3.addView(host.text("Restaurar devolve ao lugar de origem.", 13.0f, Ui.TEXT_DIM, false));
        List<ViewHolders.TrashRow> trashRows = trashRows();
        if (trashRows.isEmpty()) {
            linearLayout3.addView(host.emptyMessage("A lixeira está vazia.\n\n".concat(host.store.trashEnabled ? "Quando você excluir uma imagem, pasta, prancheta ou livro, ele fica aqui por 30 dias antes de apagar de vez." : "A lixeira está desativada no Perfil: excluir apaga definitivamente na hora.")));
        } else {
            Iterator<ViewHolders.TrashRow> it = trashRows.iterator();
            while (it.hasNext()) {
                linearLayout3.addView(trashRowView(it.next()));
            }
        }
        host.contentFrame.addView(screenLayout);
    }

    LinearLayout trashRowView(final ViewHolders.TrashRow trashRow) {
        LinearLayout linearLayout = new LinearLayout(host);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackground(host.roundedBg(Ui.SURFACE, 16));
        linearLayout.setPadding(host.dp(10), host.dp(10), host.dp(10), host.dp(10));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = host.dp(10);
        linearLayout.setLayoutParams(layoutParams);
        FrameLayout frameLayout = new FrameLayout(host);
        frameLayout.setBackground(host.roundedBg(Ui.SURFACE_ALT, 12));
        frameLayout.setLayoutParams(new LinearLayout.LayoutParams(host.dp(64), host.dp(64)));
        TextView text = host.text(trashRow.emoji, 26.0f, Ui.TEXT_DIM, false);
        text.setGravity(17);
        frameLayout.addView(text, new FrameLayout.LayoutParams(-1, -1));
        ImageView imageView = new ImageView(host);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        frameLayout.addView(imageView, new FrameLayout.LayoutParams(-1, -1));
        if (trashRow.thumbImage != null) {
            host.loadThumbInto(imageView, trashRow.thumbImage);
        } else if (trashRow.thumbBook != null) {
            host.loadBookThumbInto(imageView, text, trashRow.thumbBook);
        }
        linearLayout.addView(frameLayout);
        LinearLayout linearLayout2 = new LinearLayout(host);
        linearLayout2.setOrientation(1);
        linearLayout2.setPadding(host.dp(12), 0, host.dp(8), 0);
        TextView text2 = host.text(trashRow.title, 16.0f, Ui.TEXT, true);
        text2.setSingleLine(true);
        text2.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout2.addView(text2);
        TextView text3 = host.text(trashRow.subtitle, 12.0f, Ui.TEXT_DIM, false);
        text3.setPadding(0, host.dp(3), 0, host.dp(8));
        linearLayout2.addView(text3);
        LinearLayout linearLayout3 = new LinearLayout(host);
        linearLayout3.setOrientation(0);
        Button chip = host.chip("↩ Restaurar", true);
        chip.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda41
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                host.m265lambda$trashRowView$149$comvictorvictorcriaMainActivity(trashRow, view);
            }
        });
        linearLayout3.addView(chip);
        Button chip2 = host.chip("Excluir de vez", false);
        chip2.setTextColor(Ui.DANGER);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, host.touchDp(38));
        layoutParams2.leftMargin = host.dp(8);
        chip2.setLayoutParams(layoutParams2);
        chip2.setOnClickListener(new View.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda42
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                host.m267lambda$trashRowView$151$comvictorvictorcriaMainActivity(trashRow, view);
            }
        });
        linearLayout3.addView(chip2);
        linearLayout2.addView(linearLayout3);
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        return linearLayout;
    }

    List<ViewHolders.TrashRow> trashRows() {
        ArrayList arrayList = new ArrayList();
        Map<String, Store.ImageItem> imageIndex = host.store.imageIndex();
        Iterator<Store.TrashImage> it = host.store.trashImages.iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            final Store.TrashImage next = it.next();
            ViewHolders.TrashRow trashRow = new ViewHolders.TrashRow();
            trashRow.deletedAt = next.deletedAt;
            trashRow.emoji = "🖼";
            trashRow.thumbImage = next.item;
            trashRow.title = next.item.hasTitle() ? next.item.title.trim() : next.item.hasNote() ? next.item.note.trim().split("\n")[0] : "Imagem";
            trashRow.subtitle = trashSubtitle("Imagem da pasta \"" + next.topicName + "\"", next.deletedAt);
            trashRow.restore = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda69
                @Override // java.lang.Runnable
                public final void run() {
                    host.m268lambda$trashRows$137$comvictorvictorcriaMainActivity(next);
                }
            };
            trashRow.restoreToast = "Imagem restaurada para \"" + next.topicName + "\".";
            trashRow.deletePermanently = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda70
                @Override // java.lang.Runnable
                public final void run() {
                    host.m269lambda$trashRows$138$comvictorvictorcriaMainActivity(next);
                }
            };
            arrayList.add(trashRow);
        }
        Iterator<Store.TrashTopic> it2 = host.store.trashTopics.iterator();
        while (true) {
            String str = " imagem";
            if (!it2.hasNext()) {
                break;
            }
            final Store.TrashTopic next2 = it2.next();
            ViewHolders.TrashRow trashRow2 = new ViewHolders.TrashRow();
            trashRow2.deletedAt = next2.deletedAt;
            trashRow2.emoji = "📁";
            if (!next2.topic.images.isEmpty()) {
                trashRow2.thumbImage = next2.topic.images.get(0);
            }
            trashRow2.title = next2.topic.name;
            StringBuilder sb = new StringBuilder("Pasta com ");
            sb.append(next2.topic.images.size());
            if (next2.topic.images.size() != 1) {
                str = " imagens";
            }
            sb.append(str);
            trashRow2.subtitle = trashSubtitle(sb.toString(), next2.deletedAt);
            trashRow2.restore = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda71
                @Override // java.lang.Runnable
                public final void run() {
                    host.m270lambda$trashRows$139$comvictorvictorcriaMainActivity(next2);
                }
            };
            trashRow2.restoreToast = "Pasta \"" + next2.topic.name + "\" restaurada.";
            trashRow2.deletePermanently = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda72
                @Override // java.lang.Runnable
                public final void run() {
                    host.m271lambda$trashRows$140$comvictorvictorcriaMainActivity(next2);
                }
            };
            arrayList.add(trashRow2);
        }
        for (final Store.TrashBoard trashBoard : host.store.trashBoards) {
            ViewHolders.TrashRow trashRow3 = new ViewHolders.TrashRow();
            trashRow3.deletedAt = trashBoard.deletedAt;
            trashRow3.emoji = "📌";
            Iterator<Store.BoardItem> it3 = trashBoard.board.items.iterator();
            while (true) {
                if (!it3.hasNext()) {
                    break;
                }
                Store.ImageItem imageItem = imageIndex.get(it3.next().imageId);
                if (imageItem != null) {
                    trashRow3.thumbImage = imageItem;
                    break;
                }
            }
            trashRow3.title = trashBoard.board.name;
            StringBuilder sb2 = new StringBuilder("Prancheta com ");
            sb2.append(trashBoard.board.items.size());
            sb2.append(trashBoard.board.items.size() == 1 ? " imagem" : " imagens");
            trashRow3.subtitle = trashSubtitle(sb2.toString(), trashBoard.deletedAt);
            trashRow3.restore = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda73
                @Override // java.lang.Runnable
                public final void run() {
                    host.m272lambda$trashRows$141$comvictorvictorcriaMainActivity(trashBoard);
                }
            };
            trashRow3.restoreToast = "Prancheta \"" + trashBoard.board.name + "\" restaurada.";
            trashRow3.deletePermanently = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda74
                @Override // java.lang.Runnable
                public final void run() {
                    host.m273lambda$trashRows$142$comvictorvictorcriaMainActivity(trashBoard);
                }
            };
            arrayList.add(trashRow3);
        }
        for (final Store.TrashBook trashBook : host.store.trashBooks) {
            ViewHolders.TrashRow trashRow4 = new ViewHolders.TrashRow();
            trashRow4.deletedAt = trashBook.deletedAt;
            trashRow4.emoji = "📕";
            trashRow4.thumbBook = trashBook.book;
            trashRow4.title = trashBook.book.title;
            trashRow4.subtitle = trashSubtitle("Livro PDF", trashBook.deletedAt);
            trashRow4.restore = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda75
                @Override // java.lang.Runnable
                public final void run() {
                    host.m274lambda$trashRows$143$comvictorvictorcriaMainActivity(trashBook);
                }
            };
            trashRow4.restoreToast = "Livro restaurado para a biblioteca.";
            trashRow4.deletePermanently = new Runnable() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda76
                @Override // java.lang.Runnable
                public final void run() {
                    host.m275lambda$trashRows$144$comvictorvictorcriaMainActivity(trashBook);
                }
            };
            arrayList.add(trashRow4);
        }
        Collections.sort(arrayList, Comparator.comparingLong(new ToLongFunction() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda77
            @Override // java.util.function.ToLongFunction
            public final long applyAsLong(Object obj) {
                long j;
                j = ((ViewHolders.TrashRow) obj).deletedAt;
                return j;
            }
        }).reversed());
        return arrayList;
    }

    String trashSubtitle(String str, long j) {
        return ProfileViews.trashSubtitle(str, j);
    }

    void m238lambda$showTrashScreen$146$comvictorvictorcriaMainActivity(View view) {
        host.hierarchicalBack(() -> {
            host.trashOpen = false;
            host.tab = MainActivity.TAB_PROFILE;
            host.render();
        });
    }

    void m239lambda$showTrashScreen$147$comvictorvictorcriaMainActivity(DialogInterface dialogInterface, int i) {
        int emptyTrash = host.store.emptyTrash();
        host.render();
        StringBuilder sb = new StringBuilder("Lixeira esvaziada (");
        sb.append(emptyTrash);
        sb.append(emptyTrash == 1 ? " item)." : " itens).");
        host.toast(sb.toString());
    }

    void m240lambda$showTrashScreen$148$comvictorvictorcriaMainActivity(int i, View view) {
        host.themedDialog().setTitle("Esvaziar a lixeira?").setMessage("Todos os " + i + " itens serão apagados definitivamente, sem volta.").setPositiveButton("Esvaziar", new DialogInterface.OnClickListener() { // from class: com.victor.victorcria.MainActivity$$ExternalSyntheticLambda54
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                m239lambda$showTrashScreen$147$comvictorvictorcriaMainActivity(dialogInterface, i2);
            }
        }).setNegativeButton("Cancelar", (DialogInterface.OnClickListener) null).show();
    }
}
