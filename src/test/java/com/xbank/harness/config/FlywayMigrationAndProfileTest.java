package com.xbank.harness.config;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlywayMigrationAndProfileTest {

    @Test
    void shipsAllRequiredFlywayMigrationsOnClasspath() throws Exception {
        String v1 = readClasspath("db/migration/V1__init_regulatory_rules.sql");
        String v2 = readClasspath("db/migration/V2__init_accounts_and_cde_cards.sql");
        String v3 = readClasspath("db/migration/V3__init_audit_tra_tables.sql");
        String v4 = readClasspath("db/migration/V4__seed_regulatory_rules.sql");

        assertTrue(v1.contains("CREATE EXTENSION IF NOT EXISTS vector"));
        assertTrue(v1.contains("regulatory_rules"));
        assertTrue(v1.contains("vector(1536)"));

        assertTrue(v2.contains("tbl_accounts"));
        assertTrue(v2.contains("tbl_cards"));
        assertTrue(v2.contains("tbl_card_authorizations"));
        assertFalse(v2.toUpperCase().contains("REFERENCES TBL_ACCOUNTS"),
                "CDE cards table must not hold cross-database foreign keys to tbl_accounts");

        assertTrue(v3.contains("tbl_tra_reports"));
        assertTrue(v3.contains("tbl_cab_audit_log"));

        assertTrue(v4.contains("CBUAE"));
        assertTrue(v4.contains("PCI-DSS-V4"));
        assertTrue(v4.contains("GDPR"));
        assertTrue(v4.contains("FAPI2"));
    }

    @Test
    void openshiftProfileEnforcesValidateDdlAndFlywayEnabled() throws Exception {
        String openshiftYml = readClasspath("application-openshift.yml");

        assertTrue(openshiftYml.contains("ddl-auto: validate"));
        assertTrue(openshiftYml.contains("enabled: true"));
        assertTrue(openshiftYml.contains("classpath:db/migration"));
    }

    private String readClasspath(String path) throws Exception {
        ClassPathResource resource = new ClassPathResource(path);
        assertTrue(resource.exists(), "Expected classpath resource to exist: " + path);
        return resource.getContentAsString(StandardCharsets.UTF_8);
    }
}
