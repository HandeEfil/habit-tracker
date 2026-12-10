package com.handegunaydin.habit_tracker.service;

import com.handegunaydin.habit_tracker.dto.DomainEvent;
import com.handegunaydin.habit_tracker.dto.SecurityEvent;

public interface OutboxService {
    void createOutboxEvent(DomainEvent event);

    void createOutboxEvent(SecurityEvent securityEvent);
}
