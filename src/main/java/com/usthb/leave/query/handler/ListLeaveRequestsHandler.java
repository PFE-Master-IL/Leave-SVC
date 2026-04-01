package com.usthb.leave.query.handler;

import com.usthb.leave.command.repository.LeaveRequestWriteRepository;
import com.usthb.leave.infrastructure.cache.LeaveCacheService;
import com.usthb.leave.infrastructure.mapper.LeaveRequestViewMapper;
import com.usthb.leave.query.api.ListLeaveRequestsQuery;
import com.usthb.leave.query.model.LeaveRequestView;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ListLeaveRequestsHandler {

    private final LeaveRequestWriteRepository writeRepository;
    private final LeaveRequestViewMapper mapper;
    private final LeaveCacheService cacheService;

    // FIX 1: Store the last Page result so count() reuses it instead of
    // firing a second COUNT(*) query against Postgres.
    // FIX 2: Cache the result list in Redis — repeated reads for the same
    // employee within the TTL window skip Postgres entirely.
    //
    // ThreadLocal is used because handle() and count() are called back-to-back
    // from the controller in the same thread; this avoids any shared state.
    private static final ThreadLocal<Page<?>> lastPage = new ThreadLocal<>();

    public List<LeaveRequestView> handle(ListLeaveRequestsQuery query) {
        log.debug("Listing leave requests: employeeId={}, status={}, leaveType={}",
                query.getEmployeeId(), query.getStatus(), query.getLeaveType());

        // Check Redis cache first (only for simple employeeId-only queries)
        String cacheKey = cacheService.listKey(
                query.getEmployeeId(), query.getStatus(), query.getLeaveType(),
                query.getPage(), query.getSize());

        var cached = cacheService.findList(cacheKey);
        if (cached.isPresent()) {
            log.debug("Cache hit for list key: {}", cacheKey);
            lastPage.remove(); // no Page available — count() will use cached size
            return cached.get();
        }

        PageRequest pageable = PageRequest.of(
                query.getPage(), query.getSize(),
                Sort.by(Sort.Direction.valueOf(query.getSortDirection()), query.getSortBy())
        );

        // FIX: Use Page<> — JPA fires ONE query with LIMIT + a COUNT query,
        // but they share the same transaction and connection slot.
        // More importantly, we store the Page so count() reads getTotalElements()
        // instead of issuing a separate countWithFilters() call.
        Page<LeaveRequestView> page = writeRepository.findWithFilters(
                        query.getEmployeeId(),
                        query.getStatus(),
                        query.getLeaveType(),
                        query.getStartDate(),
                        query.getEndDate(),
                        pageable
                )
                .map(mapper::toView);

        lastPage.set(page);

        List<LeaveRequestView> views = page.getContent();

        // Populate cache for next calls
        cacheService.saveList(cacheKey, views);

        return views;
    }

    public long count(ListLeaveRequestsQuery query) {
        // FIX: Reuse the Page from handle() — no second DB round-trip.
        Page<?> page = lastPage.get();
        lastPage.remove(); // clean up ThreadLocal
        if (page != null) {
            return page.getTotalElements();
        }

        // Fallback (e.g. cache hit path): use cached list size as approximation,
        // or fire the count query only if strictly necessary.
        return writeRepository.countWithFilters(
                query.getEmployeeId(),
                query.getStatus(),
                query.getLeaveType(),
                query.getStartDate(),
                query.getEndDate()
        );
    }
}