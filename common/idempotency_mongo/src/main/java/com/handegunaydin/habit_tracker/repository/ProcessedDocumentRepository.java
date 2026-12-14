package com.handegunaydin.habit_tracker.repository;

import com.handegunaydin.habit_tracker.document.ProcessedDocument;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ProcessedDocumentRepository extends MongoRepository<ProcessedDocument, UUID> {
}
