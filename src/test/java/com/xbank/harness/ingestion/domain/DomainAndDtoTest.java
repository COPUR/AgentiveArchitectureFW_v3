package com.xbank.harness.ingestion.domain;

import com.xbank.harness.compliance.adapter.out.persistence.RegulatoryRuleEntity;
import com.xbank.harness.orchestration.application.port.in.TaskDTO;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DomainAndDtoTest {

    @Test
    void coversRequirementTaskDtoAndRegulatoryRuleEntityAccessors() {
        Requirement req = new Requirement("REQ-1", "Support FAPI2 balance inquiry");
        req.setMappedDomain("Current Account");
        assertEquals("REQ-1", req.getId());
        assertEquals("Support FAPI2 balance inquiry", req.getContent());
        assertEquals("Current Account", req.getMappedDomain());

        TaskDTO dto = new TaskDTO("T-1", "Implement balance controller", "PRD-1");
        assertEquals("PENDING", dto.getStatus());
        assertEquals("PRD-1", dto.getRelatedPrd());
        dto.setRelatedPrd("PRD-2");
        assertEquals("PRD-2", dto.getRelatedPrd());

        UUID ruleId = UUID.randomUUID();
        RegulatoryRuleEntity entity = new RegulatoryRuleEntity();
        entity.setId(ruleId);
        entity.setRuleCode("PCI-DSS-3.5");
        entity.setDescription("Mask PANs in logs and storage");
        entity.setEmbedding("[0.1,0.2]");
        assertEquals(ruleId, entity.getId());
        assertEquals("PCI-DSS-3.5", entity.getRuleCode());
        assertEquals("Mask PANs in logs and storage", entity.getDescription());
        assertEquals("[0.1,0.2]", entity.getEmbedding());
    }
}
