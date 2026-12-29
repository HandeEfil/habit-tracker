package com.handegunaydin.habit_tracker.repository;

import com.handegunaydin.habit_tracker.entity.ProcessedEvent;
import com.handegunaydin.habit_tracker.entity.ProcessedEventId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, ProcessedEventId> {
    @Modifying
    @Query(value = """
            INSERT INTO processed_event (event_id,consumer_name,processed_at) 
            VALUES (:eventId,:consumerName,now()) ON CONFLICT (event_id, consumer_name) DO NOTHING
            """, nativeQuery = true)
    int saveProcessedEvent(@Param(value = "eventId") String eventId, @Param(value = "consumerName") String consumerName);
}
