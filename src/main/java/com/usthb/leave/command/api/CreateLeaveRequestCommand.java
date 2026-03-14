package com.usthb.leave.command.api;

import com.usthb.leave.domain.model.LeaveType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CreateLeaveRequestCommand {

    @NotBlank(message = "Employee ID is required")
    @Schema(description = "Employee ID", example = "emp-123-456")
    private String employeeId;

    @NotNull(message = "Leave type is required")
    @Schema(description = "Type of leave", example = "ANNUAL")
    private LeaveType leaveType;

    @NotNull(message = "Start date is required")
    @Schema(description = "Leave start date", example = "2026-04-01")
    private LocalDate startDate;

    @NotNull(message = "End date is required")
    @Schema(description = "Leave end date", example = "2026-04-05")
    private LocalDate endDate;

    @Schema(description = "Reason for leave", example = "Family vacation")
    private String reason;

    @Schema(description = "Additional notes", example = "Will be reachable by email")
    private String notes;
}
