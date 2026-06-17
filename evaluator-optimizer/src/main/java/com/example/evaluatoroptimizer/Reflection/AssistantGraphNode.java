package com.example.evaluatoroptimizer.Reflection;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.OverAllStateFactory;
import com.alibaba.cloud.ai.graph.StateGraph;
import com.alibaba.cloud.ai.graph.action.AsyncNodeAction;
import com.alibaba.cloud.ai.graph.action.NodeAction;
import com.alibaba.cloud.ai.graph.agent.ReflectAgent;
import com.alibaba.cloud.ai.graph.node.LlmNode;
import com.alibaba.cloud.ai.graph.state.strategy.AppendStrategy;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.prompt.SystemPromptTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.Reflection
 * @Project：SpringAiGraph
 * @name：AssistantGraphNode
 * @Date：2026/6/14 19:02
 * @Filename：AssistantGraphNode
 * @Description:
 * @Version: 1.0
 */
public class AssistantGraphNode implements NodeAction {


    private final LlmNode  llmNode;

    private SystemPromptTemplate  systemPromptTemplate;

    private final String  NODE_ID = GraphConstant.INTENT_WRITE;

    private static final String CLASSIFIER_PROMPT_TEMPLATE = """
                You are an essay assistant tasked with writing excellent 5-paragraph essays.
                Generate the best essay possible for the user's request.
                If the user provides critique, respond with a revised version of your previous attempts.
                Only return the main content I need, without adding any other interactive language.
                Please answer in Chinese:
            """;

    public AssistantGraphNode(ChatClient chatClient) {
        this.systemPromptTemplate = new SystemPromptTemplate(CLASSIFIER_PROMPT_TEMPLATE);
        this.llmNode = LlmNode.builder()
                .systemPromptTemplate(systemPromptTemplate.render())
                .chatClient(chatClient)
                .messagesKey("messages")
                .build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private ChatClient chatClient;

        public Builder chatClient(ChatClient chatClient) {
            this.chatClient = chatClient;
            return this;
        }

        public AssistantGraphNode build() {
            if (chatClient == null) {
                throw new IllegalStateException("ChatClient must not be null");
            }
            return new AssistantGraphNode(chatClient);
        }
    }

    @Override
    public Map<String, Object> apply(OverAllState overAllState) throws Exception {
        //List<Message> messages = (List<Message>) overAllState.value(ReflectAgent.MESSAGES).get();
        List<Message> messages = safeGetMessages(overAllState);

        OverAllStateFactory stateFactory = () -> {
            OverAllState state = new OverAllState();
            state.registerKeyAndStrategy(ReflectAgent.MESSAGES, new AppendStrategy());
            return state;
        };

        StateGraph stateGraph = new StateGraph(stateFactory)
                .addNode(this.NODE_ID, AsyncNodeAction.node_async(llmNode))
                .addEdge(StateGraph.START, this.NODE_ID)
                .addEdge(this.NODE_ID, StateGraph.END);

        OverAllState invokeState = stateGraph.compile().invoke(Map.of(ReflectAgent.MESSAGES, messages)).get();
        List<Message> reactMessages = (List<Message>) invokeState.value(ReflectAgent.MESSAGES).orElseThrow();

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
