package com.usthb.leave.query.repository;

import com.usthb.leave.domain.model.AttendanceSnapshot;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AttendanceSnapshotRepository extends CrudRepository<AttendanceSnapshot, String> {

    // Find all attendance records for a given employee
    // (used to detect overlap with leave request dates)
    List<AttendanceSnapshot> findByEmployeeId(String employeeId);
}
