package com.usthb.leave.query.handler;

import com.usthb.leave.command.repository.LeaveRequestWriteRepository;
import com.usthb.leave.infrastructure.cache.LeaveCacheService;
import com.usthb.leave.infrastructure.mapper.LeaveRequestViewMapper;
import com.usthb.leave.query.model.LeaveRequestView;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class GetLeaveRequestByIdHandler {

    private final LeaveCacheService cacheService;
    private final LeaveRequestWriteRepository writeRepository;
    private final LeaveRequestViewMapper mapper;

    /**
     * Cache-aside: Redis first, PostgreSQL fallback.
     */
    public Optional<LeaveRequestView> handle(String leaveRequestId) {
        Optional<LeaveRequestView> cached = cacheService.findById(leaveRequestId);
        if (cached.isPresent()) return cached;

        return writeRepository.findById(leaveRequestId).map(request -> {
            LeaveRequestView view = mapper.toView(request);
            cacheService.saveToCache(view);
            return view;
        });
    }
}
