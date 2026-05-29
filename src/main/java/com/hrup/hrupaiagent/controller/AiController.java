package com.hrup.hrupaiagent.controller;

import com.hrup.hrupaiagent.app.ExerciseApp;
import jakarta.annotation.Resource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/ai")
public class AiController {

    @Resource
    private ExerciseApp exerciseApp;

    @GetMapping(value = "/exercise_app/chat/unified/sse/emitter", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter doUnifiedChatSseEmitter(@RequestParam String message, @RequestParam String chatId) {
        return exerciseApp.doChatUnifiedStream(message, chatId);
    }

    @GetMapping(value = "/exercise_app/chat/sse/emitter", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter doChatWithExerciseAppSseEmitter(@RequestParam String message, @RequestParam String chatId) {
        SseEmitter emitter = new SseEmitter(180000L);
        exerciseApp.doChatByStream(message, chatId)
                .subscribe(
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

    @GetMapping(value = "/exercise_app/agent/chat/sse/emitter", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter doChatWithEmbeddedAgentSseEmitter(@RequestParam String message, @RequestParam String chatId) {
        return exerciseApp.doChatWithEmbeddedAgentStream(message, chatId);
    }
}
