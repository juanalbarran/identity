package com.jarsolutions.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * The whole application starts against a database migrated by Liquibase, with
 * Hibernate validating every entity against it ({@code ddl-auto: validate}): a mapping
 * that does not match the schema fails this test.
 */
@SpringBootTest
@Import(PostgresTestcontainersConfiguration.class)
class SchemaValidationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void everyChangeSetIsApplied() throws IOException {
        String master = new ClassPathResource("db/changelog/db.changelog-master.yaml")
                .getContentAsString(StandardCharsets.UTF_8);
        long included = master.lines().filter(line -> line.strip().equals("- include:")).count();

        Integer applied = jdbcTemplate.queryForObject("select count(*) from databasechangelog", Integer.class);

        assertThat(applied).isEqualTo((int) included).isPositive();
    }
}
