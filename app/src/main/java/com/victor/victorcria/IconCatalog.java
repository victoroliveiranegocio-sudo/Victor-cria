package com.victor.victorcria;

/**
 * Catálogo de funções do app para pacotes de ícones (puro,
 * testável sem aparelho): cada glifo/função tem identificação
 * (chave = id da função), semântica, termos de busca pt/en e o
 * ícone RELACIONADO em cada conjunto livre pré-configurado
 * (Lucide, Tabler, Phosphor, Iconify/Material — licença livre,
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
    static final int SET_COUNT = 4;

    /** Conjunto livre pré-configurado: nome, licença, prefixo na
     *  API do Iconify e site para buscar por função. */
    static final class IconSet {
        final String label, license, prefix, homeUrl;
        IconSet(String label, String license, String prefix, String homeUrl) {
            this.label = label; this.license = license;
            this.prefix = prefix; this.homeUrl = homeUrl;
        }
    }

    static final IconSet[] SETS = {
        new IconSet("Lucide", "ISC", "lucide", "https://lucide.dev/icons/"),
        new IconSet("Tabler", "MIT", "tabler", "https://tabler.io/icons"),
        new IconSet("Phosphor", "MIT", "ph", "https://phosphoricons.com/"),
        new IconSet("Iconify (Material)", "Apache 2.0", "mdi",
                "https://icon-sets.iconify.design/"),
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
                           String phosphor, String iconify) {
        return new Entry(key, label, semantic, pt, en,
                new String[]{lucide, tabler, phosphor, iconify});
    }

    static final Entry[] ENTRIES = {
        e("imagem", "Imagem", "abrir e identificar imagens", "foto imagem galeria", "image photo picture gallery", "image", "photo", "image", "image"),
        e("pasta", "Pasta", "pastas de imagens e livros", "pasta diretório", "folder directory", "folder", "folder", "folder", "folder"),
        e("prancheta", "Prancheta", "quadro de referências e desenho", "prancheta quadro cavalete", "board easel presentation", "presentation", "presentation", "presentation", "presentation"),
        e("livro", "Livro / PDF", "livros e leitura", "livro leitura pdf", "book reading pdf", "book-open", "book", "book-open", "book"),
        e("play", "Reproduzir", "tocar aula ou vídeo", "tocar reproduzir vídeo", "play video lesson", "play", "play", "play", "play"),
        e("paleta", "Paleta", "paleta de cores", "paleta cores pintura", "palette colors paint", "palette", "palette", "palette", "palette"),
        e("perfil", "Perfil", "perfil e conta do usuário", "perfil conta usuário", "profile account user", "user", "user", "user", "account"),
        e("ideia", "Ideia", "ideia e inspiração", "ideia inspiração lâmpada", "idea inspiration lightbulb", "lightbulb", "bulb", "lightbulb", "lightbulb"),
        e("ajuda", "Ajuda", "ajuda e como usar", "ajuda dúvida pergunta", "help question", "circle-help", "help-circle", "question", "help-circle"),
        e("link", "Link", "links e sites salvos", "link endereço", "link url", "link", "link", "link", "link"),
        e("salvar", "Salvar", "salvar e backup", "salvar guardar backup", "save backup floppy", "save", "device-floppy", "floppy-disk", "content-save"),
        e("nuvem", "Nuvem", "nuvem e Drive", "nuvem drive", "cloud drive", "cloud", "cloud", "cloud", "cloud"),
        e("baixar", "Baixar", "baixar e importar", "baixar download importar", "download import", "download", "download", "download-simple", "download"),
        e("enviar", "Enviar", "enviar e exportar", "enviar exportar upload", "upload export send", "upload", "upload", "upload-simple", "upload"),
        e("lixeira", "Excluir", "excluir e lixeira", "excluir apagar lixeira", "delete trash remove", "trash-2", "trash", "trash", "delete"),
        e("buscar", "Buscar", "buscar e pesquisar", "buscar pesquisar lupa", "search magnifying glass", "search", "search", "magnifying-glass", "magnify"),
        e("camera", "Câmera", "fotografar e câmera", "câmera fotografar foto", "camera photo", "camera", "camera", "camera", "camera"),
        e("musica", "Música", "música e áudio", "música áudio som", "music audio sound", "music", "music", "music-note", "music"),
        e("relogio", "Relógio", "tempo e horário", "relógio tempo horário", "clock time", "clock", "clock", "clock", "clock"),
        e("escudo", "Segurança", "segurança e proteção", "escudo segurança proteção", "shield security protection", "shield", "shield", "shield-check", "shield"),
        e("olho", "Ver", "ver e tela cheia", "olho ver visualizar", "eye view watch", "eye", "eye", "eye", "eye"),
        e("menu", "Menu", "menu de funções e abas", "menu opções lista", "menu list options", "menu", "menu", "list", "menu"),
        e("fechar", "Fechar", "fechar janela ou diálogo (X, nunca exclamação)", "fechar x sair da janela", "close x dismiss", "x", "x", "x", "close"),
        e("mais", "Adicionar", "adicionar e criar novo", "adicionar novo mais", "add new plus create", "plus", "plus", "plus", "plus"),
        e("confirmar", "Confirmar", "confirmar e concluir", "confirmar ok concluir", "check confirm done ok", "check", "check", "check", "check"),
        e("estrela", "Favorito", "favoritar e destaque", "estrela favorito", "star favorite", "star", "star", "star", "star"),
        e("globo", "Sites / web", "sites e navegação web", "globo sites web mundo", "globe web world sites", "globe", "world", "globe", "earth"),
        e("pin", "Fixar", "fixar item", "fixar alfinete pin", "pin fix", "pin", "pin", "push-pin", "pin"),
        e("frasco", "Mesclar", "mesclar cores e laboratório", "frasco mesclar mistura laboratório", "flask mix laboratory", "flask-conical", "flask", "flask", "flask"),
        e("roda_cores", "Roda de cores", "roda e amostras de cor", "roda de cores amostras", "color wheel swatch", "-", "color-swatch", "-", "palette-swatch"),
        e("lapis", "Editar", "editar, renomear e notas", "editar lápis renomear", "edit pencil rename", "pencil", "pencil", "pencil-simple", "pencil"),
        e("grade", "Grade", "grade de imagens", "grade quadriculado miniaturas", "grid layout thumbnails", "layout-grid", "layout-grid", "squares-four", "view-grid"),
        e("sair", "Sair", "sair do app", "sair encerrar", "logout exit sign out", "log-out", "logout", "sign-out", "logout"),
        e("atualizar", "Atualizar", "atualizar e recarregar", "atualizar recarregar renovar", "refresh reload update", "refresh-cw", "refresh", "arrows-clockwise", "refresh"),
        e("aviso", "Aviso", "aviso e atenção (exclamação é aqui)", "aviso atenção alerta", "warning alert attention", "triangle-alert", "alert-triangle", "warning", "alert"),
        e("brilho", "Brilho / limpar", "brilho e limpar cache", "brilho faísca limpar", "sparkles shine clean", "sparkles", "sparkles", "sparkle", "shimmer"),
        e("alvo", "Alvo / foco", "foco e meta", "alvo foco meta mira", "target focus goal crosshair", "target", "target", "crosshair", "target"),
        e("roupa", "Roupa", "roupa e vestuário", "roupa camiseta vestuário", "shirt clothing t-shirt", "shirt", "shirt", "t-shirt", "tshirt-crew"),
        e("pata", "Animal", "animal e pata", "pata animal", "paw animal pet", "paw-print", "paw", "paw-print", "paw"),
        e("predio", "Prédio / cidade", "prédio e cidade", "prédio cidade edifício", "building city", "building-2", "building", "buildings", "office-building"),
        e("caixa", "Caixa", "caixa e pacote", "caixa pacote", "box package", "package", "box", "package", "package"),
        e("celular", "Celular", "celular e aparelho", "celular telefone aparelho", "smartphone mobile phone", "smartphone", "device-mobile", "device-mobile", "cellphone"),
        e("ajustes", "Ajustes", "ajustes e controles", "ajustes controles deslizantes", "sliders adjustments controls", "sliders-horizontal", "adjustments", "sliders-horizontal", "tune"),
        e("grafico", "Gráfico", "gráfico e estatísticas", "gráfico estatísticas barras", "chart graph statistics bars", "chart-column", "chart-bar", "chart-bar", "chart-bar"),
        e("camadas", "Camadas", "camadas sobrepostas", "camadas pilha", "layers stack", "layers", "stack", "stack", "layers"),
        e("coracao", "Coração", "coração e favoritar", "coração favorito amor", "heart favorite love", "heart", "heart", "heart", "heart"),
        e("cadeado", "Bloqueado", "bloqueado e privado", "cadeado bloqueado privado", "lock locked private", "lock", "lock", "lock", "lock"),
        e("engrenagem", "Configurações", "configurações do app", "engrenagem configurações ajustes", "settings gear cog", "settings", "settings", "gear", "cog"),
        e("voltar", "Voltar", "voltar à tela anterior", "voltar retornar anterior", "back chevron left return", "chevron-left", "chevron-left", "caret-left", "chevron-left"),
        e("cima", "Subir", "subir e mover para cima", "subir cima seta", "arrow up move up", "arrow-up", "arrow-up", "arrow-up", "arrow-up"),
        e("baixo", "Descer", "descer e mover para baixo", "descer baixo seta", "arrow down move down", "arrow-down", "arrow-down", "arrow-down", "arrow-down"),
        e("compartilhar", "Compartilhar", "compartilhar item ou link", "compartilhar enviar para", "share send to", "share-2", "share", "share-network", "share-variant"),
        e("sapo", "Sapo", "sapo (mascote Xereka) — sem equivalente livre, fica o desenho atual", "sapo xereka", "frog", "-", "-", "-", "-"),
        e("pato", "Pato", "pato (mascote Patôncio)", "pato patôncio", "duck", "-", "-", "-", "duck"),
        e("adulto", "Adulto 18+", "conteúdo adulto 18+", "adulto 18 mais", "adult 18 plus rating", "-", "rating-18-plus", "-", "-"),
        e("rosto", "Rosto", "rosto e expressão", "rosto sorriso expressão", "face smile expression", "smile", "mood-smile", "smiley", "emoticon-happy"),
        e("corpo", "Corpo", "corpo e pose", "corpo pose pessoa em pé", "body pose person standing", "person-standing", "man", "person", "human"),
        e("mao", "Mão", "mão e gesto", "mão gesto toque", "hand gesture touch", "hand", "hand-click", "hand", "hand"),
        e("osso", "Osso", "osso e anatomia", "osso anatomia esqueleto", "bone anatomy skeleton", "bone", "bone", "bone", "bone"),
        e("mulher", "Mulher", "figura feminina", "mulher feminino", "woman female", "-", "woman", "gender-female", "human-female"),
        e("homem", "Homem", "figura masculina", "homem masculino", "man male", "-", "man", "gender-male", "human-male"),
        e("calendario", "Calendário", "calendário e data", "calendário data dia", "calendar date day", "calendar", "calendar", "calendar", "calendar"),
        e("parar", "Parar", "parar e bloqueado", "parar proibido bloqueado", "stop ban prohibit blocked", "ban", "ban", "prohibit", "cancel"),
        e("pontos", "Mais opções", "mais opções do item", "pontos mais opções menu", "dots more options vertical", "ellipsis-vertical", "dots-vertical", "dots-three-vertical", "dots-vertical"),
        e("expandir", "Expandir", "expandir e tela cheia", "expandir tela cheia maximizar", "expand fullscreen maximize", "maximize", "maximize", "corners-out", "fullscreen"),
        e("nota", "Nota", "nota e texto", "nota texto lembrete", "note text sticky note", "sticky-note", "note", "note", "note-text"),
        e("abrir", "Abrir externo", "abrir fora do app", "abrir externo link externo", "external link open outside", "external-link", "external-link", "arrow-square-out", "open-in-new"),
        e("ordenar", "Ordenar", "ordenar itens", "ordenar classificação", "sort order arrows", "arrow-up-down", "arrows-sort", "arrows-down-up", "sort"),
        e("pausar", "Pausar", "pausar reprodução", "pausar pausa", "pause player", "pause", "player-pause", "pause", "pause"),
        e("anime", "Anime", "anime e cultura japonesa", "anime mangá japão torii", "anime manga japan torii", "-", "torii", "-", "-"),
        e("anterior", "Anterior", "item ou faixa anterior", "anterior voltar faixa", "skip back previous", "skip-back", "player-skip-back", "skip-back", "skip-previous"),
        e("proximo", "Próximo", "próximo item ou faixa", "próximo avançar faixa", "skip forward next", "skip-forward", "player-skip-forward", "skip-forward", "skip-next"),
        e("chevron", "Recolher / expandir", "recolher e expandir seção", "chevron seta para baixo", "chevron down caret", "chevron-down", "chevron-down", "caret-down", "chevron-down"),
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
                        + encode(name != null ? name.replace('-', ' ') : term);
            default:
                return name != null
                        ? "https://icon-sets.iconify.design/mdi/" + name + "/"
                        : "https://icon-sets.iconify.design/?query=" + term;
        }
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
