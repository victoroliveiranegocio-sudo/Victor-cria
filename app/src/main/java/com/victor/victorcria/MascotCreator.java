package com.victor.victorcria;

import java.util.Locale;
import java.util.Set;

/**
 * Criador de mascotes: regras puras do mascote montado emoção por
 * emoção a partir da galeria. Nome limpo e único, id seguro que
 * nunca colide com os embutidos (XEREKA/PATÔNCIO, que não são
 * apagáveis) nem com um pacote já salvo, e rascunho só vira
 * mascote com nome + pelo menos uma emoção escolhida (a que
 * faltar cai para o mascote atual, como nos pacotes instalados).
 */
final class MascotCreator {
    private MascotCreator() { }

    static final int MAX_NAME = 40;

    /** Teto de mascotes do usuário na fileira do Perfil (criados ou
     *  instalados). XEREKA e PATÔNCIO são do app e não contam:
     *  passou de 4, só apagando algum para criar/instalar outro. */
    static final int MAX_USER_MASCOTS = 4;

    /** Novo mascote só entra abaixo do teto; atualizar um já salvo
     *  (mesmo id, ex.: adicionar emoção ao "Meus GIFs") sempre pode. */
    static boolean canAddUserMascot(int currentUserMascots,
                                    boolean replacingExisting) {
        return replacingExisting
                || currentUserMascots < MAX_USER_MASCOTS;
    }

    static String limitMessage() {
        return "já são " + MAX_USER_MASCOTS + " mascotes seus "
                + "(limite da fileira; XEREKA e PATÔNCIO não contam). "
                + "Apague um em \"apagar mascotes\" para criar ou "
                + "instalar outro";
    }

    /** Mascotes do próprio app: nunca apagáveis nem reutilizáveis. */
    static boolean isBuiltinId(String id) {
        return "xereka".equals(id) || "patoncio".equals(id);
    }

    static boolean isBuiltinName(String name) {
        String clean = cleanName(name);
        if (clean == null) return false;
        String folded = fold(clean);
        return folded.equals("xereka") || folded.equals("patoncio");
    }

    /** Nome apresentável ou null: sem controles, espaços colapsados. */
    static String cleanName(String name) {
        if (name == null) return null;
        String clean = name.replaceAll("[\\p{Cntrl}]", " ")
                .replaceAll("\\s+", " ").trim();
        if (clean.isEmpty()) return null;
        return clean.length() > MAX_NAME
                ? clean.substring(0, MAX_NAME).trim() : clean;
    }

    /** Comparação de nome sem caixa nem acento ("Patôncio" = built-in). */
    static String fold(String name) {
        if (name == null) return "";
        return java.text.Normalizer.normalize(name,
                        java.text.Normalizer.Form.NFD)
                .replaceAll("[^\\p{ASCII}]", "")
                .toLowerCase(Locale.ROOT).trim();
    }

    static boolean nameTaken(String name, Iterable<String> existingNames) {
        String folded = fold(cleanName(name));
        if (folded.isEmpty()) return false;
        if (isBuiltinName(name)) return true;
        if (existingNames != null) {
            for (String existing : existingNames) {
                if (folded.equals(fold(existing))) return true;
            }
        }
        return false;
    }

    static String slug(String name) {
        String s = fold(name)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (s.isEmpty()) s = "mascote";
        if (s.length() > 49) s = s.substring(0, 49)
                .replaceAll("-+$", "");
        if (s.isEmpty()) s = "mascote";
        return s;
    }

    /**
     * Id novo e seguro para o mascote criado: nunca o de um embutido
     * nem o de um pacote existente (criar não sobrescreve ninguém).
     */
    static String uniqueId(String name, Set<String> existingIds) {
        String base = slug(name);
        String candidate = base;
        int suffix = 2;
        while (isBuiltinId(candidate)
                || (existingIds != null && existingIds.contains(candidate))
                || !MascotPack.isSafeId(candidate)) {
            String tail = "-" + suffix++;
            int room = 49 - tail.length();
            String trimmed = base.length() > room
                    ? base.substring(0, room).replaceAll("-+$", "") : base;
            candidate = trimmed + tail;
        }
        return candidate;
    }

    /** Rascunho pronto para salvar: nome válido + ≥1 emoção. */
    static boolean readyToCreate(String name, int chosenEmotions) {
        return cleanName(name) != null && !isBuiltinName(name)
                && chosenEmotions >= 1
                && chosenEmotions <= MascotEmotions.KEYS.length;
    }

    /** Só mascote criado pelo usuário pode ser apagado. */
    static boolean canDelete(String id, boolean created) {
        return created && id != null && !isBuiltinId(id)
                && MascotPack.isSafeId(id);
    }
}
