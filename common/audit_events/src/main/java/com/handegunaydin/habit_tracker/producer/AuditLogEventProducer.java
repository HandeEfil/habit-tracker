package com.handegunaydin.habit_tracker.producer;

import com.handegunaydin.habit_tracker.dto.SecurityEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuditLogEventProducer {

    private final KafkaTemplate<String, SecurityEvent> template;
    @Value("${audit.log.event.topicId}")
    private String topic;


    public void auditLogEvent(SecurityEvent event) {
        template.send(topic, event)
                .whenComplete(((stringDomainEventSendResult, throwable) -> {
                    if (throwable != null) {
                        log.error("An error occured while sending UserRegisterEvent : {}", event.toString());
                    }
                }));
    }
}
