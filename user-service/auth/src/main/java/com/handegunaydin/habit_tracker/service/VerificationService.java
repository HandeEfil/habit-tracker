package com.handegunaydin.habit_tracker.service;

import com.handegunaydin.habit_tracker.entity.User;
import com.handegunaydin.habit_tracker.entity.VerificationToken;

import java.util.Optional;

public interface VerificationService {
    void createVerificationToken(User user);

    Optional<VerificationToken> getVerificationToken(String rawToken);

    void revokeExistingTokens(User user);

    int revokeToken(String s);
}
