package com.usthb.leave.command.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RejectLeaveRequestCommand {

    @NotBlank(message = "Rejector ID is required")
    @Schema(description = "ID of the manager or HR rejecting the request", example = "mgr-001")
    private String rejectedBy;

    @NotBlank(message = "Rejection reason is required")
    @Schema(description = "Reason for rejection", example = "Insufficient leave balance")
    private String rejectionReason;
}
