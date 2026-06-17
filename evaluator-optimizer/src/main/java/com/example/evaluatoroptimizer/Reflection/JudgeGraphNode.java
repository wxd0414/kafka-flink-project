package com.example.evaluatoroptimizer.Reflection;

import com.alibaba.cloud.ai.graph.CompiledGraph;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.OverAllStateFactory;
import com.alibaba.cloud.ai.graph.StateGraph;
import com.alibaba.cloud.ai.graph.action.AsyncNodeAction;
import com.alibaba.cloud.ai.graph.action.NodeAction;
import com.alibaba.cloud.ai.graph.agent.ReflectAgent;
import com.alibaba.cloud.ai.graph.node.LlmNode;
import com.alibaba.cloud.ai.graph.state.strategy.AppendStrategy;
import com.alibaba.cloud.ai.graph.state.strategy.ReplaceStrategy;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.SystemPromptTemplate;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.Reflection
 * @Project：SpringAiGraph
 * @name：JudgeGraphNode
 * @Date：2026/6/14 19:08
 * @Filename：JudgeGraphNode
 * @Description:
 * @Version: 1.0
 */
public class JudgeGraphNode implements NodeAction {

    private final LlmNode llmNode;

    private SystemPromptTemplate systemPromptTemplate;

    private final String  NODE_ID = GraphConstant.NODE_JUDGE;

    private static final String CLASSIFIER_PROMPT_TEMPLATE = """
                You are a teacher grading a student's essay submission. Provide detailed feedback and revision suggestions for the essay.
                Your feedback should cover the following aspects:
                - Length : Is the essay sufficiently developed? Does it meet the required length or need expansion/shortening?
                - Depth : Are the ideas well-developed? Is there sufficient analysis, evidence, or explanation?
                - Structure : Is the organization logical and clear? Are the introduction, transitions, and conclusion effective?
                - Style and Tone : Is the writing style appropriate for the purpose and audience? Is the tone consistent and professional?
                - Language Use : Are vocabulary, grammar, and sentence structure accurate and varied?
                - Focus only on providing actionable suggestions for improvement. Do not include grades, scores, or overall summary evaluations.
                Please respond in Chinese .
            """;


    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private ChatClient chatClient;

        public Builder chatClient(ChatClient chatClient) {
            this.chatClient = chatClient;
            return this;
        }

        public JudgeGraphNode build() {
            // 校验必填参数
            if (chatClient == null) {
                throw new IllegalStateException("ChatClient must be set");
            }
            return new JudgeGraphNode(chatClient);
        }
    }

    // ========== 【省略的 Builder 模式实现 - 结束】==========
    public JudgeGraphNode(ChatClient chatClient){
      this.systemPromptTemplate =   new SystemPromptTemplate(CLASSIFIER_PROMPT_TEMPLATE);
      this.llmNode = LlmNode.builder()
              .chatClient(chatClient)
              .systemPromptTemplate(systemPromptTemplate.render())
              .messagesKey(ReflectAgent.MESSAGES)
              .build();

    }

    @Override
    public Map<String, Object> apply(OverAllState overAllState) throws Exception {

        //List<Message> messages = (List<Message>)overAllState.value(ReflectAgent.MESSAGES).get();
        List<Message> messages = safeGetMessages(overAllState);
        OverAllStateFactory overAllStateFactory = ()->{
            OverAllState state = new OverAllState();
            state.registerKeyAndStrategy(ReflectAgent.MESSAGES,new AppendStrategy());
            return state;
        };

        StateGraph stateGraph = new StateGraph(overAllStateFactory)
                .addNode(this.NODE_ID, AsyncNodeAction.node_async(llmNode))
                .addEdge(StateGraph.START, this.NODE_ID)
                .addEdge(this.NODE_ID, StateGraph.END);

        CompiledGraph compile = stateGraph.compile();

        OverAllState invokeState = compile.invoke(Map.of(ReflectAgent.MESSAGES, messages)).get();
        UnaryOperator<List<Message>> convertLastToUserMessage = messageList -> {
            int size = messageList.size();
            if (size == 0)
                return messageList;
            Message last = messageList.get(size - 1);
            messageList.set(size - 1, new UserMessage(last.getText()));
            return messageList;
        };

        List<Message> reactMessages = (List<Message>) invokeState.value(ReflectAgent.MESSAGES).orElseThrow();
        convertLastToUserMessage.apply(reactMessages);

        return Map.of(ReflectAgent.MESSAGES, reactMessages);

    }

    // ✅ 新增：安全获取 messages 的工具方法
    private List<Message> safeGetMessages(OverAllState state) {
        Object value = state.value(ReflectAgent.MESSAGES).orElse(null);
        List<Message> result = new ArrayList<>();

        if (value instanceof List) {
            result.addAll((List<Message>) value);
        } else if (value instanceof Message) {
            result.add((Message) value);
        }

        return result;
    }
}
