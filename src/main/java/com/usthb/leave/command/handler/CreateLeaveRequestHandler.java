package com.usthb.leave.command.handler;

import com.usthb.leave.command.api.CreateLeaveRequestCommand;
import com.usthb.leave.command.repository.LeaveRequestWriteRepository;
import com.usthb.leave.command.services.LeaveBalanceService;
import com.usthb.leave.command.services.LeaveValidator;
import com.usthb.leave.domain.event.LeaveRequestCreatedEvent;
import com.usthb.leave.domain.model.LeaveBalance;
import com.usthb.leave.domain.model.LeaveRequest;
import com.usthb.leave.domain.model.LeaveRequestStatus;
import com.usthb.leave.infrastructure.cache.LeaveCacheService;
import com.usthb.leave.infrastructure.mapper.LeaveRequestViewMapper;
import com.usthb.leave.infrastructure.messaging.LeaveEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CreateLeaveRequestHandler {

    private final LeaveRequestWriteRepository writeRepository;
    private final LeaveValidator validator;
    private final LeaveBalanceService balanceService;
    private final LeaveRequestViewMapper mapper;
    private final LeaveCacheService cacheService;
    private final LeaveEventPublisher eventPublisher;

    @Transactional
    public String handle(CreateLeaveRequestCommand command) {
        log.info("Creating leave request for employee: {} from {} to {}",
                command.getEmployeeId(), command.getStartDate(), command.getEndDate());

        int totalDays = LeaveRequest.calculateBusinessDays(command.getStartDate(), command.getEndDate());

        Optional<LeaveBalance> balance = balanceService.findBalance(
                command.getEmployeeId(), command.getLeaveType());

        validator.validateCreateRequest(
                command.getEmployeeId(),
                command.getLeaveType(),
                command.getStartDate(),
                command.getEndDate(),
                balance.orElse(null),
                totalDays
        );

        LeaveRequest request = LeaveRequest.builder()
                .employeeId(command.getEmployeeId())
                .leaveType(command.getLeaveType())
                .startDate(command.getStartDate())
                .endDate(command.getEndDate())
                .totalDays(totalDays)
                .reason(command.getReason())
                .notes(command.getNotes())
                .status(LeaveRequestStatus.PENDING)
                .build();

        LeaveRequest saved = writeRepository.save(request);
        balanceService.reserveDays(command.getEmployeeId(), command.getLeaveType(), totalDays);
        cacheService.saveToCache(mapper.toView(saved));

        LeaveRequestCreatedEvent event = new LeaveRequestCreatedEvent();
        event.setLeaveRequestId(saved.getId());
        event.setEmployeeId(saved.getEmployeeId());
        event.setLeaveType(saved.getLeaveType().name());
        event.setStartDate(saved.getStartDate());
        event.setEndDate(saved.getEndDate());
        event.setTotalDays(saved.getTotalDays());
        event.setReason(saved.getReason());
        event.setStatus(saved.getStatus().name());
        eventPublisher.publish(event);

        log.info("Leave request created with ID: {}", saved.getId());
        return saved.getId();
    }
}