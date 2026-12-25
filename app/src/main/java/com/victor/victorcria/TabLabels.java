package com.victor.victorcria;

/** Rotulos das abas para o painel e os ultimos acessos.
 *  Tela total, sem botao de menu no centro inferior: o
 *  retorno a tela inicial e a casinha nos submenus/gesto;
 *  o popup traz so os submenus da tela em uso. */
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
