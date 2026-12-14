package com.handegunaydin.habit_tracker.dto;

import com.handegunaydin.habit_tracker.enums.SecurityEventType;

import java.util.Map;
import java.util.UUID;

public record SecurityEvent(
        UUID eventId,
        String userId,
        SecurityEventType eventType,
        String ipAddress,
        String userAgent,
        Object source,
        Object target,
        Map<String, Object> metadata
) {
}
