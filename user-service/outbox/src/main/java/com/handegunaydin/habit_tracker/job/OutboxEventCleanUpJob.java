package com.handegunaydin.habit_tracker.job;

import com.handegunaydin.habit_tracker.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.TemporalAmount;
import java.time.temporal.TemporalUnit;

@Component
@RequiredArgsConstructor
public class OutboxEventCleanUpJob {
    private final OutboxEventRepository outboxEventRepository;
    @Value("${outbox.cleanup.duration}")

    @Scheduled(cron = "0 0 3 * * *")
    @SchedulerLock(name = "outboxCleanup",lockAtMostFor = "10m", lockAtLeastFor = "1m")
    @Transactional
    public void cleanUp(){
        outboxEventRepository.deleteOlderThan(Instant.now().minus(Duration.ofDays(14)));
    }
}
