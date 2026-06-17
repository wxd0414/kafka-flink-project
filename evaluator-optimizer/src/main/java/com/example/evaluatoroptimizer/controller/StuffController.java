package com.example.evaluatoroptimizer.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.HashMap;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.controller
 * @Project：SpringAiGraph
 * @name：StuffController
 * @Date：2026/6/13 17:54
 * @Filename：StuffController
 * @Description:
 * @Version: 1.0
 */

@RestController
public class StuffController {

    private final  ChatClient chatClient;

    public StuffController(ChatClient chatClient){
        this.chatClient = chatClient;
    }

    @Value("classpath:prompts/qa-prompt.st")
    private Resource qaPrompt;

    @Value("classpath:docs/qa-prompt.st")
    private Resource docsToStuffResource;

    @RequestMapping("/stuff")
    public Flux<String> stuff(@RequestParam String message,
                             @RequestParam boolean stuff){


        PromptTemplate promptTemplate = new PromptTemplate(qaPrompt);
        HashMap<String, Object> map = new HashMap<>();

        map.put("question",message);
        if (stuff){
            map.put("context",docsToStuffResource);
        }else {
            map.put("context",null);
        }

        return  chatClient.prompt(promptTemplate.create(map)).stream().content();

    }
}
