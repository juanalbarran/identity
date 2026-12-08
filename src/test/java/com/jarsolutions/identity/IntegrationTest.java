package com.jarsolutions.identity;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

/**
 * The whole application against PostgreSQL in a container, with MockMvc. The
 * properties override the local {@code .env} files, so tests never load the demo data
 * and always use the same encryption key. Tests are not rolled back: each creates its
 * own tenants with unique names.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = {
        "identity.issuer=http://localhost",
        "identity.signing-key-encryption-key=" + IntegrationTest.ENCRYPTION_KEY,
        "spring.liquibase.contexts=test",
        "logging.level.org.hibernate.SQL=INFO",
        "logging.level.org.hibernate.orm.jdbc.bind=INFO"
})
@AutoConfigureMockMvc
@Import({PostgresTestcontainersConfiguration.class, IntegrationFixtures.class})
public @interface IntegrationTest {

    /** 32 bytes of zeros in Base64; for tests only. */
    String ENCRYPTION_KEY = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";
}
