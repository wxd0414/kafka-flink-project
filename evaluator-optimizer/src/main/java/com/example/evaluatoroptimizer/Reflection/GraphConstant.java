package com.example.evaluatoroptimizer.Reflection;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.Reflection
 * @Project：SpringAiGraph
 * @name：GraphConstant
 * @Date：2026/6/14 23:27
 * @Filename：GraphConstant
 * @Description:
 * @Version: 1.0
 */
public class GraphConstant {

    //全局参数
    public final static String KEY_MESSAGES ="messages";
    public final static String INTENT ="intent";

    //意图编码
    public final static String INTENT_WRITE ="WRITE_ESSAY";
    public final static String INTENT_CHECK ="CHECK_ESSAY";
    public final static String INTENT_OTHER ="OTHER";

    //节点编码

    // ========== 节点ID ==========
    public static final String NODE_INTENT = "intent_node";
    public static final String NODE_JUDGE = "judge_node";
    public static final String SUBGRAPH_REFLECT = "reflect_subgraph";
}
