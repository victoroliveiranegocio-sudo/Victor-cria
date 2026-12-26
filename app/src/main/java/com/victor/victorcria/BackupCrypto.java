package com.victor.victorcria;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Backup com senha (opcional): cifra o ZIP de backup inteiro com
 * AES-256-GCM e chave derivada da senha por PBKDF2-HMAC-SHA256.
 * Sem senha, nada muda: o arquivo continua o ZIP de sempre e backup
 * antigo sem senha restaura igual (quem decide é o magic abaixo).
 *
 * Formato v1 (cabeçalho fixo de 40 bytes + quadros):
 *   magic "VCBKENC" + versão 1 (8) | iterações PBKDF2 int32 BE (4) |
 *   salt aleatório (16) | nonce base aleatório (12)
 *   quadros: tamanho do cifrado int32 BE (4) | final 0/1 (1) | cifrado
 * Cada quadro cifra até 64 KiB do ZIP com nonce = base XOR índice do
 * quadro e AAD = cabeçalho + índice + flag final. Isso amarra ordem,
 * cabeçalho e fim do arquivo: quadro trocado/removido, arquivo
 * truncado ou byte alterado falha na autenticação GCM em vez de
 * restaurar pela metade. Senha errada falha já no 1º quadro.
 *
 * JVM pura (sem Android): testável em tools/testar.sh. PBKDF2 com
 * HMAC-SHA256 existe desde a API 26, que é o minSdk do app.
 */
final class BackupCrypto {
    private BackupCrypto() { }

    static final byte[] MAGIC = {'V', 'C', 'B', 'K', 'E', 'N', 'C', 1};
    static final int HEADER_BYTES = 40;
    /** OWASP p/ PBKDF2-HMAC-SHA256; gravado no cabeçalho p/ poder subir. */
    static final int ITERATIONS = 600_000;
    /** Teto na leitura: cabeçalho forjado não trava o aparelho derivando. */
    private static final int MIN_ITERATIONS = 1_000;
    private static final int MAX_ITERATIONS = 2_000_000;
    private static final int SALT_BYTES = 16;
    private static final int NONCE_BYTES = 12;
    private static final int CHUNK_BYTES = 64 * 1024;
    private static final int TAG_BYTES = 16;

    /** Senha errada ou arquivo corrompido (GCM não distingue os dois). */
    static final class WrongPasswordException extends IOException {
        WrongPasswordException() {
            super("Senha errada ou arquivo de backup corrompido.");
        }
    }

    /** O arquivo tem o magic de backup cifrado? (8 primeiros bytes) */
    static boolean looksEncrypted(byte[] head) {
        if (head == null || head.length < MAGIC.length) return false;
        for (int i = 0; i < MAGIC.length; i++) {
            if (head[i] != MAGIC[i]) return false;
        }
        return true;
    }

    static void encrypt(InputStream in, OutputStream out, char[] password)
            throws Exception {
        encrypt(in, out, password, ITERATIONS);
    }

    /** Iterações parametrizadas só p/ teste rápido; produção usa a
     *  constante acima (a trava confere). */
    static void encrypt(InputStream in, OutputStream out, char[] password,
                        int iterations) throws Exception {
        if (password == null || password.length == 0) {
            throw new IOException("Senha vazia não cifra backup.");
        }
        SecureRandom random = new SecureRandom();
        byte[] header = new byte[HEADER_BYTES];
        System.arraycopy(MAGIC, 0, header, 0, MAGIC.length);
        putInt(header, 8, iterations);
        byte[] salt = new byte[SALT_BYTES];
        byte[] nonce = new byte[NONCE_BYTES];
        random.nextBytes(salt);
        random.nextBytes(nonce);
        System.arraycopy(salt, 0, header, 12, SALT_BYTES);
        System.arraycopy(nonce, 0, header, 28, NONCE_BYTES);
        byte[] key = derive(password, slice(header, 12, SALT_BYTES), iterations);
        try {
            out.write(header);
            byte[] plain = new byte[CHUNK_BYTES];
            byte[] next = new byte[CHUNK_BYTES];
            int plainLen = readFully(in, plain);
            long index = 0;
            while (true) {
                // lê o próximo bloco antes de cifrar: só assim a flag
                // "final" do quadro atual é verdade, não palpite
                int nextLen = plainLen < CHUNK_BYTES ? -1 : readFully(in, next);
                boolean last = nextLen < 0;
                byte[] ciphered = crypt(Cipher.ENCRYPT_MODE, key, header,
                        index, last, plain, plainLen);
                byte[] frameHead = new byte[5];
                putInt(frameHead, 0, ciphered.length);
                frameHead[4] = (byte) (last ? 1 : 0);
                out.write(frameHead);
                out.write(ciphered);
                if (last) break;
                byte[] swap = plain;
                plain = next;
                next = swap;
                plainLen = nextLen;
                index++;
            }
            out.flush();
        } finally {
            Arrays.fill(key, (byte) 0);
        }
    }

    /**
     * Decifra conferindo cada quadro; para no teto de bytes em claro
     * (arquivo forjado não enche o disco). Qualquer falha de
     * autenticação vira WrongPasswordException e o chamador descarta
     * o parcial — dado atual nunca é tocado antes disso.
     */
    static void decrypt(InputStream in, OutputStream out, char[] password,
                        long maxPlainBytes) throws Exception {
        if (password == null || password.length == 0) {
            throw new WrongPasswordException();
        }
        byte[] header = new byte[HEADER_BYTES];
        if (readFully(in, header) < HEADER_BYTES || !looksEncrypted(header)) {
            throw new IOException("Não é um backup com senha do Victor Cria.");
        }
        int iterations = getInt(header, 8);
        if (iterations < MIN_ITERATIONS || iterations > MAX_ITERATIONS) {
            throw new IOException("Backup com senha em formato inválido.");
        }
        byte[] key = derive(password, slice(header, 12, SALT_BYTES), iterations);
        try {
            long index = 0;
            long total = 0;
            while (true) {
                byte[] frameHead = new byte[5];
                if (readFully(in, frameHead) < frameHead.length) {
                    throw new IOException("Backup com senha truncado.");
                }
                int cipheredLen = getInt(frameHead, 0);
                boolean last = frameHead[4] == 1;
                if (frameHead[4] != 0 && !last
                        || cipheredLen < TAG_BYTES
                        || cipheredLen > CHUNK_BYTES + TAG_BYTES
                        || (!last && cipheredLen != CHUNK_BYTES + TAG_BYTES)) {
                    throw new IOException("Backup com senha em formato inválido.");
                }
                byte[] ciphered = new byte[cipheredLen];
                if (readFully(in, ciphered) < cipheredLen) {
                    throw new IOException("Backup com senha truncado.");
                }
                byte[] plain;
                try {
                    plain = crypt(Cipher.DECRYPT_MODE, key, header,
                            index, last, ciphered, cipheredLen);
                } catch (AEADBadTagException e) {
                    throw new WrongPasswordException();
                }
                total += plain.length;
                if (total > maxPlainBytes) {
                    throw new IOException(
                            "Sem espaço livre para restaurar esse backup");
                }
                out.write(plain);
                if (last) break;
                index++;
            }
            if (in.read() != -1) {
                throw new IOException("Backup com senha com lixo no fim.");
            }
            out.flush();
        } finally {
            Arrays.fill(key, (byte) 0);
        }
    }

    private static byte[] crypt(int mode, byte[] key, byte[] header,
                                long index, boolean last,
                                byte[] data, int len) throws Exception {
        byte[] nonce = slice(header, 28, NONCE_BYTES);
        for (int i = 0; i < 8; i++) {
            nonce[NONCE_BYTES - 1 - i] ^= (byte) (index >>> (8 * i));
        }
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(mode, new SecretKeySpec(key, "AES"),
                new GCMParameterSpec(TAG_BYTES * 8, nonce));
        byte[] aad = new byte[HEADER_BYTES + 9];
        System.arraycopy(header, 0, aad, 0, HEADER_BYTES);
        for (int i = 0; i < 8; i++) {
            aad[HEADER_BYTES + i] = (byte) (index >>> (8 * (7 - i)));
        }
        aad[HEADER_BYTES + 8] = (byte) (last ? 1 : 0);
        cipher.updateAAD(aad);
        return cipher.doFinal(data, 0, len);
    }

    private static byte[] derive(char[] password, byte[] salt, int iterations)
            throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    /** Lê até encher o buffer ou EOF; devolve quantos bytes vieram. */
    private static int readFully(InputStream in, byte[] buf) throws IOException {
        int off = 0;
        while (off < buf.length) {
            int n = in.read(buf, off, buf.length - off);
            if (n < 0) break;
            off += n;
        }
        return off;
    }

    private static byte[] slice(byte[] src, int off, int len) {
        byte[] out = new byte[len];
        System.arraycopy(src, off, out, 0, len);
        return out;
    }

    private static void putInt(byte[] dst, int off, int value) {
        dst[off] = (byte) (value >>> 24);
        dst[off + 1] = (byte) (value >>> 16);
        dst[off + 2] = (byte) (value >>> 8);
        dst[off + 3] = (byte) value;
    }

    private static int getInt(byte[] src, int off) {
        return ((src[off] & 0xFF) << 24) | ((src[off + 1] & 0xFF) << 16)
                | ((src[off + 2] & 0xFF) << 8) | (src[off + 3] & 0xFF);
    }
}
