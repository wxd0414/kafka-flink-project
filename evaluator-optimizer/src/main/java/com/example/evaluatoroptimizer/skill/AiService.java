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
public class AiService {
    private final ChatClient chatClient;

    public AiService(ChatClient.Builder builder,
                     BasicTextSkill basicTextSkill,
                     PythonScriptSkill pythonScriptSkill,
                     ComplexBatchTextSkill complexBatchTextSkill) {
        // 只对外暴露【复杂主Skill】，子工具内部调用，不暴露给LLM（可选最佳实践）
        this.chatClient = builder
                .defaultTools(complexBatchTextSkill)
                .build();
    }

    public String chat(String input) {
        return chatClient.prompt().user(input).call().content();
    }
}
