package com.rikkei.smarthub.rag.service;

import com.rikkei.smarthub.delivery.entity.VectorStore;
import com.rikkei.smarthub.delivery.repository.VectorStoreRepository;
import com.rikkei.smarthub.rag.advisor.QuestionAnswerAdvisor;
import com.rikkei.smarthub.rag.model.RagRequest;
import com.rikkei.smarthub.rag.model.RagResponse;
import com.rikkei.smarthub.rag.model.SourceDocument;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RagQueryService {

    private final ChatClient chatClient;
    private final EmbeddingModel embeddingModel;
    private final VectorStoreRepository vectorStoreRepository;
    private final QuestionAnswerAdvisor questionAnswerAdvisor;

    @Value("${rag.similarity-threshold:0.7}")
    private double similarityThreshold;

    @Value("${rag.max-results:5}")
    private int maxResults;

    public RagQueryService(ChatClient chatClient,
                            EmbeddingModel embeddingModel,
                            VectorStoreRepository vectorStoreRepository,
                            QuestionAnswerAdvisor questionAnswerAdvisor) {
        this.chatClient = chatClient;
        this.embeddingModel = embeddingModel;
        this.vectorStoreRepository = vectorStoreRepository;
        this.questionAnswerAdvisor = questionAnswerAdvisor;
    }

    public RagResponse ask(RagRequest request) {
        Instant start = Instant.now();

        // 1. Embed the question
        float[] questionEmbedding = embeddingModel.embed(request.getQuestion());

        // 2. Search similar documents
        List<VectorStoreRepository.VectorStoreSimilarityResult> results = 
                vectorStoreRepository.findSimilar(questionEmbedding, 1.0 - request.getSimilarityThreshold(), request.getMaxResults());

        if (results.isEmpty()) {
            return RagResponse.builder()
                    .question(request.getQuestion())
                    .answer("Tôi không tìm thấy thông tin này trong tài liệu quy chế RikkeiExpress.")
                    .sourceDocuments(List.of())
                    .hasAnswer(false)
                    .refusalReason("No relevant documents found above similarity threshold")
                    .processingTimeMs(Duration.between(start, Instant.now()).toMillis())
                    .build();
        }

        // 3. Convert to Spring AI Documents
        List<Document> relevantDocs = results.stream()
                .map(r -> new Document(r.getContent(), r.getMetadata()))
                .collect(Collectors.toList());

        // 4. Build prompt with context
        String prompt = questionAnswerAdvisor.buildPrompt(request.getQuestion(), relevantDocs);

        // 5. Call LLM
        ChatResponse response = chatClient.prompt()
                .user(prompt)
                .call()
                .chatResponse();

        String answer = response.getResult().getOutput().getText();
        boolean hasAnswer = !answer.contains("không tìm thấy thông tin");

        // 6. Build source documents
        List<SourceDocument> sourceDocuments = results.stream()
                .map(r -> SourceDocument.builder()
                        .documentId(r.getId().toString())
                        .documentName((String) r.getMetadata().getOrDefault("documentName", "Quy chế RikkeiExpress"))
                        .pageNumber((String) r.getMetadata().getOrDefault("pageNumber", "N/A"))
                        .articleNumber((String) r.getMetadata().getOrDefault("articleNumber", "N/A"))
                        .clauseNumber((String) r.getMetadata().getOrDefault("clauseNumber", "N/A"))
                        .content(r.getContent().length() > 200 ? r.getContent().substring(0, 200) + "..." : r.getContent())
                        .similarityScore(1.0 - r.getDistance())
                        .metadata(r.getMetadata())
                        .build())
                .collect(Collectors.toList());

        // 7. Extract token usage
        int promptTokens = 0;
        int completionTokens = 0;
        if (response.getMetadata() != null) {
            promptTokens = (Integer) response.getMetadata().getOrDefault("promptTokens", 0);
            completionTokens = (Integer) response.getMetadata().getOrDefault("completionTokens", 0);
        }

        return RagResponse.builder()
                .question(request.getQuestion())
                .answer(answer)
                .sourceDocuments(sourceDocuments)
                .hasAnswer(hasAnswer)
                .refusalReason(hasAnswer ? null : "Answer not found in provided context")
                .processingTimeMs(Duration.between(start, Instant.now()).toMillis())
                .promptTokens(promptTokens)
                .completionTokens(completionTokens)
                .totalTokens(promptTokens + completionTokens)
                .build();
    }
}