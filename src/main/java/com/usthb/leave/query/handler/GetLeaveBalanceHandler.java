package com.usthb.leave.query.handler;

import com.usthb.leave.command.repository.LeaveBalanceWriteRepository;
import com.usthb.leave.infrastructure.cache.LeaveCacheService;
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
    // FIX: Inject cache service — previously this handler hit Postgres on
    // every single call with no caching at all. Under 50 VUs the balance
    // endpoint was one of the highest-frequency queries.
    private final LeaveCacheService cacheService;

    public List<LeaveBalanceView> handle(String employeeId) {
        log.debug("Fetching leave balances for employee: {}", employeeId);

        // Cache-aside: Redis first
        var cached = cacheService.findBalance(employeeId);
        if (cached.isPresent()) {
            log.debug("Cache hit for balance: {}", employeeId);
            return cached.get();
        }

        // Miss — go to Postgres
        int year = LocalDate.now().getYear();
        List<LeaveBalanceView> views = balanceRepository
                .findByEmployeeIdAndYear(employeeId, year)
                .stream()
                .map(mapper::toView)
                .collect(Collectors.toList());

        // Populate cache
        cacheService.saveBalance(employeeId, views);

        return views;
    }
}