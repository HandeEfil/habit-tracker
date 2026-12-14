package com.handegunaydin.habit_tracker.listener;

import com.handegunaydin.habit_tracker.EventLogMapper;
import com.handegunaydin.habit_tracker.dto.SecurityEvent;
import com.handegunaydin.habit_tracker.entity.EventLog;
import com.handegunaydin.habit_tracker.repository.SecurityEventRepository;
import com.handegunaydin.habit_tracker.service.ChangeDetector;
import com.handegunaydin.habit_tracker.service.ProcessedDocumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Component
@Slf4j
@RequiredArgsConstructor
public class SecurityEventListener {

    private final EventLogMapper eventLogMapper;
    private final SecurityEventRepository securityEventRepository;
    private final ChangeDetector changeDetector;
    private final ObjectMapper objectMapper;
    private final ProcessedDocumentService processedDocumentService;

    @Value("${audit.log.event.groupId}")
    private String consumerName;

    @KafkaListener(topics = "${audit.log.event.topicId}", groupId = "${audit.log.event.groupId}")
    @Transactional
    public void handle(SecurityEvent securityEvent) {
        if (0 == processedDocumentService.createProcessedDocument(securityEvent.eventId().toString(), consumerName)) {
            return;
        }
        try {
            EventLog entity = eventLogMapper.toEntity(securityEvent);

            // TODO: Consider replacing conditional event metadata handling with Strategy + Factory
            // when the number of event-specific metadata rules increases.
            if (securityEvent.source() != null && securityEvent.target() != null) {
                entity.setMetadata(objectMapper.writeValueAsString(changeDetector.changeDetector(securityEvent.source(), securityEvent.target())));
            } else if (securityEvent.metadata() != null) {
                entity.setMetadata(objectMapper.writeValueAsString(securityEvent.metadata()));
            }
            securityEventRepository.save(entity);

        } catch (
                Exception e) {
            log.error("An error occured while recording error : {}", securityEvent.toString());
        }

    }


}
