package com.hrup.hrupaiagent.agent.model;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.ToolCallback;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Base ReAct-style agent with explicit external tool execution control.
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Slf4j
public class ToolCallAgent extends ReActAgent {

    private static final int MAX_CONSECUTIVE_IDENTICAL_TOOL_CALLS = 3;

    private final ToolCallback[] availableTools;
    private ChatResponse toolCallChatResponse;
    private final ToolCallingManager toolCallingManager;
    private final ChatOptions chatOptions;

    // Loop detection state
    private String lastToolCallSignature;
    private int consecutiveIdenticalToolCalls = 0;

    public ToolCallAgent(ToolCallback[] availableTools) {
        super();
        this.availableTools = availableTools;
        this.toolCallingManager = ToolCallingManager.builder().build();
        this.chatOptions = DashScopeChatOptions.builder()
                .withInternalToolExecutionEnabled(false)
                .build();
    }

    @Override
    public boolean think() {
        if (getNextStepPrompt() != null && !getNextStepPrompt().isEmpty()) {
            getMessageList().add(new UserMessage(getNextStepPrompt()));
        }

        List<Message> messageList = getMessageList();
        Prompt prompt = new Prompt(messageList, chatOptions);

        try {
            ChatResponse chatResponse = getChatClient().prompt(prompt)
                    .system(getSystemPrompt())
                    .tools(availableTools)
                    .call()
                    .chatResponse();

            this.toolCallChatResponse = chatResponse;
            AssistantMessage assistantMessage = chatResponse.getResult().getOutput();
            List<AssistantMessage.ToolCall> toolCallList = assistantMessage.getToolCalls();

            log.info("{} think result: {}", getName(), assistantMessage.getText());
            log.info("{} selected {} tool call(s)", getName(), toolCallList.size());

            if (isToolCallLoopDetected(toolCallList)) {
                return false;
            }

            String toolCallInfo = toolCallList.stream()
                    .map(toolCall -> String.format("tool=%s, args=%s", toolCall.name(), toolCall.arguments()))
                    .collect(Collectors.joining("\n"));
            if (!toolCallInfo.isEmpty()) {
                log.info(toolCallInfo);
            }

            if (toolCallList.isEmpty()) {
                getMessageList().add(assistantMessage);
                return false;
            }
            return true;
        } catch (Exception e) {
            log.error("{} think phase failed: {}", getName(), e.getMessage(), e);
            getMessageList().add(new AssistantMessage("Error during thinking: " + e.getMessage()));
            return false;
        }
    }

    @Override
    public String act() {
        if (!toolCallChatResponse.hasToolCalls()) {
            return "No tool call.";
        }

        Prompt prompt = new Prompt(getMessageList(), chatOptions);
        ToolExecutionResult toolExecutionResult = toolCallingManager.executeToolCalls(prompt, toolCallChatResponse);

        setMessageList(toolExecutionResult.conversationHistory());
        ToolResponseMessage toolResponseMessage = (ToolResponseMessage) CollUtil.getLast(toolExecutionResult.conversationHistory());

        String results = toolResponseMessage.getResponses().stream()
                .map(response -> "Tool " + response.name() + " finished. Result: " + response.responseData())
                .collect(Collectors.joining("\n"));

        boolean terminateToolCalled = toolResponseMessage.getResponses().stream()
                .anyMatch(response -> "doTerminate".equals(response.name()));
        if (terminateToolCalled) {
            setState(AgentState.FINISHED);
        }

        log.info(results);
        return results;
    }

    protected boolean isToolCallLoopDetected(List<AssistantMessage.ToolCall> toolCallList) {
        if (toolCallList == null || toolCallList.isEmpty()) {
            this.lastToolCallSignature = null;
            this.consecutiveIdenticalToolCalls = 0;
            return false;
        }

        String currentSignature = toolCallList.stream()
                .map(toolCall -> toolCall.name() + "::" + toolCall.arguments())
                .collect(Collectors.joining("||"));

        if (Objects.equals(currentSignature, lastToolCallSignature)) {
            consecutiveIdenticalToolCalls++;
        } else {
            lastToolCallSignature = currentSignature;
            consecutiveIdenticalToolCalls = 1;
        }

        if (consecutiveIdenticalToolCalls >= MAX_CONSECUTIVE_IDENTICAL_TOOL_CALLS) {
            setState(AgentState.FINISHED);
            log.warn("{} detected repeated identical tool calls {} times, terminating to prevent infinite loop. signature={}",
                    getName(), consecutiveIdenticalToolCalls, currentSignature);
            getMessageList().add(new AssistantMessage(
                    "Detected repeated identical tool calls. Task terminated to prevent infinite loop."));
            return true;
        }

        return false;
    }

    @Override
    protected void cleanup() {
        this.lastToolCallSignature = null;
        this.consecutiveIdenticalToolCalls = 0;
        super.cleanup();
    }
}