package com.xbank.harness.context.application.port.in;

import com.xbank.harness.context.domain.ContextRequirement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public record AssembleContextProfileCommand(
        String profileId,
        String businessIntent,
        String memoryScope,
        String correlationId,
        List<ContextRequirement> requirements
) {

    public AssembleContextProfileCommand {
        profileId = requireNonBlank(profileId, "Profile id cannot be blank.");
        businessIntent = requireNonBlank(businessIntent, "Business intent cannot be blank.");
        memoryScope = requireNonBlank(memoryScope, "Memory scope cannot be blank.");
        correlationId = requireNonBlank(correlationId, "Correlation id cannot be blank.");
        if (requirements == null || requirements.isEmpty()) {
            throw new IllegalArgumentException("Context requirements cannot be null or empty.");
        }
        requirements = Collections.unmodifiableList(new ArrayList<>(requirements));
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }
}
