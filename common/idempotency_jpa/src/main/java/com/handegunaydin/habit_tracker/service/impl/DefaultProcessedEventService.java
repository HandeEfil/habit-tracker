package com.handegunaydin.habit_tracker.service.impl;

import com.handegunaydin.habit_tracker.repository.ProcessedEventRepository;
import com.handegunaydin.habit_tracker.service.ProcessedEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DefaultProcessedEventService implements ProcessedEventService {
    private final ProcessedEventRepository processedEventRepository;

    @Override
    public int saveProcessedEvent(String eventId, String consumerName) {
        return processedEventRepository.saveProcessedEvent(eventId,consumerName);
    }
}
