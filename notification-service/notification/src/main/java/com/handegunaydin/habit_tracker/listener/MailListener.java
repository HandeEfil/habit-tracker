package com.handegunaydin.habit_tracker.listener;

import com.handegunaydin.habit_tracker.dto.DomainEvent;
import com.handegunaydin.habit_tracker.dto.EmailMessage;
import com.handegunaydin.habit_tracker.service.EmailResolver;
import com.handegunaydin.habit_tracker.service.EmailSender;
import com.handegunaydin.habit_tracker.service.ProcessedEventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class MailListener {

    private final EmailSender emailSender;
    private final EmailResolver<DomainEvent> emailResolver;
    private final ProcessedEventService processedEventService;
    @Value("${consumer.message.email.groupId}")
    private String consumerName;

    @KafkaListener(topics = "${kafka.message.email.template}", groupId = "${consumer.message.email.groupId}")
    @Transactional
    public void mailSender(DomainEvent event) {
        if (processedEventService.saveProcessedEvent(event.getUUID().toString(), consumerName) == 0) {
            return;
        }
        EmailMessage resolve = emailResolver.resolve(event);
        emailSender.send(resolve);
    }
}
