package com.example.evaluatoroptimizer.skill;

import com.example.evaluatoroptimizer.Reflection.IntentNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.skill
 * @Project：SpringAiGraph
 * @name：TextSkill
 * @Date：2026/6/15 11:34
 * @Filename：TextSkill
 * @Description:
 * @Version: 1.0
 */

@Component
public class TextSkill {
    private static final Logger logger = LoggerFactory.getLogger(TextSkill.class);

    /**
     * 文本转大写
     */
    @Tool(description = "将输入的英文文本全部转换为大写")
    public String toUpper(
            @ToolParam(description = "待处理的原始文本") String content) {
        logger.info("toUpper被调用，content:{}",content);
        return content.toUpperCase();
    }

    /**
     * 文本转小写
     */
    @Tool(description = "将输入的英文文本全部转换为小写")
    public String toLower(
            @ToolParam(description = "待处理的原始文本") String content) {
        logger.info("toLower被调用，content:{}",content);
        return content.toLowerCase();
    }

    /**
     * 去除首尾空格
     */
    @Tool(description = "去除文本首尾的空白字符")
    public String trimText(
            @ToolParam(description = "待处理的原始文本") String content) {
        logger.info("trimText被调用，content:{}",content);

        return content.trim();
    }

    /**
     * 截取文本（取前N位）
     */
    @Tool(description = "截取文本前N个字符")
    public String subText(
            @ToolParam(description = "待处理的原始文本") String content,
            @ToolParam(description = "需要截取的字符数量，正整数") Integer length) {
        logger.info("subText被调用，content:{}",content);

        if (length <= 0 || content.length() <= length) {
            return content;
        }
        return content.substring(0, length);
    }
}
