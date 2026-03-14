package com.usthb.leave.query.handler;

import com.usthb.leave.command.repository.LeaveBalanceWriteRepository;
import com.usthb.leave.infrastructure.mapper.LeaveBalanceViewMapper;
import com.usthb.leave.query.model.LeaveBalanceView;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class GetLeaveBalanceHandler {

    private final LeaveBalanceWriteRepository balanceRepository;
    private final LeaveBalanceViewMapper mapper;

    public List<LeaveBalanceView> handle(String employeeId) {
        log.debug("Fetching leave balances for employee: {}", employeeId);
        int year = LocalDate.now().getYear();
        return balanceRepository.findByEmployeeIdAndYear(employeeId, year)
                .stream()
                .map(mapper::toView)
                .collect(Collectors.toList());
    }
}
