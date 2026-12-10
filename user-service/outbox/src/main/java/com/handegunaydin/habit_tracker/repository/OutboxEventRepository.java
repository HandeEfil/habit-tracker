package com.handegunaydin.habit_tracker.repository;

import com.handegunaydin.habit_tracker.entity.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    @Query(value = """
            select * from outbox_events 
            where status='PENDING' and retry_count<:retryCount order by id limit :batchSize
            for update skip locked""", nativeQuery = true)
    List<OutboxEvent> findEventsToBePublished(@Param("batchSize") int batchSize, @Param("retryCount") int retryCount);

    @Modifying
    @Transactional
    @Query(value = """
            delete from outbox_events where id in (select id from outbox_events where status='PUBLISHED' and published_date <:cutOff order by id limit 1000)""", nativeQuery = true)
    Integer deleteOlderThan(@Param("cutOff" )Instant cutOff);

}
