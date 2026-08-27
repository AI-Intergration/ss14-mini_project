package com.rikkei.smarthub.agent.tool;

import com.rikkei.smarthub.agent.exception.EntityNotFoundException;
import com.rikkei.smarthub.agent.model.IncidentEntity;
import com.rikkei.smarthub.delivery.entity.Delivery;
import com.rikkei.smarthub.delivery.entity.Incident;
import com.rikkei.smarthub.delivery.repository.DeliveryRepository;
import com.rikkei.smarthub.delivery.repository.IncidentRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class CreateIncidentTool {

    private final IncidentRepository incidentRepository;
    private final DeliveryRepository deliveryRepository;

    public CreateIncidentTool(IncidentRepository incidentRepository, DeliveryRepository deliveryRepository) {
        this.incidentRepository = incidentRepository;
        this.deliveryRepository = deliveryRepository;
    }

    @Tool(name = "createIncident", description = "Tạo phiếu sự cố mới trong hệ thống. Chỉ gọi khi đã xác thực mã vận đơn tồn tại.")
    public CreateIncidentResult createIncident(
            @ToolParam(description = "Mã vận đơn (format: RK-YYYY-NNN)") String trackingCode,
            @ToolParam(description = "Loại sự cố: HONG_HOC, GIAO_TRE, THAT_LAC") IncidentEntity.IncidentType incidentType,
            @ToolParam(description = "Mã bưu cục (format: XX-NN)") String hubCode,
            @ToolParam(description = "Mức độ nghiêm trọng: LOW, MEDIUM, CRITICAL") IncidentEntity.Severity severity,
            @ToolParam(description = "Mô tả chi tiết sự cố") String description
    ) {
        // Defensive: Verify tracking code exists
        Delivery delivery = deliveryRepository.findByTrackingCode(trackingCode)
                .orElseThrow(() -> new EntityNotFoundException("Delivery", trackingCode));

        // Create incident
        Incident incident = Incident.builder()
                .trackingCode(trackingCode)
                .incidentType(incidentType)
                .hubCode(hubCode)
                .severity(severity)
                .description(description)
                .status(Incident.IncidentStatus.OPEN)
                .createdAt(LocalDateTime.now())
                .build();

        Incident saved = incidentRepository.save(incident);

        return new CreateIncidentResult(
                true,
                saved.getId().toString(),
                "Phiếu sự cố đã được tạo thành công: " + saved.getId(),
                saved.getTrackingCode(),
                saved.getIncidentType().name(),
                saved.getSeverity().name()
        );
    }

    public record CreateIncidentResult(
            boolean success,
            String incidentId,
            String message,
            String trackingCode,
            String incidentType,
            String severity
    ) {}
}