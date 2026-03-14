package com.usthb.leave.command.repository;

import com.usthb.leave.domain.model.LeaveRequest;
import com.usthb.leave.domain.model.LeaveRequestStatus;
import com.usthb.leave.domain.model.LeaveType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface LeaveRequestWriteRepository extends JpaRepository<LeaveRequest, String> {

    boolean existsByEmployeeIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            String employeeId,
            LeaveRequestStatus status,
            LocalDate endDate,
            LocalDate startDate
    );

    List<LeaveRequest> findByEmployeeIdAndStatus(String employeeId, LeaveRequestStatus status);

    @Query("""
            SELECT lr FROM LeaveRequest lr
            WHERE (:employeeId IS NULL OR lr.employeeId = :employeeId)
              AND (:status     IS NULL OR CAST(lr.status AS string) = :status)
              AND (:leaveType  IS NULL OR CAST(lr.leaveType AS string) = :leaveType)
              AND (:startDate  IS NULL OR lr.startDate >= :startDate)
              AND (:endDate    IS NULL OR lr.endDate <= :endDate)
            """)
    Page<LeaveRequest> findWithFilters(
            @Param("employeeId") String employeeId,
            @Param("status") String status,
            @Param("leaveType") String leaveType,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable
    );

    @Query("""
            SELECT COUNT(lr) FROM LeaveRequest lr
            WHERE (:employeeId IS NULL OR lr.employeeId = :employeeId)
              AND (:status     IS NULL OR CAST(lr.status AS string) = :status)
              AND (:leaveType  IS NULL OR CAST(lr.leaveType AS string) = :leaveType)
              AND (:startDate  IS NULL OR lr.startDate >= :startDate)
              AND (:endDate    IS NULL OR lr.endDate <= :endDate)
            """)
    long countWithFilters(
            @Param("employeeId") String employeeId,
            @Param("status") String status,
            @Param("leaveType") String leaveType,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
