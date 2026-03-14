package com.usthb.leave.command.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ApproveLeaveRequestCommand {

    @NotBlank(message = "Approver ID is required")
    @Schema(description = "ID of the manager or HR approving the request", example = "mgr-001")
    private String approvedBy;

    @Schema(description = "Optional approval notes", example = "Approved as requested")
    private String notes;
}
