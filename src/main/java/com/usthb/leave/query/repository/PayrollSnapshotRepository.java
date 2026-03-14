package com.usthb.leave.query.repository;

import com.usthb.leave.domain.model.PayrollSnapshot;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PayrollSnapshotRepository extends CrudRepository<PayrollSnapshot, String> {

    // Get all payroll records for an employee (sorted by date in the listener)
    List<PayrollSnapshot> findByEmployeeId(String employeeId);
}
