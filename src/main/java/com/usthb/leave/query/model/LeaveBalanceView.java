package com.usthb.leave.query.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.index.Indexed;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@RedisHash(value = "leave_balance", timeToLive = 3600) // 1 hour — balances change frequently
public class LeaveBalanceView implements Serializable {

    @Id
    private String id; // employeeId + ":" + leaveType + ":" + year

    @Indexed
    private String employeeId;

    private String leaveType;
    private Integer year;
    private Integer totalDays;
    private Integer usedDays;
    private Integer pendingDays;
    private Integer remainingDays;
}
