package com.victor.victorcria;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Regras puras de importação/backup/Drive (FileUtil): whitelist do
 *  ZIP, nomes chapados, Range de retomada, checksum, cópia com teto/
 *  cancelamento e troca atômica com rollback.
 *  Compilar com android.jar no classpath (FileUtil referencia
 *  BitmapFactory, mas nenhum método de imagem é chamado aqui). */
public final class FileUtilTest {
    public static void main(String[] args) throws Exception {
        // whitelist do ZIP de backup
        check(FileUtil.classifyBackupEntry("data.json") == FileUtil.ENTRY_JSON,
                "data.json aceito");
        check(FileUtil.classifyBackupEntry("backup.json") == FileUtil.ENTRY_JSON,
                "backup.json aceito");
        check(FileUtil.classifyBackupEntry("profile-photo.img") == FileUtil.ENTRY_PROFILE,
                "foto de perfil aceita");
        check(FileUtil.classifyBackupEntry("images/abc-123.jpg") == FileUtil.ENTRY_IMAGE,
                "imagem chapada aceita");
        check(FileUtil.classifyBackupEntry("books/abc.pdf") == FileUtil.ENTRY_BOOK,
                "livro pdf aceito");
        check(FileUtil.classifyBackupEntry("../data.json") == FileUtil.ENTRY_INVALID,
                "zip-slip recusado");
        check(FileUtil.classifyBackupEntry("images/../../data.json") == FileUtil.ENTRY_INVALID,
                "travessia em images recusada");
        check(FileUtil.classifyBackupEntry("/etc/passwd") == FileUtil.ENTRY_INVALID,
                "absoluto recusado");
        check(FileUtil.classifyBackupEntry("images\\abc.jpg") == FileUtil.ENTRY_INVALID,
                "barra invertida recusada");
        check(FileUtil.classifyBackupEntry("images/sub/abc.jpg") == FileUtil.ENTRY_INVALID,
                "subpasta recusada");
        check(FileUtil.classifyBackupEntry("images/abc.apk") == FileUtil.ENTRY_INVALID,
                "executável em images recusado");
        check(FileUtil.classifyBackupEntry("books/abc.epub") == FileUtil.ENTRY_INVALID,
                "livro não-pdf recusado");
        check(FileUtil.classifyBackupEntry("shared_prefs/victorcria_drive.xml")
                        == FileUtil.ENTRY_INVALID,
                "prefs do Drive nunca entram");
        check(FileUtil.classifyBackupEntry("images/.hidden.jpg") == FileUtil.ENTRY_INVALID,
                "oculto recusado");
        check(FileUtil.classifyBackupEntry("") == FileUtil.ENTRY_INVALID,
                "vazio recusado");
        check(FileUtil.classifyBackupEntry(null) == FileUtil.ENTRY_INVALID,
                "nulo recusado");

        // nomes chapados (campo file do data.json)
        check(FileUtil.isSafeFlatFileName("abc-123.jpg"), "nome uuid ok");
        check(!FileUtil.isSafeFlatFileName("../data.json"), "file com .. recusado");
        check(!FileUtil.isSafeFlatFileName("a/b.jpg"), "file com / recusado");
        check(!FileUtil.isSafeFlatFileName("a\\b.jpg"), "file com \\ recusado");
        check(!FileUtil.isSafeFlatFileName(""), "file vazio recusado");
        check(!FileUtil.isSafeFlatFileName(".old"), "file oculto recusado");

        // extensão segura
        check("jpg".equals(FileUtil.safeExtension("../../evil")), "ext travessia vira jpg");
        check("png".equals(FileUtil.safeExtension(".PNG")), "ext normalizada");
        check("jpg".equals(FileUtil.safeExtension(null)), "ext nula vira jpg");
        check("jpg".equals(FileUtil.safeExtension("toolongext")), "ext longa vira jpg");

        // Range de retomada do upload (308)
        check(FileUtil.nextOffsetFromRangeHeader(null, 1000) == 0,
                "sem Range = nada confirmado");
        check(FileUtil.nextOffsetFromRangeHeader("bytes=0-499", 1000) == 500,
                "Range 0-499 continua em 500");
        check(FileUtil.nextOffsetFromRangeHeader("bytes=0-999", 1000) == 1000,
                "Range até o fim = tudo recebido, só falta confirmar");
        check(FileUtil.nextOffsetFromRangeHeader("lixo", 1000) == -1,
                "Range malformado não confiável");
        check(FileUtil.nextOffsetFromRangeHeader("bytes=10-499", 1000) == -1,
                "Range que não começa em 0 recusado");
        check("bytes 500-999/1000".equals(FileUtil.contentRange(500, 999, 1000)),
                "Content-Range montado");

        // Content-Range do download (206)
        check(FileUtil.contentRangeMatches("bytes 500-999/1000", 500, 1000),
                "206 no ponto certo aceito");
        check(!FileUtil.contentRangeMatches("bytes 0-999/1000", 500, 1000),
                "206 do zero com parcial recusado");
        check(!FileUtil.contentRangeMatches("bytes 500-999/2000", 500, 1000),
                "206 com total divergente recusado");
        check(!FileUtil.contentRangeMatches("bytes 500-999/*", 500, 1000),
                "206 sem total recusado quando total é conhecido");
        check(!FileUtil.contentRangeMatches(null, 500, 1000),
                "206 sem header recusado");

        // cópia com teto e cancelamento
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        long n = FileUtil.copyLimited(
                new ByteArrayInputStream("abc".getBytes(StandardCharsets.UTF_8)),
                out, 10, null);
        check(n == 3 && "abc".equals(out.toString("UTF-8")), "cópia normal");
        boolean threw = false;
        try {
            FileUtil.copyLimited(
                    new ByteArrayInputStream(new byte[100]),
                    new ByteArrayOutputStream(), 10, null);
        } catch (Exception e) {
            threw = true;
        }
        check(threw, "cópia acima do teto lança (não sucesso parcial)");
        threw = false;
        try {
            FileUtil.copyLimited(
                    new ByteArrayInputStream(new byte[100]),
                    new ByteArrayOutputStream(), 1000, () -> true);
        } catch (Exception e) {
            threw = true;
        }
        check(threw, "cópia cancelada lança");

        // checksum + troca atômica com rollback
        File dir = Files.createTempDirectory("fileutil-test").toFile();
        try {
            File f = new File(dir, "a.bin");
            Files.write(f.toPath(), "abc".getBytes(StandardCharsets.UTF_8));
            check("900150983cd24fb0d6963f7d28e17f72".equals(FileUtil.md5Hex(f)),
                    "md5 conhecido");
            check(FileUtil.checksumMatches(
                    "900150983CD24FB0D6963F7D28E17F72", FileUtil.md5Hex(f)),
                    "checksum sem caixa");
            check(!FileUtil.checksumMatches("", FileUtil.md5Hex(f)),
                    "checksum vazio nunca casa");

            File dest = new File(dir, "dest.txt");
            Files.write(dest.toPath(), "velho".getBytes(StandardCharsets.UTF_8));
            File tmp = new File(dir, "dest.txt.tmp");
            Files.write(tmp.toPath(), "novo".getBytes(StandardCharsets.UTF_8));
            FileUtil.atomicReplace(tmp, dest);
            check("novo".equals(new String(Files.readAllBytes(dest.toPath()),
                    StandardCharsets.UTF_8)), "troca atômica instala o novo");
            check(!new File(dir, "dest.txt.old").exists(),
                    ".old descartado após sucesso");
            threw = false;
            try {
                FileUtil.atomicReplace(new File(dir, "sumiu.tmp"), dest);
            } catch (Exception e) {
                threw = true;
            }
            check(threw && "novo".equals(new String(
                    Files.readAllBytes(dest.toPath()), StandardCharsets.UTF_8)),
                    "temporário sumido não apaga o atual");
        } finally {
            File[] kids = dir.listFiles();
            if (kids != null) for (File k : kids) k.delete();
            dir.delete();
        }

        System.out.println("FileUtilTest: todos passaram");
    }

    private static void check(boolean cond, String nome) {
        if (!cond) throw new AssertionError("FALHOU: " + nome);
        System.out.println("ok: " + nome);
    }
}
