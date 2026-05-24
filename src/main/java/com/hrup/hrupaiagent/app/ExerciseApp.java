package com.hrup.hrupaiagent.app;

import com.hrup.hrupaiagent.Advisor.MyLoggerAdvisor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;


import java.util.List;

@Slf4j
@Component
public class ExerciseApp {
    @Qualifier("exerciseAppVectorStore") 
    @jakarta.annotation.Resource
    private VectorStore ExerciseAppVectorStore;

    @Qualifier("exerciseAppRagCloudAdvisor")
    @jakarta.annotation.Resource
    private Advisor ExerciseAppCloudAdvisor;

    private final ChatClient chatClient;
    private final Resource systemPromptResource;

    public ExerciseApp(ChatModel dashscopeChatModel, ChatMemory chatMemory,
                       @Value("classpath:system_prompt.txt") Resource systemPromptResource, MyLoggerAdvisor myLoggerAdvisor) {
        this.systemPromptResource = systemPromptResource;
        PromptTemplate promptTemplate = new PromptTemplate(systemPromptResource);
        //初始化基于文件的会话记忆
        chatClient = ChatClient.builder(dashscopeChatModel)
                .defaultSystem(systemPromptResource)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory)
                                .build()
                        ,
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
        String additionalInstruction = "每次对话后都要生成健身结果，标题为{用户名}的健身报告，内容为建议列表";

        ExerciseReport exerciseReport = chatClient
                .prompt()
                .system(spec -> spec
                        .text(systemPromptResource)
                        .param("用户名", "用户")
                        .param("additional_instruction", additionalInstruction))
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                .call()
                .entity(ExerciseReport.class);
        log.info("exerciseReport: {}", exerciseReport);
        return exerciseReport;
    }

    public String doChatWithRag(String message, String chatId){
        ChatResponse chatResponse = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                //开启日志
                .advisors(new MyLoggerAdvisor())
                //应用知识库问答
                .advisors(new QuestionAnswerAdvisor(ExerciseAppVectorStore))
                .call()
                .chatResponse();
        String content = chatResponse.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }

    public String doChatWithCloudRag(String message, String chatId){
        ChatResponse chatResponse = chatClient
                .prompt()
                .user(message)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))
                //开启日志
                .advisors(new MyLoggerAdvisor())
                //应用知识库问答
                .advisors(ExerciseAppCloudAdvisor)
                .call()
                .chatResponse();
        String content = chatResponse.getResult().getOutput().getText();
        log.info("content: {}", content);
        return content;
    }

}
    record ExerciseReport(String title,List<String>  content){}


