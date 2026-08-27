package com.rikkei.smarthub.rag.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SourceDocument {
    private String documentId;
    private String documentName;
    private String pageNumber;
    private String articleNumber;
    private String clauseNumber;
    private String content;
    private double similarityScore;
    private Map<String, Object> metadata;
}