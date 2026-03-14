package com.usthb.leave.infrastructure.messaging;

import com.usthb.leave.domain.model.EmployeeSnapshot;
import com.usthb.leave.infrastructure.config.KafkaConfig;
import com.usthb.leave.query.repository.EmployeeSnapshotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Keeps the local EmployeeSnapshot cache up to date by consuming
 * employee.events produced by the Employee Service.
 *
 * Identical pattern to the attendance service's KafkaEmployeeListener —
 * the leave service needs employee data to validate that an employee
 * is ACTIVE before accepting a leave request.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaEmployeeListener {

    private final EmployeeSnapshotRepository snapshotRepository;

    @KafkaListener(
            topics = KafkaConfig.EMPLOYEE_EVENTS_TOPIC,
            groupId = "leave-service-employee-projection",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleEmployeeEvent(Map<String, Object> payload) {
        String eventType  = (String) payload.get("eventType");
        String employeeId = (String) payload.get("employeeId");

        if (eventType == null || employeeId == null) {
            log.warn("Skipping malformed employee event: {}", payload);
            return;
        }

        log.info("Received employee event: type={}, employeeId={}", eventType, employeeId);

        switch (eventType) {
            case "EMPLOYEE_CREATED" -> handleEmployeeCreated(payload);
            case "EMPLOYEE_UPDATED" -> handleEmployeeUpdated(payload);
            case "EMPLOYEE_DELETED" -> handleEmployeeDeleted(payload);
            default -> log.warn("Unknown employee event type: {}", eventType);
        }
    }

    private void handleEmployeeCreated(Map<String, Object> p) {
        String id = (String) p.get("employeeId");
        EmployeeSnapshot snapshot = EmployeeSnapshot.builder()
                .id(id)
                .firstName((String) p.get("firstName"))
                .lastName((String) p.get("lastName"))
                .email((String) p.get("email"))
                .employeeNumber((String) p.get("employeeNumber"))
                .department(p.get("department") != null ? p.get("department").toString() : null)
                .status("ACTIVE")
                .build();
        snapshotRepository.save(snapshot);
        log.info("EmployeeSnapshot created in leave-service: {}", id);
    }

    private void handleEmployeeUpdated(Map<String, Object> p) {
        String id = (String) p.get("employeeId");
        snapshotRepository.findById(id).ifPresentOrElse(snapshot -> {
            if (p.get("firstName")  != null) snapshot.setFirstName((String) p.get("firstName"));
            if (p.get("lastName")   != null) snapshot.setLastName((String) p.get("lastName"));
            if (p.get("email")      != null) snapshot.setEmail((String) p.get("email"));
            if (p.get("department") != null) snapshot.setDepartment(p.get("department").toString());
            if (p.get("status")     != null) snapshot.setStatus(p.get("status").toString());
            snapshotRepository.save(snapshot);
            log.info("EmployeeSnapshot updated in leave-service: {}", id);
        }, () -> {
            // Rebuild from update event if snapshot was missing (e.g. service restarted)
            EmployeeSnapshot snapshot = EmployeeSnapshot.builder()
                    .id(id)
                    .firstName((String) p.get("firstName"))
                    .lastName((String) p.get("lastName"))
                    .email((String) p.get("email"))
                    .department(p.get("department") != null ? p.get("department").toString() : null)
                    .status(p.get("status") != null ? p.get("status").toString() : "ACTIVE")
                    .build();
            snapshotRepository.save(snapshot);
            log.warn("EmployeeSnapshot was missing in leave-service, rebuilt from update event: {}", id);
        });
    }

    private void handleEmployeeDeleted(Map<String, Object> p) {
        String id = (String) p.get("employeeId");
        snapshotRepository.findById(id).ifPresent(snapshot -> {
            snapshot.setStatus("TERMINATED");
            snapshotRepository.save(snapshot);
            log.info("EmployeeSnapshot marked TERMINATED in leave-service: {}", id);
        });
    }
}