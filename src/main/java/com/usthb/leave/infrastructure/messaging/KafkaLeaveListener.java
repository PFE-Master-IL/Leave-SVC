package com.usthb.leave.infrastructure.messaging;

import com.usthb.leave.infrastructure.config.KafkaConfig;
import com.usthb.leave.query.model.LeaveRequestView;
import com.usthb.leave.query.repository.LeaveRequestReadRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Projects leave domain events into the Redis read model (LeaveRequestView).
 *
 * Uses Map<String, Object> because application.yml sets:
 *   spring.json.use.type.headers: false
 *   spring.json.value.default.type: java.util.LinkedHashMap
 *
 * This means we never need to share event classes with other services.
 * LocalDate arrives as an array [year, month, day] — handled by parseDate().
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaLeaveListener {

    private final LeaveRequestReadRepository readRepository;

    @KafkaListener(
            topics = KafkaConfig.LEAVE_EVENTS_TOPIC,
            groupId = "leave-service-projection",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleLeaveEvent(Map<String, Object> payload) {
        String eventType = (String) payload.get("eventType");
        log.debug("Received leave event: {}", eventType);

        if (eventType == null) {
            log.warn("Skipping leave event with null eventType: {}", payload);
            return;
        }

        switch (eventType) {
            case "LEAVE_REQUEST_CREATED"   -> handleCreated(payload);
            case "LEAVE_REQUEST_APPROVED"  -> handleApproved(payload);
            case "LEAVE_REQUEST_REJECTED"  -> handleRejected(payload);
            case "LEAVE_REQUEST_CANCELLED" -> handleCancelled(payload);
            default -> log.warn("Unknown leave event type: {}", eventType);
        }
    }

    private void handleCreated(Map<String, Object> p) {
        String id = (String) p.get("leaveRequestId");
        log.info("Projecting LEAVE_REQUEST_CREATED: {}", id);

        LeaveRequestView view = LeaveRequestView.builder()
                .id(id)
                .employeeId((String) p.get("employeeId"))
                .leaveType((String) p.get("leaveType"))
                .startDate(parseDate(p.get("startDate")))
                .endDate(parseDate(p.get("endDate")))
                .totalDays(toInt(p.get("totalDays")))
                .reason((String) p.get("reason"))
                .status("PENDING")
                .build();

        readRepository.save(view);
    }

    private void handleApproved(Map<String, Object> p) {
        String id = (String) p.get("leaveRequestId");
        readRepository.findById(id).ifPresent(view -> {
            view.setStatus("APPROVED");
            view.setApprovedBy((String) p.get("approvedBy"));
            readRepository.save(view);
            log.info("Leave request approved in read model: {}", id);
        });
    }

    private void handleRejected(Map<String, Object> p) {
        String id = (String) p.get("leaveRequestId");
        readRepository.findById(id).ifPresent(view -> {
            view.setStatus("REJECTED");
            view.setRejectionReason((String) p.get("rejectionReason"));
            readRepository.save(view);
            log.info("Leave request rejected in read model: {}", id);
        });
    }

    private void handleCancelled(Map<String, Object> p) {
        String id = (String) p.get("leaveRequestId");
        readRepository.findById(id).ifPresent(view -> {
            view.setStatus("CANCELLED");
            view.setCancellationReason((String) p.get("cancellationReason"));
            readRepository.save(view);
            log.info("Leave request cancelled in read model: {}", id);
        });
    }

    // ── Helpers ──────────────────────────────────────────────────────────────
    // Jackson sends LocalDate as [year, month, day] array when type headers are off.

    private LocalDate parseDate(Object val) {
        if (val == null) return null;
        if (val instanceof String s) return LocalDate.parse(s);
        if (val instanceof List<?> l) return LocalDate.of(toInt(l.get(0)), toInt(l.get(1)), toInt(l.get(2)));
        return null;
    }

    private Integer toInt(Object val) {
        if (val == null) return null;
        if (val instanceof Integer i) return i;
        if (val instanceof Number n) return n.intValue();
        return Integer.parseInt(val.toString());
    }
}