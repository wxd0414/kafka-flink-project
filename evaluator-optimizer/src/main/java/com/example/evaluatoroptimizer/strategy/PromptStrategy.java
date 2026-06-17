package com.example.evaluatoroptimizer.strategy;

import java.util.Map;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer
 * @Project：SpringAiGraph
 * @name：PromptStrategy
 * @Date：2026/6/14 12:16
 * @Filename：PromptStrategy
 * @Description:
 * @Version: 1.0
 */
public interface PromptStrategy {

    String getTemplateKey(Map<String,Object> context);
}
