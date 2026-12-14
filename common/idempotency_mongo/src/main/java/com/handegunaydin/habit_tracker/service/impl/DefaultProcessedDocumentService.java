package com.handegunaydin.habit_tracker.service.impl;

import com.handegunaydin.habit_tracker.document.ProcessedDocument;
import com.handegunaydin.habit_tracker.repository.ProcessedDocumentRepository;
import com.handegunaydin.habit_tracker.service.ProcessedDocumentService;
import com.mongodb.DuplicateKeyException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DefaultProcessedDocumentService implements ProcessedDocumentService {

    private final ProcessedDocumentRepository processedDocumentRepository;

    @Override
    public int createProcessedDocument(String eventId, String consumerId) {
        try {
            ProcessedDocument processedDocument = new ProcessedDocument();
            processedDocument.setConsumerName(consumerId);
            processedDocument.setEventId(eventId);
            processedDocumentRepository.save(processedDocument);
            return 1;
        } catch (DuplicateKeyException e) {
            return 0;
        }
    }
}
