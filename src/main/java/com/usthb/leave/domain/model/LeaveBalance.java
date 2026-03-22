package com.usthb.leave.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "leave_balances",
        uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "leave_type", "year"}),
        indexes = {
                @Index(name = "idx_balance_employee", columnList = "employee_id"),
                @Index(name = "idx_balance_year", columnList = "year")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveBalance {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "employee_id", nullable = false)
    private String employeeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "leave_type", nullable = false)
    private LeaveType leaveType;

    @Column(nullable = false)
    private Integer year;

    @Column(name = "total_days", nullable = false)
    private Integer totalDays;

    @Column(name = "used_days", nullable = false)
    private Integer usedDays;

    @Column(name = "pending_days", nullable = false)
    private Integer pendingDays;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // ── Query helpers ─────────────────────────────────────────────────────────

    public int getRemainingDays() {
        return totalDays - usedDays - pendingDays;
    }

    public boolean hasSufficientBalance(int requestedDays) {
        return getRemainingDays() >= requestedDays;
    }

    // ── State transitions (called by LeaveBalanceService) ────────────────────

    /**
     * Called on leave REQUEST (PENDING).
     * Locks days so they cannot be double-booked while awaiting approval.
     */
    public void reserveDays(int days) {
        this.pendingDays += days;
    }

    /**
     * Called on leave APPROVAL.
     * Converts the previously reserved (pending) days into used days.
     *
     * FIX: the old deductDays() method both incremented usedDays AND
     * subtracted from pendingDays in the same call, which caused a
     * double-deduction: pending was already reduced by reserveDays(),
     * so calling deductDays() at approval time would reduce remaining
     * balance by 2× the requested amount.
     *
     * The correct model:
     *   submit  → reserveDays(n)           pending += n
     *   approve → confirmReservedDays(n)   pending -= n, used += n   (net change = 0 on remaining)
     *   reject  → releasePendingDays(n)    pending -= n              (days returned)
     */
    public void confirmReservedDays(int days) {
        if (days > this.pendingDays) {
            throw new IllegalStateException(
                    "Cannot confirm " + days + " days — only " + this.pendingDays + " pending"
            );
        }
        this.pendingDays -= days;
        this.usedDays    += days;
    }

    /**
     * Called on leave REJECTION or CANCELLATION (before approval).
     * Returns the reserved days back to the available pool.
     */
    public void releasePendingDays(int days) {
        this.pendingDays = Math.max(0, this.pendingDays - days);
    }

    /**
     * @deprecated Use confirmReservedDays() for approval and releasePendingDays()
     * for rejection. This method is retained only so existing call sites compile
     * while being migrated — it must not be called in production paths.
     */
    @Deprecated
    public void deductDays(int days) {
        throw new UnsupportedOperationException(
                "deductDays() is removed. Use confirmReservedDays() on approval " +
                        "or releasePendingDays() on rejection."
        );
    }
}