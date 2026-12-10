package com.handegunaydin.habit_tracker.registry;

import com.handegunaydin.habit_tracker.enums.OutboxEventType;
import com.handegunaydin.habit_tracker.service.impl.ChannelDistributorEventHandler;
import com.handegunaydin.habit_tracker.service.impl.SecurityEventHandler;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class OutboxHandlerRegistryTest {
    @Mock
    private ChannelDistributorEventHandler channelDistributorEventHandler;
    @Mock
    private SecurityEventHandler securityEventHandler;
    @Mock
    private SecurityEventHandler securityEventHandlerAdditional;

    @Test
    void getHandler_ShouldReturnMatchingHandler_WhenHandlersExistForEachType() {
        when(channelDistributorEventHandler.getEventType()).thenReturn(OutboxEventType.CHANNEL_DISTRIBUTOR);
        when(securityEventHandler.getEventType()).thenReturn(OutboxEventType.SECURITY_AUDIT);
        OutboxHandlerRegistry registry = new OutboxHandlerRegistry(List.of(channelDistributorEventHandler,securityEventHandler));
        Assertions.assertEquals(channelDistributorEventHandler, registry.getHandler(OutboxEventType.CHANNEL_DISTRIBUTOR));
        Assertions.assertEquals(securityEventHandler, registry.getHandler(OutboxEventType.SECURITY_AUDIT));

    }
    @Test
    void getHandler_ShouldThrowIllegalStateException_WhenNoHandlerRegisteredForType() {
        when(channelDistributorEventHandler.getEventType()).thenReturn(OutboxEventType.CHANNEL_DISTRIBUTOR);
        OutboxHandlerRegistry registry = new OutboxHandlerRegistry(List.of(channelDistributorEventHandler));
        Assertions.assertThrows(IllegalStateException.class, () ->registry.getHandler(OutboxEventType.SECURITY_AUDIT));


    }
    @Test
    void constructor_ShouldThrowIllegalStateException_WhenTwoHandlersShareSameType() {
        when(channelDistributorEventHandler.getEventType()).thenReturn(OutboxEventType.CHANNEL_DISTRIBUTOR);
        when(securityEventHandler.getEventType()).thenReturn(OutboxEventType.SECURITY_AUDIT);
        when(securityEventHandlerAdditional.getEventType()).thenReturn(OutboxEventType.SECURITY_AUDIT);

        Assertions.assertThrows(IllegalStateException.class,() ->
                new OutboxHandlerRegistry(List.of(channelDistributorEventHandler,securityEventHandler,securityEventHandlerAdditional)));


    }
    @Test
    void getHandler_ShouldThrowIllegalStateException_WhenHandlerListIsEmpty() {
        OutboxHandlerRegistry registry = new OutboxHandlerRegistry(List.of());
        Assertions.assertThrows(IllegalStateException.class,() -> registry.getHandler(OutboxEventType.SECURITY_AUDIT));

    }
}
