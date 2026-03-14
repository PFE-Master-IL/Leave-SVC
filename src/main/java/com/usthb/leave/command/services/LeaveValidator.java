package com.usthb.leave.command.services;

import com.usthb.leave.command.api.ApproveLeaveRequestCommand;
import com.usthb.leave.command.api.RejectLeaveRequestCommand;
import com.usthb.leave.command.repository.LeaveRequestWriteRepository;
import com.usthb.leave.domain.model.AttendanceSnapshot;
import com.usthb.leave.domain.model.LeaveBalance;
import com.usthb.leave.domain.model.LeaveRequest;
import com.usthb.leave.domain.model.LeaveRequestStatus;
import com.usthb.leave.domain.model.LeaveType;
import com.usthb.leave.exceptions.LeaveConflictException;
import com.usthb.leave.exceptions.LeaveInsufficientBalanceException;
import com.usthb.leave.exceptions.LeaveValidationException;
import com.usthb.leave.query.repository.AttendanceSnapshotRepository;
import com.usthb.leave.query.repository.EmployeeSnapshotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class LeaveValidator {

    private final LeaveRequestWriteRepository leaveRequestRepository;
    private final EmployeeSnapshotRepository employeeSnapshotRepository;
    private final AttendanceSnapshotRepository attendanceSnapshotRepository;

    public void validateCreateRequest(String employeeId, LeaveType leaveType,
                                      LocalDate startDate, LocalDate endDate,
                                      LeaveBalance balance, int requestedDays) {

        // 1. Employee must be ACTIVE (via EmployeeSnapshot from employee.events)
        employeeSnapshotRepository.findById(employeeId).ifPresentOrElse(snapshot -> {
            if (!"ACTIVE".equals(snapshot.getStatus())) {
                throw new LeaveValidationException(
                        "Employee " + employeeId + " is not active (status: " + snapshot.getStatus() + ")");
            }
        }, () -> log.warn(
                "EmployeeSnapshot not found for {} — allowing request (snapshot may not have arrived yet)",
                employeeId));

        // 2. Date sanity
        if (startDate.isAfter(endDate)) {
            throw new LeaveValidationException("Start date must be before or equal to end date");
        }
        if (startDate.isBefore(LocalDate.now())) {
            throw new LeaveValidationException("Leave cannot be requested for past dates");
        }

        // 3. No overlapping PENDING or APPROVED leave requests in the DB
        boolean overlapsPending = leaveRequestRepository
                .existsByEmployeeIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        employeeId, LeaveRequestStatus.PENDING, endDate, startDate);
        boolean overlapsApproved = leaveRequestRepository
                .existsByEmployeeIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        employeeId, LeaveRequestStatus.APPROVED, endDate, startDate);
        if (overlapsPending || overlapsApproved) {
            throw new LeaveConflictException("A leave request already exists for the selected dates");
        }

        // 4. No attendance records already exist for the requested dates
        //    (via AttendanceSnapshot from attendance.events)
        //    We skip ABSENT records since the employee did not actually clock in.
        List<AttendanceSnapshot> attendanceInPeriod = attendanceSnapshotRepository
                .findByEmployeeId(employeeId);

        Set<String> clockedInStatuses = Set.of("PRESENT", "LATE", "WORK_FROM_HOME", "HALF_DAY");

        boolean hasAttendanceConflict = attendanceInPeriod.stream()
                .filter(a -> a.getDate() != null)
                .filter(a -> !a.getDate().isBefore(startDate) && !a.getDate().isAfter(endDate))
                .anyMatch(a -> clockedInStatuses.contains(a.getStatus()));

        if (hasAttendanceConflict) {
            log.warn("Leave request for employee {} conflicts with existing attendance records "
                    + "between {} and {}", employeeId, startDate, endDate);
            throw new LeaveConflictException(
                    "An attendance record already exists for one or more of the requested leave dates");
        }

        // 5. Sufficient leave balance
        if (leaveType.requiresBalance() && balance != null && !balance.hasSufficientBalance(requestedDays)) {
            throw new LeaveInsufficientBalanceException(
                    "Insufficient leave balance. Available: " + balance.getRemainingDays()
                            + " days, Requested: " + requestedDays + " days");
        }
    }

    public void validateApproval(LeaveRequest request, ApproveLeaveRequestCommand command) {
        if (!request.isPending()) {
            throw new LeaveValidationException(
                    "Only PENDING requests can be approved. Current status: " + request.getStatus());
        }
        if (command.getApprovedBy() == null || command.getApprovedBy().isBlank()) {
            throw new LeaveValidationException("Approver ID is required");
        }
    }

    public void validateRejection(LeaveRequest request, RejectLeaveRequestCommand command) {
        if (!request.isPending()) {
            throw new LeaveValidationException(
                    "Only PENDING requests can be rejected. Current status: " + request.getStatus());
        }
        if (command.getRejectionReason() == null || command.getRejectionReason().isBlank()) {
            throw new LeaveValidationException("Rejection reason is required");
        }
    }

    public void validateCancellation(LeaveRequest request) {
        if (!request.isCancellable()) {
            throw new LeaveValidationException(
                    "Leave request cannot be cancelled in status: " + request.getStatus());
        }
    }
}