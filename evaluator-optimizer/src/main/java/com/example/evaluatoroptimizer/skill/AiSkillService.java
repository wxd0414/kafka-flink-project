package com.example.evaluatoroptimizer.skill;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.skill
 * @Project：SpringAiGraph
 * @name：AiSkillService
 * @Date：2026/6/15 11:36
 * @Filename：AiSkillService
 * @Description:
 * @Version: 1.0
 */

@Service
public class AiSkillService {
    private final ChatClient chatClient;

    // 自动注入上面的 TextSkill 工具
    public AiSkillService(ChatClient.Builder builder, TextSkill textSkill,
                          ExternalPythonSkill externalPythonSkill) {
        this.chatClient = builder
                .defaultTools(textSkill) // 注册 Skill 工具
                .defaultTools(externalPythonSkill) // 注册 externalPythonSkill 工具
                .build();
    }




    // 对外统一入口
    public String chat(String userInput) {
        // 1. LLM 分析：判断要不要调用工具、调用哪个、组装参数
        // 2. 【平台(Spring AI)】执行对应 Tool 方法
        // 3. 平台把工具结果回传给 LLM，生成最终回答
        return chatClient.prompt()
                .user(userInput)
                .call()
                .content();
    }
}
