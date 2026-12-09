package com.jarsolutions.identity.issuance.infrastructure.in.startup;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.jarsolutions.identity.IntegrationTest;
import com.jarsolutions.identity.issuance.application.port.in.EnsureActiveSigningKeyUseCase;
import com.jarsolutions.identity.issuance.application.port.in.GetSigningKeysQuery;
import com.jarsolutions.identity.issuance.domain.signingkey.KeyMaterial;

@IntegrationTest
class SigningKeyBootstrapIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EnsureActiveSigningKeyUseCase ensureActiveSigningKey;

    @Autowired
    private GetSigningKeysQuery signingKeys;

    @Test
    void startupCreatesOneActiveKeyStoredEncrypted() {
        List<Map<String, Object>> active = jdbc.queryForList(
                "select kid, algorithm, public_key, private_key_encrypted from signing_keys where status = 'ACTIVE'");

        assertThat(active).hasSize(1);
        Map<String, Object> key = active.getFirst();
        assertThat(key.get("algorithm")).isEqualTo("RS256");
        assertThat((String) key.get("public_key")).contains("\"kty\":\"RSA\"").doesNotContain("\"d\"");
        assertThat((String) key.get("private_key_encrypted")).doesNotContain("kty").doesNotContain("\"d\"");

        KeyMaterial decrypted = signingKeys.activeKey();
        assertThat(decrypted.kid()).isEqualTo(key.get("kid"));
        assertThat(decrypted.privateKey()).contains("\"d\"");
    }

    @Test
    void anExistingActiveKeyIsKept() {
        String kid = signingKeys.activeKey().kid();

        ensureActiveSigningKey.ensureActiveKey();

        assertThat(signingKeys.activeKey().kid()).isEqualTo(kid);
        assertThat(jdbc.queryForObject("select count(*) from signing_keys", Integer.class)).isEqualTo(1);
    }
}
