package com.usthb.leave.infrastructure.messaging;

import com.usthb.leave.domain.model.AttendanceSnapshot;
import com.usthb.leave.infrastructure.config.KafkaConfig;
import com.usthb.leave.query.repository.AttendanceSnapshotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Consumes attendance.events produced by the Attendance Service.
 *
 * Why the leave service needs attendance events:
 *   - An employee cannot take leave on a day they already clocked in (PRESENT/LATE).
 *   - The attendance snapshot lets the LeaveValidator check date overlaps without
 *     making a synchronous REST call to the Attendance Service.
 *
 * Event field names mirror the Attendance Service's AttendanceEvent hierarchy:
 *   eventType, attendanceId, employeeId, date, status,
 *   workDurationMinutes, isOvertime, overtimeDurationMinutes.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaAttendanceListener {

    private final AttendanceSnapshotRepository snapshotRepository;

    @KafkaListener(
            topics = KafkaConfig.ATTENDANCE_EVENTS_TOPIC,
            groupId = "leave-service-attendance-projection",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleAttendanceEvent(Map<String, Object> payload) {
        String eventType = (String) payload.get("eventType");
        String attendanceId = (String) payload.get("attendanceId");

        if (eventType == null || attendanceId == null) {
            log.warn("Skipping malformed attendance event: {}", payload);
            return;
        }

        log.debug("Received attendance event: type={}, attendanceId={}", eventType, attendanceId);

        switch (eventType) {
            case "ATTENDANCE_CREATED"        -> handleCreated(payload);
            case "ATTENDANCE_CLOCKED_OUT"    -> handleClockedOut(payload);
            case "ATTENDANCE_UPDATED"        -> handleUpdated(payload);
            case "ATTENDANCE_STATUS_CHANGED" -> handleStatusChanged(payload);
            case "ATTENDANCE_DELETED"        -> handleDeleted(payload);
            default -> log.debug("Attendance event type not relevant for leave service: {}", eventType);
        }
    }

    private void handleCreated(Map<String, Object> p) {
        String id = (String) p.get("attendanceId");
        AttendanceSnapshot snapshot = AttendanceSnapshot.builder()
                .id(id)
                .employeeId((String) p.get("employeeId"))
                .date(parseDate(p.get("date")))
                .status((String) p.get("status"))
                .isOvertime(false)
                .workDurationMinutes(0)
                .build();
        snapshotRepository.save(snapshot);
        log.debug("AttendanceSnapshot created in leave-service: {}", id);
    }

    private void handleClockedOut(Map<String, Object> p) {
        String id = (String) p.get("attendanceId");
        snapshotRepository.findById(id).ifPresent(snapshot -> {
            snapshot.setWorkDurationMinutes(toInt(p.get("workDurationMinutes")));
            snapshot.setIsOvertime(Boolean.TRUE.equals(p.get("isOvertime")));
            if (snapshot.getIsOvertime()) {
                snapshot.setOvertimeDurationMinutes(toInt(p.get("overtimeDurationMinutes")));
            }
            snapshotRepository.save(snapshot);
            log.debug("AttendanceSnapshot clock-out updated: {}", id);
        });
    }

    private void handleUpdated(Map<String, Object> p) {
        String id = (String) p.get("attendanceId");
        snapshotRepository.findById(id).ifPresent(snapshot -> {
            if (p.get("status") != null)               snapshot.setStatus((String) p.get("status"));
            if (p.get("workDurationMinutes") != null)  snapshot.setWorkDurationMinutes(toInt(p.get("workDurationMinutes")));
            if (p.get("isOvertime") != null)           snapshot.setIsOvertime((Boolean) p.get("isOvertime"));
            if (p.get("overtimeDurationMinutes") != null) snapshot.setOvertimeDurationMinutes(toInt(p.get("overtimeDurationMinutes")));
            snapshotRepository.save(snapshot);
            log.debug("AttendanceSnapshot updated: {}", id);
        });
    }

    private void handleStatusChanged(Map<String, Object> p) {
        String id = (String) p.get("attendanceId");
        snapshotRepository.findById(id).ifPresent(snapshot -> {
            snapshot.setStatus((String) p.get("newStatus"));
            snapshotRepository.save(snapshot);
            log.debug("AttendanceSnapshot status changed: {}", id);
        });
    }

    private void handleDeleted(Map<String, Object> p) {
        String id = (String) p.get("attendanceId");
        snapshotRepository.deleteById(id);
        log.debug("AttendanceSnapshot deleted from leave-service: {}", id);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    // LocalDate arrives as [year, month, day] array when type headers are disabled.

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
