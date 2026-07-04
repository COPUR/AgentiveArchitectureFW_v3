package com.xbank.harness.architecture.skillset;

import java.util.List;

public record AgentivePattern(
        String key,
        String name,
        String intent,
        String opfUsage,
        List<String> controls) {
}
