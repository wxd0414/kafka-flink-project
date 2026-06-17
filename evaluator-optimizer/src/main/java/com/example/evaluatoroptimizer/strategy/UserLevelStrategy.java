package com.example.evaluatoroptimizer.strategy;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.strategy
 * @Project：SpringAiGraph
 * @name：UserLevelStrategy
 * @Date：2026/6/14 12:19
 * @Filename：UserLevelStrategy
 * @Description:
 * @Version: 1.0
 */

@Component
public class UserLevelStrategy implements PromptStrategy{
    @Override
    public String getTemplateKey(Map<String, Object> context) {

        Object userLevel = context.get("userLevel");
        if (userLevel != null && userLevel.toString().equals("VIP")){
            return "book-recommend-vip";
        } else {
            return "book-recommend-basic";
        }
    }
}
