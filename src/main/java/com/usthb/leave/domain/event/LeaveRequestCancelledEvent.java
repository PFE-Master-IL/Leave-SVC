package com.usthb.leave.domain.event;

import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
public class LeaveRequestCancelledEvent extends LeaveEvent {

    private String leaveType;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer totalDays;
    private String cancellationReason;

    @Override
    public String getEventType() { return "LEAVE_REQUEST_CANCELLED"; }
}
