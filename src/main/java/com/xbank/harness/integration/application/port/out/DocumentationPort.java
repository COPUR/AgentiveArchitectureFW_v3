package com.xbank.harness.integration.application.port.out;

/**
 * Hexagonal outbound port for enterprise architecture documentation lookup (Confluence).
 */
public interface DocumentationPort {

    String searchDocumentation(String pageTitle);
}
