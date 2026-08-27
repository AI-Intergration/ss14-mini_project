package com.rikkei.smarthub.config;

import com.rikkei.smarthub.observability.advisor.LangfuseAdvisor;
import com.rikkei.smarthub.rag.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.vertexai.gemini.GeminiChatModel;
import org.springframework.ai.vertexai.gemini.GeminiEmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class AiConfig {

    @Value("${spring.ai.openai.api-key:}")
    private String openAiApiKey;

    @Value("${spring.ai.openai.chat.options.model:gpt-4o-mini}")
    private String openAiChatModel;

    @Value("${spring.ai.openai.embedding.options.model:text-embedding-3-small}")
    private String openAiEmbeddingModel;

    @Value("${spring.ai.vertex.ai.gemini.api-key:}")
    private String geminiApiKey;

    @Value("${spring.ai.vertex.ai.gemini.chat.options.model:gemini-1.5-flash}")
    private String geminiChatModel;

    @Value("${langfuse.enabled:true}")
    private boolean langfuseEnabled;

    @Bean
    @Primary
    public ChatClient chatClient(EmbeddingModel embeddingModel,
                                  LangfuseAdvisor langfuseAdvisor,
                                  QuestionAnswerAdvisor questionAnswerAdvisor) {
        // Default to OpenAI if API key is present, otherwise Gemini
        OpenAiApi openAiApi = OpenAiApi.builder()
                .apiKey(openAiApiKey)
                .build();
        
        OpenAiChatModel openAiChatModel = OpenAiChatModel.builder()
                .openAiApi(openAiApi)
                .defaultOptions(OpenAiChatModel.ChatOptions.builder()
                        .model(openAiChatModel)
                        .temperature(0.1)
                        .build())
                .build();

        ChatClient.Builder builder = ChatClient.builder(openAiChatModel)
                .defaultAdvisors(
                        new MessageChatMemoryAdvisor(new InMemoryChatMemory())
                );

        if (langfuseEnabled) {
            builder.defaultAdvisors(langfuseAdvisor);
        }

        builder.defaultAdvisors(questionAnswerAdvisor);

        return builder.build();
    }

    @Bean
    public ChatClient agentChatClient(LangfuseAdvisor langfuseAdvisor) {
        OpenAiApi openAiApi = OpenAiApi.builder()
                .apiKey(openAiApiKey)
                .build();
        
        OpenAiChatModel openAiChatModel = OpenAiChatModel.builder()
                .openAiApi(openAiApi)
                .defaultOptions(OpenAiChatModel.ChatOptions.builder()
                        .model(openAiChatModel)
                        .temperature(0.1)
                        .build())
                .build();

        ChatClient.Builder builder = ChatClient.builder(openAiChatModel)
                .defaultAdvisors(
                        new MessageChatMemoryAdvisor(new InMemoryChatMemory())
                );

        if (langfuseEnabled) {
            builder.defaultAdvisors(langfuseAdvisor);
        }

        return builder.build();
    }

    @Bean
    @Primary
    public EmbeddingModel embeddingModel() {
        if (!openAiApiKey.isBlank()) {
            OpenAiApi openAiApi = OpenAiApi.builder()
                    .apiKey(openAiApiKey)
                    .build();
            return OpenAiEmbeddingModel.builder()
                    .openAiApi(openAiApi)
                    .defaultOptions(OpenAiEmbeddingModel.EmbeddingOptions.builder()
                            .model(openAiEmbeddingModel)
                            .build())
                    .build();
        } else if (!geminiApiKey.isBlank()) {
            // Use Gemini as fallback
            return GeminiEmbeddingModel.builder()
                    .apiKey(geminiApiKey)
                    .build();
        }
        throw new IllegalStateException("No embedding model configured. Please provide OPENAI_API_KEY or GEMINI_API_KEY");
    }
}