package com.handegunaydin.habit_tracker.registry;

import com.handegunaydin.habit_tracker.enums.OutboxEventType;
import com.handegunaydin.habit_tracker.service.OutboxEventHandler;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class OutboxHandlerRegistry {
    private final Map<OutboxEventType, OutboxEventHandler> handlers;

    public OutboxHandlerRegistry(List<OutboxEventHandler> handlers) {
        this.handlers = handlers.stream().collect(Collectors.toMap(OutboxEventHandler::getEventType, Function.identity()));
    }

    public OutboxEventHandler getHandler(OutboxEventType outboxEventType){


        OutboxEventHandler outboxEventHandler = handlers.get(outboxEventType);
        if(outboxEventHandler == null){

            throw new IllegalStateException(
                    "No handler registered for event type: " + outboxEventType.name()
            );
        }
        return outboxEventHandler;
    }
}
