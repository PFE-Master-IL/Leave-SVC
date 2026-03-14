package com.usthb.leave.domain.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;

import java.io.Serializable;

/**
 * Local read-only copy of employee data, kept in sync via employee.events Kafka topic.
 * Used to validate that an employee is ACTIVE before accepting a leave request.
 * Identical structure to the attendance service's EmployeeSnapshot.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@RedisHash(value = "leave_employee_snapshot", timeToLive = 86400)
public class EmployeeSnapshot implements Serializable {

    @Id
    private String id;           // same value as employeeId
    private String firstName;
    private String lastName;
    private String email;
    private String employeeNumber;
    private String department;
    private String status;       // "ACTIVE", "TERMINATED", "ON_LEAVE", etc.
}
