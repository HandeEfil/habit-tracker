package com.handegunaydin.habit_tracker.service.impl;

import com.handegunaydin.habit_tracker.dto.DomainEvent;
import com.handegunaydin.habit_tracker.dto.UserRegisterEvent;
import com.handegunaydin.habit_tracker.service.EmailContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
public class EmailContextFactoryTest {

    @Mock
    private RegisterMailContext registerMailContext;
    @Mock
    private RegisterAttemptContext registerAttemptContext;


    @Test
    void getEmailContexts_shouldReturnContextMatchingEventType() {
        doReturn(UserRegisterEvent.class).when(registerMailContext).getType();
        EmailContextFactory<DomainEvent> emailContextFactory = new EmailContextFactory<>(List.of(registerMailContext));
        EmailContext<DomainEvent> filteredContext = emailContextFactory.getEmailContexts(mock(UserRegisterEvent.class));
        assertEquals(registerMailContext, filteredContext);


    }

    @Test
    void getEmailContexts_shouldReturnNullWhenNoContextRegistered() {
        EmailContextFactory<DomainEvent> emailContextFactory = new EmailContextFactory<>(Collections.emptyList());
        EmailContext<DomainEvent> filteredContext = emailContextFactory.getEmailContexts(mock(UserRegisterEvent.class));
        assertNull(filteredContext);

    }

    @Test
    void constructor_shouldFailWhenTwoContextsHandleSameType() { //write later
        doReturn(UserRegisterEvent.class).when(registerMailContext).getType();
        doReturn(UserRegisterEvent.class).when(registerAttemptContext).getType();
        assertThrows( IllegalStateException.class, () ->
                new EmailContextFactory<>(List.of(registerMailContext,registerAttemptContext)));


    }

}
