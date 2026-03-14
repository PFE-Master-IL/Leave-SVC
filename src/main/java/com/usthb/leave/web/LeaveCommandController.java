package com.usthb.leave.web;

import com.usthb.leave.command.api.ApproveLeaveRequestCommand;
import com.usthb.leave.command.api.CancelLeaveRequestCommand;
import com.usthb.leave.command.api.CreateLeaveRequestCommand;
import com.usthb.leave.command.api.RejectLeaveRequestCommand;
import com.usthb.leave.command.handler.ApproveLeaveRequestHandler;
import com.usthb.leave.command.handler.CancelLeaveRequestHandler;
import com.usthb.leave.command.handler.CreateLeaveRequestHandler;
import com.usthb.leave.command.handler.RejectLeaveRequestHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/leaves")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Leave Commands", description = "Write operations for Leave Management (CQRS)")
public class LeaveCommandController {

    private final CreateLeaveRequestHandler createHandler;
    private final ApproveLeaveRequestHandler approveHandler;
    private final RejectLeaveRequestHandler rejectHandler;
    private final CancelLeaveRequestHandler cancelHandler;

    @PostMapping("/request")
    @Operation(summary = "Submit a new leave request")
    public ResponseEntity<Map<String, String>> create(
            @Valid @RequestBody CreateLeaveRequestCommand command) {
        log.info("Create leave request for employee: {}", command.getEmployeeId());
        String id = createHandler.handle(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", id,
                "message", "Leave request submitted successfully"
        ));
    }

    @PutMapping("/{id}/approve")
    @Operation(summary = "Approve a pending leave request")
    public ResponseEntity<Map<String, String>> approve(
            @PathVariable String id,
            @Valid @RequestBody ApproveLeaveRequestCommand command) {
        log.info("Approve leave request: {}", id);
        approveHandler.handle(id, command);
        return ResponseEntity.ok(Map.of("message", "Leave request approved", "id", id));
    }

    @PutMapping("/{id}/reject")
    @Operation(summary = "Reject a pending leave request")
    public ResponseEntity<Map<String, String>> reject(
            @PathVariable String id,
            @Valid @RequestBody RejectLeaveRequestCommand command) {
        log.info("Reject leave request: {}", id);
        rejectHandler.handle(id, command);
        return ResponseEntity.ok(Map.of("message", "Leave request rejected", "id", id));
    }

    @DeleteMapping("/{id}/cancel")
    @Operation(summary = "Cancel a leave request (employee action)")
    public ResponseEntity<Map<String, String>> cancel(
            @PathVariable String id,
            @RequestBody(required = false) CancelLeaveRequestCommand command) {
        log.info("Cancel leave request: {}", id);
        cancelHandler.handle(id, command != null ? command : new CancelLeaveRequestCommand());
        return ResponseEntity.ok(Map.of("message", "Leave request cancelled", "id", id));
    }
}
