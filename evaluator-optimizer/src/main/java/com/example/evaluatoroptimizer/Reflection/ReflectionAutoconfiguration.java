package com.example.evaluatoroptimizer.Reflection;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import com.alibaba.cloud.ai.graph.CompiledGraph;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.OverAllStateFactory;
import com.alibaba.cloud.ai.graph.StateGraph;
import com.alibaba.cloud.ai.graph.action.AsyncNodeAction;
import com.alibaba.cloud.ai.graph.agent.ReflectAgent;
import com.alibaba.cloud.ai.graph.exception.GraphStateException;
import com.alibaba.cloud.ai.graph.state.strategy.AppendStrategy;
import com.alibaba.cloud.ai.graph.state.strategy.ReplaceStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.Reflection
 * @Project：SpringAiGraph
 * @name：RelectionAutoconfiguration
 * @Date：2026/6/14 19:21
 * @Filename：RelectionAutoconfiguration
 * @Description:
 * @Version: 1.0
 */

@Configuration
public class ReflectionAutoconfiguration {
    private static final Logger logger = LoggerFactory.getLogger(ReflectionAutoconfiguration.class);


    @Bean
    public CompiledGraph reflectGraph(ChatModel chatModel ,IntentNode intentNode)throws GraphStateException {

        ChatClient chatClient = ChatClient.builder(chatModel)
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .defaultOptions(DashScopeChatOptions.builder().withInternalToolExecutionEnabled(false).build())
                .build();

        AssistantGraphNode assistantGraphNode = AssistantGraphNode.builder().chatClient(chatClient).build();
        JudgeGraphNode judgeGraphNode = JudgeGraphNode.builder().chatClient(chatClient).build();

        // ==================== 1. 定义全局状态工厂 ====================
        OverAllStateFactory stateFactory = () -> {
            OverAllState state = new OverAllState();
            // 对话消息：追加策略，保留完整上下文
            state.registerKeyAndStrategy(GraphConstant.KEY_MESSAGES, new AppendStrategy());
            // 意图：覆盖策略，每次识别覆盖
            state.registerKeyAndStrategy(GraphConstant.INTENT, new ReplaceStrategy());
            return state;
        };

        ReflectAgent reflectAgent = ReflectAgent.builder()
                .graph(assistantGraphNode)
                .reflection(judgeGraphNode)
                .maxIterations(2)
                .build();

        CompiledGraph reflectGraph = reflectAgent.getAndCompileGraph();
        // ✅ 关键：用适配器把 CompiledGraph 包装成 NodeAction
        SubGraphNode reflectGraphNode = new SubGraphNode(reflectGraph);
        // ==================== 3. 构建主图：意图前置 + 分支路由 ====================
        StateGraph mainGraph = new StateGraph(stateFactory)
                // ✅ 2. 这里必须注册 IntentNode！不是 assistantGraphNode！
                .addNode(GraphConstant.NODE_INTENT, AsyncNodeAction.node_async(intentNode))
                // 注册节点
                //.addNode(GraphConstant.NODE_INTENT, AsyncNodeAction.node_async(assistantGraphNode))
                .addNode(GraphConstant.NODE_JUDGE, AsyncNodeAction.node_async(judgeGraphNode))

                // ✅ 修正：把 ReflectAgent 当成一个普通节点注册
                .addNode(GraphConstant.SUBGRAPH_REFLECT, AsyncNodeAction.node_async(reflectGraphNode))
                // 入口：开始 → 意图识别节点
                .addEdge(StateGraph.START, GraphConstant.NODE_INTENT);




        // ==================== 4. 条件分支路由 ====================
        mainGraph.addConditionalEdges(
                GraphConstant.NODE_INTENT,
                state -> { String intent = (String) state.value(GraphConstant.INTENT)
                        .orElse(GraphConstant.INTENT_OTHER);
                    logger.info("路由节点拿到意图：{}",intent);
                return CompletableFuture.completedFuture(intent);
               },
                Map.of(
                        GraphConstant.INTENT_WRITE, GraphConstant.SUBGRAPH_REFLECT,
                        GraphConstant.INTENT_CHECK, GraphConstant.NODE_JUDGE,
                        GraphConstant.INTENT_OTHER, StateGraph.END
                )
        );

        // 5. 普通边
        mainGraph.addEdge(GraphConstant.NODE_JUDGE, StateGraph.END);
        mainGraph.addEdge(GraphConstant.SUBGRAPH_REFLECT, StateGraph.END);

        return mainGraph.compile();
    }

}
