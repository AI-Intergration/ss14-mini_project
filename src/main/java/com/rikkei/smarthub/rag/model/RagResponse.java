package com.rikkei.smarthub.rag.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RagResponse {
    private String question;
    private String answer;
    private List<SourceDocument> sourceDocuments;
    private boolean hasAnswer;
    private String refusalReason;
    private long processingTimeMs;
    private int promptTokens;
    private int completionTokens;
    private int totalTokens;
}