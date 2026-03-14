package com.usthb.leave.infrastructure.cache;

import com.usthb.leave.query.model.LeaveRequestView;
import com.usthb.leave.query.repository.LeaveRequestReadRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class LeaveCacheService {

    private final LeaveRequestReadRepository readRepository;

    public Optional<LeaveRequestView> findById(String id) {
        log.debug("Getting leave request from cache: {}", id);
        try {
            return readRepository.findById(id);
        } catch (Exception e) {
            log.error("Error accessing cache for leave request: {}", id, e);
            return Optional.empty();
        }
    }

    public void saveToCache(LeaveRequestView view) {
        if (view == null) return;
        try {
            readRepository.save(view);
            log.debug("Leave request cached: {}", view.getId());
        } catch (Exception e) {
            log.error("Error saving to cache: {}", view.getId(), e);
        }
    }

    public void invalidateCache(String leaveRequestId) {
        try {
            readRepository.deleteById(leaveRequestId);
            log.debug("Cache invalidated: {}", leaveRequestId);
        } catch (Exception e) {
            log.error("Error invalidating cache: {}", leaveRequestId, e);
        }
    }
}
