package com.usthb.leave.web;

import com.usthb.leave.query.api.ListLeaveRequestsQuery;
import com.usthb.leave.query.handler.GetLeaveBalanceHandler;
import com.usthb.leave.query.handler.GetLeaveRequestByIdHandler;
import com.usthb.leave.query.handler.ListLeaveRequestsHandler;
import com.usthb.leave.query.model.LeaveBalanceView;
import com.usthb.leave.query.model.LeaveRequestView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/leaves")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Leave Queries", description = "Read operations for Leave Management (CQRS)")
public class LeaveQueryController {

    private final GetLeaveRequestByIdHandler getByIdHandler;
    private final ListLeaveRequestsHandler listHandler;
    private final GetLeaveBalanceHandler balanceHandler;

    @GetMapping("/{id}")
    @Operation(summary = "Get leave request by ID")
    @ApiResponse(responseCode = "200", description = "Leave request found")
    @ApiResponse(responseCode = "404", description = "Leave request not found")
    public ResponseEntity<LeaveRequestView> getById(@PathVariable String id) {
        log.info("Get leave request: {}", id);
        return getByIdHandler.handle(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/employee/{employeeId}")
    @Operation(summary = "List leave history for a specific employee")
    public ResponseEntity<Map<String, Object>> listByEmployee(
            @PathVariable String employeeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Filter by status (PENDING, APPROVED, REJECTED, CANCELLED)")
            @RequestParam(required = false) String status,
            @Parameter(description = "Filter by leave type")
            @RequestParam(required = false) String leaveType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        ListLeaveRequestsQuery query = new ListLeaveRequestsQuery();
        query.setEmployeeId(employeeId);
        query.setPage(page);
        query.setSize(size);
        query.setStatus(status);
        query.setLeaveType(leaveType);
        query.setStartDate(startDate);
        query.setEndDate(endDate);

        List<LeaveRequestView> requests = listHandler.handle(query);
        long total = listHandler.count(query);

        return ResponseEntity.ok(Map.of(
                "data", requests,
                "total", total,
                "page", page,
                "size", requests.size()
        ));
    }

    @GetMapping
    @Operation(summary = "List all leave requests with optional filters (admin/HR view)")
    public ResponseEntity<Map<String, Object>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String employeeId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String leaveType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        ListLeaveRequestsQuery query = new ListLeaveRequestsQuery();
        query.setPage(page);
        query.setSize(size);
        query.setEmployeeId(employeeId);
        query.setStatus(status);
        query.setLeaveType(leaveType);
        query.setStartDate(startDate);
        query.setEndDate(endDate);

        List<LeaveRequestView> requests = listHandler.handle(query);
        long total = listHandler.count(query);

        return ResponseEntity.ok(Map.of(
                "data", requests,
                "total", total,
                "page", page,
                "size", requests.size()
        ));
    }

    @GetMapping("/balance/{employeeId}")
    @Operation(summary = "Get leave balances for an employee (all leave types, current year)")
    public ResponseEntity<List<LeaveBalanceView>> getBalance(@PathVariable String employeeId) {
        log.info("Get leave balance for employee: {}", employeeId);
        return ResponseEntity.ok(balanceHandler.handle(employeeId));
    }

    @GetMapping("/health")
    @Operation(summary = "Health check")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "leave-service"));
    }
}
