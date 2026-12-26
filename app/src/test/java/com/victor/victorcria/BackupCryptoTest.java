package com.victor.victorcria;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Random;

/** Backup com senha (BackupCrypto): round-trip, senha errada,
 *  adulteração, truncamento e compatibilidade de detecção com o
 *  ZIP antigo sem senha. Iterações baixas só aqui p/ rodar rápido;
 *  produção usa BackupCrypto.ITERATIONS (trava confere o valor). */
public final class BackupCryptoTest {
    private static final int FAST = 5_000;

    public static void main(String[] args) throws Exception {
        char[] senha = "senha-de-teste-123".toCharArray();

        // round-trip: vazio, pequeno e maior que um quadro (64 KiB)
        roundTrip(new byte[0], senha);
        roundTrip("{\"app\":\"victor-cria\"}".getBytes(StandardCharsets.UTF_8), senha);
        byte[] grande = new byte[200_000];
        new Random(42).nextBytes(grande);
        roundTrip(grande, senha);
        byte[] exato = new byte[64 * 1024];
        new Random(7).nextBytes(exato);
        roundTrip(exato, senha);

        // cifrado não vaza o conteúdo nem é ZIP
        byte[] marcador = "SEGREDO-DO-BACKUP".getBytes(StandardCharsets.UTF_8);
        byte[] cifrado = encrypt(marcador, senha);
        check(BackupCrypto.looksEncrypted(cifrado), "magic de cifrado detectado");
        check(!contains(cifrado, marcador), "conteúdo não aparece em claro");
        check(!BackupCrypto.looksEncrypted(
                new byte[]{'P', 'K', 3, 4, 0, 0, 0, 0}),
                "ZIP antigo sem senha não é confundido com cifrado");
        check(!BackupCrypto.looksEncrypted(new byte[0]), "vazio não é cifrado");
        check(!BackupCrypto.looksEncrypted(null), "nulo não é cifrado");

        // salt/nonce novos a cada exportação: mesmo conteúdo, arquivo outro
        check(!Arrays.equals(cifrado, encrypt(marcador, senha)),
                "duas exportações geram arquivos diferentes");

        // senha errada falha (não devolve lixo)
        expectWrongPassword(cifrado, "outra-senha".toCharArray(),
                "senha errada recusada");

        // byte adulterado no corpo falha na autenticação
        byte[] adulterado = cifrado.clone();
        adulterado[adulterado.length - 1] ^= 1;
        expectWrongPassword(adulterado, senha, "byte adulterado recusado");

        // cabeçalho adulterado (salt) também falha
        byte[] cabAdulterado = cifrado.clone();
        cabAdulterado[15] ^= 1;
        expectWrongPassword(cabAdulterado, senha, "cabeçalho adulterado recusado");

        // truncado e lixo no fim são recusados
        expectFailure(Arrays.copyOf(cifrado, cifrado.length - 3), senha,
                "arquivo truncado recusado");
        expectFailure(Arrays.copyOf(cifrado, BackupCrypto.HEADER_BYTES), senha,
                "só cabeçalho recusado");
        byte[] comLixo = Arrays.copyOf(cifrado, cifrado.length + 1);
        expectFailure(comLixo, senha, "lixo depois do fim recusado");

        // quadros trocados de lugar não passam (índice no AAD/nonce)
        byte[] doisQuadros = encrypt(grande, senha);
        int quadro = 5 + 64 * 1024 + 16;
        byte[] trocado = doisQuadros.clone();
        System.arraycopy(doisQuadros, BackupCrypto.HEADER_BYTES,
                trocado, BackupCrypto.HEADER_BYTES + quadro, quadro);
        System.arraycopy(doisQuadros, BackupCrypto.HEADER_BYTES + quadro,
                trocado, BackupCrypto.HEADER_BYTES, quadro);
        expectWrongPassword(trocado, senha, "quadros reordenados recusados");

        // teto de bytes em claro na decifração
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            BackupCrypto.decrypt(new ByteArrayInputStream(encrypt(grande, senha)),
                    out, senha, 1_000);
            throw new AssertionError("teto de decifração não barrou");
        } catch (java.io.IOException e) {
            check(e.getMessage().contains("espaço"),
                    "teto de decifração barra com motivo");
        }

        // senha vazia não cifra
        try {
            encrypt(marcador, new char[0]);
            throw new AssertionError("senha vazia cifrou");
        } catch (java.io.IOException expected) {
            check(true, "senha vazia recusada ao cifrar");
        }

        System.out.println("BackupCryptoTest OK");
    }

    private static byte[] encrypt(byte[] plain, char[] senha) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        BackupCrypto.encrypt(new ByteArrayInputStream(plain), out, senha, FAST);
        return out.toByteArray();
    }

    private static void roundTrip(byte[] plain, char[] senha) throws Exception {
        byte[] cifrado = encrypt(plain, senha);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        BackupCrypto.decrypt(new ByteArrayInputStream(cifrado), out, senha,
                Long.MAX_VALUE);
        check(Arrays.equals(plain, out.toByteArray()),
                "round-trip de " + plain.length + " bytes");
    }

    private static void expectWrongPassword(byte[] cifrado, char[] senha,
                                            String nome) throws Exception {
        try {
            BackupCrypto.decrypt(new ByteArrayInputStream(cifrado),
                    new ByteArrayOutputStream(), senha, Long.MAX_VALUE);
            throw new AssertionError(nome + ": decifrou!");
        } catch (BackupCrypto.WrongPasswordException expected) {
            check(true, nome);
        }
    }

    private static void expectFailure(byte[] cifrado, char[] senha,
                                      String nome) throws Exception {
        try {
            BackupCrypto.decrypt(new ByteArrayInputStream(cifrado),
                    new ByteArrayOutputStream(), senha, Long.MAX_VALUE);
            throw new AssertionError(nome + ": decifrou!");
        } catch (java.io.IOException expected) {
            check(true, nome);
        }
    }

    private static boolean contains(byte[] haystack, byte[] needle) {
        outer:
        for (int i = 0; i + needle.length <= haystack.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) continue outer;
            }
            return true;
        }
        return false;
    }

    private static void check(boolean cond, String nome) {
        if (!cond) throw new AssertionError("FALHOU: " + nome);
        System.out.println("ok: " + nome);
    }
}
