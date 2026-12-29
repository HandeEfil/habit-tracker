package com.handegunaydin.habit_tracker.enums;

public enum NotificationType {
    WELCOME("notification.welcome.message"),
    REGISTER_VERIFICATION("registration.verification.message"),
    REGISTER_ATTEMPT("registration.attempt.message"),
    FAILED_LOGIN("notification.security_alert.message");
    private final String messageKey;

    NotificationType(String messageKey) {
        this.messageKey = messageKey;
    }

    public String getMessageKey() {
        return messageKey;
    }
}
