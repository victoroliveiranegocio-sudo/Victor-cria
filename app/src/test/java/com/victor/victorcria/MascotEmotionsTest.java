package com.victor.victorcria;

import java.util.Base64;

/** Emoções do mascote: catálogo, escalada de paciência a cada
 *  lembrete ignorado, validação do pacote .vcmascote (GIF animado
 *  transparente) e desvio de download dos sites sem fundo. */
public final class MascotEmotionsTest {
    private static int checks;

    private static void check(boolean cond, String label) {
        checks++;
        if (!cond) throw new AssertionError("FALHOU: " + label);
    }

    private static byte[] b64(String s) {
        return Base64.getDecoder().decode(s);
    }

    public static void main(String[] args) {
        // catálogo completo pedido + escalada
        for (String key : new String[]{"feliz", "cansado",
                "chamando-atencao", "comemorando", "dormindo",
                "pausa-interrompida", "impaciente", "bravo"}) {
            check(MascotEmotions.isEmotion(key), "emoção " + key);
        }
        check(!MascotEmotions.isEmotion("triste"), "fora do catálogo");
        check(!MascotEmotions.isEmotion(null), "nulo fora");

        // escalada: cada ignorado muda a animação, nunca a mesma
        check(MascotEmotions.CHAMANDO.equals(
                MascotEmotions.reminderEmotion(0, 0)), "1º aviso chama");
        check(MascotEmotions.PAUSA_INTERROMPIDA.equals(
                MascotEmotions.reminderEmotion(1, 0)), "adiou 1x");
        check(MascotEmotions.IMPACIENTE.equals(
                MascotEmotions.reminderEmotion(2, 0)), "adiou 2x");
        check(MascotEmotions.BRAVO.equals(
                MascotEmotions.reminderEmotion(3, 0)), "adiou 3x bravo");
        check(MascotEmotions.BRAVO.equals(
                MascotEmotions.reminderEmotion(9, 0)), "segue bravo");
        // tempo de pausa interrompida também sobe o estágio
        check(MascotEmotions.PAUSA_INTERROMPIDA.equals(
                MascotEmotions.reminderEmotion(0, 15)), "15 min vencido");
        check(MascotEmotions.BRAVO.equals(
                MascotEmotions.reminderEmotion(0, 90)), "90 min vencido");
        check(MascotEmotions.patienceStage(1, 35) == 3, "estágio soma");
        check(MascotEmotions.speedForStage(3)
                > MascotEmotions.speedForStage(0), "acelera com estágio");
        check(MascotEmotions.speedForStage(99) <= 2.2f, "velocidade tem teto");

        // contexto fora do cartão
        check(MascotEmotions.DORMINDO.equals(
                MascotEmotions.contextEmotion(true, 0, true)),
                "dormindo na pausa");
        check(MascotEmotions.CANSADO.equals(
                MascotEmotions.contextEmotion(false, 120, true)),
                "cansado em sessão longa");
        check(MascotEmotions.FELIZ.equals(
                MascotEmotions.contextEmotion(false, 10, true)), "feliz");

        // pacote: whitelist de entradas
        check(MascotPack.isMascotPackEntry("mascote.json"), "json do pacote");
        check(MascotPack.isMascotPackEntry("feliz.gif"), "gif de emoção");
        check(!MascotPack.isMascotPackEntry("triste.gif"), "emoção estranha");
        check(!MascotPack.isMascotPackEntry("../feliz.gif"), "zip-slip");
        check(!MascotPack.isMascotPackEntry("feliz.png"), "png não entra");
        check(!MascotPack.isMascotPackEntry("script.js"), "código não entra");
        check("dormindo".equals(MascotPack.emotionOfEntry("dormindo.gif")),
                "emoção da entrada");
        check(MascotPack.isSafeId("meus-gifs"), "id seguro");
        check(!MascotPack.isSafeId("../x"), "id inseguro");

        // GIF: animado + transparente entra; opaco/parado/lixo não
        byte[] transp = b64("R0lGODlhQABAAIEAAAAAAADIAAAAAAAAACH/C05FVFNDQVBFMi4wAwEAAAAh+QQJCgAAACwAAAAAQABAAAAIyQABCBxIsKDBgwgTKlzIsKHDhxAjSpxIsaLFixgzatzIsaPHjyBDihxJMoDJkydJQkTJsqVKhS1junxJUKbNmS9v6kSZc6fPACV//hQptCjIokg9Il3acWnSjU6Zaoz6FCNVqRevVrWo1WjWrl4rgg1LcazQr2Z3ok17cy1bmW7f4iwr12bcuinv1s2Id67Yvjz5AgY6dTBHwE37Kt37US7RtEHB9tRKEwDlygKdYjZ4dnNCu55Dix5NurTp06hTq17NurXr16kDAgAh+QQJCgAAACwPAAoAJAApAIEAAAAAyAAAAAAAAAAIggABCBxIkGCAgwgPFlzIkGHChw8bSjQIsaLCiQ4taryIUeDGjwE6AgAJEiNJkhJPnmyoEuXClispwnTpcSZNmypr4iw5cidPnyWBCh1KtKjRo0iTKl3asqdSnUmhIpV6dOBTq1FlFs1IlOVWr0JNAhXpUyTVmGbPakz7kibbthDNBgQAOw==");
        byte[] opaco = b64("R0lGODlhQABAAIEAAADIAP8AAAAAAAAAACH/C05FVFNDQVBFMi4wAwEAAAAh+QQACgAAACwAAAAAQABAAAAIyQADCBxIsKDBgwgTKlzIsKHDhxAjSpxIsaLFixgzatzIsaPHjyBDihxJEoDJkydJQkTJsqVKhS1junxJUKbNmS9v6kSZc6dPACV//hQptCjIokg9Il3acWnSjU6Zaoz6FCNVqRevVrWo1WjWrl4rgg1LcazQr2Z3ok17cy1bmW7f4iwr12bcuinv1s2Id67Yvjz5AgY6dTBHwE37Kt37US7RtEHB9tRKMwDlygKdYjZ4dnNCu55Dix5NurTp06hTq17NurXr16kDAgAh+QQBCgACACwKAAoAKAApAIEAyAD/AAAAAAAAAAAIqwAFCBxIsKCAAAgNAgBgsKHDgggDPBy4cKLFiBItUtRoECNHhR8PRgwJUqNHkiUfnkSZsuNIlg4ZunwJkyPGjDVt0szZUKbInTxVAg1akOFNohdXIm14dClTpU4JNo0KESrVnwmvSrVKdapWrDi/etU6lizXqGW7nkU71KnMtGqzUvUJ9uvWtnHDBqVbVS5PvjP1sgT81C9Kwg7XTkQ8UXFRnngJVkQ6dLLFgAA7");
        byte[] parado = b64("R0lGODlhQABAAIEAAAAAAADIAAAAAAAAACH/C05FVFNDQVBFMi4wAwEAAAAh+QQJCgAAACwAAAAAQABAAEAIzQABCBxIsKDBgwgTKlzIsKHDhxARBphIsaLFixgDRGyYsaPHjxo3FgRJsuREkQdNqqyIMuLKky1jypxJs6ZNgi9D3kyZ02TNnkBnAn25E8BQjEWTKl3KtKnTp0s7Qk14FGbUqhl3YgVJc6vPmF5LygxLsitZpDfPUmyKdarErG7jyp1Lt67du3jz6t3rUizdo1O9sj2bVC1Lm4Yt/kysWCjjw2AfN24peTLKypAvY7ZKGbPZyosfp2VcmDBTwVAB//XLt7Xr17Bjy559MyAAOw==");
        check(MascotPack.gifOk(transp), "gif transparente animado entra");
        check(!MascotPack.gifOk(opaco), "gif opaco não entra");
        check(!MascotPack.gifOk(parado), "gif parado não entra");
        check(!MascotPack.gifOk(new byte[]{1, 2, 3}), "lixo não entra");
        int[] info = MascotPack.gifInfo(transp);
        check(info != null && info[0] == 64 && info[2] == 2 && info[3] == 1,
                "info do gif");

        // download isolado: pacote ou GIF de site sem fundo
        check(MascotPack.looksLikeMascotDownload(
                "https://exemplo.com/m.vcmascote", null), "pacote desvia");
        check(MascotPack.looksLikeMascotDownload(
                "https://media.giphy.com/media/x/giphy.gif", "image/gif"),
                "giphy desvia");
        check(MascotPack.looksLikeMascotDownload(
                "https://tenor.com/view/x.gif", null), "tenor desvia");
        check(!MascotPack.looksLikeMascotDownload(
                "https://exemplo.com/foto.gif", "image/gif"),
                "gif de site qualquer segue imagem");
        check(!MascotPack.looksLikeMascotDownload(
                "https://giphy.com/foto.png", "image/png"),
                "png segue imagem");
        check(MascotPack.isTransparentGifSite("https://giphy.com/stickers"),
                "site sem fundo");

        // criador: nome limpo/único, id sem colisão, embutido intacto
        check("Meu Mascote".equals(
                MascotCreator.cleanName("  Meu   Mascote ")), "nome limpo");
        check(MascotCreator.cleanName("   ") == null, "nome vazio fora");
        check(MascotCreator.cleanName(null) == null, "nome nulo fora");
        check(MascotCreator.cleanName(
                "12345678901234567890123456789012345678901").length()
                == MascotCreator.MAX_NAME, "nome tem teto");
        check(MascotCreator.isBuiltinId("xereka")
                && MascotCreator.isBuiltinId("patoncio"), "embutidos");
        check(!MascotCreator.isBuiltinId("meus-gifs"), "criado não embutido");
        check(MascotCreator.isBuiltinName("PATÔNCIO"), "nome embutido");
        check(MascotCreator.isBuiltinName(" xereka "), "nome embutido 2");
        check(!MascotCreator.isBuiltinName("Bolinha"), "nome livre");
        check(MascotCreator.nameTaken("bolinha",
                java.util.Arrays.asList("Bolinha")), "nome repetido");
        check(MascotCreator.nameTaken("XEREKA", null), "embutido tomado");
        check(!MascotCreator.nameTaken("Bolinha",
                java.util.Arrays.asList("Outro")), "nome novo livre");
        check("meu-mascote".equals(MascotCreator.slug("Meu Mascote!")),
                "slug do criado");
        check("patoncio-2".equals(MascotCreator.uniqueId("Patôncio",
                java.util.Collections.emptySet())),
                "id nunca é o do embutido");
        check("bolinha-2".equals(MascotCreator.uniqueId("Bolinha",
                new java.util.HashSet<>(java.util.Arrays.asList(
                        "bolinha")))), "id não sobrescreve pacote");
        check("bolinha-3".equals(MascotCreator.uniqueId("Bolinha",
                new java.util.HashSet<>(java.util.Arrays.asList(
                        "bolinha", "bolinha-2")))), "id pula ocupados");
        check(MascotPack.isSafeId(MascotCreator.uniqueId(
                "!!!", java.util.Collections.emptySet())),
                "id seguro mesmo sem letras");
        check(MascotCreator.readyToCreate("Bolinha", 1), "pronto c/ 1");
        check(MascotCreator.readyToCreate("Bolinha", 8), "pronto c/ 8");
        check(!MascotCreator.readyToCreate("Bolinha", 0), "sem GIF não");
        check(!MascotCreator.readyToCreate("", 8), "sem nome não");
        check(!MascotCreator.readyToCreate("XEREKA", 8), "embutido não");
        check(MascotCreator.canDelete("bolinha", true), "criado apaga");
        check(!MascotCreator.canDelete("bolinha", false),
                "instalado não é criado");
        check(!MascotCreator.canDelete("xereka", true),
                "embutido nunca apaga");
        check(!MascotCreator.canDelete("patoncio", true),
                "embutido nunca apaga 2");
        check(!MascotCreator.canDelete("../x", true), "id inseguro não");
        // limite da fileira: 4 mascotes do usuário, embutidos fora
        check(MascotCreator.MAX_USER_MASCOTS == 4, "teto é 4");
        check(MascotCreator.canAddUserMascot(0, false), "1o entra");
        check(MascotCreator.canAddUserMascot(3, false), "4o entra");
        check(!MascotCreator.canAddUserMascot(4, false), "5o não entra");
        check(!MascotCreator.canAddUserMascot(9, false),
                "acima do teto não entra novo");
        check(MascotCreator.canAddUserMascot(4, true),
                "atualizar o já salvo pode no teto");
        check(MascotCreator.limitMessage().contains("apagar mascotes")
                && MascotCreator.limitMessage().contains("4"),
                "mensagem orienta apagar algum");

        System.out.println("MascotEmotionsTest ok (" + checks + " checagens)");
    }
}
