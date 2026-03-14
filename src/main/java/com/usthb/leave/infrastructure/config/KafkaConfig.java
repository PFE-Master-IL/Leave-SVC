package com.usthb.leave.infrastructure.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    // ── Topics this service PRODUCES ──────────────────────────────────────────
    // Consumed by: Attendance Service (mark days as LEAVE), Payroll Service (unpaid deductions)
    public static final String LEAVE_EVENTS_TOPIC = "leave.events";

    // ── Topics this service CONSUMES ──────────────────────────────────────────
    // Produced by: Employee Service
    public static final String EMPLOYEE_EVENTS_TOPIC = "employee.events";

    // Produced by: Attendance Service
    // Used to detect if an employee has attendance records that overlap with a leave request
    public static final String ATTENDANCE_EVENTS_TOPIC = "attendance.events";

    // Produced by: Payroll Service
    // Used to verify that approved UNPAID_LEAVE is reflected in payroll deductions
    public static final String PAYROLL_EVENTS_TOPIC = "payroll.events";

    // ── Topic declarations (auto-created by Kafka, but explicit = better control) ──
    @Bean
    public NewTopic leaveEventsTopic() {
        return TopicBuilder.name(LEAVE_EVENTS_TOPIC)
                .partitions(3)
                .replicas(1)
                .config("retention.ms", "604800000") // 7 days
                .build();
    }
}