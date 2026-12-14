package com.handegunaydin.habit_tracker.consumer;

import com.handegunaydin.habit_tracker.dto.ChannelDistributorDomainEvent;
import com.handegunaydin.habit_tracker.dto.DomainEvent;
import com.handegunaydin.habit_tracker.enums.NotificationChannelType;
import com.handegunaydin.habit_tracker.repository.NotificationChannelRepository;
import com.handegunaydin.habit_tracker.service.ProcessedEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
public class ChannelDistributorEventListener {
    private final NotificationChannelRepository notificationChannelRepository;
    private final KafkaTemplate<String, DomainEvent> template;
    private final ProcessedEventService processedEventService;
    private final Environment environment;

    @Value("${channel.distributor.event.groupId}")
    private String consumerName;

    @KafkaListener(topics = "${channel.distributor.event.topicId}", groupId = "${channel.distributor.event.groupId}")
    @Transactional
    public void consumeChannelsToBeInform(ChannelDistributorDomainEvent channelDistributorDomainEvent) {
        if (0 == processedEventService.saveProcessedEvent(channelDistributorDomainEvent.getUUID().toString(), consumerName)) {
            return;
        }
        List<NotificationChannelType> channels = channelDistributorDomainEvent.allowedChannels();
        List<NotificationChannelType> allowedChannelsToTrigger = notificationChannelRepository.findNotificationChannelByEventTypeAndAllowedChannel(channelDistributorDomainEvent.eventData().getEventNotificationType(), channels);
        if (CollectionUtils.isEmpty(allowedChannelsToTrigger)) {
            return;
        }
        if (CollectionUtils.isEmpty(allowedChannelsToTrigger)) {
            return;
        }
        CompletableFuture<?>[] sends = allowedChannelsToTrigger.stream()
                .map(channel -> template.send(topicFor(channel), channelDistributorDomainEvent.eventData()))
                .toArray(CompletableFuture[]::new);
        CompletableFuture.allOf(sends).join();
    }

    private String topicFor(NotificationChannelType channel) {
        return environment.getProperty("kafka.message." + channel.name().toLowerCase() + ".template");
    }
}
