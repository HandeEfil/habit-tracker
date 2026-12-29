package com.handegunaydin.habit_tracker.service;

import com.handegunaydin.habit_tracker.dto.*;
import com.handegunaydin.habit_tracker.enums.OutboxEventType;

public interface OutboxService {
    void createOutboxEvent(ChannelDistributorDomainEvent event);

    void createOutboxEvent(SecurityEvent securityEvent);

    void createOutboxEvent(OutboxEventType outboxEventType, RegisterVerificationDomainEvent registerEvent);

}
