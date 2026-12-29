package com.handegunaydin.habit_tracker.dto;

import com.handegunaydin.habit_tracker.enums.NotificationType;

import java.time.Instant;
import java.util.UUID;

public record RegisterVerificationDomainEvent<T extends DomainEvent>(
        String mail,
        String tokenType,
        String rawToken,
        String userName,
        Instant expiredAt,
        UUID uuid
)  implements DomainEvent{

    @Override
    public NotificationType getEventNotificationType() {
        return NotificationType.REGISTER_VERIFICATION;
    }

    @Override
    public UUID getUUID() {
        return uuid;
    }
}
