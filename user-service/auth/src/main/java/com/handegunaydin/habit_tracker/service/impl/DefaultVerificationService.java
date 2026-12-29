package com.handegunaydin.habit_tracker.service.impl;

import com.handegunaydin.habit_tracker.dto.RegisterVerificationDomainEvent;
import com.handegunaydin.habit_tracker.entity.User;
import com.handegunaydin.habit_tracker.entity.VerificationToken;
import com.handegunaydin.habit_tracker.enums.OutboxEventType;
import com.handegunaydin.habit_tracker.enums.TokenType;
import com.handegunaydin.habit_tracker.repository.VerificationTokenRepository;
import com.handegunaydin.habit_tracker.service.OutboxService;
import com.handegunaydin.habit_tracker.service.TokenGenerator;
import com.handegunaydin.habit_tracker.service.VerificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DefaultVerificationService implements VerificationService {

    private final TokenGenerator tokenGenerator;
    private final VerificationTokenRepository verificationTokenRepository;
    private final OutboxService outboxService;

    @Value("${registration.validator.expiration.hours}")
    private Integer expirationHours;

    @Override
    public void createVerificationToken(User user) {
        String rawToken = tokenGenerator.generateRawToken();
        VerificationToken verificationToken = getVerificationToken(user, rawToken);
        outboxService.createOutboxEvent(OutboxEventType.REGISTER_VERIFICATION,
                new RegisterVerificationDomainEvent(user.getMail(),
                        TokenType.REGISTER.name(),
                        rawToken,
                        user.getName(),
                        verificationToken.getExpiresAt(),
                        UUID.randomUUID()));
    }
    @Override
    public Optional<VerificationToken> getVerificationToken(String rawToken) {
        String hashedToken = tokenGenerator.getTokenHash(rawToken);
        return verificationTokenRepository.findByTokenHash(hashedToken);
    }

    @Override
    public int revokeToken(String rawToken) {
        String hashedToken = tokenGenerator.getTokenHash(rawToken);
        return verificationTokenRepository.revokeRegisterToken(hashedToken, Instant.now());
    }

    @Override
    public void revokeExistingTokens(User user) {
        verificationTokenRepository.revokeByUser(user, Instant.now());
    }


    private VerificationToken getVerificationToken(User user, String rawToken) {
        VerificationToken verificationToken = new VerificationToken();
        verificationToken.setUser(user);
        verificationToken.setTokenType(TokenType.REGISTER);
        verificationToken.setTokenHash(tokenGenerator.getTokenHash(rawToken));
        verificationToken.setExpiresAt(expirationHours);
        verificationTokenRepository.save(verificationToken);
        return verificationToken;
    }
}
