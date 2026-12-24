package com.cxy.aihelp.ai.rag;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.http.client.jdk.JdkHttpClientBuilder;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.chroma.ChromaApiVersion;
import dev.langchain4j.store.embedding.chroma.ChromaEmbeddingStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class EmbeddingStoreConfig {

    @Bean
    public EmbeddingStore<TextSegment> embeddingStore(
            @Value("${chroma.base-url}") String baseUrl,
            @Value("${chroma.tenant}") String tenant,
            @Value("${chroma.database}") String database,
            @Value("${chroma.collection}") String collection) {
        return ChromaEmbeddingStore.builder()
                .apiVersion(ChromaApiVersion.V2)
                .baseUrl(baseUrl)
                .tenantName(tenant)
                .databaseName(database)
                .collectionName(collection)
                .httpClientBuilder(new JdkHttpClientBuilder().httpClientBuilder(
                        HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)))
                .timeout(Duration.ofSeconds(30))
                .build();
    }
}
