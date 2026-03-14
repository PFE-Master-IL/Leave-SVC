package com.usthb.leave.infrastructure.mapper;

import com.usthb.leave.domain.model.LeaveRequest;
import com.usthb.leave.query.model.LeaveRequestView;
import org.springframework.stereotype.Component;

@Component
public class LeaveRequestViewMapper {

    public LeaveRequestView toView(LeaveRequest request) {
        return LeaveRequestView.builder()
                .id(request.getId())
                .employeeId(request.getEmployeeId())
                .leaveType(request.getLeaveType().name())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .totalDays(request.getTotalDays())
                .reason(request.getReason())
                .status(request.getStatus().name())
                .approvedBy(request.getApprovedBy())
                .rejectionReason(request.getRejectionReason())
                .cancellationReason(request.getCancellationReason())
                .notes(request.getNotes())
                .createdAt(request.getCreatedAt())
                .updatedAt(request.getUpdatedAt())
                .build();
    }
}
