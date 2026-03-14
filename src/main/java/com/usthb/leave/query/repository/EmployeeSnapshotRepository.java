package com.usthb.leave.query.repository;

import com.usthb.leave.domain.model.EmployeeSnapshot;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EmployeeSnapshotRepository extends CrudRepository<EmployeeSnapshot, String> {
    // findById(employeeId) inherited — that is all we need
}
