package com.victor.victorcria;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Cofre local: cifra texto sensivel (tokens do Drive, sessao de
 *  upload) com AES-GCM e chave do Android Keystore, que nao sai
 *  do aparelho. Formato "v1:" + base64(iv || cifrado). Texto sem
 *  o prefixo e legado em claro: quem le migra regravando. Se o
 *  Keystore falhar, devolve null e o chamador mantem o caminho
 *  antigo em vez de perder a conta. */
final class SecretBox {
    private static final String ALIAS = "victorcria-secretbox";
    static final String PREFIX = "v1:";

    private SecretBox() { }

    static boolean isSealed(String value) {
        return value != null && value.startsWith(PREFIX);
    }

    private static SecretKey key(boolean create) throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(ALIAS)) {
            return (SecretKey) ks.getKey(ALIAS, null);
        }
        if (!create) return null;
        KeyGenerator gen = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT
                        | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(
                        KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return gen.generateKey();
    }

    /** Cifra; null se o Keystore nao estiver disponivel. */
    static String seal(String plain) {
        if (plain == null) return null;
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key(true));
            byte[] iv = cipher.getIV();
            byte[] body = cipher.doFinal(
                    plain.getBytes(StandardCharsets.UTF_8));
            byte[] all = new byte[iv.length + body.length];
            System.arraycopy(iv, 0, all, 0, iv.length);
            System.arraycopy(body, 0, all, iv.length, body.length);
            return PREFIX + Base64.encodeToString(all, Base64.NO_WRAP);
        } catch (Exception e) {
            return null;
        }
    }

    /** Abre texto selado; texto legado em claro volta como esta;
     *  null se selado e nao der para abrir. */
    static String open(String value) {
        if (value == null || !isSealed(value)) return value;
        try {
            byte[] all = Base64.decode(
                    value.substring(PREFIX.length()), Base64.NO_WRAP);
            if (all.length <= 12) return null;
            byte[] iv = new byte[12];
            System.arraycopy(all, 0, iv, 0, 12);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key(false),
                    new GCMParameterSpec(128, iv));
            byte[] plain = cipher.doFinal(all, 12, all.length - 12);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }
}
