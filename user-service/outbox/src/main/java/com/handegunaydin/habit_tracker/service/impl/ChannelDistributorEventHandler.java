package com.handegunaydin.habit_tracker.service.impl;

import com.handegunaydin.habit_tracker.dto.ChannelDistributorDomainEvent;
import com.handegunaydin.habit_tracker.dto.DomainEvent;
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
public class ChannelDistributorEventHandler implements OutboxEventHandler {

    private final KafkaTemplate<String, DomainEvent> template;
    private final ObjectMapper objectMapper;

    @Value("${channel.distributor.event.topicId}")
    private String topic;

    @Override
    public OutboxEventType getEventType() {
        return OutboxEventType.CHANNEL_DISTRIBUTOR;
    }

    @Override
    public Class<?> getClassOfEvent() {
        return ChannelDistributorDomainEvent.class;
    }

    @Override
    public void publishEvent(String payload ) {
        template.send(topic, (ChannelDistributorDomainEvent) objectMapper.readValue(payload,  getClassOfEvent()))
                .whenComplete(((stringDomainEventSendResult, throwable) -> {
                    if (throwable != null) {
                        log.error("An error occured while sending UserRegisterEvent : {}",payload);
                    }
                }));

    }
}
