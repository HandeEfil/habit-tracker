package com.handegunaydin.habit_tracker.service.impl;

import com.handegunaydin.habit_tracker.document.ProcessedDocument;
import com.handegunaydin.habit_tracker.repository.ProcessedDocumentRepository;
import com.mongodb.DuplicateKeyException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class DefaultProcessedDocumentServiceTest {

    @Mock
    private ProcessedDocumentRepository processedDocumentRepository;

    @InjectMocks
    private DefaultProcessedDocumentService processedDocumentService;

    @Test
    void createProcessedDocument_shouldReturnOne_whenSaveSucceeds() {
        ArgumentCaptor<ProcessedDocument> documentArgumentCaptor = ArgumentCaptor.forClass(ProcessedDocument.class);
        assertEquals(1, processedDocumentService.createProcessedDocument("event","consumer"));
    }

    @Test
    void createProcessedDocument_shouldSaveWithEventIdAndConsumerName() {
        ArgumentCaptor<ProcessedDocument> documentArgumentCaptor = ArgumentCaptor.forClass(ProcessedDocument.class);
        processedDocumentService.createProcessedDocument("event","consumer");
        verify(processedDocumentRepository).save(documentArgumentCaptor.capture());
        assertEquals("event", documentArgumentCaptor.getValue().getEventId());
        assertEquals("consumer", documentArgumentCaptor.getValue().getConsumerName());
    }

    @Test
    void createProcessedDocument_shouldReturnZero_whenDuplicateKey() {
        when(processedDocumentRepository.save(any())).thenThrow(DuplicateKeyException.class);
        assertEquals(0, processedDocumentService.createProcessedDocument("event","consumer"));
    }

    @Test
    void createProcessedDocument_shouldPropagate_whenOtherExceptionOccurs(){
        when(processedDocumentRepository.save(any())).thenThrow(NullPointerException.class);
        assertThrows(NullPointerException.class, () ->processedDocumentService.createProcessedDocument("event","consumer"));

    }


}
