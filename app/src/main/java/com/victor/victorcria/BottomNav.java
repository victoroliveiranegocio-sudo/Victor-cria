package com.victor.victorcria;

import android.view.View;

/** Rótulos das abas para o menu cascata do ☰. Não há mais menu
 *  no rodapé: a tela é total, só com o ícone de menu flutuando
 *  no canto superior direito sobre o conteúdo de trás; as abas
 *  moram na cascata desse popup (MainMenuViews), em paralelo
 *  aos submenus da aba em uso. */
final class BottomNav {
    private BottomNav() { }

    static final String[] TAB_LABELS = {
            "🖼️  Imagens", "🗂️  Pastas", "🎨  Prancheta",
            "📚  Livros", "🎓  Aulas", "🌈  Cores", "👤  Perfil",
            "💡  Inspiração", "❓  Ajuda", "🔗  Histórico de links",
            "💾  Backup", "🛍️  Loja de temas"};

    static String tabName(int tab) {
        if (tab < 0 || tab >= TAB_LABELS.length) return "VICTOR CRIA";
        return AppIcons.clean(TAB_LABELS[tab]);
    }

    /** Sem barra no rodapé em tela nenhuma: nada reserva respiro
     *  embaixo e nenhuma vista antiga da barra volta a aparecer
     *  (atualização por cima de versão com rodapé). */
    static void sync(MainActivity host) {
        if (host == null) return;
        if (host.bottomNavView != null) {
            host.bottomNavView.setVisibility(View.GONE);
            host.bottomNavView.setImportantForAccessibility(
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        }
        if (host.contentFrame != null
                && host.contentFrame.getPaddingBottom() != 0) {
            host.contentFrame.setPadding(0, 0, 0, 0);
        }
    }
}
