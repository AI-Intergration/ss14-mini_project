package com.rikkei.smarthub.observability.advisor;

import com.langfuse.Langfuse;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class LangfuseAdvisor implements CallAdvisor {

    @Value("${langfuse.enabled:true}")
    private boolean enabled;

    @Autowired(required = false)
    private Tracer tracer;

    @Autowired(required = false)
    private Langfuse langfuse;

    private static final String ADVISOR_NAME = "LangfuseAdvisor";

    @Override
    public String getName() {
        return ADVISOR_NAME;
    }

    @Override
    public int getOrder() {
        return 10; // Run after RAG advisor
    }

    @Override
    public ChatResponse adviseCall(CallAdvisorChain chain, org.springframework.ai.chat.client.advisor.api.AdvisedRequest advisedRequest) {
        if (!enabled || tracer == null) {
            return chain.nextCall(advisedRequest);
        }

        String traceId = UUID.randomUUID().toString();
        Span span = tracer.spanBuilder("llm-call")
                .setSpanKind(SpanKind.CLIENT)
                .setAttribute("langfuse.trace.id", traceId)
                .setAttribute("langfuse.observation.name", "chat-completion")
                .setAttribute("gen_ai.system", "openai")
                .startSpan();

        try (Scope scope = span.makeCurrent()) {
            // Add trace metadata to request
            Map<String, Object> metadata = new HashMap<>(advisedRequest.adviseMetadata());
            metadata.put("langfuseTraceId", traceId);
            
            // Execute the chain
            ChatResponse response = chain.nextCall(advisedRequest);

            // Record token usage
            if (response.getMetadata() != null) {
                int promptTokens = (Integer) response.getMetadata().getOrDefault("promptTokens", 0);
                int completionTokens = (Integer) response.getMetadata().getOrDefault("completionTokens", 0);
                int totalTokens = promptTokens + completionTokens;

                span.setAttribute("gen_ai.usage.prompt_tokens", promptTokens);
                span.setAttribute("gen_ai.usage.completion_tokens", completionTokens);
                span.setAttribute("gen_ai.usage.total_tokens", totalTokens);
                
                // Estimate cost (gpt-4o-mini: $0.15/1M input, $0.60/1M output)
                double inputCost = promptTokens * 0.15 / 1_000_000;
                double outputCost = completionTokens * 0.60 / 1_000_000;
                span.setAttribute("langfuse.estimated_cost_usd", inputCost + outputCost);
            }

            span.setAttribute("gen_ai.response.model", "gpt-4o-mini");
            span.setStatus(io.opentelemetry.api.trace.StatusCode.OK);
            
            return response;
        } catch (Exception e) {
            span.setStatus(io.opentelemetry.api.trace.StatusCode.ERROR, e.getMessage());
            span.recordException(e);
            throw e;
        } finally {
            span.end();
        }
    }
}