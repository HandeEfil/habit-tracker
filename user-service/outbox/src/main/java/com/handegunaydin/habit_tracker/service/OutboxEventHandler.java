package com.handegunaydin.habit_tracker.service;

import com.handegunaydin.habit_tracker.enums.OutboxEventType;

public interface OutboxEventHandler {
    OutboxEventType getEventType();
    Class<?> getClassOfEvent();
    void publishEvent(String payload);
}
