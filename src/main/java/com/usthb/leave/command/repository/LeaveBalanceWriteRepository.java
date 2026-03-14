package com.usthb.leave.command.repository;

import com.usthb.leave.domain.model.LeaveBalance;
import com.usthb.leave.domain.model.LeaveType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LeaveBalanceWriteRepository extends JpaRepository<LeaveBalance, String> {

    Optional<LeaveBalance> findByEmployeeIdAndLeaveTypeAndYear(
            String employeeId, LeaveType leaveType, Integer year);

    List<LeaveBalance> findByEmployeeIdAndYear(String employeeId, Integer year);
}
