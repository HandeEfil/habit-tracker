package com.handegunaydin.habit_tracker.service.impl;

import com.handegunaydin.habit_tracker.dto.ChannelDistributorDomainEvent;
import com.handegunaydin.habit_tracker.dto.SecurityEvent;
import com.handegunaydin.habit_tracker.entity.OutboxEvent;
import com.handegunaydin.habit_tracker.enums.OutboxEventType;
import com.handegunaydin.habit_tracker.enums.OutboxStatus;
import com.handegunaydin.habit_tracker.repository.OutboxEventRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DefaultOutboxServiceTest {
    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private OutboxEventRepository outboxEventRepository;

    @InjectMocks
    private DefaultOutboxService defaultOutboxService;

    @Test
    void createOutboxEvent_ShouldSaveEventWithChannelDistributorType_WhenDomainEventIsGiven() {
        ChannelDistributorDomainEvent event = mock(ChannelDistributorDomainEvent.class);
        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        when(objectMapper.writeValueAsString(any())).thenReturn("json_event");
        defaultOutboxService.createOutboxEvent(event);
        verify(outboxEventRepository).save(captor.capture());
        Assertions.assertEquals(OutboxEventType.CHANNEL_DISTRIBUTOR, captor.getValue().getNotificationType());
        Assertions.assertEquals(OutboxStatus.PENDING, captor.getValue().getStatus());
        Assertions.assertEquals("json_event", captor.getValue().getPayload());

    }

    @Test
    void createOutboxEvent_ShouldSaveEventWithSecurityAuditType_WhenSecurityEventIsGiven() {
        SecurityEvent event = mock(SecurityEvent.class);
        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        when(objectMapper.writeValueAsString(any())).thenReturn("json_event");
        defaultOutboxService.createOutboxEvent(event);
        verify(outboxEventRepository).save(captor.capture());
        Assertions.assertEquals(OutboxEventType.SECURITY_AUDIT, captor.getValue().getNotificationType());
        Assertions.assertEquals(OutboxStatus.PENDING, captor.getValue().getStatus());
        Assertions.assertEquals("json_event", captor.getValue().getPayload());

    }

    @Test
    void createOutboxEvent_ShouldPropagateException_WhenSerializationFails() {
        SecurityEvent event = mock(SecurityEvent.class);
        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        when(objectMapper.writeValueAsString(any())).thenThrow(IllegalStateException.class);
        assertThrows(IllegalStateException.class, () -> defaultOutboxService.createOutboxEvent(event));
        verify(outboxEventRepository, never()).save(any());

    }
}