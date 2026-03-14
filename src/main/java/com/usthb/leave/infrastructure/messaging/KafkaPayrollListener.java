package com.usthb.leave.infrastructure.messaging;

import com.usthb.leave.domain.model.PayrollSnapshot;
import com.usthb.leave.infrastructure.config.KafkaConfig;
import com.usthb.leave.query.repository.PayrollSnapshotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Consumes payroll.events produced by the Payroll Service (Python/FastAPI).
 *
 * Why the leave service needs payroll events:
 *   - When UNPAID_LEAVE is approved, the leave service publishes a leave.events message.
 *     The Payroll Service consumes it and applies a deduction. The leave service
 *     then listens for the PayrollCalculated confirmation to mark the deduction as applied.
 *   - Provides payroll context to managers reviewing leave requests
 *     (e.g. warn if employee has no salary record yet).
 *
 * IMPORTANT — Python compatibility:
 *   The Payroll Service uses Python/aiokafka with Pydantic (snake_case fields).
 *   The Java consumer uses LinkedHashMap, so field names arrive as snake_case strings
 *   (employee_id, net_salary, period_start, etc.).
 *   All field lookups below use snake_case keys to match exactly.
 *
 * Event types produced by the Payroll Service:
 *   - PayrollCalculated  (after CalculatePayrollHandler runs)
 *   - PayrollPaid        (after payment is processed)
 *   - BonusProcessed     (after ProcessBonusHandler runs)
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaPayrollListener {

    private final PayrollSnapshotRepository snapshotRepository;

    @KafkaListener(
            topics = KafkaConfig.PAYROLL_EVENTS_TOPIC,
            groupId = "leave-service-payroll-projection",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handlePayrollEvent(Map<String, Object> payload) {
        // Python Pydantic uses event_type (snake_case), not eventType
        String eventType  = (String) payload.get("event_type");
        String employeeId = (String) payload.get("employee_id");

        if (eventType == null || employeeId == null) {
            log.warn("Skipping malformed payroll event: {}", payload);
            return;
        }

        log.debug("Received payroll event: type={}, employeeId={}", eventType, employeeId);

        switch (eventType) {
            case "PayrollCalculated" -> handlePayrollCalculated(payload);
            case "PayrollPaid"       -> handlePayrollPaid(payload);
            case "BonusProcessed"    -> handleBonusProcessed(payload);
            default -> log.debug("Payroll event type not handled in leave-service: {}", eventType);
        }
    }

    /**
     * PayrollCalculated — the payroll service has finished computing net salary.
     * We create or update the snapshot so the leave service can show payroll context.
     */
    private void handlePayrollCalculated(Map<String, Object> p) {
        String payrollId = (String) p.get("payroll_id");
        String employeeId = (String) p.get("employee_id");

        PayrollSnapshot snapshot = snapshotRepository.findById(payrollId)
                .orElse(PayrollSnapshot.builder().id(payrollId).employeeId(employeeId).build());

        snapshot.setPeriodStart(parseDate(p.get("period_start")));
        snapshot.setPeriodEnd(parseDate(p.get("period_end")));
        snapshot.setNetSalary(toBigDecimal(p.get("net_salary")));
        snapshot.setStatus("calculated");
        snapshot.setCalculatedAt((String) p.get("calculated_at"));

        snapshotRepository.save(snapshot);
        log.info("PayrollSnapshot updated (calculated) for employee {}, payroll {}",
                employeeId, payrollId);
    }

    /**
     * PayrollPaid — payment has been disbursed.
     * Mark the snapshot as paid so the leave service can surface this in queries.
     */
    private void handlePayrollPaid(Map<String, Object> p) {
        String payrollId = (String) p.get("payroll_id");
        snapshotRepository.findById(payrollId).ifPresent(snapshot -> {
            snapshot.setStatus("paid");
            snapshotRepository.save(snapshot);
            log.info("PayrollSnapshot marked paid for payroll {}", payrollId);
        });
    }

    /**
     * BonusProcessed — a bonus was added to a payroll.
     * No structural change needed in the leave service context;
     * just log it in case we need it for audit in the future.
     */
    private void handleBonusProcessed(Map<String, Object> p) {
        log.info("BonusProcessed event received for employee {}, payroll {} — no action needed in leave-service",
                p.get("employee_id"), p.get("payroll_id"));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    // Python sends dates as ISO strings "2026-04-01" (not arrays), so we check both.

    private LocalDate parseDate(Object val) {
        if (val == null) return null;
        if (val instanceof String s) return LocalDate.parse(s);
        if (val instanceof List<?> l) return LocalDate.of(toInt(l.get(0)), toInt(l.get(1)), toInt(l.get(2)));
        return null;
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) return BigDecimal.ZERO;
        if (val instanceof BigDecimal bd) return bd;
        if (val instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        try { return new BigDecimal(val.toString()); }
        catch (NumberFormatException e) { return BigDecimal.ZERO; }
    }

    private Integer toInt(Object val) {
        if (val == null) return null;
        if (val instanceof Integer i) return i;
        if (val instanceof Number n) return n.intValue();
        return Integer.parseInt(val.toString());
    }
}
