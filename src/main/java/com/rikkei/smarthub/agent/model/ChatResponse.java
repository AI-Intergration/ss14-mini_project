package com.rikkei.smarthub.agent.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {
    private String message;
    private boolean incidentCreated;
    private String incidentId;
    private String deliveryUpdated;
    private IncidentEntity extractedEntity;
    private List<String> toolCalls;
    private long processingTimeMs;
    private int promptTokens;
    private int completionTokens;
    private int totalTokens;
}