package com.handegunaydin.habit_tracker.job;

import com.handegunaydin.habit_tracker.entity.OutboxEvent;
import com.handegunaydin.habit_tracker.enums.OutboxEventType;
import com.handegunaydin.habit_tracker.enums.OutboxStatus;
import com.handegunaydin.habit_tracker.registry.OutboxHandlerRegistry;
import com.handegunaydin.habit_tracker.repository.OutboxEventRepository;
import com.handegunaydin.habit_tracker.service.OutboxEventHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OutboxEventPublishingJobTest {
    @Mock
    private OutboxEventRepository outboxEventRepository;
    @Mock
    private OutboxHandlerRegistry outboxHandlerRegistry;
    @InjectMocks
    private OutboxEventPublishingJob outboxEventPublishingJob;

    @BeforeEach
    public void setUp(){
        ReflectionTestUtils.setField(outboxEventPublishingJob, "batchSize",5000);
        ReflectionTestUtils.setField(outboxEventPublishingJob, "retryCount",3);
    }
    @Test
    void publish_ShouldMarkEventAsPublished_WhenHandlerSucceeds(){
        OutboxEvent outboxEvent =new OutboxEvent();
        OutboxEventHandler outboxEventHandler = mock(OutboxEventHandler.class);
        outboxEvent.setStatus(OutboxStatus.PENDING);
        outboxEvent.setNotificationType(OutboxEventType.CHANNEL_DISTRIBUTOR);
        when(outboxEventRepository.findEventsToBePublished(anyInt(),anyInt())).thenReturn(List.of(outboxEvent));
        when(outboxHandlerRegistry.getHandler(any())).thenReturn(outboxEventHandler);
        doNothing().when(outboxEventHandler).publishEvent(any());
        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        outboxEventPublishingJob.publish();
        verify(outboxEventRepository).save(captor.capture());
        assertEquals(OutboxStatus.PUBLISHED,captor.getValue().getStatus());

    }
    @Test
    void publish_ShouldCallHandlerWithPayload_WhenEventIsPending(){
        OutboxEvent outboxEvent =new OutboxEvent();
        OutboxEventHandler outboxEventHandler = mock(OutboxEventHandler.class);
        outboxEvent.setStatus(OutboxStatus.PENDING);
        outboxEvent.setNotificationType(OutboxEventType.CHANNEL_DISTRIBUTOR);
        outboxEvent.setPayload("payload");
        when(outboxEventRepository.findEventsToBePublished(anyInt(),anyInt())).thenReturn(List.of(outboxEvent));
        when(outboxHandlerRegistry.getHandler(any())).thenReturn(outboxEventHandler);
        doNothing().when(outboxEventHandler).publishEvent(any());
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        outboxEventPublishingJob.publish();
        verify(outboxEventHandler).publishEvent(captor.capture());
        assertEquals("payload", captor.getValue());

    }
    @Test
    void publish_ShouldSaveEachEvent_WhenMultipleEventsProcessed(){
        OutboxEvent outboxEvent =mock(OutboxEvent.class);
        outboxEvent.setNotificationType(OutboxEventType.CHANNEL_DISTRIBUTOR);
        OutboxEvent outboxEvent1 =mock(OutboxEvent.class);
        outboxEvent.setNotificationType(OutboxEventType.CHANNEL_DISTRIBUTOR);
        OutboxEventHandler outboxEventHandler = mock(OutboxEventHandler.class);
        when(outboxEventRepository.findEventsToBePublished(anyInt(),anyInt())).thenReturn(List.of(outboxEvent,outboxEvent1));
        when(outboxHandlerRegistry.getHandler(any())).thenReturn(outboxEventHandler);
        doNothing().when(outboxEventHandler).publishEvent(any());
        outboxEventPublishingJob.publish();
        verify(outboxEventRepository,times(2)).save(any());

    }
    @Test
    void publish_ShouldResolveHandlerByNotificationType_WhenEventsHaveDifferentTypes(){
        OutboxEvent channelEvent = new OutboxEvent();
        channelEvent.setNotificationType(OutboxEventType.CHANNEL_DISTRIBUTOR);
        channelEvent.setPayload("channel");
        OutboxEvent securityEvent = new OutboxEvent();
        securityEvent.setPayload("security");
        securityEvent.setNotificationType(OutboxEventType.SECURITY_AUDIT);
        OutboxEventHandler channelHandler = mock(OutboxEventHandler.class);
        OutboxEventHandler securityHandler = mock(OutboxEventHandler.class);
        when(outboxHandlerRegistry.getHandler(channelEvent.getNotificationType())).thenReturn(channelHandler);
        when(outboxHandlerRegistry.getHandler(securityEvent.getNotificationType())).thenReturn(securityHandler);

        when(outboxEventRepository.findEventsToBePublished(anyInt(),anyInt())).thenReturn(List.of(channelEvent,securityEvent));
        outboxEventPublishingJob.publish();
        verify(channelHandler,times(1)).publishEvent(channelEvent.getPayload());
        verify(securityHandler,times(1)).publishEvent(securityEvent.getPayload());

    }
    @Test
    void publish_ShouldRequestConfiguredBatchSize_WhenFetchingEvents(){
        outboxEventPublishingJob.publish();
        verify(outboxEventRepository, times(1)).findEventsToBePublished(5000,3);
    }
    @Test
    void publish_ShouldDoNothing_WhenNoEventsFound(){
        when(outboxEventRepository.findEventsToBePublished(anyInt(),anyInt())).thenReturn(List.of());
        outboxEventPublishingJob.publish();
        verify(outboxHandlerRegistry,never()).getHandler(any());
    }
    @Test
    void publish_ShouldNotMarkAsPublished_WhenHandlerThrows(){
        OutboxEvent outboxEvent =new OutboxEvent();
        outboxEvent.setNotificationType(OutboxEventType.CHANNEL_DISTRIBUTOR);
        outboxEvent.setStatus(OutboxStatus.PENDING);
        when(outboxEventRepository.findEventsToBePublished(anyInt(),anyInt())).thenReturn(List.of(outboxEvent));
        when(outboxHandlerRegistry.getHandler(any())).thenReturn(null);
        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        outboxEventPublishingJob.publish();
        verify(outboxEventRepository).save(captor.capture());
        assertEquals(OutboxStatus.PENDING, captor.getValue().getStatus());
        assertEquals(1, captor.getValue().getRetryCount());
    }

}
