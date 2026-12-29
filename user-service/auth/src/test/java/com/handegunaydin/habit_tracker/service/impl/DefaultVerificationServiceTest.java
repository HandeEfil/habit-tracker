package com.handegunaydin.habit_tracker.service.impl;

import com.handegunaydin.habit_tracker.dto.RegisterVerificationDomainEvent;
import com.handegunaydin.habit_tracker.entity.User;
import com.handegunaydin.habit_tracker.enums.OutboxEventType;
import com.handegunaydin.habit_tracker.repository.VerificationTokenRepository;
import com.handegunaydin.habit_tracker.service.OutboxService;
import com.handegunaydin.habit_tracker.service.TokenGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DefaultVerificationServiceTest {
    @Mock
    private TokenGenerator tokenGenerator;
    @Mock
    private VerificationTokenRepository verificationTokenRepository;
    @Mock
    private OutboxService outboxService;
    @InjectMocks
    private DefaultVerificationService verificationService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(verificationService, "expirationHours", 1);
    }

    @Test
    void createVerificationToken_shouldPassRawToken() {
        User user = mock(User.class);
        ArgumentCaptor<RegisterVerificationDomainEvent> registerVerificationDomainEventArgumentCaptor = ArgumentCaptor.forClass(RegisterVerificationDomainEvent.class);
        ArgumentCaptor<OutboxEventType> eventTypeArgumentCaptor = ArgumentCaptor.forClass(OutboxEventType.class);
        when(tokenGenerator.generateRawToken()).thenReturn("raw-token");

        verificationService.createVerificationToken(user);

        verify(outboxService).createOutboxEvent(eventTypeArgumentCaptor.capture(), registerVerificationDomainEventArgumentCaptor.capture());
        assertEquals(OutboxEventType.REGISTER_VERIFICATION, eventTypeArgumentCaptor.getValue());
        assertEquals("raw-token", registerVerificationDomainEventArgumentCaptor.getValue().rawToken());

    }

    @Test
    void getVerificationToken_shouldPassTokenCorrectly() {
        when(tokenGenerator.getTokenHash("raw-token")).thenReturn("hash-token");
        ArgumentCaptor<String> tokenCaptor = ArgumentCaptor.forClass(String.class);
        verificationService.getVerificationToken("raw-token");

        verify(verificationTokenRepository).findByTokenHash(tokenCaptor.capture());
        assertEquals("hash-token", tokenCaptor.getValue());
    }

    @Test
    void revokeToken_shouldPassTokenCorrectly() {
        when(tokenGenerator.getTokenHash("raw-token")).thenReturn("hash-token");
        ArgumentCaptor<String> tokenCaptor = ArgumentCaptor.forClass(String.class);
        verificationService.revokeToken("raw-token");

        verify(verificationTokenRepository).revokeRegisterToken(tokenCaptor.capture(), any());
        assertEquals("hash-token", tokenCaptor.getValue());
    }
}
