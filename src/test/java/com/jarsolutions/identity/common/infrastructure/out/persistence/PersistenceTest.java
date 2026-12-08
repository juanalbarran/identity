package com.jarsolutions.identity.common.infrastructure.out.persistence;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import com.jarsolutions.identity.PostgresTestcontainersConfiguration;

/**
 * A JPA slice test against PostgreSQL in a container, with the schema created by
 * Liquibase and checked by Hibernate ({@code ddl-auto: validate}). Each test runs in a
 * transaction that is rolled back.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({PostgresTestcontainersConfiguration.class, PersistenceFixtures.class})
public @interface PersistenceTest {
}
