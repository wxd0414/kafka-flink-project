package com.example.evaluatoroptimizer.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.controller
 * @Project：SpringAiGraph
 * @name：ChatController
 * @Date：2026/6/13 12:40
 * @Filename：ChatController
 * @Description:
 * @Version: 1.0
 */

@RestController
public class ChatController {

    private final ChatClient chatClient;

    public ChatController(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    @GetMapping("/chat")
    public String chat(@RequestParam String msg) {
        return chatClient.prompt(msg).call().content();
    }
    @GetMapping("/chat/stream")
    public Flux<String> streamChat(@RequestParam String msg) {
        return chatClient.prompt(msg).stream().content();
    }

    @GetMapping("/chat/memory")
    public String memoryChat(@RequestParam String msg ,@RequestParam String sessionId) {
        return chatClient.prompt(msg)
                .advisors(new SimpleLoggerAdvisor())
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID,sessionId))
                .call().content();
    }
}
