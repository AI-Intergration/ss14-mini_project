package com.rikkei.smarthub.agent.controller;

import com.rikkei.smarthub.agent.model.ChatRequest;
import com.rikkei.smarthub.agent.model.ChatResponse;
import com.rikkei.smarthub.agent.service.IncidentProcessingService;
import com.rikkei.smarthub.common.model.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/operations")
@RequiredArgsConstructor
@Tag(name = "Agent - Xử lý Sự cố", description = "API trò chuyện với AI Agent để tự động xử lý sự cố vận hành")
public class OperationsController {

    private final IncidentProcessingService incidentProcessingService;

    @PostMapping("/chat")
    @Operation(summary = "Trò chuyện với Agent", description = "Nhận tin nhắn ngôn ngữ tự nhiên, trích xuất thực thể sự cố, tự động tạo phiếu và cập nhật CSDL")
    public ResponseEntity<ApiResponse<ChatResponse>> chat(@Valid @RequestBody ChatRequest request) {
        ChatResponse response = incidentProcessingService.processMessage(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}