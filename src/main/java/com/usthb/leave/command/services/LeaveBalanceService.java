package com.usthb.leave.command.services;

import com.usthb.leave.command.repository.LeaveBalanceWriteRepository;
import com.usthb.leave.domain.model.LeaveBalance;
import com.usthb.leave.domain.model.LeaveType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class LeaveBalanceService {

    private final LeaveBalanceWriteRepository balanceRepository;

    public Optional<LeaveBalance> findBalance(String employeeId, LeaveType leaveType) {
        int year = LocalDate.now().getYear();
        return balanceRepository.findByEmployeeIdAndLeaveTypeAndYear(employeeId, leaveType, year);
    }

    public LeaveBalance getOrCreateBalance(String employeeId, LeaveType leaveType) {
        int year = LocalDate.now().getYear();
        return balanceRepository
                .findByEmployeeIdAndLeaveTypeAndYear(employeeId, leaveType, year)
                .orElseGet(() -> {
                    log.info("Initializing leave balance for employee {} type {} year {}", employeeId, leaveType, year);
                    LeaveBalance balance = LeaveBalance.builder()
                            .employeeId(employeeId)
                            .leaveType(leaveType)
                            .year(year)
                            .totalDays(defaultAllowance(leaveType))
                            .usedDays(0)
                            .pendingDays(0)
                            .build();
                    return balanceRepository.save(balance);
                });
    }

    public void reserveDays(String employeeId, LeaveType leaveType, int days) {
        if (!leaveType.requiresBalance()) return;
        LeaveBalance balance = getOrCreateBalance(employeeId, leaveType);
        balance.reserveDays(days);
        balanceRepository.save(balance);
    }

    public void confirmUsedDays(String employeeId, LeaveType leaveType, int days) {
        if (!leaveType.requiresBalance()) return;
        LeaveBalance balance = getOrCreateBalance(employeeId, leaveType);
        balance.deductDays(days);
        balanceRepository.save(balance);
    }

    public void releasePendingDays(String employeeId, LeaveType leaveType, int days) {
        if (!leaveType.requiresBalance()) return;
        LeaveBalance balance = getOrCreateBalance(employeeId, leaveType);
        balance.releasePendingDays(days);
        balanceRepository.save(balance);
    }

    /**
     * Called when an already-approved leave is cancelled.
     * Moves days back from usedDays to available (decrements usedDays).
     */
    public void restoreUsedDays(String employeeId, LeaveType leaveType, int days) {
        if (!leaveType.requiresBalance()) return;
        LeaveBalance balance = getOrCreateBalance(employeeId, leaveType);
        balance.setUsedDays(Math.max(0, balance.getUsedDays() - days));
        balanceRepository.save(balance);
    }

    private int defaultAllowance(LeaveType leaveType) {
        return switch (leaveType) {
            case ANNUAL -> 21;
            case SICK -> 15;
            case MATERNITY -> 98;
            case PATERNITY -> 3;
            case BEREAVEMENT -> 5;
            case STUDY -> 10;
            case COMPENSATORY -> 0;
            default -> 0;
        };
    }
}