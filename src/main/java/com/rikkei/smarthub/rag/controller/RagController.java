package com.rikkei.smarthub.rag.controller;

import com.rikkei.smarthub.common.model.ApiResponse;
import com.rikkei.smarthub.rag.model.RagRequest;
import com.rikkei.smarthub.rag.model.RagResponse;
import com.rikkei.smarthub.rag.service.DocumentIngestionService;
import com.rikkei.smarthub.rag.service.RagQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/rag")
@RequiredArgsConstructor
@Tag(name = "RAG - Tra cứu Quy chế", description = "API tra cứu thông tin từ tài liệu quy chế sử dụng RAG")
public class RagController {

    private final RagQueryService ragQueryService;
    private final DocumentIngestionService documentIngestionService;

    @GetMapping("/ask")
    @Operation(summary = "Hỏi đáp tra cứu quy chế", description = "Trả lời câu hỏi dựa trên tài liệu quy chế đã nạp vào vector store")
    public ResponseEntity<ApiResponse<RagResponse>> ask(@Valid @ModelAttribute RagRequest request) {
        RagResponse response = ragQueryService.ask(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/ingest")
    @Operation(summary = "Nạp tài liệu", description = "Nạp tài liệu quy chế từ file markdown/text vào vector store")
    public ResponseEntity<ApiResponse<Integer>> ingest(@RequestParam String documentPath,
                                                        @RequestParam String documentName) {
        int chunkCount = documentIngestionService.ingestDocument(documentPath, documentName);
        return ResponseEntity.ok(ApiResponse.success(chunkCount, "Ingested " + chunkCount + " chunks"));
    }

    @PostMapping("/ingest-text")
    @Operation(summary = "Nạp nội dung text", description = "Nạp nội dung text trực tiếp vào vector store")
    public ResponseEntity<ApiResponse<Integer>> ingestText(@RequestParam String content,
                                                            @RequestParam String documentName) {
        int chunkCount = documentIngestionService.ingestTextContent(content, documentName);
        return ResponseEntity.ok(ApiResponse.success(chunkCount, "Ingested " + chunkCount + " chunks"));
    }

    @DeleteMapping("/clear")
    @Operation(summary = "Xóa toàn bộ tài liệu", description = "Xóa tất cả tài liệu trong vector store")
    public ResponseEntity<ApiResponse<Void>> clear() {
        documentIngestionService.clearAllDocuments();
        return ResponseEntity.ok(ApiResponse.success(null, "All documents cleared"));
    }
}