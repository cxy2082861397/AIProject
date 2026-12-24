package com.cxy.aihelp.ai.model;

import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.openai.OpenAiChatModel;
import jakarta.annotation.Resource;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "langchain4j.open-ai.chat-model")
@Data
public class QwenChatModelConfig {

    private String modelName;

    private String apikey;

    private String baseUrl;

    @Resource
    private ChatModelListener chatModelListener;

    @Bean
    public ChatModel myQwenChatModel(){
        return OpenAiChatModel.builder()
                .modelName(modelName)
                .apiKey(apikey)
                .baseUrl(baseUrl)
                .listeners(List.of(chatModelListener))
                .build();
    }
}
