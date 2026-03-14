package com.usthb.leave.command.handler;

import com.usthb.leave.command.api.RejectLeaveRequestCommand;
import com.usthb.leave.command.repository.LeaveRequestWriteRepository;
import com.usthb.leave.command.services.LeaveBalanceService;
import com.usthb.leave.command.services.LeaveValidator;
import com.usthb.leave.domain.event.LeaveRequestRejectedEvent;
import com.usthb.leave.domain.model.LeaveRequest;
import com.usthb.leave.domain.model.LeaveRequestStatus;
import com.usthb.leave.exceptions.LeaveRequestNotFoundException;
import com.usthb.leave.infrastructure.cache.LeaveCacheService;
import com.usthb.leave.infrastructure.mapper.LeaveRequestViewMapper;
import com.usthb.leave.infrastructure.messaging.LeaveEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class RejectLeaveRequestHandler {

    private final LeaveRequestWriteRepository writeRepository;
    private final LeaveValidator validator;
    private final LeaveBalanceService balanceService;
    private final LeaveRequestViewMapper mapper;
    private final LeaveCacheService cacheService;
    private final LeaveEventPublisher eventPublisher;

    @Transactional
    public void handle(String leaveRequestId, RejectLeaveRequestCommand command) {
        log.info("Rejecting leave request: {} by {}", leaveRequestId, command.getRejectedBy());

        LeaveRequest request = writeRepository.findById(leaveRequestId)
                .orElseThrow(() -> new LeaveRequestNotFoundException("Leave request not found: " + leaveRequestId));

        validator.validateRejection(request, command);

        request.setStatus(LeaveRequestStatus.REJECTED);
        request.setRejectionReason(command.getRejectionReason());
        request.setUpdatedAt(LocalDateTime.now());

        LeaveRequest updated = writeRepository.save(request);
        balanceService.releasePendingDays(request.getEmployeeId(), request.getLeaveType(), request.getTotalDays());
        cacheService.invalidateCache(leaveRequestId);

        LeaveRequestRejectedEvent event = new LeaveRequestRejectedEvent();
        event.setLeaveRequestId(updated.getId());
        event.setEmployeeId(updated.getEmployeeId());
        event.setLeaveType(updated.getLeaveType().name());
        event.setStartDate(updated.getStartDate());
        event.setEndDate(updated.getEndDate());
        event.setRejectionReason(updated.getRejectionReason());
        event.setRejectedBy(command.getRejectedBy());
        eventPublisher.publish(event);

        log.info("Leave request rejected: {}", leaveRequestId);
    }
}