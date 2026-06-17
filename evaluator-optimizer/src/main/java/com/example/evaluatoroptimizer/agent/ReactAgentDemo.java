package com.example.evaluatoroptimizer.agent;


import com.alibaba.cloud.ai.graph.CompiledGraph;
import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.exception.GraphStateException;
import com.example.evaluatoroptimizer.skill.TextSkill;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.agent
 * @Project：SpringAiGraph
 * @name：ReactAgentDemo
 * @Date：2026/6/15 14:46
 * @Filename：ReactAgentDemo
 * @Description:
 * @Version: 1.0
 */

@Configuration
public class ReactAgentDemo {

    @Bean
    public ReactAgent reactAgent(ChatClient chatClient, TextSkill textSkill) throws GraphStateException {
        // 关键：把业务工具实例转为 List<ToolCallback>
        List<ToolCallback> from = List.of(ToolCallbacks.from(textSkill));
        return ReactAgent.builder().
                chatClient(chatClient)
                .tools(from)
                .maxIterations(2)
                .build();

    }
    // 预编译图，全局单例，避免重复编译损耗性能
    @Bean
    public CompiledGraph compiledGraph(ReactAgent reactAgent) throws Exception {
        return reactAgent.getAndCompileGraph();
    }
}
