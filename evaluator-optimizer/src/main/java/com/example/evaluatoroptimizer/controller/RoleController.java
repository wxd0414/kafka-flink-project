package com.example.evaluatoroptimizer.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.SystemPromptTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.controller
 * @Project：SpringAiGraph
 * @name：RoleController
 * @Date：2026/6/13 17:41
 * @Filename：RoleController
 * @Description:
 * @Version: 1.0
 */

@RestController
public class RoleController {

    private final ChatClient chatClient;

    // 注入系统提示词模板文件
    @Value("classpath:/prompts/system-message.st")
    private Resource systemResource;
    public RoleController (ChatClient chatClient){
        this.chatClient = chatClient;
    }



    @RequestMapping("/roles")
    public Flux<String> generate(@RequestParam String  message,
                                 @RequestParam String name,
                                 @RequestParam String voice){

        //用户信息
        UserMessage userMessage = new UserMessage(message);
        //系统信息
        SystemPromptTemplate systemPromptTemplate = new SystemPromptTemplate(systemResource);
        Message systemMessage = systemPromptTemplate.createMessage(Map.of("name", name, "voice", voice));

       return chatClient.prompt(new Prompt(List.of(userMessage,systemMessage)))
                .stream().content();
    }

}
