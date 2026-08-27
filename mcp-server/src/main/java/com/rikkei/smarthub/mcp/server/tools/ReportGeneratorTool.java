package com.rikkei.smarthub.mcp.server.tools;

import com.rikkei.smarthub.mcp.server.validator.SafeSqlValidator;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Component
public class ReportGeneratorTool {

    private final JdbcTemplate jdbcTemplate;
    private final SafeSqlValidator sqlValidator;

    public ReportGeneratorTool(JdbcTemplate jdbcTemplate, SafeSqlValidator sqlValidator) {
        this.jdbcTemplate = jdbcTemplate;
        this.sqlValidator = sqlValidator;
    }

    @Tool(name = "generate_hub_report", description = "Tạo báo cáo Markdown hiệu suất bưu cục")
    public ReportResult generateHubReport(
            @ToolParam(description = "Mã bưu cục (ví dụ: HN-01, SG-02)") String hubCode,
            @ToolParam(description = "Số ngày quay lại (mặc định 7)") int daysBack
    ) {
        String since = LocalDateTime.now().minusDays(daysBack).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        
        String sql = """
            SELECT 
                d.hub_code,
                COUNT(d.id) as total_deliveries,
                COUNT(CASE WHEN d.status = 'DELIVERED' THEN 1 END) as delivered_count,
                COUNT(CASE WHEN d.status = 'DELAYED' THEN 1 END) as delayed_count,
                COUNT(CASE WHEN d.status = 'DAMAGED' THEN 1 END) as damaged_count,
                COUNT(CASE WHEN d.status = 'IN_TRANSIT' THEN 1 END) as in_transit_count,
                COALESCE(SUM(d.cod_amount), 0) as total_cod,
                COUNT(i.id) as total_incidents,
                COUNT(CASE WHEN i.incident_type = 'HONG_HOC' THEN 1 END) as hong_hoc_count,
                COUNT(CASE WHEN i.incident_type = 'GIAO_TRE' THEN 1 END) as giao_tre_count,
                COUNT(CASE WHEN i.incident_type = 'THAT_LAC' THEN 1 END) as that_lac_count,
                COUNT(CASE WHEN i.severity = 'CRITICAL' THEN 1 END) as critical_count,
                COUNT(CASE WHEN i.severity = 'MEDIUM' THEN 1 END) as medium_count,
                COUNT(CASE WHEN i.severity = 'LOW' THEN 1 END) as low_count
            FROM deliveries d
            LEFT JOIN incidents i ON d.tracking_code = i.tracking_code AND i.created_at >= ?
            WHERE d.hub_code = ? AND d.created_at >= ?
            GROUP BY d.hub_code
            """;

        SafeSqlValidator.ValidationResult validation = sqlValidator.validate(sql);
        if (!validation.valid()) {
            return new ReportResult(false, validation.messageOrSql(), "");
        }

        try {
            List<Map<String, Object>> results = jdbcTemplate.queryForList(validation.messageOrSql(), since, hubCode, since);
            
            if (results.isEmpty()) {
                return new ReportResult(true, "No data found for hub " + hubCode, 
                        generateEmptyReport(hubCode, daysBack));
            }

            Map<String, Object> data = results.get(0);
            String markdown = buildMarkdownReport(hubCode, daysBack, data, since);
            
            return new ReportResult(true, "Report generated for " + hubCode, markdown);
        } catch (Exception e) {
            return new ReportResult(false, "Report generation failed: " + e.getMessage(), "");
        }
    }

    @Tool(name = "generate_all_hubs_summary", description = "Tạo báo cáo tóm tắt tất cả bưu cục")
    public ReportResult generateAllHubsSummary(
            @ToolParam(description = "Số ngày quay lại (mặc định 7)") int daysBack
    ) {
        String since = LocalDateTime.now().minusDays(daysBack).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        
        String sql = """
            SELECT 
                d.hub_code,
                COUNT(d.id) as total_deliveries,
                COUNT(CASE WHEN d.status = 'DELIVERED' THEN 1 END) as delivered_count,
                COUNT(CASE WHEN d.status = 'DELAYED' THEN 1 END) as delayed_count,
                COUNT(CASE WHEN d.status = 'DAMAGED' THEN 1 END) as damaged_count,
                COUNT(i.id) as total_incidents
            FROM deliveries d
            LEFT JOIN incidents i ON d.tracking_code = i.tracking_code AND i.created_at >= ?
            WHERE d.created_at >= ?
            GROUP BY d.hub_code
            ORDER BY d.hub_code
            """;

        SafeSqlValidator.ValidationResult validation = sqlValidator.validate(sql);
        if (!validation.valid()) {
            return new ReportResult(false, validation.messageOrSql(), "");
        }

        try {
            List<Map<String, Object>> results = jdbcTemplate.queryForList(validation.messageOrSql(), since, since);
            String markdown = buildAllHubsSummary(daysBack, results, since);
            
            return new ReportResult(true, "All hubs summary generated", markdown);
        } catch (Exception e) {
            return new ReportResult(false, "Report generation failed: " + e.getMessage(), "");
        }
    }

    private String buildMarkdownReport(String hubCode, int daysBack, Map<String, Object> data, String since) {
        long total = ((Number) data.getOrDefault("total_deliveries", 0)).longValue();
        long delivered = ((Number) data.getOrDefault("delivered_count", 0)).longValue();
        long delayed = ((Number) data.getOrDefault("delayed_count", 0)).longValue();
        long damaged = ((Number) data.getOrDefault("damaged_count", 0)).longValue();
        long inTransit = ((Number) data.getOrDefault("in_transit_count", 0)).longValue();
        long totalCod = ((Number) data.getOrDefault("total_cod", 0)).longValue();
        long incidents = ((Number) data.getOrDefault("total_incidents", 0)).longValue();
        long hongHoc = ((Number) data.getOrDefault("hong_hoc_count", 0)).longValue();
        long giaoTre = ((Number) data.getOrDefault("giao_tre_count", 0)).longValue();
        long thatLac = ((Number) data.getOrDefault("that_lac_count", 0)).longValue();
        long critical = ((Number) data.getOrDefault("critical_count", 0)).longValue();
        long medium = ((Number) data.getOrDefault("medium_count", 0)).longValue();
        long low = ((Number) data.getOrDefault("low_count", 0)).longValue();

        double deliveryRate = total > 0 ? (delivered * 100.0 / total) : 0;
        double incidentRate = total > 0 ? (incidents * 100.0 / total) : 0;

        StringBuilder sb = new StringBuilder();
        sb.append("# Báo Cáo Hiệu Suất Bưu Cục: ").append(hubCode).append("\n\n");
        sb.append("**Thời gian:** ").append(daysBack).append(" ngày gần nhất (từ ").append(since).append(")\n");
        sb.append("**Tạo lúc:** ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))).append("\n\n");
        
        sb.append("## 📦 Tổng Quan Đơn Hàng\n\n");
        sb.append("| Chỉ số | Giá trị |\n");
        sb.append("|--------|--------|\n");
        sb.append(String.format("| Tổng đơn | %d |\n", total));
        sb.append(String.format("| Đã giao (DELIVERED) | %d (%.1f%%) |\n", delivered, deliveryRate));
        sb.append(String.format("| Giao trễ (DELAYED) | %d |\n", delayed));
        sb.append(String.format("| Hư hỏng (DAMAGED) | %d |\n", damaged));
        sb.append(String.format("| Đang vận chuyển (IN_TRANSIT) | %d |\n", inTransit));
        sb.append(String.format("| Tổng COD thu hộ | %,d VNĐ |\n", totalCod));
        sb.append("\n");
        
        sb.append("## ⚠️ Phân Tích Sự Cố\n\n");
        sb.append("| Loại sự cố | Số lượng |\n");
        sb.append("|------------|----------|\n");
        sb.append(String.format("| HỎNG_HÓC | %d |\n", hongHoc));
        sb.append(String.format("| GIAO_TRỄ | %d |\n", giaoTre));
        sb.append(String.format("| THẤT_LẠC | %d |\n", thatLac));
        sb.append(String.format("| **Tổng cộng** | **%d** (%.1f%% đơn hàng) |\n\n", incidents, incidentRate));
        
        sb.append("### Theo mức độ nghiêm trọng\n\n");
        sb.append("| Mức độ | Số lượng |\n");
        sb.append("|--------|----------|\n");
        sb.append(String.format("| CRITICAL | %d |\n", critical));
        sb.append(String.format("| MEDIUM | %d |\n", medium));
        sb.append(String.format("| LOW | %d |\n\n", low));
        
        sb.append("## 💡 Khuyến Nghị\n\n");
        if (delayed > total * 0.1) {
            sb.append("- ⚠️ Tỷ lệ giao trễ cao (>10%). Cần xem lại quy trình điều phối tuyến ").append(hubCode).append(".\n");
        }
        if (damaged > total * 0.05) {
            sb.append("- ⚠️ Tỷ lệ hư hỏng cao (>5%). Cần tăng cường đóng gói và kiểm tra tại bưu cục.\n");
        }
        if (critical > 0) {
            sb.append("- 🔴 Có ").append(critical).append(" sự cố CRITICAL. Cần ưu tiên xử lý ngay lập tức.\n");
        }
        if (incidents == 0) {
            sb.append("- ✅ Không có sự cố trong kỳ. Bưu cục hoạt động ổn định.\n");
        }
        
        return sb.toString();
    }

    private String buildAllHubsSummary(int daysBack, List<Map<String, Object>> results, String since) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Báo Cáo Tóm Tắt Tất Cả Bưu Cục\n\n");
        sb.append("**Thời gian:** ").append(daysBack).append(" ngày gần nhất (từ ").append(since).append(")\n");
        sb.append("**Tạo lúc:** ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))).append("\n\n");
        
        sb.append("## 📊 Bảng So Sánh\n\n");
        sb.append("| Bưu cục | Tổng đơn | Đã giao | Giao trễ | Hư hỏng | Sự cố | Tỷ lệ giao thành công |\n");
        sb.append("|---------|---------|---------|----------|---------|-------|----------------------|\n");
        
        for (Map<String, Object> row : results) {
            String hub = (String) row.get("hub_code");
            long total = ((Number) row.getOrDefault("total_deliveries", 0)).longValue();
            long delivered = ((Number) row.getOrDefault("delivered_count", 0)).longValue();
            long delayed = ((Number) row.getOrDefault("delayed_count", 0)).longValue();
            long damaged = ((Number) row.getOrDefault("damaged_count", 0)).longValue();
            long incidents = ((Number) row.getOrDefault("total_incidents", 0)).longValue();
            double rate = total > 0 ? (delivered * 100.0 / total) : 0;
            
            sb.append(String.format("| %s | %d | %d | %d | %d | %d | %.1f%% |\n", 
                    hub, total, delivered, delayed, damaged, incidents, rate));
        }
        
        return sb.toString();
    }

    private String generateEmptyReport(String hubCode, int daysBack) {
        return "# Báo Cáo Hiệu Suất Bưu Cục: " + hubCode + "\n\n" +
                "**Thời gian:** " + daysBack + " ngày gần nhất\n" +
                "**Kết quả:** Không tìm thấy dữ liệu cho bưu cục này trong kỳ báo cáo.\n";
    }

    public record ReportResult(boolean success, String message, String markdown) {}
}