package com.usthb.leave.command.api;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class CancelLeaveRequestCommand {

    @Schema(description = "Reason for cancellation", example = "Plans changed")
    private String cancellationReason;
}
