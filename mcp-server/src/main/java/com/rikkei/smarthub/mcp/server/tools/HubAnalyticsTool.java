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
public class HubAnalyticsTool {

    private final JdbcTemplate jdbcTemplate;
    private final SafeSqlValidator sqlValidator;

    public HubAnalyticsTool(JdbcTemplate jdbcTemplate, SafeSqlValidator sqlValidator) {
        this.jdbcTemplate = jdbcTemplate;
        this.sqlValidator = sqlValidator;
    }

    @Tool(name = "query_deliveries_by_hub", description = "Truy vấn đơn hàng theo bưu cục và khoảng thời gian")
    public QueryResult queryDeliveriesByHub(
            @ToolParam(description = "Mã bưu cục (ví dụ: HN-01, SG-02)") String hubCode,
            @ToolParam(description = "Số ngày quay lại (mặc định 7)") int daysBack,
            @ToolParam(description = "Trạng thái lọc (IN_TRANSIT, DELIVERED, DELAYED, DAMAGED)") String status
    ) {
        String since = LocalDateTime.now().minusDays(daysBack).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        
        StringBuilder sql = new StringBuilder("SELECT tracking_code, customer_name, hub_code, status, cod_amount, created_at FROM deliveries WHERE hub_code = ?");
        Object[] params = new Object[]{hubCode};
        
        if (since != null) {
            sql.append(" AND created_at >= ?");
            params = new Object[]{hubCode, since};
        }
        
        if (status != null && !status.isBlank()) {
            sql.append(" AND status = ?");
            Object[] newParams = new Object[params.length + 1];
            System.arraycopy(params, 0, newParams, 0, params.length);
            newParams[params.length] = status;
            params = newParams;
        }
        
        sql.append(" ORDER BY created_at DESC LIMIT 100");

        SafeSqlValidator.ValidationResult validation = sqlValidator.validate(sql.toString());
        if (!validation.valid()) {
            return new QueryResult(false, validation.messageOrSql(), List.of());
        }

        try {
            List<Map<String, Object>> results = jdbcTemplate.queryForList(validation.messageOrSql(), params);
            return new QueryResult(true, "Found " + results.size() + " deliveries", results);
        } catch (Exception e) {
            return new QueryResult(false, "Query failed: " + e.getMessage(), List.of());
        }
    }

    @Tool(name = "query_incidents_by_hub", description = "Truy vấn sự cố theo bưu cục và khoảng thời gian")
    public QueryResult queryIncidentsByHub(
            @ToolParam(description = "Mã bưu cục (ví dụ: HN-01, SG-02)") String hubCode,
            @ToolParam(description = "Số ngày quay lại (mặc định 7)") int daysBack,
            @ToolParam(description = "Loại sự cố (HONG_HOC, GIAO_TRE, THAT_LAC)") String incidentType
    ) {
        String since = LocalDateTime.now().minusDays(daysBack).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        
        StringBuilder sql = new StringBuilder("SELECT tracking_code, incident_type, hub_code, severity, description, status, created_at FROM incidents WHERE hub_code = ?");
        Object[] params = new Object[]{hubCode};
        
        if (since != null) {
            sql.append(" AND created_at >= ?");
            params = new Object[]{hubCode, since};
        }
        
        if (incidentType != null && !incidentType.isBlank()) {
            sql.append(" AND incident_type = ?");
            Object[] newParams = new Object[params.length + 1];
            System.arraycopy(params, 0, newParams, 0, params.length);
            newParams[params.length] = incidentType;
            params = newParams;
        }
        
        sql.append(" ORDER BY created_at DESC LIMIT 100");

        SafeSqlValidator.ValidationResult validation = sqlValidator.validate(sql.toString());
        if (!validation.valid()) {
            return new QueryResult(false, validation.messageOrSql(), List.of());
        }

        try {
            List<Map<String, Object>> results = jdbcTemplate.queryForList(validation.messageOrSql(), params);
            return new QueryResult(true, "Found " + results.size() + " incidents", results);
        } catch (Exception e) {
            return new QueryResult(false, "Query failed: " + e.getMessage(), List.of());
        }
    }

    @Tool(name = "get_hub_performance_summary", description = "Lấy tổng hợp hiệu suất bưu cục")
    public QueryResult getHubPerformanceSummary(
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
                COUNT(i.id) as total_incidents,
                COUNT(CASE WHEN i.incident_type = 'HONG_HOC' THEN 1 END) as hong_hoc_count,
                COUNT(CASE WHEN i.incident_type = 'GIAO_TRE' THEN 1 END) as giao_tre_count,
                COUNT(CASE WHEN i.incident_type = 'THAT_LAC' THEN 1 END) as that_lac_count
            FROM deliveries d
            LEFT JOIN incidents i ON d.tracking_code = i.tracking_code AND i.created_at >= ?
            WHERE d.hub_code = ? AND d.created_at >= ?
            GROUP BY d.hub_code
            """;

        SafeSqlValidator.ValidationResult validation = sqlValidator.validate(sql);
        if (!validation.valid()) {
            return new QueryResult(false, validation.messageOrSql(), List.of());
        }

        try {
            List<Map<String, Object>> results = jdbcTemplate.queryForList(validation.messageOrSql(), since, hubCode, since);
            return new QueryResult(true, "Performance summary for " + hubCode, results);
        } catch (Exception e) {
            return new QueryResult(false, "Query failed: " + e.getMessage(), List.of());
        }
    }

    public record QueryResult(boolean success, String message, List<Map<String, Object>> data) {}
}