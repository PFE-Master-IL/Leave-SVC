package com.usthb.leave.domain.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.index.Indexed;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Local read-only snapshot of the most recent payroll record per employee,
 * maintained by consuming payroll.events from the Payroll Service.
 *
 * The leave service uses this to:
 *   1. Verify that UNPAID_LEAVE deductions are correctly reflected in the
 *      employee's payroll before marking the leave as fully processed.
 *   2. Expose payroll context in leave balance queries (e.g. "your UNPAID leave
 *      will reduce your net salary by X").
 *
 * Note: The payroll service is Python/FastAPI with aiokafka. Its events use
 * snake_case field names (employee_id, net_salary, period_start, etc.)
 * which is why the listener maps them explicitly rather than using camelCase.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@RedisHash(value = "leave_payroll_snapshot", timeToLive = 86400) // 24 hours
public class PayrollSnapshot implements Serializable {

    @Id
    private String id;              // payrollId

    @Indexed
    private String employeeId;

    private LocalDate periodStart;
    private LocalDate periodEnd;
    private BigDecimal baseSalary;
    private BigDecimal netSalary;
    private String status;          // draft, calculated, approved, paid
    private String calculatedAt;
}
