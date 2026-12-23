package com.victor.victorcria;

/**
 * Catálogo de funções do app para pacotes de ícones (puro,
 * testável sem aparelho): cada glifo/função tem identificação
 * (chave = id da função), semântica, termos de busca pt/en e o
 * ícone RELACIONADO em cada conjunto livre pré-configurado
 * (Lucide, Tabler, Phosphor, Iconify/Material, Solar e os
 * artísticos/coloridos Fluent Color e Fluent Emoji Flat — licença livre,
 * nada proprietário). Função sem equivalente relacionado num
 * conjunto fica sem nome ("-"): o pacote cai para o desenho
 * atual naquela função, nunca troca por desenho sem relação
 * (ex.: fechar é X em todos; exclamação é só do aviso).
 * Nomes conferidos na API do Iconify em 2026-12-19.
 */
final class IconCatalog {
    private IconCatalog() { }

    static final int SET_LUCIDE = 0;
    static final int SET_TABLER = 1;
    static final int SET_PHOSPHOR = 2;
    static final int SET_ICONIFY = 3;
    static final int SET_SOLAR = 4;
    static final int SET_FLUENT_COLOR = 5;
    static final int SET_FLUENT_EMOJI = 6;
    static final int SET_COUNT = 7;

    /** Conjunto livre pré-configurado: nome, licença, prefixo na
     *  API do Iconify e site para buscar por função. */
    static final class IconSet {
        final String label, license, prefix, homeUrl, attribution;
        IconSet(String label, String license, String prefix, String homeUrl) {
            this(label, license, prefix, homeUrl, "");
        }
        IconSet(String label, String license, String prefix, String homeUrl,
                String attribution) {
            this.label = label; this.license = license;
            this.prefix = prefix; this.homeUrl = homeUrl;
            this.attribution = attribution;
        }
    }

    static final IconSet[] SETS = {
        new IconSet("Lucide", "ISC", "lucide", "https://lucide.dev/icons/"),
        new IconSet("Tabler", "MIT", "tabler", "https://tabler.io/icons"),
        new IconSet("Phosphor", "MIT", "ph", "https://phosphoricons.com/"),
        new IconSet("Iconify (Material)", "Apache 2.0", "mdi",
                "https://icon-sets.iconify.design/"),
        // Solar: CC BY 4.0 exige atribuição — registrada aqui, na
        // descrição do pacote instalado e em ICONES-INSTALAVEIS.md.
        new IconSet("Solar", "CC BY 4.0", "solar",
                "https://icon-sets.iconify.design/solar/",
                "Solar Icon Set por 480 Design (CC BY 4.0)"),
        // Artísticos/coloridos (inspiração Xiaomi, sem copiar
        // proprietário): ilustrados, MIT da Microsoft.
        new IconSet("Fluent Color (artístico)", "MIT", "fluent-color",
                "https://icon-sets.iconify.design/fluent-color/"),
        new IconSet("Fluent Emoji (artístico)", "MIT", "fluent-emoji-flat",
                "https://icon-sets.iconify.design/fluent-emoji-flat/"),
    };

    static final class Entry {
        final String key, label, semantic, termsPt, termsEn;
        /** Nome do ícone relacionado por conjunto ("-" = sem
         *  equivalente: fica o desenho atual da função). */
        final String[] names;
        Entry(String key, String label, String semantic,
              String termsPt, String termsEn, String[] names) {
            this.key = key; this.label = label; this.semantic = semantic;
            this.termsPt = termsPt; this.termsEn = termsEn;
            this.names = names;
        }
    }

    private static Entry e(String key, String label, String semantic,
                           String pt, String en,
                           String lucide, String tabler,
                           String phosphor, String iconify, String solar,
                           String fluentColor, String fluentEmoji) {
        return new Entry(key, label, semantic, pt, en,
                new String[]{lucide, tabler, phosphor, iconify, solar,
                        fluentColor, fluentEmoji});
    }

    static final Entry[] ENTRIES = {
        e("imagem", "Imagem", "abrir e identificar imagens", "foto imagem galeria", "image photo picture gallery", "image", "photo", "image", "image", "gallery-bold", "image-24", "framed-picture"),
        e("pasta", "Pasta", "pastas de imagens e livros", "pasta diretório", "folder directory", "folder", "folder", "folder", "folder", "folder-bold", "-", "file-folder"),
        e("prancheta", "Prancheta", "quadro de referências e desenho", "prancheta quadro cavalete", "board easel presentation", "presentation", "presentation", "presentation", "presentation", "presentation-graph-bold", "board-24", "artist"),
        e("livro", "Livro / PDF", "livros e leitura", "livro leitura pdf", "book reading pdf", "book-open", "book", "book-open", "book", "book-bold", "book-open-24", "open-book"),
        e("play", "Reproduzir", "tocar aula ou vídeo", "tocar reproduzir vídeo", "play video lesson", "play", "play", "play", "play", "play-bold", "-", "play-button"),
        e("paleta", "Paleta", "paleta de cores", "paleta cores pintura", "palette colors paint", "palette", "palette", "palette", "palette", "palette-bold", "paint-brush-24", "artist-palette"),
        e("perfil", "Perfil", "perfil e conta do usuário", "perfil conta usuário", "profile account user", "user", "user", "user", "account", "user-bold", "person-24", "bust-in-silhouette"),
        e("ideia", "Ideia", "ideia e inspiração", "ideia inspiração lâmpada", "idea inspiration lightbulb", "lightbulb", "bulb", "lightbulb", "lightbulb", "lightbulb-bold", "lightbulb-24", "light-bulb"),
        e("ajuda", "Ajuda", "ajuda e como usar", "ajuda dúvida pergunta", "help question", "circle-help", "help-circle", "question", "help-circle", "question-circle-bold", "question-circle-24", "red-question-mark"),
        e("link", "Link", "links e sites salvos", "link endereço", "link url", "link", "link", "link", "link", "link-bold", "link-24", "link"),
        e("salvar", "Salvar", "salvar e backup", "salvar guardar backup", "save backup floppy", "save", "device-floppy", "floppy-disk", "content-save", "diskette-bold", "-", "floppy-disk"),
        e("nuvem", "Nuvem", "nuvem e Drive", "nuvem drive", "cloud drive", "cloud", "cloud", "cloud", "cloud", "cloud-bold", "cloud-24", "cloud"),
        e("baixar", "Baixar", "baixar e importar", "baixar download importar", "download import", "download", "download", "download-simple", "download", "download-minimalistic-bold", "-", "inbox-tray"),
        e("enviar", "Enviar", "enviar e exportar", "enviar exportar upload", "upload export send", "upload", "upload", "upload-simple", "upload", "upload-minimalistic-bold", "send-24", "outbox-tray"),
        e("lixeira", "Excluir", "excluir e lixeira", "excluir apagar lixeira", "delete trash remove", "trash-2", "trash", "trash", "delete", "trash-bin-trash-bold", "-", "wastebasket"),
        e("buscar", "Buscar", "buscar e pesquisar", "buscar pesquisar lupa", "search magnifying glass", "search", "search", "magnifying-glass", "magnify", "magnifier-bold", "search-visual-24", "magnifying-glass-tilted-left"),
        e("camera", "Câmera", "fotografar e câmera", "câmera fotografar foto", "camera photo", "camera", "camera", "camera", "camera", "camera-bold", "camera-24", "camera"),
        e("musica", "Música", "música e áudio", "música áudio som", "music audio sound", "music", "music", "music-note", "music", "music-note-bold", "-", "musical-notes"),
        e("relogio", "Relógio", "tempo e horário", "relógio tempo horário", "clock time", "clock", "clock", "clock", "clock", "clock-circle-bold", "clock-24", "alarm-clock"),
        e("escudo", "Segurança", "segurança e proteção", "escudo segurança proteção", "shield security protection", "shield", "shield", "shield-check", "shield", "shield-bold", "shield-24", "shield"),
        e("olho", "Ver", "ver e tela cheia", "olho ver visualizar", "eye view watch", "eye", "eye", "eye", "eye", "eye-bold", "-", "eye"),
        e("menu", "Menu", "menu de funções e abas", "menu opções lista", "menu list options", "menu", "menu", "list", "menu", "hamburger-menu-bold", "apps-list-24", "-"),
        e("fechar", "Fechar", "fechar janela ou diálogo (X, nunca exclamação)", "fechar x sair da janela", "close x dismiss", "x", "x", "x", "close", "close-bold", "dismiss-circle-24", "cross-mark"),
        e("mais", "Adicionar", "adicionar e criar novo", "adicionar novo mais", "add new plus create", "plus", "plus", "plus", "plus", "add-bold", "add-circle-24", "plus"),
        e("confirmar", "Confirmar", "confirmar e concluir", "confirmar ok concluir", "check confirm done ok", "check", "check", "check", "check", "check-circle-bold", "checkmark-circle-24", "check-mark-button"),
        e("estrela", "Favorito", "favoritar e destaque", "estrela favorito", "star favorite", "star", "star", "star", "star", "star-bold", "star-24", "star"),
        e("globo", "Sites / web", "sites e navegação web", "globo sites web mundo", "globe web world sites", "globe", "world", "globe", "earth", "global-bold", "globe-24", "globe-with-meridians"),
        e("pin", "Fixar", "fixar item", "fixar alfinete pin", "pin fix", "pin", "pin", "push-pin", "pin", "pin-bold", "pin-24", "pushpin"),
        e("frasco", "Mesclar", "mesclar cores e laboratório", "frasco mesclar mistura laboratório", "flask mix laboratory", "flask-conical", "flask", "flask", "flask", "test-tube-bold", "-", "test-tube"),
        e("roda_cores", "Roda de cores", "roda e amostras de cor", "roda de cores amostras", "color wheel swatch", "-", "color-swatch", "-", "palette-swatch", "palette-round-bold", "-", "artist-palette"),
        e("lapis", "Editar", "editar, renomear e notas", "editar lápis renomear", "edit pencil rename", "pencil", "pencil", "pencil-simple", "pencil", "pen-bold", "edit-24", "pencil"),
        e("grade", "Grade", "grade de imagens", "grade quadriculado miniaturas", "grid layout thumbnails", "layout-grid", "layout-grid", "squares-four", "view-grid", "widget-bold", "apps-24", "-"),
        e("sair", "Sair", "sair do app", "sair encerrar", "logout exit sign out", "log-out", "logout", "sign-out", "logout", "logout-bold", "-", "door"),
        e("atualizar", "Atualizar", "atualizar e recarregar", "atualizar recarregar renovar", "refresh reload update", "refresh-cw", "refresh", "arrows-clockwise", "refresh", "refresh-bold", "arrow-sync-24", "counterclockwise-arrows-button"),
        e("aviso", "Aviso", "aviso e atenção (exclamação é aqui)", "aviso atenção alerta", "warning alert attention", "triangle-alert", "alert-triangle", "warning", "alert", "danger-bold", "warning-24", "warning"),
        e("brilho", "Brilho / limpar", "brilho e limpar cache", "brilho faísca limpar", "sparkles shine clean", "sparkles", "sparkles", "sparkle", "shimmer", "stars-bold", "bot-sparkle-24", "sparkles"),
        e("alvo", "Alvo / foco", "foco e meta", "alvo foco meta mira", "target focus goal crosshair", "target", "target", "crosshair", "target", "target-bold", "-", "bullseye"),
        e("roupa", "Roupa", "roupa e vestuário", "roupa camiseta vestuário", "shirt clothing t-shirt", "shirt", "shirt", "t-shirt", "tshirt-crew", "t-shirt-bold", "-", "t-shirt"),
        e("pata", "Animal", "animal e pata", "pata animal", "paw animal pet", "paw-print", "paw", "paw-print", "paw", "paw-bold", "animal-paw-print-24", "paw-prints"),
        e("predio", "Prédio / cidade", "prédio e cidade", "prédio cidade edifício", "building city", "building-2", "building", "buildings", "office-building", "buildings-bold", "building-24", "office-building"),
        e("caixa", "Caixa", "caixa e pacote", "caixa pacote", "box package", "package", "box", "package", "package", "box-bold", "-", "package"),
        e("celular", "Celular", "celular e aparelho", "celular telefone aparelho", "smartphone mobile phone", "smartphone", "device-mobile", "device-mobile", "cellphone", "smartphone-bold", "phone-24", "mobile-phone"),
        e("ajustes", "Ajustes", "ajustes e controles", "ajustes controles deslizantes", "sliders adjustments controls", "sliders-horizontal", "adjustments", "sliders-horizontal", "tune", "tuning-2-bold", "options-24", "control-knobs"),
        e("grafico", "Gráfico", "gráfico e estatísticas", "gráfico estatísticas barras", "chart graph statistics bars", "chart-column", "chart-bar", "chart-bar", "chart-bar", "chart-square-bold", "data-bar-vertical-ascending-24", "bar-chart"),
        e("camadas", "Camadas", "camadas sobrepostas", "camadas pilha", "layers stack", "layers", "stack", "stack", "layers", "layers-bold", "-", "-"),
        e("coracao", "Coração", "coração e favoritar", "coração favorito amor", "heart favorite love", "heart", "heart", "heart", "heart", "heart-bold", "heart-24", "red-heart"),
        e("cadeado", "Bloqueado", "bloqueado e privado", "cadeado bloqueado privado", "lock locked private", "lock", "lock", "lock", "lock", "lock-bold", "lock-closed-24", "locked"),
        e("engrenagem", "Configurações", "configurações do app", "engrenagem configurações ajustes", "settings gear cog", "settings", "settings", "gear", "cog", "settings-bold", "settings-24", "gear"),
        e("voltar", "Voltar", "voltar à tela anterior", "voltar retornar anterior", "back chevron left return", "chevron-left", "chevron-left", "caret-left", "chevron-left", "alt-arrow-left-bold", "-", "left-arrow"),
        e("cima", "Subir", "subir e mover para cima", "subir cima seta", "arrow up move up", "arrow-up", "arrow-up", "arrow-up", "arrow-up", "arrow-up-bold", "-", "up-arrow"),
        e("baixo", "Descer", "descer e mover para baixo", "descer baixo seta", "arrow down move down", "arrow-down", "arrow-down", "arrow-down", "arrow-down", "arrow-down-bold", "-", "down-arrow"),
        e("compartilhar", "Compartilhar", "compartilhar item ou link", "compartilhar enviar para", "share send to", "share-2", "share", "share-network", "share-variant", "share-bold", "share-android-24", "-"),
        e("sapo", "Sapo", "sapo (mascote Xereka) — sem equivalente livre, fica o desenho atual", "sapo xereka", "frog", "-", "-", "-", "-", "-", "-", "frog"),
        e("pato", "Pato", "pato (mascote Patôncio)", "pato patôncio", "duck", "-", "-", "-", "duck", "-", "-", "duck"),
        e("adulto", "Adulto 18+", "conteúdo adulto 18+", "adulto 18 mais", "adult 18 plus rating", "-", "rating-18-plus", "-", "-", "-", "-", "no-one-under-eighteen"),
        e("rosto", "Rosto", "rosto e expressão", "rosto sorriso expressão", "face smile expression", "smile", "mood-smile", "smiley", "emoticon-happy", "smile-circle-bold", "-", "slightly-smiling-face"),
        e("corpo", "Corpo", "corpo e pose", "corpo pose pessoa em pé", "body pose person standing", "person-standing", "man", "person", "human", "body-bold", "person-24", "person-standing"),
        e("mao", "Mão", "mão e gesto", "mão gesto toque", "hand gesture touch", "hand", "hand-click", "hand", "hand", "-", "-", "raised-hand"),
        e("osso", "Osso", "osso e anatomia", "osso anatomia esqueleto", "bone anatomy skeleton", "bone", "bone", "bone", "bone", "bone-bold", "-", "bone"),
        e("mulher", "Mulher", "figura feminina", "mulher feminino", "woman female", "-", "woman", "gender-female", "human-female", "women-bold", "-", "woman"),
        e("homem", "Homem", "figura masculina", "homem masculino", "man male", "-", "man", "gender-male", "human-male", "men-bold", "-", "man"),
        e("calendario", "Calendário", "calendário e data", "calendário data dia", "calendar date day", "calendar", "calendar", "calendar", "calendar", "calendar-bold", "calendar-24", "calendar"),
        e("parar", "Parar", "parar e bloqueado", "parar proibido bloqueado", "stop ban prohibit blocked", "ban", "ban", "prohibit", "cancel", "forbidden-bold", "-", "prohibited"),
        e("pontos", "Mais opções", "mais opções do item", "pontos mais opções menu", "dots more options vertical", "ellipsis-vertical", "dots-vertical", "dots-three-vertical", "dots-vertical", "menu-dots-bold", "chat-more-24", "-"),
        e("expandir", "Expandir", "expandir e tela cheia", "expandir tela cheia maximizar", "expand fullscreen maximize", "maximize", "maximize", "corners-out", "fullscreen", "full-screen-bold", "-", "-"),
        e("nota", "Nota", "nota e texto", "nota texto lembrete", "note text sticky note", "sticky-note", "note", "note", "note-text", "notes-bold", "notebook-24", "memo"),
        e("abrir", "Abrir externo", "abrir fora do app", "abrir externo link externo", "external link open outside", "external-link", "external-link", "arrow-square-out", "open-in-new", "arrow-right-up-bold", "-", "up-right-arrow"),
        e("ordenar", "Ordenar", "ordenar itens", "ordenar classificação", "sort order arrows", "arrow-up-down", "arrows-sort", "arrows-down-up", "sort", "sort-vertical-bold", "-", "up-down-arrow"),
        e("pausar", "Pausar", "pausar reprodução", "pausar pausa", "pause player", "pause", "player-pause", "pause", "pause", "pause-bold", "-", "pause-button"),
        e("anime", "Anime", "anime e cultura japonesa", "anime mangá japão torii", "anime manga japan torii", "-", "torii", "-", "-", "-", "-", "shinto-shrine"),
        e("anterior", "Anterior", "item ou faixa anterior", "anterior voltar faixa", "skip back previous", "skip-back", "player-skip-back", "skip-back", "skip-previous", "skip-previous-bold", "-", "last-track-button"),
        e("proximo", "Próximo", "próximo item ou faixa", "próximo avançar faixa", "skip forward next", "skip-forward", "player-skip-forward", "skip-forward", "skip-next", "skip-next-bold", "-", "next-track-button"),
        e("chevron", "Recolher / expandir", "recolher e expandir seção", "chevron seta para baixo", "chevron down caret", "chevron-down", "chevron-down", "caret-down", "chevron-down", "alt-arrow-down-bold", "-", "down-arrow"),
        e("tema", "Loja de temas", "aparência e tema do app (loja de temas)", "loja temas aparência pincel", "theme store appearance paintbrush", "paintbrush", "brush", "paint-brush", "format-paint", "paint-roller-bold", "paint-brush-24", "paintbrush"),
        e("rodar_paisagem", "Rodar / paisagem", "rodar a prancheta para paisagem ou retrato", "rodar girar paisagem retrato tela", "rotate landscape portrait screen rotation", "rotate-cw", "rotate-clockwise", "arrows-counter-clockwise", "screen-rotation", "-", "-", "-"),
        e("inicio", "Tela inicial", "voltar a tela inicial do app (casinha)", "inicio casa home tela inicial", "home house start", "house", "home", "house", "home", "-", "-", "-"),
    };


    static Entry entryForKey(String key) {
        if (key == null) return null;
        for (Entry e : ENTRIES) if (key.equals(e.key)) return e;
        return null;
    }

    /** Nome do ícone relacionado da função no conjunto, ou null se
     *  o conjunto não tem equivalente (fica o desenho atual). */
    static String iconName(int set, Entry entry) {
        if (entry == null || set < 0 || set >= SET_COUNT) return null;
        String name = entry.names[set];
        return name == null || name.equals("-") || name.isEmpty()
                ? null : name;
    }

    /** Quantas funções do app o conjunto cobre com ícone relacionado. */
    static int coverage(int set) {
        int n = 0;
        for (Entry e : ENTRIES) if (iconName(set, e) != null) n++;
        return n;
    }

    /** URL de download do SVG relacionado (só a API do Iconify,
     *  https): o app baixa, valida e rasteriza — nada manual. */
    static String downloadUrl(int set, Entry entry) {
        String name = iconName(set, entry);
        if (name == null) return null;
        return "https://api.iconify.design/" + SETS[set].prefix
                + "/" + name + ".svg";
    }

    static boolean isAllowedDownloadUrl(String url) {
        return url != null && url.startsWith("https://api.iconify.design/")
                && url.endsWith(".svg");
    }

    /** Página do ícone relacionado no site do conjunto (ou busca já
     *  filtrada pelo termo em inglês da função, se sem equivalente). */
    static String siteUrl(int set, Entry entry) {
        String name = iconName(set, entry);
        String term = encode(entry.termsEn.split(" ")[0]);
        switch (set) {
            case SET_LUCIDE:
                return name != null ? "https://lucide.dev/icons/" + name
                        : "https://lucide.dev/icons/?search=" + term;
            case SET_TABLER:
                return name != null ? "https://tabler.io/icons/icon/" + name
                        : "https://tabler.io/icons?search=" + term;
            case SET_PHOSPHOR:
                return "https://phosphoricons.com/?q="
                        + (name != null ? encode(name.replace('-', ' ')) : term);
            case SET_FLUENT_COLOR:
                return name != null
                        ? "https://icon-sets.iconify.design/fluent-color/"
                                + name + "/"
                        : "https://icon-sets.iconify.design/fluent-color/?query="
                                + term;
            case SET_FLUENT_EMOJI:
                return name != null
                        ? "https://icon-sets.iconify.design/fluent-emoji-flat/"
                                + name + "/"
                        : "https://icon-sets.iconify.design/fluent-emoji-flat/?query="
                                + term;
            case SET_SOLAR:
                return name != null
                        ? "https://icon-sets.iconify.design/solar/" + name + "/"
                        : "https://icon-sets.iconify.design/solar/?query=" + term;
            default:
                return name != null
                        ? "https://icon-sets.iconify.design/mdi/" + name + "/"
                        : "https://icon-sets.iconify.design/?query=" + term;
        }
    }

    /** Site de ícones (contexto em que "baixar imagens da tela"
     *  confundiria: os desenhos são ícones, ignorados pela coleta).
     *  Host exato ou caminho de ícones dos conjuntos livres. */
    static boolean isIconSiteUrl(String url) {
        if (url == null) return false;
        String u = url.toLowerCase(java.util.Locale.ROOT);
        return u.contains("://icon-sets.iconify.design/")
                || u.contains("://lucide.dev/icons")
                || u.contains("://tabler.io/icons")
                || u.contains("://phosphoricons.com")
                || u.contains("://solar-icons.vercel.app");
    }

    /** Candidatos a ícone numa página de site de ícones: href/src,
     *  data-src e srcset (aspas simples ou duplas), só SVG/PNG/WebP/
     *  ICO, sem duplicar e na ordem da página. PNG de fundo
     *  transparente entra igual ao SVG — quem valida a
     *  transparência e normaliza o tamanho é a instalação. */
    static java.util.List<String> iconCandidatesFromHtml(String html) {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (html == null) return out;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                "(?:href|src|data-src|data-lazy-src|data-original|content)"
                        + "\\s*=\\s*(?:\"([^\"]+)\"|'([^']+)')",
                java.util.regex.Pattern.CASE_INSENSITIVE).matcher(html);
        while (m.find() && out.size() < 800) {
            addCandidate(out, m.group(1) != null ? m.group(1) : m.group(2));
        }
        java.util.regex.Matcher ss = java.util.regex.Pattern.compile(
                "(?:srcset|data-srcset)\\s*=\\s*(?:\"([^\"]+)\"|'([^']+)')",
                java.util.regex.Pattern.CASE_INSENSITIVE).matcher(html);
        while (ss.find() && out.size() < 800) {
            String value = ss.group(1) != null ? ss.group(1) : ss.group(2);
            if (value == null) continue;
            for (String part : value.split(",")) {
                String url = part.trim().split("\\s+")[0];
                addCandidate(out, url);
            }
        }
        return out;
    }

    private static void addCandidate(java.util.List<String> out, String raw) {
        if (raw == null) return;
        String url = raw.trim().replace("&amp;", "&");
        String path = url.split("[?#]")[0].toLowerCase(java.util.Locale.ROOT);
        if (!(path.endsWith(".png") || path.endsWith(".svg")
                || path.endsWith(".webp") || path.endsWith(".ico"))) return;
        if (!out.contains(url)) out.add(url);
    }

    /** Prioridade na busca online: PNG transparente primeiro (o
     *  refinamento pedido), depois SVG/WebP/ICO da mesma função. */
    static int candidatePriority(String url) {
        String path = url == null ? ""
                : url.split("[?#]")[0].toLowerCase(java.util.Locale.ROOT);
        if (path.endsWith(".png")) return 0;
        if (path.endsWith(".svg")) return 1;
        if (path.endsWith(".webp")) return 2;
        if (path.endsWith(".ico")) return 3;
        return 4;
    }

    /** Mapeia nome de arquivo baixado (ZIP comum, SVG/PNG solto ou
     *  pasta de ícones) para a função do app, pelo significado:
     *  chave da função, nome do ícone nos conjuntos livres ou termo
     *  pt/en exato. Ambíguo ou sem relação devolve null — nunca
     *  entra desenho nada a ver (ex.: exclamação não vira fechar). */
    static String keyForFileName(String fileName) {
        if (fileName == null) return null;
        String base = fileName.split("[?#]")[0].replace('\\', '/');
        try {
            base = java.net.URLDecoder.decode(base, "UTF-8");
        } catch (Exception ignored) { }
        int slash = base.lastIndexOf('/');
        if (slash >= 0) base = base.substring(slash + 1);
        int dot = base.lastIndexOf('.');
        if (dot > 0) base = base.substring(0, dot);
        String norm = normalizeName(base);
        if (norm.isEmpty()) return null;
        // tamanhos/estilos comuns no fim, repetidos: folder-24,
        // ic-close-bold, folder-transparent-png, folder@2x…
        String stripped = norm;
        String previous;
        do {
            previous = stripped;
            stripped = stripped.replaceAll(
                    "-(16|20|24|32|48|64|96|128|192|256|512|1024|1x|2x|3x"
                            + "|bold|fill|filled|outline|regular|light|thin"
                            + "|duotone|icon|icons|svg|png|transparent"
                            + "|transparente|fundo|background|free|download)$",
                    "");
        } while (!stripped.equals(previous) && !stripped.isEmpty());
        String found = null;
        for (Entry e : ENTRIES) {
            if (matchesName(e, norm) || matchesName(e, stripped)) {
                if (found != null && !found.equals(e.key)) return null;
                found = e.key;
            }
        }
        return found;
    }

    private static boolean matchesName(Entry e, String norm) {
        if (norm.equals(normalizeName(e.key))) return true;
        for (String name : e.names) {
            if (name != null && !name.equals("-")
                    && norm.equals(normalizeName(name))) return true;
        }
        for (String term : (e.termsPt + " " + e.termsEn).split(" ")) {
            if (norm.equals(normalizeName(term))) return true;
        }
        return false;
    }

    private static String normalizeName(String s) {
        String n = java.text.Normalizer.normalize(
                s == null ? "" : s, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(java.util.Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (n.startsWith("ic-")) n = n.substring(3);
        if (n.startsWith("icon-")) n = n.substring(5);
        return n;
    }

    private static String encode(String s) {
        try {
            return java.net.URLEncoder.encode(s, "UTF-8")
                    .replace("+", "%20");
        } catch (Exception e) {
            return s;
        }
    }
}
