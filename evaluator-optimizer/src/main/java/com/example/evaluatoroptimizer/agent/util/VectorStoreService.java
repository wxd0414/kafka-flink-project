package com.example.evaluatoroptimizer.agent.util;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Author：朗朗乾坤
 * @Package：com.example.evaluatoroptimizer.agent.util
 * @Project：SpringAiGraph
 * @name：VectorStoreService
 * @Date：2026/6/14 14:04
 * @Filename：VectorStoreService
 * @Description:
 * @Version: 1.0
 */

@Service
public class VectorStoreService {
    private final EmbeddingModel embeddingModel;

    private final VectorStore vectorStore;

    public VectorStoreService(EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
        this.vectorStore = SimpleVectorStore.builder(embeddingModel).build();
    }

    public void addDocuments(List<Document> documents) {
        vectorStore.add(documents);
    }

    public List<Document> search(String query, int topK) {
        return vectorStore.similaritySearch(SearchRequest.builder().query(query).topK(topK).build());
    }

}
