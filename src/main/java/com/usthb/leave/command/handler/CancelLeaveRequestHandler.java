package com.usthb.leave.command.handler;

import com.usthb.leave.command.api.CancelLeaveRequestCommand;
import com.usthb.leave.command.repository.LeaveRequestWriteRepository;
import com.usthb.leave.command.services.LeaveBalanceService;
import com.usthb.leave.command.services.LeaveValidator;
import com.usthb.leave.domain.event.LeaveRequestCancelledEvent;
import com.usthb.leave.domain.model.LeaveRequest;
import com.usthb.leave.domain.model.LeaveRequestStatus;
import com.usthb.leave.exceptions.LeaveRequestNotFoundException;
import com.usthb.leave.infrastructure.cache.LeaveCacheService;
import com.usthb.leave.infrastructure.messaging.LeaveEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class CancelLeaveRequestHandler {

    private final LeaveRequestWriteRepository writeRepository;
    private final LeaveValidator validator;
    private final LeaveBalanceService balanceService;
    private final LeaveCacheService cacheService;
    private final LeaveEventPublisher eventPublisher;

    @Transactional
    public void handle(String leaveRequestId, CancelLeaveRequestCommand command) {
        log.info("Cancelling leave request: {}", leaveRequestId);

        LeaveRequest request = writeRepository.findById(leaveRequestId)
                .orElseThrow(() -> new LeaveRequestNotFoundException("Leave request not found: " + leaveRequestId));

        validator.validateCancellation(request);

        boolean wasApproved = request.isApproved();
        request.setStatus(LeaveRequestStatus.CANCELLED);
        request.setCancellationReason(command.getCancellationReason());
        request.setUpdatedAt(LocalDateTime.now());

        LeaveRequest updated = writeRepository.save(request);

        if (wasApproved) {
            // Approved -> cancelled: restore used days back to available
            balanceService.restoreUsedDays(request.getEmployeeId(), request.getLeaveType(), request.getTotalDays());
        } else {
            // Pending -> cancelled: release the pending reservation
            balanceService.releasePendingDays(request.getEmployeeId(), request.getLeaveType(), request.getTotalDays());
        }

        cacheService.invalidateCache(leaveRequestId);

        LeaveRequestCancelledEvent event = new LeaveRequestCancelledEvent();
        event.setLeaveRequestId(updated.getId());
        event.setEmployeeId(updated.getEmployeeId());
        event.setLeaveType(updated.getLeaveType().name());
        event.setStartDate(updated.getStartDate());
        event.setEndDate(updated.getEndDate());
        event.setTotalDays(updated.getTotalDays());
        event.setCancellationReason(updated.getCancellationReason());
        eventPublisher.publish(event);

        log.info("Leave request cancelled: {}", leaveRequestId);
    }
}