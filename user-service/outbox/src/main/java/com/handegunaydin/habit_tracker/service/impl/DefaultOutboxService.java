package com.handegunaydin.habit_tracker.service.impl;

import com.handegunaydin.habit_tracker.dto.*;
import com.handegunaydin.habit_tracker.entity.OutboxEvent;
import com.handegunaydin.habit_tracker.enums.OutboxEventType;
import com.handegunaydin.habit_tracker.enums.OutboxStatus;
import com.handegunaydin.habit_tracker.repository.OutboxEventRepository;
import com.handegunaydin.habit_tracker.service.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class DefaultOutboxService implements OutboxService {
    private final ObjectMapper objectMapper;
    private final OutboxEventRepository outboxEventRepository;

    @Override
    public void createOutboxEvent(ChannelDistributorDomainEvent event) {
        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setNotificationType(OutboxEventType.CHANNEL_DISTRIBUTOR);
        outboxEvent.setPayload(objectMapper.writeValueAsString(event));
        outboxEvent.setStatus(OutboxStatus.PENDING);
        outboxEventRepository.save(outboxEvent);
    }

    @Override
    public void createOutboxEvent(SecurityEvent securityEvent) {
        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setNotificationType(OutboxEventType.SECURITY_AUDIT);
        outboxEvent.setPayload(objectMapper.writeValueAsString(securityEvent));
        outboxEvent.setStatus(OutboxStatus.PENDING);
        outboxEventRepository.save(outboxEvent);
    }


    @Override
    public void createOutboxEvent(OutboxEventType outboxEventType, RegisterVerificationDomainEvent registerEvent) {
        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setNotificationType(outboxEventType);
        outboxEvent.setPayload(objectMapper.writeValueAsString(registerEvent));
        outboxEvent.setStatus(OutboxStatus.PENDING);
        outboxEventRepository.save(outboxEvent);
    }
}
