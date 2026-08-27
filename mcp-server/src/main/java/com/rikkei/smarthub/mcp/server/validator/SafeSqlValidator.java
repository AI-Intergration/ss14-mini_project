package com.rikkei.smarthub.mcp.server.validator;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class SafeSqlValidator {

    // Allowed: SELECT statements only
    private static final Pattern SELECT_PATTERN = Pattern.compile("^\\s*SELECT\\s+.*$", Pattern.CASE_INSENSITIVE);
    
    // Forbidden: Any DDL/DML that modifies data or structure
    private static final Pattern FORBIDDEN_PATTERNS = Pattern.compile(
            "\\b(DROP|DELETE|UPDATE|INSERT|ALTER|CREATE|TRUNCATE|GRANT|REVOKE|MERGE|REPLACE|EXEC|EXECUTE|CALL)\\b",
            Pattern.CASE_INSENSITIVE
    );
    
    // Forbidden: Dangerous functions
    private static final Pattern DANGEROUS_FUNCTIONS = Pattern.compile(
            "\\b(pg_sleep|pg_cancel_backend|pg_terminate_backend|copy|lo_import|lo_export)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private int maxLimit = 100;

    public void setMaxLimit(int maxLimit) {
        this.maxLimit = maxLimit;
    }

    public ValidationResult validate(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            return new ValidationResult(false, "SQL query is empty");
        }

        String trimmedSql = sql.trim();

        // Check if it's a SELECT statement
        if (!SELECT_PATTERN.matcher(trimmedSql).matches()) {
            return new ValidationResult(false, "Only SELECT statements are allowed");
        }

        // Check for forbidden keywords
        if (FORBIDDEN_PATTERNS.matcher(trimmedSql).find()) {
            return new ValidationResult(false, "Forbidden SQL keywords detected (DROP, DELETE, UPDATE, etc.)");
        }

        // Check for dangerous functions
        if (DANGEROUS_FUNCTIONS.matcher(trimmedSql).find()) {
            return new ValidationResult(false, "Dangerous SQL functions detected");
        }

        // Check for multiple statements (prevent injection via semicolon)
        if (trimmedSql.chars().filter(ch -> ch == ';').count() > 1) {
            return new ValidationResult(false, "Multiple statements not allowed");
        }

        // Auto-append LIMIT if not present
        String finalSql = trimmedSql;
        if (!trimmedSql.toUpperCase().contains("LIMIT")) {
            finalSql = trimmedSql + " LIMIT " + maxLimit;
        } else {
            // Validate existing LIMIT is not too large
            java.util.regex.Matcher limitMatcher = Pattern.compile("LIMIT\\s+(\\d+)", Pattern.CASE_INSENSITIVE).matcher(trimmedSql);
            if (limitMatcher.find()) {
                int limit = Integer.parseInt(limitMatcher.group(1));
                if (limit > maxLimit) {
                    return new ValidationResult(false, "LIMIT exceeds maximum allowed: " + maxLimit);
                }
            }
        }

        return new ValidationResult(true, finalSql);
    }

    public record ValidationResult(boolean valid, String messageOrSql) {}
}