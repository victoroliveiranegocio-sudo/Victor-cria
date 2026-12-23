package com.victor.victorcria;

/** Rotulos das abas para a cascata do menu e os ultimos acessos.
 *  Nao ha menu no rodape: a tela e total, so com o icone de menu
 *  flutuando no canto superior direito; as abas moram na cascata
 *  do popup (MainMenuViews), em paralelo aos submenus. */
final class TabLabels {
    private TabLabels() { }

    static final String[] TAB_LABELS = {
            "🖼️  Imagens", "🗂️  Pastas", "🎨  Prancheta",
            "📚  Livros", "🎓  Aulas", "🌈  Cores", "👤  Perfil",
            "💡  Inspiração", "❓  Ajuda", "🔗  Histórico de links",
            "💾  Backup", "🛍️  Loja de temas"};

    static String tabName(int tab) {
        if (tab < 0 || tab >= TAB_LABELS.length) return "VICTOR CRIA";
        return AppIcons.clean(TAB_LABELS[tab]);
    }
}
