package com.handegunaydin.habit_tracker.listener;

import com.handegunaydin.habit_tracker.dto.DomainEvent;
import com.handegunaydin.habit_tracker.dto.EmailMessage;
import com.handegunaydin.habit_tracker.dto.UserRegisterEvent;
import com.handegunaydin.habit_tracker.enums.NotificationType;
import com.handegunaydin.habit_tracker.service.EmailResolver;
import com.handegunaydin.habit_tracker.service.EmailSender;
import com.handegunaydin.habit_tracker.service.ProcessedEventService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class MailListenerTest {

    @Mock
    private EmailSender emailSender;

    @Mock
    private EmailResolver<DomainEvent> emailResolver;

    @Mock
    private ProcessedEventService processedEventService;

    @InjectMocks
    private MailListener mailListener;

    @Test
    void mailSender_whenEventAlreadyProcessed_shouldNotSendMail() {
        UserRegisterEvent event = new UserRegisterEvent("test", "test@test.com", NotificationType.WELCOME, UUID.randomUUID());
        when(processedEventService.saveProcessedEvent(any(), any())).thenReturn(0);
        mailListener.mailSender(event);
        verify(emailResolver, never()).resolve(any());
    }
    @Test
    void mailSender_ShouldPassParametersCorrectly() {
        UserRegisterEvent event = new UserRegisterEvent("test", "test@test.com", NotificationType.WELCOME, UUID.randomUUID());
        EmailMessage message = mock(EmailMessage.class);
        when(emailResolver.resolve(event)).thenReturn(message);
        when(processedEventService.saveProcessedEvent(any(), any())).thenReturn(1);
        mailListener.mailSender(event);
        verify(emailSender).send(message);

    }
}
