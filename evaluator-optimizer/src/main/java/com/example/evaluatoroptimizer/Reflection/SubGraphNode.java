package com.example.evaluatoroptimizer.Reflection;

import com.alibaba.cloud.ai.graph.CompiledGraph;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.action.NodeAction;

import java.util.Map;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.Reflection
 * @Project：SpringAiGraph
 * @name：SubGraphNode
 * @Date：2026/6/15 0:13
 * @Filename：SubGraphNode
 * @Description:
 * @Version: 1.0
 */
public class SubGraphNode implements NodeAction {

    private final CompiledGraph subGraph;

    public SubGraphNode(CompiledGraph subGraph) {
        this.subGraph = subGraph;
    }

    @Override
    public Map<String, Object> apply(OverAllState overAllState) throws Exception {
        // 从当前状态取出 messages
        Object messages = overAllState.value(GraphConstant.KEY_MESSAGES).orElse(null);

        // 手动构造参数传给子图
        Map<String, Object> param = Map.of(GraphConstant.KEY_MESSAGES, messages);

        // 执行子图（根据你的版本选 .block() 或 .get()）
        OverAllState resultState = subGraph.invoke(param).get(); // 优先试这个

        // 返回结果
        return Map.of(
                GraphConstant.KEY_MESSAGES, resultState.value(GraphConstant.KEY_MESSAGES).orElse(null)
        );
    }
}
