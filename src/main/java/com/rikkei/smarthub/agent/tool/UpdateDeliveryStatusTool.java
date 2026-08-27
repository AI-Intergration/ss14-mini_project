package com.rikkei.smarthub.agent.tool;

import com.rikkei.smarthub.agent.exception.EntityNotFoundException;
import com.rikkei.smarthub.delivery.entity.Delivery;
import com.rikkei.smarthub.delivery.repository.DeliveryRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class UpdateDeliveryStatusTool {

    private final DeliveryRepository deliveryRepository;

    public UpdateDeliveryStatusTool(DeliveryRepository deliveryRepository) {
        this.deliveryRepository = deliveryRepository;
    }

    @Tool(name = "updateDeliveryStatus", description = "Cập nhật trạng thái đơn hàng. Chỉ gọi sau khi đã tạo phiếu sự cố.")
    public UpdateDeliveryResult updateDeliveryStatus(
            @ToolParam(description = "Mã vận đơn (format: RK-YYYY-NNN)") String trackingCode,
            @ToolParam(description = "Trạng thái mới: DAMAGED (hư hỏng), DELAYED (giao trễ)") Delivery.DeliveryStatus newStatus
    ) {
        // Defensive: Verify tracking code exists
        Delivery delivery = deliveryRepository.findByTrackingCode(trackingCode)
                .orElseThrow(() -> new EntityNotFoundException("Delivery", trackingCode));

        // Validate status transition
        Delivery.DeliveryStatus currentStatus = delivery.getStatus();
        if (!isValidTransition(currentStatus, newStatus)) {
            return new UpdateDeliveryResult(
                    false,
                    null,
                    "Không thể chuyển từ " + currentStatus + " sang " + newStatus,
                    trackingCode,
                    currentStatus.name(),
                    newStatus.name()
            );
        }

        // Update status
        delivery.setStatus(newStatus);
        Delivery saved = deliveryRepository.save(delivery);

        return new UpdateDeliveryResult(
                true,
                saved.getId().toString(),
                "Đơn hàng đã cập nhật trạng thái: " + newStatus,
                saved.getTrackingCode(),
                currentStatus.name(),
                saved.getStatus().name()
        );
    }

    private boolean isValidTransition(Delivery.DeliveryStatus from, Delivery.DeliveryStatus to) {
        // Allow transitions to DAMAGED or DELAYED from IN_TRANSIT
        if (from == Delivery.DeliveryStatus.IN_TRANSIT) {
            return to == Delivery.DeliveryStatus.DAMAGED || to == Delivery.DeliveryStatus.DELAYED;
        }
        // Allow DELAYED -> DAMAGED
        if (from == Delivery.DeliveryStatus.DELAYED) {
            return to == Delivery.DeliveryStatus.DAMAGED;
        }
        // Don't allow changes from final states
        return false;
    }

    public record UpdateDeliveryResult(
            boolean success,
            String deliveryId,
            String message,
            String trackingCode,
            String oldStatus,
            String newStatus
    ) {}
}