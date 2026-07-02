package com.xbank.harness.agents;

import com.xbank.harness.services.RulesEngine;
import com.xbank.harness.services.SlideCompiler;
import com.xbank.harness.services.TemporalOrchestrator;
import org.junit.jupiter.api.Test;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.stereotype.Service;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNull;

class LegacyAgentQuarantineTest {

    @Test
    void unsupportedLegacyAgentClassesAreNotSpringServices() {
        List<Class<?>> legacyClasses = List.of(
                Agent1Ingestion.class,
                Agent2Topographer.class,
                Agent3Scoper.class,
                Agent4Governor.class,
                Agent5Dora.class,
                RulesEngine.class,
                SlideCompiler.class,
                TemporalOrchestrator.class
        );

        for (Class<?> legacyClass : legacyClasses) {
            assertNull(
                    AnnotationUtils.findAnnotation(legacyClass, Service.class),
                    legacyClass.getSimpleName() + " must remain quarantined from Spring service registration");
        }
    }
}
