package com.xbank.harness.integration.application.port.out;

/**
 * Hexagonal outbound port for enterprise CMDB topology queries (Alfabet).
 */
public interface CmdbPort {

    String queryTopology(String domain);
}
