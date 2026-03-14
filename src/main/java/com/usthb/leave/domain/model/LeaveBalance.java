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

    // Business methods

    public int getRemainingDays() {
        return totalDays - usedDays - pendingDays;
    }

    public boolean hasSufficientBalance(int requestedDays) {
        return getRemainingDays() >= requestedDays;
    }

    public void deductDays(int days) {
        if (days > getRemainingDays()) {
            throw new IllegalStateException("Insufficient leave balance");
        }
        this.usedDays += days;
        this.pendingDays = Math.max(0, this.pendingDays - days);
    }

    public void reserveDays(int days) {
        this.pendingDays += days;
    }

    public void releasePendingDays(int days) {
        this.pendingDays = Math.max(0, this.pendingDays - days);
    }
}
