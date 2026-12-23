package com.victor.victorcria;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

/** Auditoria área B (dados/backup/Drive): regras puras testáveis sem
 *  aparelho — id/thumb seguros, float finito, entrada de ZIP (classe/
 *  teto/razão/tamanho -1), mídia obrigatória por escopo, referenciado
 *  que não entrou, confirmação do Drive, 308 sem progresso, decisão
 *  do journal de restauração, thumb, pref e expiração da lixeira.
 *  Compilar com android.jar no classpath (FileUtil referencia
 *  BitmapFactory, mas nenhum método de imagem é chamado aqui). */
public final class AuditDataTest {
    public static void main(String[] args) throws Exception {
        // id chapado seguro / thumb nunca vira caminho
        check(FileUtil.isSafeFlatId("550e8400-e29b-41d4-a716-446655440000"),
                "uuid é id seguro");
        check(!FileUtil.isSafeFlatId("../../data"), "id com travessia recusado");
        check(!FileUtil.isSafeFlatId("a/b"), "id com barra recusado");
        check(!FileUtil.isSafeFlatId("a\\b"), "id com barra invertida recusado");
        check(!FileUtil.isSafeFlatId(""), "id vazio recusado");
        check(!FileUtil.isSafeFlatId(null), "id nulo recusado");
        check("abc-123.jpg".equals(FileUtil.safeThumbFileName("abc-123")),
                "thumb de id seguro mantém nome histórico");
        String hashed = FileUtil.safeThumbFileName("primary:Download/livro.pdf");
        check(hashed.startsWith("id-") && hashed.endsWith(".jpg")
                        && !hashed.contains("/") && !hashed.contains(":"),
                "thumb de documentId externo vira hash chapado");
        check(hashed.equals(FileUtil.safeThumbFileName("primary:Download/livro.pdf")),
                "hash do thumb é determinístico");
        check(!hashed.equals(FileUtil.safeThumbFileName("primary:Download/outro.pdf")),
                "documentIds diferentes, thumbs diferentes");

        // float finito: NaN/Infinity não trava serialização/save
        check(FileUtil.finiteFloat(Float.NaN, -1f, -1f, 1f) == -1f,
                "NaN vira fallback");
        check(FileUtil.finiteFloat(Float.POSITIVE_INFINITY, 1f, 0.15f, 5f) == 1f,
                "Infinity vira fallback");
        check(FileUtil.finiteFloat(Double.NaN, 220f, 1f, 10000f) == 220f,
                "NaN double vira fallback");
        check(FileUtil.finiteFloat(999f, 0f, -10f, 10f) == 10f,
                "float fora da faixa é limitado");
        check(FileUtil.finiteFloat(0.5f, 0f, -1f, 1f) == 0.5f,
                "float válido passa");

        // entrada de ZIP: classe, teto único, razão, tamanho -1
        check(FileUtil.zipEntryProblem("data.json", 100, 50) == null,
                "data.json ok");
        check(FileUtil.zipEntryProblem("images/abc.jpg", 100, 100) == null,
                "imagem ok");
        check(FileUtil.zipEntryProblem("../data.json", 100, 50) != null,
                "zip-slip recusado");
        check(FileUtil.zipEntryProblem("images/abc.apk", 100, 50) != null,
                "executável recusado");
        check(FileUtil.zipEntryProblem("images/", 0, 0) == null,
                "pasta conhecida ok");
        check(FileUtil.zipEntryProblem("segredo/", 0, 0) != null,
                "pasta estranha recusada");
        check(FileUtil.zipEntryProblem("icons/registry.json",
                        FileUtil.MAX_ICON_REGISTRY_BYTES, 1000) == null,
                "registro de ícones usa teto próprio");
        check(FileUtil.zipEntryProblem("icons/registry.json",
                        FileUtil.MAX_ICON_REGISTRY_BYTES + 1, 1000) != null,
                "registro de ícones acima do teto recusado");
        check(FileUtil.zipEntryProblem("icons/pacote/home.png",
                        FileUtil.MAX_ICON_ENTRY_BYTES + 1, 1000) != null,
                "ícone acima do teto recusado");
        check(FileUtil.zipEntryProblem("mascotes/registry.json",
                        FileUtil.MAX_MASCOT_REGISTRY_BYTES + 1, 1000) != null,
                "registro de mascotes acima do teto recusado");
        check(FileUtil.zipEntryProblem("images/grande.jpg",
                        FileUtil.MAX_IMAGE_BYTES + 1, 1000) != null,
                "imagem acima do teto recusada");
        check(FileUtil.zipEntryProblem("images/bomba.jpg",
                        20L * 1024 * 1024, 1024) != null,
                "razão de compressão absurda recusada");
        check(FileUtil.zipEntryProblem("images/sem-tamanho.jpg", -1, -1) == null,
                "tamanho -1 aceito p/ contar bytes reais contra o teto");
        check(FileUtil.zipEntryProblem("images/sem-tamanho.jpg", -2, -1) != null,
                "tamanho menor que -1 recusado");
        check(FileUtil.maxBytesForEntry("geracao-ia/registry.json",
                        FileUtil.ENTRY_AI_BG)
                        == FileUtil.MAX_AI_BG_REGISTRY_BYTES,
                "teto do registro de fundos IA é o constante único");
        check(FileUtil.maxBytesForEntry("geracao-ia/fundo.jpg",
                        FileUtil.ENTRY_AI_BG)
                        == FileUtil.MAX_AI_BG_ENTRY_BYTES,
                "teto do fundo IA é o constante único");

        // mídia obrigatória por escopo
        check(FileUtil.mediaFileRequired(false, true),
                "completo exige mídia mesmo com origem");
        check(FileUtil.mediaFileRequired(false, false),
                "completo/mídias exige mídia sem origem");
        check(!FileUtil.mediaFileRequired(true, true),
                "leve dispensa mídia com origem p/ reimportar");
        check(FileUtil.mediaFileRequired(true, false),
                "leve exige mídia sem origem");

        // referenciado que não entrou no export
        List<String> missing = FileUtil.missingReferenced(
                new HashSet<>(Arrays.asList("images/a.jpg", "books/b.pdf")),
                new HashSet<>(Arrays.asList("images/a.jpg")));
        check(missing.size() == 1 && "books/b.pdf".equals(missing.get(0)),
                "export detecta referenciado ausente");
        check(FileUtil.missingReferenced(
                new HashSet<>(Arrays.asList("images/a.jpg")),
                new HashSet<>(Arrays.asList("images/a.jpg", "data.json")))
                .isEmpty(), "export completo sem faltas");

        // confirmação do Drive: size+md5 presentes e iguais
        File dir = Files.createTempDirectory("audit-data-test").toFile();
        try {
            File f = new File(dir, "backup.zip");
            Files.write(f.toPath(), "abc".getBytes(StandardCharsets.UTF_8));
            String md5 = FileUtil.md5Hex(f);
            check(FileUtil.remoteBackupMatches(3, 3, md5, md5),
                    "Drive confirmou tamanho e md5");
            check(!FileUtil.remoteBackupMatches(-1, 3, md5, md5),
                    "Drive sem tamanho não confirma");
            check(!FileUtil.remoteBackupMatches(3, 3, "", md5),
                    "Drive sem md5 não confirma");
            check(!FileUtil.remoteBackupMatches(3, 3, null, md5),
                    "Drive com md5 nulo não confirma");
            check(!FileUtil.remoteBackupMatches(4, 3, md5, md5),
                    "Drive com tamanho divergente não confirma");
            check(!FileUtil.remoteBackupMatches(3, 3,
                            "00000000000000000000000000000000", md5),
                    "Drive com md5 divergente não confirma");
        } finally {
            File[] kids = dir.listFiles();
            if (kids != null) for (File k : kids) k.delete();
            dir.delete();
        }

        // 308 sem progresso conta falha
        check(FileUtil.uploadMadeNoProgress(1000, 1000),
                "308 no mesmo offset é sem progresso");
        check(FileUtil.uploadMadeNoProgress(1000, 500),
                "308 voltando é sem progresso");
        check(!FileUtil.uploadMadeNoProgress(1000, 2000),
                "308 avançando é progresso");
        check(FileUtil.nextOffsetFromRangeHeader(null, 1000) == 0,
                "308 sem Range = nada confirmado");

        // journal de restauração: desfazer/concluir/não mexer
        check(FileUtil.restoreRecoveryAction(false, true, true, true)
                        == FileUtil.RECOVER_UNDO,
                "prepared com .old desfaz");
        check(FileUtil.restoreRecoveryAction(false, true, true, false)
                        == FileUtil.RECOVER_UNDO,
                "prepared com .old e sem destino desfaz (volta o .old)");
        check(FileUtil.restoreRecoveryAction(false, true, false, true)
                        == FileUtil.RECOVER_KEEP,
                "prepared sem .old presente: troca nem começou, não mexe");
        check(FileUtil.restoreRecoveryAction(false, false, false, true)
                        == FileUtil.RECOVER_UNDO,
                "prepared sem .old planejado e destino novo: apaga o novo");
        check(FileUtil.restoreRecoveryAction(false, false, false, false)
                        == FileUtil.RECOVER_KEEP,
                "prepared sem nada: não mexe");
        check(FileUtil.restoreRecoveryAction(true, true, true, true)
                        == FileUtil.RECOVER_DISCARD_OLD,
                "committed conclui descartando o .old");
        check(FileUtil.restoreRecoveryAction(true, true, false, true)
                        == FileUtil.RECOVER_KEEP,
                "committed sem .old: nada a fazer");

        // thumb: tamanho/dimensões plausíveis
        check(FileUtil.thumbSizeLooksValid(1_000_000, 20_000, 360, 270, 360),
                "thumb normal vale");
        check(!FileUtil.thumbSizeLooksValid(1_000_000, 0, 360, 270, 360),
                "thumb vazio não vale");
        check(!FileUtil.thumbSizeLooksValid(0, 20_000, 360, 270, 360),
                "fonte vazia não valida thumb");
        check(!FileUtil.thumbSizeLooksValid(1_000_000, 900_000, 4000, 3000, 360),
                "original disfarçado de thumb não vale");
        check(!FileUtil.thumbSizeLooksValid(1_000_000, 20_000, 0, 0, 360),
                "thumb 0x0 não vale");

        // chave de pref restaurável
        check(FileUtil.isSafePrefKey("ai_bg_id"), "ai_bg_id é chave segura");
        check(FileUtil.isSafePrefKey("pdf_externo"), "pdf_externo é chave segura");
        check(!FileUtil.isSafePrefKey("chave com espaço"),
                "chave com espaço recusada");
        check(!FileUtil.isSafePrefKey(""), "chave vazia recusada");

        // tetos do scanner de livros existem e são finitos
        check(FileUtil.MAX_SCAN_DIRS > 0 && FileUtil.MAX_SCAN_ENTRIES > 0
                        && FileUtil.MAX_SCAN_BOOKS > 0
                        && FileUtil.MAX_SCAN_DEPTH > 0,
                "scanner de livros tem tetos finitos");

        // lixeira: deletedAt 0/futuro expira, normal respeita retenção
        long now = 1766000000000L;
        check(TrashUtil.isExpired(0, now), "deletedAt 0 expira");
        check(TrashUtil.isExpired(-1, now), "deletedAt negativo expira");
        check(TrashUtil.isExpired(now + TrashUtil.DAY_MS, now),
                "deletedAt futuro expira");
        check(!TrashUtil.isExpired(now, now), "excluído agora não expira");
        check(!TrashUtil.isExpired(now - TrashUtil.RETENTION_MS + 1, now),
                "dentro da retenção não expira");
        check(TrashUtil.isExpired(now - TrashUtil.RETENTION_MS, now),
                "fim da retenção expira");
        check(TrashUtil.daysRemaining(0, now) == 0,
                "deletedAt 0 tem zero dias restantes");
        check(TrashUtil.daysRemaining(now + TrashUtil.DAY_MS, now) == 0,
                "deletedAt futuro tem zero dias restantes");
        check(TrashUtil.daysRemaining(now, now) == 30,
                "excluído agora tem 30 dias");

        System.out.println("AuditDataTest: todos passaram");
    }

    private static void check(boolean cond, String nome) {
        if (!cond) throw new AssertionError("FALHOU: " + nome);
        System.out.println("ok: " + nome);
    }
}
