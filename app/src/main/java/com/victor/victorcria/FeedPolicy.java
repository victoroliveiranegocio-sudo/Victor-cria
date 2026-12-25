package com.victor.victorcria;

/** Regra pura da vista em feed (pasta aberta e aba Imagens):
 *  imagem grande rolando na vertical, nota abaixo quando houver
 *  e fileira de pastas com a atual maior e em negrito. */
final class FeedPolicy {
    private FeedPolicy() { }

    /** Altura da imagem do feed: grande como no print, sem
     *  passar de 82% da largura nem de um teto em px. */
    static int imageHeightPx(int contentWidthPx, int maxHeightPx) {
        if (contentWidthPx <= 0) return 0;
        int h = Math.round(contentWidthPx * 0.82f);
        if (maxHeightPx > 0) h = Math.min(h, maxHeightPx);
        return Math.max(1, h);
    }

    /** Miniatura da fileira de pastas: a atual maior (seleção
     *  se lê por tamanho, sem moldura nem caixa). */
    static int folderThumbDp(boolean current) {
        return current ? 76 : 62;
    }

    /** Nota só aparece abaixo da imagem quando o usuário
     *  escreveu uma (vazia/espaços não ocupa lugar). */
    static boolean noteVisible(String note) {
        return note != null && !note.trim().isEmpty();
    }

    static boolean titleVisible(String title) {
        return title != null && !title.trim().isEmpty();
    }

    /** Tocar na pasta atual da fileira não troca de tela nem
     *  empilha nível; tocar em outra troca um nível. */
    static boolean switchesFolder(String currentId, String tappedId) {
        return tappedId != null && !tappedId.equals(currentId);
    }
}
