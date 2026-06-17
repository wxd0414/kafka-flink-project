package com.example.evaluatoroptimizer.skill;

import lombok.RequiredArgsConstructor;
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
 * @name：ComplexBatchTextSkill
 * @Date：2026/6/15 12:27
 * @Filename：ComplexBatchTextSkill
 * @Description:
 * @Version: 1.0
 */

@Component
@RequiredArgsConstructor
public class ComplexBatchTextSkill {

    private static final Logger logger = LoggerFactory.getLogger(BasicTextSkill.class);

    // 注入所有子工具（内部调用，非注册给LLM）
    private final BasicTextSkill basicTextSkill;
    private final PythonScriptSkill pythonScriptSkill;

    // 对外暴露给LLM的【复杂总工具】
    @Tool(name = "batch_text_full_process",
            description = "复杂批量文本处理：去空格→过滤空值→转大写→截取前10字符，完整流水线")
    public List<String> fullBatchProcess(
            @ToolParam(description = "待处理的原始文本列表") List<String> originList) {

        // 重试次数
        final int MAX_RETRY = 1;
        int retryCount = 0;
        List<String> currentData = originList;

        while (retryCount <= MAX_RETRY) {
            try {
                // ========== 步骤1：批量去空格 ==========
                currentData = basicTextSkill.trimBatch(currentData);
                logger.info("步骤1完成：去空格后数据={}", currentData);

                // ========== 步骤2：过滤空文本 ==========
                currentData = basicTextSkill.filterEmpty(currentData);
                logger.info("步骤2完成：过滤空值后数据={}", currentData);

                // 分支：无有效数据，直接返回
                if (currentData.isEmpty()) {
                    logger.warn("流程终止：无有效文本");
                    return List.of("无有效文本数据");
                }

                // ========== 步骤3：Python脚本批量转大写 ==========
                currentData = pythonScriptSkill.batchUpper(currentData);
                logger.info("步骤3完成：转大写后数据={}", currentData);

                // ========== 步骤4：批量截取前10字符 ==========
                currentData = basicTextSkill.batchSub(currentData, 10);
                logger.info("步骤4完成：截取完成，最终结果={}", currentData);

                // 全部步骤执行成功
                return currentData;

            } catch (Exception e) {
                retryCount++;
                logger.error("流程执行异常，当前重试次数:{}", retryCount, e);
                if (retryCount > MAX_RETRY) {
                    return List.of("流程执行失败，已达最大重试次数：" + e.getMessage());
                }
            }
        }
        return List.of("未知错误");
    }
}
