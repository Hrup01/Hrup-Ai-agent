package com.hrup.hrupaiagent.app;

import com.hrup.hrupaiagent.Advisor.MyLoggerAdvisor;
import com.hrup.hrupaiagent.agent.model.HrupManus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.util.List;

@Slf4j
@Component
public class ExerciseApp {

    @Qualifier("exerciseAppVectorStore")
    @jakarta.annotation.Resource
    private VectorStore exerciseAppVectorStore;

    @Qualifier("exerciseAppRagCloudAdvisor")
    @jakarta.annotation.Resource
    private Advisor exerciseAppCloudAdvisor;

    @jakarta.annotation.Resource
    private ToolCallback[] allTools;

    private final HrupManus hrupManus;
    private final ChatClient chatClient;
    private final Resource systemPromptResource;

    public ExerciseApp(
            ChatModel dashscopeChatModel,
            ChatMemory chatMemory,
            @Value("classpath:system_prompt.txt") Resource systemPromptResource,
            MyLoggerAdvisor myLoggerAdvisor,
            HrupManus hrupManus
    ) {
        this.hrupManus = hrupManus;
        this.systemPromptResource = systemPromptResource;

        // Keep prompt template load behavior for compatibility with existing resource prompt files.
        new PromptTemplate(systemPromptResource);

        this.chatClient = ChatClient.builder(dashscopeChatModel)
                .defaultSystem(systemPromptResource)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build(),
                        myLoggerAdvisor
                )
                .build();
    }

    public String doChat(String message, String chatId) {
        String content = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .call()
                .content();
        log.info("content: {}", content);
        return content;
    }

    public ExerciseReport doChatWithReport(String message, String chatId) {
        String additionalInstruction = "After each conversation, generate a fitness report with a title and actionable checklist.";

        ExerciseReport exerciseReport = chatClient
                .prompt()
                .system(spec -> spec
                        .text(systemPromptResource)
                        .param("user_name", "user")
                        .param("additional_instruction", additionalInstruction))
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .call()
                .entity(ExerciseReport.class);

        log.info("exerciseReport: {}", exerciseReport);
        return exerciseReport;
    }

    public String doChatWithRag(String message, String chatId) {
        ChatResponse chatResponse = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .advisors(new MyLoggerAdvisor())
                .advisors(new QuestionAnswerAdvisor(exerciseAppVectorStore))
                .call()
                .chatResponse();

        String content = chatResponse.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }

    public String doChatWithCloudRag(String message, String chatId) {
        ChatResponse chatResponse = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .advisors(new MyLoggerAdvisor())
                .advisors(exerciseAppCloudAdvisor)
                .call()
                .chatResponse();

        String content = chatResponse.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }

    public String doChatWithTools(String message, String chatId) {
        ChatResponse chatResponse = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .advisors(new MyLoggerAdvisor())
                .toolCallbacks(allTools)
                .call()
                .chatResponse();

        String content = chatResponse.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }

    @jakarta.annotation.Resource
    ToolCallbackProvider toolCallbackProvider;
    public String doChatWithMCP(String message, String chatId) {
        ChatResponse chatResponse = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .advisors(new MyLoggerAdvisor())
                .toolCallbacks(toolCallbackProvider)
                .call()
                .chatResponse();

        String content = chatResponse.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }


    /**
     * 将 HrupManus 嵌入到健身助手流程中。
     * chatId 保留用于接口兼容性及未来的多会话路由。
     */
    public String doChatWithEmbeddedAgent(String message, String chatId) {
        String result = hrupManus.run(buildFitnessScopedAgentPrompt(message, chatId));
        log.info("embedded agent result: {}", result);
        return result;
    }

    public SseEmitter doChatWithEmbeddedAgentStream(String message, String chatId) {
        return hrupManus.runStream(buildFitnessScopedAgentPrompt(message, chatId));
    }

    public SseEmitter doChatUnifiedStream(String message, String chatId) {
        ChatRoute route = selectRoute(message);
        log.info("unified chat route: {}, chatId: {}, message: {}", route, chatId, message);
        if (route == ChatRoute.RAG) {
            return toSseEmitter(doChatWithRagStream(message, chatId));
        }
        return doChatWithEmbeddedAgentStream(message, chatId);
    }

    public Flux<String> doChatWithRagStream(String message, String chatId) {
        return chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .advisors(new MyLoggerAdvisor())
                .advisors(new QuestionAnswerAdvisor(exerciseAppVectorStore))
                .stream()
                .content();
    }

    private String buildFitnessScopedAgentPrompt(String message, String chatId) {
        String fitnessScopedPrompt = """
                You are an execution sub-agent inside an intelligent fitness assistant.
                Prioritize fitness-related requests: workout plans, exercise selection, recovery, nutrition, and scheduling.
                Use tools when tasks require web search, scraping, downloading files, generating files, or multi-step execution.
                If a request is outside the fitness domain, briefly clarify and still provide helpful guidance.
                Current session id: %s

                User request:
                %s
                """.formatted(chatId, message);
        return fitnessScopedPrompt;
    }

    private SseEmitter toSseEmitter(Flux<String> contentFlux) {
        SseEmitter emitter = new SseEmitter(180000L);
        contentFlux.subscribe(
                chunk -> {
                    try {
                        emitter.send(chunk);
                    } catch (Exception e) {
                        emitter.completeWithError(e);
                    }
                },
                emitter::completeWithError,
                emitter::complete
        );
        return emitter;
    }

    private ChatRoute selectRoute(String message) {
        String normalizedMessage = message == null ? "" : message.toLowerCase();
        if (containsAny(normalizedMessage,
                "pdf", "download", "file", "search", "scrape", "web", "terminal", "command",
                "生成", "下载", "保存", "文件", "联网", "搜索", "查找", "最新", "网页", "抓取", "爬取", "执行", "命令", "运行")) {
            return ChatRoute.AGENT;
        }
        if (containsAny(normalizedMessage,
                "计划", "方案", "安排", "周期", "一周", "一个月", "详细", "定制", "综合", "分析", "对比", "报告")) {
            return ChatRoute.AGENT;
        }
        return ChatRoute.RAG;
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    public Flux<String> doChatByStream(String message, String chatId) {

        return chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .advisors(new MyLoggerAdvisor())
                .stream()
                .content();
    }

    private enum ChatRoute {
        RAG,
        AGENT
    }
}

record ExerciseReport(String title, List<String> content) {
}
