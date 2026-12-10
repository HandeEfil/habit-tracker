package com.handegunaydin.habit_tracker.entity;

import com.handegunaydin.habit_tracker.enums.OutboxEventType;
import com.handegunaydin.habit_tracker.enums.OutboxStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Table(name = "outbox_events")
@Entity
@Setter
@Getter
public class OutboxEvent extends Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column
    private OutboxEventType notificationType;

    @Enumerated(EnumType.STRING)
    @Column
    private OutboxStatus status = OutboxStatus.PENDING;

    @Column
    private Integer retryCount = 0;

    @Column(columnDefinition = "text")
    private String payload;

    @Column
    private Instant publishedDate;

}
