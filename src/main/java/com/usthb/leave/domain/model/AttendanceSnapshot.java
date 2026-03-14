package com.usthb.leave.domain.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.index.Indexed;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Local read-only snapshot of relevant attendance data per employee,
 * maintained by consuming attendance.events from the Attendance Service.
 *
 * The leave service uses this to:
 *   1. Detect if an employee already has an attendance record on the requested leave dates
 *      (prevents approving leave for days the employee already clocked in).
 *   2. Track the last known clock-in date to help managers spot suspicious leave patterns.
 *
 * TTL = 48 hours — attendance records change frequently so we keep the window short
 * and rely on replaying events from Kafka if the cache is cold.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@RedisHash(value = "leave_attendance_snapshot", timeToLive = 172800) // 48 hours
public class AttendanceSnapshot implements Serializable {

    @Id
    private String id;              // attendanceId

    @Indexed
    private String employeeId;

    private LocalDate date;
    private String status;          // PRESENT, LATE, ABSENT, etc.
    private Integer workDurationMinutes;
    private Boolean isOvertime;
    private Integer overtimeDurationMinutes;
}
