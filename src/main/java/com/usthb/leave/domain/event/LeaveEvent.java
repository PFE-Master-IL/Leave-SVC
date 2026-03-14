package com.usthb.leave.domain.event;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * Base class for all leave domain events published to Kafka.
 * The eventType field is used by the Kafka listener to route
 * to the correct projection handler — no Java type headers needed.
 */
@Data
public abstract class LeaveEvent {

    private String leaveRequestId;
    private String employeeId;
    private final LocalDateTime occurredAt = LocalDateTime.now();

    /**
     * Must return a unique string constant, e.g. "LEAVE_REQUEST_CREATED".
     * Used by KafkaLeaveListener to switch on.
     */
    public abstract String getEventType();
}
