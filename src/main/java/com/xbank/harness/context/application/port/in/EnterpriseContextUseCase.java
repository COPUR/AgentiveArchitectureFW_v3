package com.xbank.harness.context.application.port.in;

import com.xbank.harness.context.domain.ArtifactCompletionResult;
import com.xbank.harness.context.domain.ContextEvidencePack;
import com.xbank.harness.context.domain.ContextHitlApproval;
import com.xbank.harness.context.domain.ContextProfile;
import com.xbank.harness.context.domain.MaterialArtifactType;

import java.util.List;
import java.util.Map;

public interface EnterpriseContextUseCase {

    ContextProfile assembleContextProfile(AssembleContextProfileCommand command);

    ContextProfile attachHitlApproval(ContextProfile profile, ContextHitlApproval approval);

    void enforcePreExecutionGate(ContextProfile profile, String consumerAgentId);

    ContextEvidencePack finalizeEvidencePack(
            ContextProfile profile,
            Map<String, String> runMetadata,
            List<String> exceptions
    );

    ArtifactCompletionResult validateMaterialArtifactCompletion(
            MaterialArtifactType artifactType,
            String artifactId,
            ContextProfile profile,
            ContextEvidencePack evidencePack
    );
}
