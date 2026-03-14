package com.usthb.leave.query.api;

import lombok.Data;
import java.time.LocalDate;

@Data
public class ListLeaveRequestsQuery {
    private int page = 0;
    private int size = 20;

    private String employeeId;
    private String status;
    private String leaveType;
    private LocalDate startDate;
    private LocalDate endDate;

    private String sortBy = "startDate";
    private String sortDirection = "DESC";
}
