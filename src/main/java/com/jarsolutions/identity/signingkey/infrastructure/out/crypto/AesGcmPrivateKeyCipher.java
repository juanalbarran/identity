package com.jarsolutions.identity.signingkey.infrastructure.out.crypto;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

import com.jarsolutions.identity.common.infrastructure.config.IdentityProperties;
import com.jarsolutions.identity.signingkey.application.port.out.PrivateKeyCipherPort;

/**
 * AES-GCM (Advanced Encryption Standard in Galois/Counter Mode) with a 256-bit key
 * from {@code SIGNING_KEY_ENCRYPTION_KEY}. The stored value is Base64 of a random
 * 12-byte nonce followed by the ciphertext and its authentication tag.
 */
@Component
class AesGcmPrivateKeyCipher implements PrivateKeyCipherPort {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final int KEY_BYTES = 32;

    private final SecretKey key;
    private final SecureRandom random = new SecureRandom();

    AesGcmPrivateKeyCipher(IdentityProperties properties) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(properties.signingKeyEncryptionKey());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("identity.signing-key-encryption-key is not valid Base64", e);
        }
        if (bytes.length != KEY_BYTES) {
            throw new IllegalStateException("identity.signing-key-encryption-key must be " + KEY_BYTES
                    + " bytes (256 bits) encoded in Base64, but is " + bytes.length + " bytes");
        }
        this.key = new SecretKeySpec(bytes, "AES");
    }

    @Override
    public String encrypt(String plainPrivateKey) {
        try {
            byte[] nonce = new byte[NONCE_BYTES];
            random.nextBytes(nonce);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, nonce));
            byte[] ciphertext = cipher.doFinal(plainPrivateKey.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(
                    ByteBuffer.allocate(nonce.length + ciphertext.length).put(nonce).put(ciphertext).array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not encrypt a signing key", e);
        }
    }

    @Override
    public String decrypt(String encryptedPrivateKey) {
        try {
            byte[] stored = Base64.getDecoder().decode(encryptedPrivateKey);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, stored, 0, NONCE_BYTES));
            byte[] plain = cipher.doFinal(stored, NONCE_BYTES, stored.length - NONCE_BYTES);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException(
                    "Could not decrypt a signing key: is SIGNING_KEY_ENCRYPTION_KEY the one it was encrypted with?", e);
        }
    }
}
