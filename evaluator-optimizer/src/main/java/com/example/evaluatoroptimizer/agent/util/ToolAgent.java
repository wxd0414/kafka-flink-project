package com.example.evaluatoroptimizer.agent.util;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.action.NodeAction;

import java.util.Map;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.agent.util
 * @Project：SpringAiGraph
 * @name：ToolAgent
 * @Date：2026/6/14 14:06
 * @Filename：ToolAgent
 * @Description:
 * @Version: 1.0
 */


import com.example.evaluatoroptimizer.agent.Constant;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.document.Document;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;


public class ToolAgent implements NodeAction {

    private List<Document> documents;

    private ChatClient chatClient;

    private String inputTextKey;

    private String inputText;

    private VectorStoreService vectorStoreService;

    public ToolAgent(ChatClient chatClient, String inputTextKey, VectorStoreService vectorStoreService) {
        this.chatClient = chatClient;
        this.inputTextKey = inputTextKey;
        this.vectorStoreService = vectorStoreService;
    }

    public ToolAgent(ChatClient chatClient, String inputTextKey, List<Document> documents) {
        this.documents = documents;
        this.chatClient = chatClient;
        this.inputTextKey = inputTextKey;
    }

    private static final String CLASSIFIER_PROMPT_TEMPLATE = """
            ### Job Description
            You are a text keyword extraction engine that can analyze the questions passed in by users and extract the main keywords of this sentence.
            ### Task
            You need to extract one or more keywords from this sentence, without missing the main body of the user description
            ### Constraint
            Multiple keywords returned, separated by spaces
            """;

    @Override
    public Map<String, Object> apply(OverAllState state) throws Exception {

        if (documents == null) {
            this.documents = (List<Document>) state.value(Constant.TOOL_LIST).orElseThrow();
        }

        if (StringUtils.hasLength(inputTextKey)) {
            this.inputText = (String) state.value(inputTextKey).orElse(this.inputText);
        }

        ChatResponse response = chatClient.prompt()
                .system(CLASSIFIER_PROMPT_TEMPLATE)
                .user(inputText)
                .call()
                .chatResponse();

        List<Document> hitTool = vectorStoreService.search(response.getResult().getOutput().getText(), 3);

        Map<String, Object> updatedState = new HashMap<>();
        updatedState.put(Constant.HIT_TOOL, hitTool);
        if (state.value(inputTextKey).isPresent()) {
            updatedState.put(inputTextKey, response.getResult().getOutput().getText());
        }

        return updatedState;
    }
}
