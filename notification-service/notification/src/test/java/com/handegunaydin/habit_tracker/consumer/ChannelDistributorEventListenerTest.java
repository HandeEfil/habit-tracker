package com.handegunaydin.habit_tracker.consumer;

import com.handegunaydin.habit_tracker.dto.ChannelDistributorDomainEvent;
import com.handegunaydin.habit_tracker.dto.DomainEvent;
import com.handegunaydin.habit_tracker.dto.UserFailedLoginAttemptEvent;
import com.handegunaydin.habit_tracker.dto.UserRegisterEvent;
import com.handegunaydin.habit_tracker.enums.NotificationChannelType;
import com.handegunaydin.habit_tracker.enums.NotificationType;
import com.handegunaydin.habit_tracker.repository.NotificationChannelRepository;
import com.handegunaydin.habit_tracker.service.ProcessedEventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ChannelDistributorEventListenerTest {
    @Mock
    private NotificationChannelRepository notificationChannelRepository;
    @Mock
    private KafkaTemplate<String, DomainEvent> template;
    @Mock
    private Environment environment;
    @Mock
    private ProcessedEventService processedEventService;

    @InjectMocks
    private ChannelDistributorEventListener channelDistributorEventListener;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(channelDistributorEventListener, "consumerName", "channel-distributor-group");
    }
    @Test
    void consumeChannelsToBeInform_ChannelsShouldBeSentToRepository() {
        when(processedEventService.saveProcessedEvent(any(), any())).thenReturn(1);
        ArgumentCaptor<List<NotificationChannelType>> captorChannels = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<NotificationType> captorNotification = ArgumentCaptor.forClass(NotificationType.class);
        UserRegisterEvent registerEvent = new UserRegisterEvent(null,null, NotificationType.WELCOME,null);
        ChannelDistributorDomainEvent event = new ChannelDistributorDomainEvent(List.of(NotificationChannelType.EMAIL, NotificationChannelType.INAPP), registerEvent, UUID.randomUUID());
        channelDistributorEventListener.consumeChannelsToBeInform(event);
        verify(notificationChannelRepository).findNotificationChannelByEventTypeAndAllowedChannel(captorNotification.capture(), captorChannels.capture());
        assertEquals(event.getEventNotificationType(), captorNotification.getValue());
        assertEquals(event.allowedChannels(), captorChannels.getValue());
    }

    @Test
    void consume_whenEventAlreadyProcessed_shouldDoNothing() {
        when(processedEventService.saveProcessedEvent(any(), any())).thenReturn(0);
        UserRegisterEvent registerEvent = new UserRegisterEvent(null, null, NotificationType.WELCOME, UUID.randomUUID());
        ChannelDistributorDomainEvent event = new ChannelDistributorDomainEvent(List.of(), registerEvent, UUID.randomUUID());
        channelDistributorEventListener.consumeChannelsToBeInform(event);
        verify(notificationChannelRepository, never()).findNotificationChannelByEventTypeAndAllowedChannel(any(), any());
    }

    @Test
    void consume_shouldSaveProcessedEventWithEventIdAndConsumerName() {
        ArgumentCaptor<String> captorEventId = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> captorConsumerName = ArgumentCaptor.forClass(String.class);
        UserRegisterEvent registerEvent = new UserRegisterEvent(null, null, NotificationType.WELCOME, UUID.randomUUID());
        UUID eventId = UUID.randomUUID();
        ChannelDistributorDomainEvent event = new ChannelDistributorDomainEvent(List.of(), registerEvent, eventId);
        channelDistributorEventListener.consumeChannelsToBeInform(event);
        verify(processedEventService).saveProcessedEvent(captorEventId.capture(), captorConsumerName.capture());
        assertEquals(eventId.toString(), captorEventId.getValue());
        assertEquals("channel-distributor-group", captorConsumerName.getValue());


    }

    @Test
    void consumeChannelsToBeInform_whenChannelIsEmpty_EventShouldNotTrigger() {
        when(processedEventService.saveProcessedEvent(any(), any())).thenReturn(1);
        UserRegisterEvent registerEvent = new UserRegisterEvent(null,null, NotificationType.WELCOME,null);
        ChannelDistributorDomainEvent event = new ChannelDistributorDomainEvent(List.of(),registerEvent, UUID.randomUUID());
        when(notificationChannelRepository.findNotificationChannelByEventTypeAndAllowedChannel(any(), any())).thenReturn(List.of());
        channelDistributorEventListener.consumeChannelsToBeInform(event);
        verify(template, never()).send(any(), any());

    }

    @Test
    void consumeChannelsToBeInform_whenChannelIsNotEmpty_EventShouldTrigger() {
        when(processedEventService.saveProcessedEvent(any(), any())).thenReturn(1);
        ChannelDistributorDomainEvent event = new ChannelDistributorDomainEvent(List.of(NotificationChannelType.EMAIL, NotificationChannelType.INAPP), new UserFailedLoginAttemptEvent("Test", "test@test.com", NotificationType.WELCOME, UUID.randomUUID()), UUID.randomUUID());
        ArgumentCaptor<UserFailedLoginAttemptEvent> captorDataInapp = ArgumentCaptor.forClass(UserFailedLoginAttemptEvent.class);
        ArgumentCaptor<UserFailedLoginAttemptEvent> captorDataEmail = ArgumentCaptor.forClass(UserFailedLoginAttemptEvent.class);
        when(notificationChannelRepository.findNotificationChannelByEventTypeAndAllowedChannel(any(), any())).thenReturn(List.of(NotificationChannelType.EMAIL, NotificationChannelType.INAPP));
        when(environment.getProperty("kafka.message.email.template")).thenReturn("notification-events-mail");
        when(environment.getProperty("kafka.message.inapp.template")).thenReturn("notification-events-inapp");
        channelDistributorEventListener.consumeChannelsToBeInform(event);
        verify(environment, times(1)).getProperty("kafka.message.email.template");
        verify(environment, times(1)).getProperty("kafka.message.inapp.template");
        verify(template, times(1)).send(eq("notification-events-mail"), captorDataEmail.capture());
        verify(template, times(1)).send(eq("notification-events-inapp"), captorDataInapp.capture());
        assertEquals(event.eventData(), captorDataEmail.getValue());
        assertEquals(event.eventData(), captorDataInapp.getValue());

    }

}
