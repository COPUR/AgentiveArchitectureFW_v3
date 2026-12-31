package com.xbank.harness.integration.adapter.out.mock;

import com.xbank.harness.integration.application.port.out.IssueTrackerPort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Deterministic local/test mock adapter for {@link IssueTrackerPort}.
 */
@Component
@Profile({"local", "test"})
public class LocalMockIssueTrackerAdapter implements IssueTrackerPort {

    @Override
    public String createTicket(String title, String description) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Ticket title must not be blank");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Ticket description must not be blank");
        }
        return "JIRA_TICKET_CREATED: " + title.trim();
    }
}
