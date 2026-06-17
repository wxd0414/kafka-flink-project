package com.example.evaluatoroptimizer.skill;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.skill
 * @Project：SpringAiGraph
 * @name：BasicTextSkill
 * @Date：2026/6/15 12:20
 * @Filename：BasicTextSkill
 * @Description:
 * @Version: 1.0
 */

@Component
public class BasicTextSkill {

    private static final Logger logger = LoggerFactory.getLogger(BasicTextSkill.class);

    @Tool(name = "trim_batch", description = "批量去除文本列表每一项首尾空格")
    public List<String> trimBatch(@ToolParam(description = "原始文本列表") List<String> textList) {
        return textList.stream()
                .map(String::trim)
                .toList();
    }

    @Tool(name = "filter_empty", description = "过滤掉列表中的空字符串")
    public List<String> filterEmpty(@ToolParam(description = "待过滤文本列表") List<String> textList) {
        return textList.stream()
                .filter(s -> !s.isBlank())
                .toList();
    }

    @Tool(name = "batch_sub", description = "批量截取文本前N个字符")
    public List<String> batchSub(
            @ToolParam(description = "文本列表") List<String> textList,
            @ToolParam(description = "截取长度") Integer length) {
        return textList.stream()
                .map(s -> s.length() > length ? s.substring(0, length) : s)
                .toList();
    }
}
