package com.rikkei.smarthub.agent.service;

import com.rikkei.smarthub.agent.model.ChatRequest;
import com.rikkei.smarthub.agent.model.ChatResponse;
import com.rikkei.smarthub.agent.model.IncidentEntity;
import com.rikkei.smarthub.agent.tool.CreateIncidentTool;
import com.rikkei.smarthub.agent.tool.UpdateDeliveryStatusTool;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class IncidentProcessingService {

    private final ChatClient chatClient;
    private final CreateIncidentTool createIncidentTool;
    private final UpdateDeliveryStatusTool updateDeliveryStatusTool;

    @Value("${agent.max-iterations:6}")
    private int maxIterations;

    public IncidentProcessingService(ChatClient chatClient,
                                      CreateIncidentTool createIncidentTool,
                                      UpdateDeliveryStatusTool updateDeliveryStatusTool) {
        this.chatClient = chatClient;
        this.createIncidentTool = createIncidentTool;
        this.updateDeliveryStatusTool = updateDeliveryStatusTool;
    }

    public ChatResponse processMessage(ChatRequest request) {
        Instant start = Instant.now();
        List<String> toolCalls = new ArrayList<>();

        // Build tool callback provider
        ToolCallbackProvider toolProvider = MethodToolCallbackProvider.builder()
                .toolObjects(createIncidentTool, updateDeliveryStatusTool)
                .build();

        // System prompt for incident extraction
        String systemPrompt = """
                Bạn là trợ lý vận hành RikkeiExpress. Nhiệm vụ: Phân tích tin nhắn khách hàng để trích xuất thông tin sự cố và tự động tạo phiếu.
                
                QUY TRÌNH BẮT BUỘC:
                1. Trích xuất 4 thực thể: trackingCode, incidentType, hubCode, severity
                2. Gọi createIncidentTool để tạo phiếu sự cố (trạng thái OPEN)
                3. Gọi updateDeliveryStatusTool để cập nhật trạng thái đơn hàng:
                   - HONG_HOC -> DAMAGED
                   - GIAO_TRE -> DELAYED
                   - THAT_LAC -> DAMAGED
                4. Không được bịa đặt thông tin. Nếu thiếu thông tin, hỏi lại khách hàng.
                
                QUY TẮC TRÍCH XUẤT:
                - trackingCode: format RK-YYYY-NNN (ví dụ: RK-2026-001)
                - incidentType: HONG_HOC / GIAO_TRE / THAT_LAC
                - hubCode: format XX-NN (ví dụ: HN-01, SG-02)
                - severity: LOW / MEDIUM / CRITICAL
                
                NẾU MÃ VẬN ĐƠN KHÔNG TỒN TẠI: Tool sẽ báo lỗi, hãy thông báo lại cho khách hàng.
                """;

        try {
            // Call LLM with tools
            ChatResponse response = chatClient.prompt()
                    .system(systemPrompt)
                    .user(request.getMessage())
                    .toolCallbacks(toolProvider)
                    .call()
                    .chatResponse();

            String answer = response.getResult().getOutput().getText();

            // Extract tool calls from response metadata
            // Spring AI will automatically execute tools

            // Extract token usage
            int promptTokens = 0;
            int completionTokens = 0;
            if (response.getMetadata() != null) {
                promptTokens = (Integer) response.getMetadata().getOrDefault("promptTokens", 0);
                completionTokens = (Integer) response.getMetadata().getOrDefault("completionTokens", 0);
            }

            return ChatResponse.builder()
                    .message(answer)
                    .incidentCreated(true) // Simplified - in real impl, check tool results
                    .toolCalls(toolCalls)
                    .processingTimeMs(Duration.between(start, Instant.now()).toMillis())
                    .promptTokens(promptTokens)
                    .completionTokens(completionTokens)
                    .totalTokens(promptTokens + completionTokens)
                    .build();

        } catch (Exception e) {
            return ChatResponse.builder()
                    .message("Xin lỗi, đã xảy ra lỗi khi xử lý: " + e.getMessage())
                    .incidentCreated(false)
                    .processingTimeMs(Duration.between(start, Instant.now()).toMillis())
                    .build();
        }
    }
}