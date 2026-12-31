package com.xbank.harness.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xbank.harness.agents.tools.AlfabetClient;
import com.xbank.harness.agents.tools.ConfluenceConnector;
import com.xbank.harness.agents.tools.JamaTraceabilityConnector;
import com.xbank.harness.agents.tools.JiraConnector;
import com.xbank.harness.integration.adapter.out.mock.LocalMockCmdbAdapter;
import com.xbank.harness.integration.adapter.out.mock.LocalMockDocumentationAdapter;
import com.xbank.harness.integration.adapter.out.mock.LocalMockIssueTrackerAdapter;
import com.xbank.harness.integration.adapter.out.mock.LocalMockTraceabilityAdapter;
import com.xbank.harness.integration.adapter.out.rest.RestCmdbAdapter;
import com.xbank.harness.integration.adapter.out.rest.RestDocumentationAdapter;
import com.xbank.harness.integration.adapter.out.rest.RestIssueTrackerAdapter;
import com.xbank.harness.integration.adapter.out.rest.RestTraceabilityAdapter;
import com.xbank.harness.integration.application.port.out.CmdbPort;
import com.xbank.harness.integration.application.port.out.DocumentationPort;
import com.xbank.harness.integration.application.port.out.IssueTrackerPort;
import com.xbank.harness.integration.application.port.out.TraceabilityPort;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * RED-first executable acceptance and unit tests for XBF-10 / EAF-US-008:
 * Hexagonal outbound ports (IssueTrackerPort, DocumentationPort, CmdbPort, TraceabilityPort),
 * local/test mock adapters, non-local REST adapters, and connector delegation.
 */
class OutboundPortsAndAdaptersTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void xbf10FeatureFileExistsAndContainsNonBoilerplateExecutableScenarios() throws Exception {
        Path feature = Path.of("features/backlog/xbf_10.feature");
        assertTrue(Files.isRegularFile(feature), "Missing features/backlog/xbf_10.feature");
        String content = Files.readString(feature);
        assertTrue(content.contains("@XBF-10"));
        assertTrue(content.contains("@EAF-US-008"));
        assertTrue(content.contains("IssueTrackerPort"));
        assertTrue(content.contains("DocumentationPort"));
        assertTrue(content.contains("CmdbPort"));
        assertTrue(content.contains("TraceabilityPort"));
        assertFalse(content.contains("is implemented as described"));
        assertFalse(content.contains("handles that input"));
    }

    @Test
    void localMockAdaptersImplementPortsWithProfileAnnotationsAndIdempotency() {
        LocalMockIssueTrackerAdapter jiraMock = new LocalMockIssueTrackerAdapter();
        LocalMockDocumentationAdapter confMock = new LocalMockDocumentationAdapter();
        LocalMockCmdbAdapter cmdbMock = new LocalMockCmdbAdapter();
        LocalMockTraceabilityAdapter jamaMock = new LocalMockTraceabilityAdapter();

        for (Class<?> mockCls : List.of(
                LocalMockIssueTrackerAdapter.class,
                LocalMockDocumentationAdapter.class,
                LocalMockCmdbAdapter.class,
                LocalMockTraceabilityAdapter.class)) {
            Profile profile = mockCls.getAnnotation(Profile.class);
            assertNotNull(profile, mockCls.getSimpleName() + " must declare @Profile");
            List<String> values = Arrays.asList(profile.value());
            assertTrue(values.contains("local") && values.contains("test"));
        }

        JiraConnector jira = new JiraConnector(jiraMock);
        ConfluenceConnector conf = new ConfluenceConnector(confMock);
        AlfabetClient alfabet = new AlfabetClient(cmdbMock);
        JamaTraceabilityConnector jama = new JamaTraceabilityConnector(jamaMock);

        ObjectNode jiraIn = mapper.createObjectNode().put("title", "CAB-10").put("description", "Review ports");
        assertEquals("JIRA_TICKET_CREATED: CAB-10", jira.execute(jiraIn));

        ObjectNode confIn = mapper.createObjectNode().put("pageTitle", "Open Finance LLD");
        assertEquals("CONFLUENCE_DATA_FOR_OPEN_FINANCE_LLD: Architecture Document details.", conf.execute(confIn));

        ObjectNode cmdbIn = mapper.createObjectNode().put("domain", "Payment Execution");
        assertTrue(alfabet.execute(cmdbIn).contains("TOPOLOGY_DATA_FOR_Payment Execution"));

        ObjectNode jamaIn = mapper.createObjectNode().put("requirementId", "EAF-US-008").put("artifactRef", "PR-29");
        assertEquals("link_jama_traceability", jama.getName());
        assertTrue(jama.getDescription().contains("Jama"));
        assertTrue(jama.getInputSchema().contains("requirementId"));
        String first = jama.execute(jamaIn);
        String second = jama.execute(jamaIn);
        assertEquals("JAMA_TRACE_LINKED: EAF-US-008 -> PR-29", first);
        assertEquals(first, second);
        assertEquals(1, jamaMock.recordedLinkCount());

        // No-arg constructor on JamaTraceabilityConnector works out of the box
        assertEquals("JAMA_TRACE_LINKED: EAF-US-008 -> PR-29", new JamaTraceabilityConnector().execute(jamaIn));
    }

    @Test
    void nonLocalRestAdaptersDeclareNonLocalProfileAndInvokeConfiguredEndpoints() {
        for (Class<?> restCls : List.of(
                RestIssueTrackerAdapter.class,
                RestDocumentationAdapter.class,
                RestCmdbAdapter.class,
                RestTraceabilityAdapter.class)) {
            Profile profile = restCls.getAnnotation(Profile.class);
            assertNotNull(profile, restCls.getSimpleName() + " must declare @Profile");
            assertEquals("!local & !test", profile.value()[0]);
        }

        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);

        server.expect(requestTo("https://jira.example.internal/rest/api/3/issue"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer jira-tok"))
                .andRespond(withSuccess("{\"key\":\"XBF-101\"}", MediaType.APPLICATION_JSON));

        server.expect(requestTo("https://conf.example.internal/wiki/rest/api/content?title=Open+Finance+LLD"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer conf-tok"))
                .andRespond(withSuccess("{\"results\":[{\"title\":\"Open Finance LLD\"}]}", MediaType.APPLICATION_JSON));

        server.expect(requestTo("https://alfabet.example.internal/api/v1/topology?domain=Payment+Execution"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer alfa-tok"))
                .andRespond(withSuccess("{\"domain\":\"Payment Execution\"}", MediaType.APPLICATION_JSON));

        server.expect(requestTo("https://jama.example.internal/rest/v1/relationships"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer jama-tok"))
                .andRespond(withSuccess("{\"id\":\"REL-8\"}", MediaType.APPLICATION_JSON));

        IssueTrackerPort jiraPort = new RestIssueTrackerAdapter(restTemplate, "https://jira.example.internal", "jira-tok");
        DocumentationPort confPort = new RestDocumentationAdapter(restTemplate, "https://conf.example.internal", "conf-tok");
        CmdbPort cmdbPort = new RestCmdbAdapter(restTemplate, "https://alfabet.example.internal", "alfa-tok");
        TraceabilityPort jamaPort = new RestTraceabilityAdapter(restTemplate, "https://jama.example.internal", "jama-tok");

        assertTrue(jiraPort.createTicket("CAB-10", "Desc").contains("XBF-101"));
        assertTrue(confPort.searchDocumentation("Open Finance LLD").contains("Open Finance LLD"));
        assertTrue(cmdbPort.queryTopology("Payment Execution").contains("Payment Execution"));
        assertTrue(jamaPort.linkRequirementTrace("EAF-US-008", "PR-29").contains("REL-8"));

        server.verify();
    }

    @Test
    void blankInputsAndMissingRestBaseUrlsFailClosedWithoutPartialState() {
        LocalMockIssueTrackerAdapter jiraMock = new LocalMockIssueTrackerAdapter();
        LocalMockDocumentationAdapter confMock = new LocalMockDocumentationAdapter();
        LocalMockCmdbAdapter cmdbMock = new LocalMockCmdbAdapter();
        LocalMockTraceabilityAdapter jamaMock = new LocalMockTraceabilityAdapter();

        assertThrows(IllegalArgumentException.class, () -> jiraMock.createTicket("  ", "desc"));
        assertThrows(IllegalArgumentException.class, () -> jiraMock.createTicket("title", ""));
        assertThrows(IllegalArgumentException.class, () -> confMock.searchDocumentation(""));
        assertThrows(IllegalArgumentException.class, () -> cmdbMock.queryTopology("   "));
        assertThrows(IllegalArgumentException.class, () -> jamaMock.linkRequirementTrace("", "PR-1"));
        assertThrows(IllegalArgumentException.class, () -> jamaMock.linkRequirementTrace("EAF-US-008", " "));
        assertEquals(0, jamaMock.recordedLinkCount());

        // Connectors fail closed on null/missing JSON fields
        assertThrows(IllegalArgumentException.class, () -> new JiraConnector(jiraMock).execute(null));
        assertThrows(IllegalArgumentException.class, () -> new ConfluenceConnector(confMock).execute(mapper.createObjectNode()));
        assertThrows(IllegalArgumentException.class, () -> new AlfabetClient(cmdbMock).execute(mapper.createObjectNode()));
        assertThrows(IllegalArgumentException.class, () -> new JamaTraceabilityConnector(jamaMock).execute(mapper.createObjectNode()));

        // REST adapters fail closed when baseUrl is missing in non-local profile (both Spring & RestTemplate ctors)
        RestTemplate rt = new RestTemplate();
        assertThrows(IllegalStateException.class, () -> new RestIssueTrackerAdapter(rt, "", "tok").createTicket("t", "d"));
        assertThrows(IllegalStateException.class, () -> new RestDocumentationAdapter(rt, " ", "tok").searchDocumentation("p"));
        assertThrows(IllegalStateException.class, () -> new RestCmdbAdapter(rt, "", "tok").queryTopology("dom"));
        assertThrows(IllegalStateException.class, () -> new RestTraceabilityAdapter(rt, "", "tok").linkRequirementTrace("r", "a"));
        assertThrows(IllegalStateException.class, () -> new RestIssueTrackerAdapter("", "").createTicket("t", "d"));
        assertThrows(IllegalStateException.class, () -> new RestDocumentationAdapter("", "").searchDocumentation("p"));
        assertThrows(IllegalStateException.class, () -> new RestCmdbAdapter("", "").queryTopology("dom"));
        assertThrows(IllegalStateException.class, () -> new RestTraceabilityAdapter("", "").linkRequirementTrace("r", "a"));
        assertThrows(IllegalArgumentException.class, () -> new RestIssueTrackerAdapter(rt, "https://jira.example.internal/", "").createTicket(" ", "d"));
    }
}
