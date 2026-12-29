package com.handegunaydin.habit_tracker.repository;

import com.handegunaydin.habit_tracker.entity.User;
import com.handegunaydin.habit_tracker.entity.VerificationToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface VerificationTokenRepository extends JpaRepository<VerificationToken, UUID> {
    Optional<VerificationToken> findByTokenHash(String hashedToken);

    @Modifying
    @Query(value = "UPDATE VerificationToken vt set vt.revoked = true, vt.usedAt=:now where vt.user = :user and vt.revoked = false")
    void revokeByUser(@Param(value = "user") User user, @Param(value = "now") Instant now);

    @Modifying
    @Query(value = "UPDATE VerificationToken vt set vt.revoked = true, vt.usedAt=:now where vt.tokenHash = :tokenHash and vt.revoked = false and vt.usedAt is null and vt.tokenType='REGISTER' and vt.expiresAt > :now")
    int revokeRegisterToken(@Param(value = "tokenHash") String tokenHash, @Param(value = "now") Instant now);
}
