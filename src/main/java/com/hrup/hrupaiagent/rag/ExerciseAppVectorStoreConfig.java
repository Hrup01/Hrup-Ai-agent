package com.hrup.hrupaiagent.rag;

import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class ExerciseAppVectorStoreConfig {

    private final ExerciseAppDocumentLoader documentLoader;

    public ExerciseAppVectorStoreConfig(ExerciseAppDocumentLoader documentLoader) {
        this.documentLoader = documentLoader;
    }

    @Bean
    VectorStore exerciseAppVectorStore(EmbeddingModel dashscopeEmbeddingModel){
        SimpleVectorStore simpleVectorStore = SimpleVectorStore.builder(dashscopeEmbeddingModel)
                .build();

        //加载文档
        List<Document> documents = documentLoader.loadDocuments();
        simpleVectorStore.add(documents);
        return simpleVectorStore;
    }
}