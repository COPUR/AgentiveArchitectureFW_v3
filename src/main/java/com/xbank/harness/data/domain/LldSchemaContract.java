package com.xbank.harness.data.domain;

import java.util.List;

/**
 * Typed Low-Level Design (LLD) database schema contract governed by Flyway migrations.
 */
public record LldSchemaContract(
        String schemaId,
        String serviceName,
        String tableName,
        String migrationVersion,
        List<String> columns,
        List<String> crossDatabaseForeignKeys,
        Integer pgVectorDimension
) {
    public LldSchemaContract {
        columns = columns == null ? List.of() : List.copyOf(columns);
        crossDatabaseForeignKeys = crossDatabaseForeignKeys == null ? List.of() : List.copyOf(crossDatabaseForeignKeys);
    }
}
