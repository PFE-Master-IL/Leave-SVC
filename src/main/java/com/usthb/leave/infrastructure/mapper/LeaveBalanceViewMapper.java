package com.usthb.leave.infrastructure.mapper;

import com.usthb.leave.domain.model.LeaveBalance;
import com.usthb.leave.query.model.LeaveBalanceView;
import org.springframework.stereotype.Component;

@Component
public class LeaveBalanceViewMapper {

    public LeaveBalanceView toView(LeaveBalance balance) {
        return LeaveBalanceView.builder()
                .id(balance.getEmployeeId() + ":" + balance.getLeaveType().name() + ":" + balance.getYear())
                .employeeId(balance.getEmployeeId())
                .leaveType(balance.getLeaveType().name())
                .year(balance.getYear())
                .totalDays(balance.getTotalDays())
                .usedDays(balance.getUsedDays())
                .pendingDays(balance.getPendingDays())
                .remainingDays(balance.getRemainingDays())
                .build();
    }
}
