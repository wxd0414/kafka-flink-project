package com.example.evaluatoroptimizer.controller;

import com.alibaba.cloud.ai.graph.CompiledGraph;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.agent.ReflectAgent;
import com.alibaba.cloud.ai.graph.exception.GraphRunnerException;
import com.example.evaluatoroptimizer.Reflection.GraphConstant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.controller
 * @Project：SpringAiGraph
 * @name：RelectionController
 * @Date：2026/6/14 18:58
 * @Filename：RelectionController
 * @Description:
 * @Version: 1.0
 */

@RestController
@RequestMapping("/reflection")
public class ReflectionController {
    private static final Logger logger = LoggerFactory.getLogger(ReflectionController.class);

    private final CompiledGraph  compiledGraph;

    public ReflectionController(@Qualifier("reflectGraph") CompiledGraph compiledGraph){
        this.compiledGraph = compiledGraph;
    }

    @GetMapping("/simpleChat")
    public String simpleChat(String query) throws GraphRunnerException {

        // ✅ 1. 用主图的 Key：GraphConstant.KEY_MESSAGES
        Map<String, Object> input = Map.of(
                GraphConstant.KEY_MESSAGES, List.of(new UserMessage(query))
        );

        OverAllState finalState = compiledGraph.invoke(input).get();

        // ✅ 2. 先判断意图
        String intent = finalState.<String>value(GraphConstant.INTENT).orElse("OTHER");

        // ✅ 3. OTHER 分支单独处理，不要走后面的消息过滤
        if ("OTHER".equals(intent)) {
            return "抱歉，我只能帮您写作文或批改作文，请重新描述您的需求~";
        }

        return compiledGraph.invoke(Map.of(ReflectAgent.MESSAGES, List.of(new UserMessage(query))))
                .get()
                .<List<Message>>value(ReflectAgent.MESSAGES)
                .orElseThrow()
                .stream()
                .filter(message -> message.getMessageType() == MessageType.ASSISTANT)
                .reduce((first, second) -> second)
                .map(Message::getText)
                .orElseThrow();
    }

}
