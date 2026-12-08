package com.jarsolutions.identity.signingkey.infrastructure.out.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.time.Duration;
import java.util.Base64;

import org.junit.jupiter.api.Test;

import com.jarsolutions.identity.common.infrastructure.config.IdentityProperties;

class AesGcmPrivateKeyCipherTest {

    private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
    private static final String OTHER_KEY = Base64.getEncoder().encodeToString(new byte[] {
            1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16,
            17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32});

    @Test
    void encryptsAndDecrypts() {
        AesGcmPrivateKeyCipher cipher = cipher(KEY);

        String encrypted = cipher.encrypt("{\"d\":\"secret\"}");

        assertThat(encrypted).doesNotContain("secret");
        assertThat(cipher.encrypt("{\"d\":\"secret\"}")).as("random nonce").isNotEqualTo(encrypted);
        assertThat(cipher.decrypt(encrypted)).isEqualTo("{\"d\":\"secret\"}");
    }

    @Test
    void decryptingWithAnotherKeyFails() {
        String encrypted = cipher(KEY).encrypt("private");

        assertThatThrownBy(() -> cipher(OTHER_KEY).decrypt(encrypted))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SIGNING_KEY_ENCRYPTION_KEY");
    }

    @Test
    void tamperedCiphertextIsRejected() {
        byte[] stored = Base64.getDecoder().decode(cipher(KEY).encrypt("private"));
        stored[stored.length - 1] ^= 1;

        assertThatThrownBy(() -> cipher(KEY).decrypt(Base64.getEncoder().encodeToString(stored)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void keyOfTheWrongLengthFailsAtStartup() {
        String shortKey = Base64.getEncoder().encodeToString(new byte[16]);

        assertThatThrownBy(() -> cipher(shortKey)).hasMessageContaining("must be 32 bytes");
        assertThatThrownBy(() -> cipher("not base64!")).hasMessageContaining("not valid Base64");
    }

    private static AesGcmPrivateKeyCipher cipher(String key) {
        return new AesGcmPrivateKeyCipher(new IdentityProperties(URI.create("http://localhost"), key,
                new IdentityProperties.Tokens(Duration.ofMinutes(5), Duration.ofMinutes(15),
                        Duration.ofMinutes(15), Duration.ofDays(30)),
                new IdentityProperties.Admin(false)));
    }
}
