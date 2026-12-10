package com.handegunaydin.habit_tracker.service.impl;

import com.handegunaydin.habit_tracker.dto.SecurityEvent;
import com.handegunaydin.habit_tracker.enums.OutboxEventType;
import com.handegunaydin.habit_tracker.service.OutboxEventHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class SecurityEventHandler implements OutboxEventHandler {

    private final KafkaTemplate<String, SecurityEvent> template;
    private final ObjectMapper objectMapper;
    @Value("${audit.log.event.topicId}")
    private String topic;

    @Override
    public OutboxEventType getEventType() {
        return OutboxEventType.SECURITY_AUDIT;
    }

    @Override
    public Class<?> getClassOfEvent() {
        return SecurityEvent.class;
    }

    @Override
    public void publishEvent(String payload) {

        template.send(topic, (SecurityEvent) objectMapper.readValue(payload, getClassOfEvent()))
                .whenComplete(((stringDomainEventSendResult, throwable) -> {
                    if (throwable != null) {
                        log.error("An error occured while sending UserRegisterEvent : {}", payload);
                    }
                }));

    }
}
