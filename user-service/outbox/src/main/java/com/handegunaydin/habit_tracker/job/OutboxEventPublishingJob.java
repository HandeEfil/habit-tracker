package com.handegunaydin.habit_tracker.job;

import com.handegunaydin.habit_tracker.entity.OutboxEvent;
import com.handegunaydin.habit_tracker.enums.OutboxStatus;
import com.handegunaydin.habit_tracker.registry.OutboxHandlerRegistry;
import com.handegunaydin.habit_tracker.repository.OutboxEventRepository;
import com.handegunaydin.habit_tracker.service.OutboxEventHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxEventPublishingJob {
    private final OutboxEventRepository outboxEventRepository;
    private final OutboxHandlerRegistry outboxHandlerRegistry;

    @Value("${outbox.job.batch}")
    private Integer batchSize;

    @Value("${outbox.max.retry}")
    private Integer retryCount;

    @Scheduled(fixedDelayString = "${outbox.job.delay-ms:5000}")
    @Transactional
    public void publish() {
        List<OutboxEvent> eventsToBePublished = outboxEventRepository.findEventsToBePublished(batchSize, retryCount);
        eventsToBePublished.forEach( event -> {
            try {
                OutboxEventHandler handler = outboxHandlerRegistry.getHandler(event.getNotificationType());
                handler.publishEvent(event.getPayload());
                event.setStatus(OutboxStatus.PUBLISHED);
            } catch (Exception ex) {
                event.setRetryCount(event.getRetryCount() + 1);
                log.error("OutboxEventPublishingJob had an error for outbox event {} : {}",event.getId(), ex);
            }finally {
                outboxEventRepository.save(event);
            }

        });

    }
}
