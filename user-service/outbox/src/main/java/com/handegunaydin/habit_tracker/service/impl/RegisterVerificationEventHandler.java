package com.handegunaydin.habit_tracker.service.impl;

import com.handegunaydin.habit_tracker.dto.DomainEvent;
import com.handegunaydin.habit_tracker.dto.RegisterVerificationDomainEvent;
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
public class RegisterVerificationEventHandler implements OutboxEventHandler {

    private final KafkaTemplate<String, DomainEvent> template;
    private final ObjectMapper objectMapper;

    @Value("${kafka.message.email.template}")
    private String topic;

    @Override
    public OutboxEventType getEventType() {
        return OutboxEventType.REGISTER_VERIFICATION;
    }

    @Override
    public Class<?> getClassOfEvent() {
        return RegisterVerificationDomainEvent.class;
    }

    @Override
    public void publishEvent(String payload) {

        template.send(topic, (RegisterVerificationDomainEvent) objectMapper.readValue(payload, getClassOfEvent()))
                .whenComplete(((stringDomainEventSendResult, throwable) -> {
                    if (throwable != null) {
                        log.error("An error occured while sending RegisterVerificationDomainEvent : {}", payload);
                    }
                }));

    }
}
