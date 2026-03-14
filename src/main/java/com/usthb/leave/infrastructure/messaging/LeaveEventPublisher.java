package com.usthb.leave.infrastructure.messaging;

import com.usthb.leave.domain.event.LeaveEvent;
import com.usthb.leave.infrastructure.config.KafkaConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class LeaveEventPublisher {

    // KafkaTemplate<String, Object> — auto-configured from application.yml.
    // Key = employeeId so all events for the same employee go to the same partition,
    // preserving order (CREATED -> APPROVED -> CANCELLED, etc.).
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publish(LeaveEvent event) {
        kafkaTemplate.send(KafkaConfig.LEAVE_EVENTS_TOPIC, event.getEmployeeId(), event)
                .whenComplete((result, ex) -> {
                    if (ex == null) {
                        log.debug("LeaveEvent published: type={}, leaveRequestId={}, offset={}",
                                event.getEventType(),
                                event.getLeaveRequestId(),
                                result.getRecordMetadata().offset());
                    } else {
                        log.error("Failed to publish LeaveEvent: type={}, leaveRequestId={}",
                                event.getEventType(), event.getLeaveRequestId(), ex);
                    }
                });
    }
}