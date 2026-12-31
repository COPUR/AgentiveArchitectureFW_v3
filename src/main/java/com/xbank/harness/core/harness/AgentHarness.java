package com.xbank.harness.core.harness;

import com.xbank.harness.context.application.port.out.ContextRuntimeGatePort;
import com.xbank.harness.context.domain.ContextAccessDeniedException;
import com.xbank.harness.context.domain.ContextProfile;
import com.xbank.harness.core.config.AgentConfiguration;
import com.xbank.harness.core.memory.MemoryManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The core Agent Harness that acts as the control layer between the model and the real world.
 * Enforces dynamic sequencing instead of hardcoding execution flows.
 */
@Component
public class AgentHarness {
    
    private final LlmProvider llmProvider;
    private final List<HarnessLifecycleHooks> lifecycleHooks;
    private final Map<String, ToolDefinition> toolsByName;
    private final List<ToolDefinition> allTools;
    private final MemoryManager memoryManager;
    private final ContextRuntimeGatePort contextRuntimeGate;

    @Autowired
    public AgentHarness(
            LlmProvider llmProvider,
            List<ToolDefinition> tools,
            List<HarnessLifecycleHooks> lifecycleHooks,
            MemoryManager memoryManager,
            ContextRuntimeGatePort contextRuntimeGate
    ) {
        this.llmProvider = llmProvider;
        this.allTools = tools;
        this.toolsByName = tools.stream().collect(Collectors.toMap(ToolDefinition::getName, Function.identity()));
        this.lifecycleHooks = lifecycleHooks;
        this.memoryManager = memoryManager;
        this.contextRuntimeGate = contextRuntimeGate;
    }

    public AgentHarness(
            LlmProvider llmProvider,
            List<ToolDefinition> tools,
            List<HarnessLifecycleHooks> lifecycleHooks,
            MemoryManager memoryManager
    ) {
        this(llmProvider, tools, lifecycleHooks, memoryManager, null);
    }

    /**
     * Executes a production-bound governed task enforcing pre-prompt, pre-tool, and pre-memory
     * {@link ContextProfile} gates (ECA-E2E-001..005).
     */
    public String executeGovernedTask(
            String sessionId,
            AgentConfiguration config,
            String taskDescription,
            ContextProfile contextProfile
    ) {
        if (contextRuntimeGate == null) {
            throw new ContextAccessDeniedException(
                    "CONTEXT_GATE_UNCONFIGURED",
                    "ContextRuntimeGatePort is required for governed task execution.");
        }
        String agentId = config == null ? "" : config.getAgentId();
        contextRuntimeGate.enforceBeforeHarnessExecution(contextProfile, agentId);
        return executeInternal(sessionId, config, taskDescription, contextProfile);
    }

    /**
     * Executes a task using dynamic sequencing.
     * The model interprets instructions and determines the sequence of actions.
     */
    public String executeTask(String sessionId, AgentConfiguration config, String taskDescription) {
        return executeInternal(sessionId, config, taskDescription, null);
    }

    private String executeInternal(
            String sessionId,
            AgentConfiguration config,
            String taskDescription,
            ContextProfile contextProfile
    ) {
        // 1. Cross-Session Memory Management
        String previousContext = memoryManager.loadContext(sessionId);
        String currentContext = previousContext.isEmpty() ? taskDescription : previousContext + "\nNew Task: " + taskDescription;
        
        // 2. Configuration + ContextContract-Driven Tool Scoping
        Set<String> contractTools = contextProfile != null
                ? contextProfile.contract().allowedTools()
                : null;
        List<ToolDefinition> enabledTools = allTools.stream()
                .filter(t -> config.getEnabledTools().contains(t.getName()))
                .filter(t -> contractTools == null || contractTools.contains(t.getName()))
                .collect(Collectors.toList());

        int maxIterations = 10;
        int currentIteration = 0;
        String systemPrompt = config.getSystemPrompt();
        
        while (currentIteration < maxIterations) {
            LlmProvider.ModelResponse response = llmProvider.invoke(systemPrompt, currentContext, enabledTools);
            
            if (!response.isToolCall) {
                // The model decided the task is complete and returned text
                memoryManager.saveContext(sessionId, currentContext + "\nResult: " + response.textContent);
                return response.textContent;
            }
            
            ToolDefinition tool = toolsByName.get(response.toolName);
            if (tool == null || !config.getEnabledTools().contains(tool.getName())) {
                currentContext += "\nSystem Error: Tool " + response.toolName + " not found or not enabled.";
                currentIteration++;
                continue;
            }
            if (contextProfile != null && contextRuntimeGate != null) {
                contextRuntimeGate.enforceToolCallAllowed(contextProfile, config.getAgentId(), tool.getName());
            }
            
            // Lifecycle Hook: Before Tool Call
            for (HarnessLifecycleHooks hook : lifecycleHooks) {
                hook.beforeToolCall(tool, response.toolArguments);
            }
            
            // Execute Tool Callback
            String toolResult;
            try {
                toolResult = tool.execute(response.toolArguments);
            } catch (Exception e) {
                toolResult = "Error executing tool: " + e.getMessage();
            }
            
            // Lifecycle Hook: After Tool Call
            for (HarnessLifecycleHooks hook : lifecycleHooks) {
                hook.afterToolCall(tool, toolResult);
            }
            
            // Append result to context for next dynamic sequence step
            currentContext += "\nTool " + tool.getName() + " returned: " + toolResult;
            currentIteration++;
        }
        
        memoryManager.saveContext(sessionId, currentContext + "\nTask terminated after max iterations.");
        return "Task terminated after reaching maximum iterations (10).";
    }
}
