package com.xbank.harness.context.application.port.out;

import com.xbank.harness.context.domain.ContextEvidencePack;

public interface ContextEvidenceStorePort {
    void save(ContextEvidencePack evidencePack);
}
