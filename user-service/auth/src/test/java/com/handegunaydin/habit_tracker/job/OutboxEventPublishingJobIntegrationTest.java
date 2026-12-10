package com.handegunaydin.habit_tracker.job;

import com.handegunaydin.habit_tracker.dto.ChannelDistributorDomainEvent;
import com.handegunaydin.habit_tracker.dto.UserFailedLoginAttemptEvent;
import com.handegunaydin.habit_tracker.entity.OutboxEvent;
import com.handegunaydin.habit_tracker.enums.NotificationChannelType;
import com.handegunaydin.habit_tracker.enums.NotificationType;
import com.handegunaydin.habit_tracker.enums.OutboxEventType;
import com.handegunaydin.habit_tracker.enums.OutboxStatus;
import com.handegunaydin.habit_tracker.registry.OutboxHandlerRegistry;
import com.handegunaydin.habit_tracker.repository.OutboxEventRepository;
import com.handegunaydin.habit_tracker.service.impl.ChannelDistributorEventHandler;
import com.handegunaydin.habit_tracker.service.impl.SecurityEventHandler;
import com.redis.testcontainers.RedisContainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;


@Testcontainers
@AutoConfigureMockMvc
@ActiveProfiles("test")
@SpringBootTest

public class OutboxEventPublishingJobIntegrationTest {
    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static RedisContainer redis = new RedisContainer(DockerImageName.parse("redis:7-alpine"));


    @Container
    static KafkaContainer kafka =
            new KafkaContainer(
                    DockerImageName.parse("apache/kafka:3.8.0")
            );

    @Autowired
    private OutboxEventPublishingJob outboxEventPublishingJob;
    @Autowired
    private OutboxEventRepository outboxEventRepository;
    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    public void setUp(){
        outboxEventRepository.deleteAll();
    }
    @Test
    void publishesPendingEvent_marksItAsPublished() {
        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setStatus(OutboxStatus.PENDING);
        outboxEvent.setNotificationType(OutboxEventType.CHANNEL_DISTRIBUTOR);
        outboxEvent.setPublishedDate(Instant.now());
        outboxEvent.setPayload(objectMapper.writeValueAsString(new ChannelDistributorDomainEvent<>(List.of(NotificationChannelType.INAPP,NotificationChannelType.EMAIL),new UserFailedLoginAttemptEvent("test","test@test.com", NotificationType.FAILED_LOGIN, UUID.randomUUID()), UUID.randomUUID())));
        outboxEventRepository.save(outboxEvent);
        outboxEventPublishingJob.publish();
        assertEquals(OutboxStatus.PUBLISHED,outboxEventRepository.findAll().get(0).getStatus());
    }

    @Test
    void handlerThrows_incrementsRetryCount_andKeepsStatusPending() {
        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setStatus(OutboxStatus.PENDING);
        outboxEvent.setNotificationType(OutboxEventType.CHANNEL_DISTRIBUTOR);
        outboxEvent.setPublishedDate(Instant.now());
        outboxEventRepository.save(outboxEvent);
        outboxEventPublishingJob.publish();
        assertEquals(1,outboxEventRepository.findAll().get(0).getRetryCount());

    }
    @Test
    void eventAtMaxRetry_isNotPickedUp() {
        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setStatus(OutboxStatus.PENDING);
        outboxEvent.setNotificationType(OutboxEventType.CHANNEL_DISTRIBUTOR);
        outboxEvent.setPublishedDate(Instant.now());
        outboxEventRepository.save(outboxEvent);
        outboxEventPublishingJob.publish();
        outboxEventPublishingJob.publish();
        outboxEventPublishingJob.publish();
        assertEquals(3,outboxEventRepository.findAll().get(0).getRetryCount());
        assertEquals(0,outboxEventRepository.findEventsToBePublished(3,3).size());

    }
    @Test
    void handlerThrows_doesNotStopOtherEventsInBatch() {
        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setStatus(OutboxStatus.PENDING);
        outboxEvent.setNotificationType(OutboxEventType.CHANNEL_DISTRIBUTOR);
        outboxEvent.setPublishedDate(Instant.now());
        outboxEventRepository.save(outboxEvent);
        OutboxEvent outboxEvent1 = new OutboxEvent();
        outboxEvent1.setStatus(OutboxStatus.PENDING);
        outboxEvent1.setNotificationType(OutboxEventType.CHANNEL_DISTRIBUTOR);
        outboxEvent1.setPublishedDate(Instant.now());
        outboxEvent1.setPayload(objectMapper.writeValueAsString(new ChannelDistributorDomainEvent<>(List.of(NotificationChannelType.INAPP,NotificationChannelType.EMAIL),new UserFailedLoginAttemptEvent("test","test@test.com", NotificationType.FAILED_LOGIN, UUID.randomUUID()), UUID.randomUUID())));
        outboxEventRepository.save(outboxEvent1);
        outboxEventPublishingJob.publish();
        outboxEventPublishingJob.publish();
        outboxEventPublishingJob.publish();
        assertEquals(1,outboxEventRepository.findAll().stream().filter( e -> OutboxStatus.PENDING.equals(e.getStatus())).count());

    }
    @Test
    void failedEventSucceedsOnNextRun_becomesPublished() {
        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setStatus(OutboxStatus.PENDING);
        outboxEvent.setNotificationType(OutboxEventType.CHANNEL_DISTRIBUTOR);
        outboxEvent.setPublishedDate(Instant.now());
        outboxEventRepository.save(outboxEvent);
        outboxEventPublishingJob.publish();
        assertEquals(1,outboxEventRepository.findAll().getFirst().getRetryCount());
        OutboxEvent reload =outboxEventRepository.findById(outboxEvent.getId()).get();
        reload.setPayload(objectMapper.writeValueAsString(new ChannelDistributorDomainEvent<>(List.of(NotificationChannelType.INAPP,NotificationChannelType.EMAIL),new UserFailedLoginAttemptEvent("test","test@test.com", NotificationType.FAILED_LOGIN, UUID.randomUUID()), UUID.randomUUID())));
        outboxEventRepository.save(reload);
        outboxEventPublishingJob.publish();
        assertEquals(OutboxStatus.PUBLISHED,outboxEventRepository.findAll().getFirst().getStatus());
        assertEquals(1,outboxEventRepository.findAll().stream().findFirst().get().getRetryCount());
    }

    @Test
    void respectsBatchSize() {
        ReflectionTestUtils.setField(outboxEventPublishingJob, "batchSize", 1);
        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setStatus(OutboxStatus.PENDING);
        outboxEvent.setNotificationType(OutboxEventType.CHANNEL_DISTRIBUTOR);
        outboxEvent.setPayload(objectMapper.writeValueAsString(new ChannelDistributorDomainEvent<>(List.of(NotificationChannelType.INAPP,NotificationChannelType.EMAIL),new UserFailedLoginAttemptEvent("test","test@test.com", NotificationType.FAILED_LOGIN, UUID.randomUUID()), UUID.randomUUID())));
        outboxEvent.setPublishedDate(Instant.now());
        outboxEventRepository.save(outboxEvent);
        OutboxEvent outboxEvent1 = new OutboxEvent();
        outboxEvent1.setStatus(OutboxStatus.PENDING);
        outboxEvent1.setNotificationType(OutboxEventType.CHANNEL_DISTRIBUTOR);
        outboxEvent1.setPublishedDate(Instant.now());
        outboxEvent1.setPayload(objectMapper.writeValueAsString(new ChannelDistributorDomainEvent<>(List.of(NotificationChannelType.INAPP,NotificationChannelType.EMAIL),new UserFailedLoginAttemptEvent("test","test@test.com", NotificationType.FAILED_LOGIN, UUID.randomUUID()), UUID.randomUUID())));
        outboxEventRepository.save(outboxEvent1);
        outboxEventPublishingJob.publish();
        assertEquals(1,outboxEventRepository.findAll().stream().filter( e -> OutboxStatus.PENDING.equals(e.getStatus())).count());
    }


}
