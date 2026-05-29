package com.hrup.hrupaiagent.tool;

import org.springframework.ai.document.Document;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.List;
import java.util.stream.Collectors;

public class FitnessKnowledgeTool {

    private final VectorStore vectorStore;

    public FitnessKnowledgeTool(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @Tool(description = "Search the fitness knowledge base for workout, exercise, recovery, nutrition, and fitness plan information")
    public String searchFitnessKnowledge(
            @ToolParam(description = "Fitness question or keywords to search in the knowledge base") String query) {
        List<Document> documents = vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(query)
                        .topK(5)
                        .build()
        );
        if (documents == null || documents.isEmpty()) {
            return "No relevant fitness knowledge found.";
        }
        return documents.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n\n---\n\n"));
    }
}
