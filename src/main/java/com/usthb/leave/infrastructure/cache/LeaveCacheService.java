package com.usthb.leave.infrastructure.cache;

import com.usthb.leave.query.model.LeaveBalanceView;
import com.usthb.leave.query.model.LeaveRequestView;
import com.usthb.leave.query.repository.LeaveRequestReadRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class LeaveCacheService {

    private final LeaveRequestReadRepository readRepository;

    // FIX: Added RedisTemplate for list and balance caching.
    // ListLeaveRequestsHandler and GetLeaveBalanceHandler previously hit
    // Postgres on every call with no cache — under 50 VUs that means
    // hundreds of identical queries per second.
    private final RedisTemplate<String, Object> cacheRedisTemplate;

    // TTL for list/balance caches — short enough to stay fresh, long enough
    // to absorb repeated reads within the same load-test window.
    private static final Duration LIST_TTL    = Duration.ofSeconds(30);
    private static final Duration BALANCE_TTL = Duration.ofSeconds(60);

    private static final String LIST_KEY_PREFIX    = "leave:list:";
    private static final String BALANCE_KEY_PREFIX = "leave:balance:";

    // ── Single record (existing) ──────────────────────────────────────────────

    public Optional<LeaveRequestView> findById(String id) {
        log.debug("Getting leave request from cache: {}", id);
        try {
            return readRepository.findById(id);
        } catch (Exception e) {
            log.warn("Cache read error for leave request {}: {}", id, e.getMessage());
            return Optional.empty();
        }
    }

    public void saveToCache(LeaveRequestView view) {
        if (view == null) return;
        try {
            readRepository.save(view);
            log.debug("Leave request cached: {}", view.getId());
        } catch (Exception e) {
            log.warn("Cache write error for leave request {}: {}", view.getId(), e.getMessage());
        }
    }

    public void invalidateCache(String leaveRequestId) {
        try {
            readRepository.deleteById(leaveRequestId);
            log.debug("Cache invalidated: {}", leaveRequestId);
        } catch (Exception e) {
            log.warn("Cache invalidation error for {}: {}", leaveRequestId, e.getMessage());
        }
    }

    // ── List cache ────────────────────────────────────────────────────────────

    /**
     * Build a deterministic cache key from the query parameters.
     * employeeId:status:leaveType:page:size
     */
    public String listKey(String employeeId, String status, String leaveType, int page, int size) {
        return LIST_KEY_PREFIX
                + nvl(employeeId) + ":"
                + nvl(status)     + ":"
                + nvl(leaveType)  + ":"
                + page            + ":"
                + size;
    }

    @SuppressWarnings("unchecked")
    public Optional<List<LeaveRequestView>> findList(String cacheKey) {
        try {
            Object value = cacheRedisTemplate.opsForValue().get(cacheKey);
            if (value instanceof List) {
                return Optional.of((List<LeaveRequestView>) value);
            }
        } catch (Exception e) {
            log.warn("Cache read error for list key {}: {}", cacheKey, e.getMessage());
        }
        return Optional.empty();
    }

    public void saveList(String cacheKey, List<LeaveRequestView> views) {
        try {
            cacheRedisTemplate.opsForValue().set(cacheKey, views, LIST_TTL);
        } catch (Exception e) {
            log.warn("Cache write error for list key {}: {}", cacheKey, e.getMessage());
        }
    }

    // ── Balance cache ─────────────────────────────────────────────────────────

    public String balanceKey(String employeeId) {
        return BALANCE_KEY_PREFIX + employeeId;
    }

    @SuppressWarnings("unchecked")
    public Optional<List<LeaveBalanceView>> findBalance(String employeeId) {
        try {
            Object value = cacheRedisTemplate.opsForValue().get(balanceKey(employeeId));
            if (value instanceof List) {
                return Optional.of((List<LeaveBalanceView>) value);
            }
        } catch (Exception e) {
            log.warn("Cache read error for balance {}: {}", employeeId, e.getMessage());
        }
        return Optional.empty();
    }

    public void saveBalance(String employeeId, List<LeaveBalanceView> views) {
        try {
            cacheRedisTemplate.opsForValue().set(balanceKey(employeeId), views, BALANCE_TTL);
        } catch (Exception e) {
            log.warn("Cache write error for balance {}: {}", employeeId, e.getMessage());
        }
    }

    /**
     * Called by command handlers (approve/reject/cancel/create) so stale
     * list and balance entries are evicted immediately.
     */
    public void invalidateEmployeeListCache(String employeeId) {
        try {
            // Delete all list keys that start with this employee's prefix
            var keys = cacheRedisTemplate.keys(LIST_KEY_PREFIX + employeeId + ":*");
            if (keys != null && !keys.isEmpty()) {
                cacheRedisTemplate.delete(keys);
            }
            cacheRedisTemplate.delete(balanceKey(employeeId));
            log.debug("Invalidated list+balance cache for employee {}", employeeId);
        } catch (Exception e) {
            log.warn("Cache invalidation error for employee {}: {}", employeeId, e.getMessage());
        }
    }

    private static String nvl(String s) {
        return s == null ? "null" : s;
    }
}