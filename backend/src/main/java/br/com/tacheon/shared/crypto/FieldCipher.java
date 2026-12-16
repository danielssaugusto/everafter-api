package br.com.tacheon.shared.crypto;

import br.com.tacheon.shared.config.EverAfterProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

/** Criptografia autenticada (AES-256-GCM) para dados pessoais gravados no banco. */
@Component
public class FieldCipher {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final String VERSION_PREFIX = "v1:"; // permite trocar chave ou algoritmo no futuro
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecureRandom random = new SecureRandom();
    private final SecretKeySpec key;

    public FieldCipher(EverAfterProperties properties) {
        this.key = new SecretKeySpec(Base64.getDecoder().decode(properties.security().encryptionKey()), "AES");
    }

    public String encrypt(String plainText) {
        byte[] iv = new byte[IV_BYTES];
        random.nextBytes(iv);
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            byte[] payload = ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();
            return VERSION_PREFIX + Base64.getEncoder().encodeToString(payload);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao criptografar um campo", e);
        }
    }

    public String decrypt(String stored) {
        if (!stored.startsWith(VERSION_PREFIX)) {
            throw new IllegalStateException("Campo criptografado em formato desconhecido");
        }
        byte[] payload = Base64.getDecoder().decode(stored.substring(VERSION_PREFIX.length()));
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, payload, 0, IV_BYTES));
            return new String(cipher.doFinal(payload, IV_BYTES, payload.length - IV_BYTES), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao descriptografar um campo (a chave mudou?)", e);
        }
    }
}
