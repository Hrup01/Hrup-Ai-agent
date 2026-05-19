package com.hrup.hrupaiagent.demo.invoke;

import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import jakarta.annotation.Resource;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

//@Component
public class SpringAiAiInvoke implements CommandLineRunner {
    @Resource(name = "dashscopeChatModel")
    private ChatModel dashscopeChatModel;


    @Override
    public void run(String... args) throws Exception {
        String answer = dashscopeChatModel.call("我是程序员Hrup");
        System.out.println(answer);
    }
}
