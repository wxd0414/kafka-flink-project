package com.example.evaluatoroptimizer.controller;

import com.example.evaluatoroptimizer.skill.AiService;
import com.example.evaluatoroptimizer.skill.AiSkillService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.controller
 * @Project：SpringAiGraph
 * @name：SimpleSkillController
 * @Date：2026/6/15 11:36
 * @Filename：SimpleSkillController
 * @Description:
 * @Version: 1.0
 */

@RestController
@RequestMapping("/simpleSkill")
public class SimpleSkillController {

    @Autowired
    private AiSkillService  aiSkillService;

    @Autowired
    private AiService aiService;

    @RequestMapping("/test")
    public String  testSkill(@RequestParam("message") String  message){
        String chat = aiSkillService.chat(message);
        return chat;
    }

    @PostMapping("/compile")
    public String  testCompileSkill(@RequestBody String  message){
        String chat = aiService.chat(message);
        return chat;
    }
}
