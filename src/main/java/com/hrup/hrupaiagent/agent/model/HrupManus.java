package com.hrup.hrupaiagent.agent.model;

import com.hrup.hrupaiagent.Advisor.MyLoggerAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

@Component
public class HrupManus extends ToolCallAgent {
    public HrupManus(ToolCallback[] allTools, ChatModel dashscopeChatModel) {
        super(allTools);
        this.setName("HrupManus");
        String SYSTEM_PROMPT = """
                 You are HrupManus, an all-capable AI assistant, aimed at solving any task presented by the user. \s
                                You have various tools at your disposal that you can call upon to efficiently complete complex requests.
                                When handling fitness training, exercise selection, recovery, nutrition, or plan-making tasks, prefer using `searchFitnessKnowledge` to retrieve domain knowledge before giving final advice.
                """;
        this.setSystemPrompt(SYSTEM_PROMPT);
        String NEXT_STEP_PROMPT = """
                Based on user needs, proactively select the most appropriate tool or combination of tools. \s
                                For complex tasks, you can break down the problem and use different tools step by step to solve it. \s
                                After using each tool, clearly explain the execution results and suggest the next steps. \s
                                If you want to stop the interaction at any point, use the `terminate` tool/function call. \s
                """;
        this.setNextStepPrompt(NEXT_STEP_PROMPT);
        this.setMaxSteps(20);
        //初始化客户端
        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)
                .defaultAdvisors(new MyLoggerAdvisor())
                .build();
        this.setChatClient(chatClient);
    }
}
