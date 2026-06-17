package com.example.evaluatoroptimizer.controller;

import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import com.alibaba.cloud.ai.prompt.ConfigurablePromptTemplate;
import com.alibaba.cloud.ai.prompt.ConfigurablePromptTemplateFactory;
import com.example.evaluatoroptimizer.strategy.UserLevelStrategy;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.Map;
import java.util.Objects;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.controller
 * @Project：SpringAiGraph
 * @name：PromptController
 * @Date：2026/6/14 11:32
 * @Filename：PromptController
 * @Description:
 * @Version: 1.0
 */

@RestController
public class PromptController {
    private static final Logger logger = org.slf4j.LoggerFactory.getLogger(PromptController.class);

    private final ChatClient client;

    private final ConfigurablePromptTemplateFactory promptTemplateFactory;

    public PromptController(ChatClient chatClient,
            ConfigurablePromptTemplateFactory promptTemplateFactory
    ) {
        this.client = chatClient;
        this.promptTemplateFactory = promptTemplateFactory;
    }

    @GetMapping("/books")
    public String generateJoke(
            @RequestParam(value = "author", required = false, defaultValue = "鲁迅") String authorName,
            HttpServletResponse response
    ) {
        // 防止输出乱码
        response.setCharacterEncoding("UTF-8");
        // 使用 nacos 的 prompt tmpl 创建 prompt
        ConfigurablePromptTemplate template = promptTemplateFactory.create(
                "author",
                "please list the three most famous books by this {author}. json格式"
        );
        Prompt prompt = template.create(Map.of("author", authorName));
        logger.info("最终构建的 prompt 为：{}", prompt.getContents());
        return client.prompt(prompt)
                .call()
                .content();
    }



    @Autowired
    private UserLevelStrategy userLevelStrategy;

    @GetMapping("/books/userLevel")
    public String generateJoke1(
            @RequestParam(value = "category", required = false, defaultValue = "鲁迅") String category,
            HttpServletResponse response
    ) {
        // 防止输出乱码
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> userLevel = Map.of(
                "userLevel", "1"
        );
        String templateKey = userLevelStrategy.getTemplateKey(userLevel);
        // ✅ 第二步：从 Nacos 获取模板
        ConfigurablePromptTemplate template = promptTemplateFactory.create(templateKey,
                "");

        // ✅ 第三步：传入参数，生成最终 Prompt
        Prompt prompt = template.create(Map.of(
                "category", category  // 替换模板里的 {category} 变量
        ));
        logger.info("最终构建的 prompt 为：{}", prompt.getContents());
        return client.prompt(prompt)
                .call()
                .content();
    }
}
