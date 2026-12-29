package com.handegunaydin.habit_tracker.dto;

import com.handegunaydin.habit_tracker.enums.NotificationType;

import java.util.UUID;

public record UserRegisterEvent(
        String name,
        String mail,
        UUID event_id
) implements DomainEvent {

    @Override
    public NotificationType getEventNotificationType() {
        return NotificationType.WELCOME;
    }

    @Override
    public UUID getUUID() {
        return event_id;
    }
}
