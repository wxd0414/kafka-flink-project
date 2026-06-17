package com.example.evaluatoroptimizer.Reflection;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.action.NodeAction;
import com.example.evaluatoroptimizer.controller.BigToolController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.example.evaluatoroptimizer.Reflection.GraphConstant.INTENT;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.Reflection
 * @Project：SpringAiGraph
 * @name：IntentNode
 * @Date：2026/6/14 23:32
 * @Filename：IntentNode
 * @Description:
 * @Version: 1.0
 */
@Component
public class IntentNode implements NodeAction {
    private static final Logger logger = LoggerFactory.getLogger(IntentNode.class);


    // 意图识别Prompt（强约束，只输出固定编码）
    private static final String INTENT_PROMPT = """
            ## 任务
            你是严格的意图分类器，只能输出三个编码中的一个，绝对不能输出其他任何内容。
            
            ## 规则（必须严格遵守）
            1. 不要解释、不要说明、不要加标点、不要换行、不要加任何前缀
            2. 只能输出这三个大写编码：WRITE_ESSAY / CHECK_ESSAY / OTHER
            3. 必须全大写，必须完全一致
            
            ## 分类标准
            - WRITE_ESSAY：用户要求创作、写、生成、撰写文章、作文、内容
            - CHECK_ESSAY：用户要求批改、修改、点评、优化、润色、打分已有文章
            - OTHER：其他所有情况
            
            用户输入：{userContent}
            
            直接输出编码：
            """;


    private final ChatClient  chatClient;

    public IntentNode (ChatClient chatClient){
        this.chatClient = chatClient;

    }
    @Override
    public Map<String, Object> apply(OverAllState overAllState) throws Exception {

        logger.info("State 里所有 Key：" + overAllState);
        //首先获取 messages
         List<Message> messages = safeGetMessage(overAllState);
        logger.info("拿到的消息：{}" + messages);
        final String userContent = (messages != null && messages.size() >0) ? messages.get(0).getText() :"";
         //大模型判断用户意图
        String intent = chatClient.prompt()
                .user(u -> u.text(INTENT_PROMPT).param("userContent", userContent))
                .call()
                .content().trim().toUpperCase();

        logger.info("意图节点判断结果:{}",intent);
        //写入全局意图
        return Map.of(
                INTENT,intent
        );
    }

    private List<Message> safeGetMessage(OverAllState overAllState) {
        Object value = overAllState.value(GraphConstant.KEY_MESSAGES).orElse(null);
        List<Message> messages = new ArrayList<>();
        if (value == null){
            return null;
        }else {
            if (value instanceof  List){
                messages.addAll((List<Message>)value);
            } else if (value instanceof Message) {
                messages.add((Message)value );
            }
            return messages;
        }
    }
}
