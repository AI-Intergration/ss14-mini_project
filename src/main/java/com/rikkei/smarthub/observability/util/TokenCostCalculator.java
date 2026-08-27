package com.rikkei.smarthub.observability.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class TokenCostCalculator {

    // Pricing per 1M tokens (USD) - as of 2024
    private static final double GPT4O_MINI_INPUT_COST_PER_1M = 0.15;
    private static final double GPT4O_MINI_OUTPUT_COST_PER_1M = 0.60;
    private static final double GEMINI_1_5_FLASH_INPUT_COST_PER_1M = 0.075;
    private static final double GEMINI_1_5_FLASH_OUTPUT_COST_PER_1M = 0.30;
    private static final double TEXT_EMBEDDING_3_SMALL_COST_PER_1M = 0.02;

    @Value("${spring.ai.openai.chat.options.model:gpt-4o-mini}")
    private String chatModel;

    @Value("${spring.ai.openai.embedding.options.model:text-embedding-3-small}")
    private String embeddingModel;

    public record CostEstimate(
            int promptTokens,
            int completionTokens,
            int totalTokens,
            double inputCostUsd,
            double outputCostUsd,
            double totalCostUsd,
            String model
    ) {}

    public CostEstimate calculateChatCost(int promptTokens, int completionTokens) {
        double inputCostPer1M, outputCostPer1M;
        
        if (chatModel.contains("gpt-4o-mini")) {
            inputCostPer1M = GPT4O_MINI_INPUT_COST_PER_1M;
            outputCostPer1M = GPT4O_MINI_OUTPUT_COST_PER_1M;
        } else if (chatModel.contains("gemini")) {
            inputCostPer1M = GEMINI_1_5_FLASH_INPUT_COST_PER_1M;
            outputCostPer1M = GEMINI_1_5_FLASH_OUTPUT_COST_PER_1M;
        } else {
            // Default to GPT-4o-mini pricing
            inputCostPer1M = GPT4O_MINI_INPUT_COST_PER_1M;
            outputCostPer1M = GPT4O_MINI_OUTPUT_COST_PER_1M;
        }

        double inputCost = promptTokens * inputCostPer1M / 1_000_000;
        double outputCost = completionTokens * outputCostPer1M / 1_000_000;

        return new CostEstimate(
                promptTokens,
                completionTokens,
                promptTokens + completionTokens,
                inputCost,
                outputCost,
                inputCost + outputCost,
                chatModel
        );
    }

    public CostEstimate calculateEmbeddingCost(int tokens) {
        double cost = tokens * TEXT_EMBEDDING_3_SMALL_COST_PER_1M / 1_000_000;
        return new CostEstimate(
                tokens,
                0,
                tokens,
                cost,
                0,
                cost,
                embeddingModel
        );
    }

    public String formatCost(CostEstimate estimate) {
        return String.format(
                "Tokens: %d (prompt: %d, completion: %d) | Cost: $%.6f (input: $%.6f, output: $%.6f) | Model: %s",
                estimate.totalTokens(),
                estimate.promptTokens(),
                estimate.completionTokens(),
                estimate.totalCostUsd(),
                estimate.inputCostUsd(),
                estimate.outputCostUsd(),
                estimate.model()
        );
    }
}