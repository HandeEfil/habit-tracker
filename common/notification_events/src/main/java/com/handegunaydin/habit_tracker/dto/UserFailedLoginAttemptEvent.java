package com.handegunaydin.habit_tracker.dto;

import com.handegunaydin.habit_tracker.enums.NotificationType;

import java.util.UUID;

public record UserFailedLoginAttemptEvent(
        String name,
        String mail,
        UUID uuid
) implements DomainEvent {


    @Override
    public NotificationType getEventNotificationType() {
        return NotificationType.FAILED_LOGIN;
    }

    @Override
    public UUID getUUID() {
        return uuid;
    }
}
