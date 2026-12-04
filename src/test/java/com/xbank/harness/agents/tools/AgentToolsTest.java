package com.xbank.harness.agents.tools;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgentToolsTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void alfabetClientExecutesDomainQuery() {
        AlfabetClient client = new AlfabetClient();
        ObjectNode input = mapper.createObjectNode().put("domain", "Payment Execution");

        assertEquals("query_alfabet_cmdb", client.getName());
        assertTrue(client.getDescription().contains("Alfabet CMDB"));
        assertTrue(client.getInputSchema().contains("domain"));
        assertTrue(client.execute(input).contains("TOPOLOGY_DATA_FOR_Payment Execution"));
    }

    @Test
    void confluenceConnectorExecutesPageSearch() {
        ConfluenceConnector connector = new ConfluenceConnector();
        ObjectNode input = mapper.createObjectNode().put("pageTitle", "Open Finance LLD");

        assertEquals("search_confluence_docs", connector.getName());
        assertTrue(connector.getDescription().contains("Confluence"));
        assertTrue(connector.getInputSchema().contains("pageTitle"));
        assertTrue(connector.execute(input).contains("CONFLUENCE_DATA_FOR_OPEN_FINANCE_LLD"));
    }

    @Test
    void jiraConnectorCreatesTicketSummary() {
        JiraConnector jira = new JiraConnector();
        ObjectNode input = mapper.createObjectNode().put("title", "CAB-2026").put("description", "Review");

        assertEquals("create_jira_ticket", jira.getName());
        assertTrue(jira.getDescription().contains("Jira"));
        assertTrue(jira.getInputSchema().contains("title"));
        assertEquals("JIRA_TICKET_CREATED: CAB-2026", jira.execute(input));
    }

    @Test
    void vectorSearchServiceReturnsRegulatoryMatches() {
        VectorSearchService search = new VectorSearchService();
        ObjectNode input = mapper.createObjectNode().put("query", "fapi2 card cde");

        assertEquals("search_vector_database", search.getName());
        assertTrue(search.getDescription().contains("vector database"));
        assertTrue(search.getInputSchema().contains("query"));
        assertTrue(search.execute(input).contains("VECTOR_SEARCH_RESULTS_FOR_FAPI2_CARD_CDE"));
    }
}
