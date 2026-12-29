package com.handegunaydin.habit_tracker.entity;

import com.handegunaydin.habit_tracker.enums.TokenType;
import jakarta.persistence.*;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Table(name = "verification_token", indexes = {
        @Index(name = "idx_vt_user_id", columnList = "user_id"),
        @Index(name = "idx_vt_expires_at", columnList = "expires_at")
})
@Entity
public class VerificationToken extends Item {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    private TokenType tokenType;

    @Column(nullable = false, unique = true)
    private String tokenHash;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private Instant usedAt;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean revoked = false;

    public boolean isActive(Instant now) {
        return !revoked && usedAt == null && expiresAt.isAfter(now);
    }

    public void markUsed(Instant now) {
        Objects.requireNonNull(now, "Parameter cannot be null");
        if (!isActive(now)) {
            throw new IllegalStateException("Token is not active ");
        }
        this.usedAt = now;
    }

    public void revoke() {
        this.revoked = true;
    }

    public void setExpiresAt(Integer hours) {
        this.expiresAt = Instant.now().plus(Duration.ofHours(hours));
    }

    public void setTokenType(TokenType tokenType) {
        this.tokenType = tokenType;
    }

    public void setTokenHash(String tokenHash) {
        this.tokenHash = tokenHash;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public TokenType getTokenType() {
        return tokenType;
    }

    public User getUser() {
        return user;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public boolean isRevoked() {
        return revoked;
    }
}
