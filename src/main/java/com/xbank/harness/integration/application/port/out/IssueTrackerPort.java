package com.xbank.harness.integration.application.port.out;

/**
 * Hexagonal outbound port for issue tracking integrations (Jira).
 */
public interface IssueTrackerPort {

    String createTicket(String title, String description);
}
