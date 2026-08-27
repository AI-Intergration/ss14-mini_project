package com.rikkei.smarthub.agent.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IncidentEntity {

    @NotBlank(message = "Tracking code is required")
    @Pattern(regexp = "^RK-\\d{4}-\\d{3}$", message = "Tracking code must match format RK-YYYY-NNN")
    private String trackingCode;

    @NotNull(message = "Incident type is required")
    private IncidentType incidentType;

    @NotBlank(message = "Hub code is required")
    @Pattern(regexp = "^[A-Z]{2}-\\d{2}$", message = "Hub code must match format XX-NN")
    private String hubCode;

    @NotNull(message = "Severity is required")
    private Severity severity;

    private String description;

    public enum IncidentType {
        HONG_HOC, GIAO_TRE, THAT_LAC
    }

    public enum Severity {
        LOW, MEDIUM, CRITICAL
    }
}