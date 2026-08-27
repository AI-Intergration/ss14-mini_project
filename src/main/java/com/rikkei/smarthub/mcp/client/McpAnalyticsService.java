package com.rikkei.smarthub.mcp.client;

import com.rikkei.smarthub.common.model.ApiResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class McpAnalyticsService {

    private final ChatClient chatClient;
    private final ToolCallbackProvider mcpToolCallbackProvider;

    public McpAnalyticsService(ChatClient chatClient,
                                @Qualifier("mcpToolCallbackProvider") ToolCallbackProvider mcpToolCallbackProvider) {
        this.chatClient = chatClient;
        this.mcpToolCallbackProvider = mcpToolCallbackProvider;
    }

    public String askAnalytics(String question) {
        String systemPrompt = """
                Bạn là trợ lý phân tích dữ liệu RikkeiExpress. Bạn có quyền truy cập công cụ MCP để truy vấn CSDL.
                
                CÔNG CỤ CÓ SẴN:
                - query_deliveries_by_hub: Truy vấn đơn hàng theo bưu cục
                - query_incidents_by_hub: Truy vấn sự cố theo bưu cục
                - get_hub_performance_summary: Lấy tổng hợp hiệu suất bưu cục
                - generate_hub_report: Tạo báo cáo Markdown chi tiết
                - generate_all_hubs_summary: Tạo báo cáo tóm tắt tất cả bưu cục
                
                HƯỚNG DẪN:
                1. Phân tích câu hỏi để xác định công cụ phù hợp
                2. Gọi công cụ MCP để lấy dữ liệu
                3. Tổng hợp và trình bày kết quả bằng tiếng Việt, định dạng Markdown
                4. Nếu cần tạo báo cáo, sử dụng generate_hub_report hoặc generate_all_hubs_summary
                """;

        return chatClient.prompt()
                .system(systemPrompt)
                .user(question)
                .toolCallbacks(mcpToolCallbackProvider)
                .call()
                .content();
    }

    public ApiResponse<String> generateReport(String hubCode, int daysBack) {
        String question = String.format("Tạo báo cáo hiệu suất chi tiết cho bưu cục %s trong %d ngày qua", hubCode, daysBack);
        String report = askAnalytics(question);
        return ApiResponse.success(report);
    }

    public ApiResponse<String> getAllHubsSummary(int daysBack) {
        String question = String.format("Tạo báo cáo tóm tắt hiệu suất tất cả bưu cục trong %d ngày qua", daysBack);
        String report = askAnalytics(question);
        return ApiResponse.success(report);
    }
}