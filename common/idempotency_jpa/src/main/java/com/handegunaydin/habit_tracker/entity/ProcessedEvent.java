package com.handegunaydin.habit_tracker.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Table(name = "processed_events")
@Entity
@Getter
@Setter
public class ProcessedEvent extends Item{

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long ID;
    @Column
    private String eventId;
    @Column
    private String consumerName;
    @Column
    private String processedAt;
}
