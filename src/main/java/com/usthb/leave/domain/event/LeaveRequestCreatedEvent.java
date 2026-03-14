package com.usthb.leave.domain.event;

import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
public class LeaveRequestCreatedEvent extends LeaveEvent {

    private String leaveType;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer totalDays;
    private String reason;
    private String status; // always "PENDING" on creation

    @Override
    public String getEventType() { return "LEAVE_REQUEST_CREATED"; }
}
