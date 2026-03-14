package com.usthb.leave.query.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.index.Indexed;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@RedisHash(value = "leave_request", timeToLive = 86400) // 24 hours
public class LeaveRequestView implements Serializable {

    @Id
    private String id;

    @Indexed
    private String employeeId;

    private String leaveType;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer totalDays;
    private String reason;

    @Indexed
    private String status;

    private String approvedBy;
    private String rejectionReason;
    private String cancellationReason;
    private String notes;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
