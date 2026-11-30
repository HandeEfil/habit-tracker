package com.handegunaydin.habit_tracker.dto;

import com.handegunaydin.habit_tracker.enums.SecurityEventType;

import java.util.Map;

public record SecurityEvent(
        String userId,
        SecurityEventType eventType,
        String ipAddress,
        String userAgent,
        Object source,
        Object target,
        Map<String, Object> metadata
) {
}
