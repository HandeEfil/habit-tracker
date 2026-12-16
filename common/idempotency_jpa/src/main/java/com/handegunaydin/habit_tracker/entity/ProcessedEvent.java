package com.handegunaydin.habit_tracker.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Table(name = "processed_event")
@Entity
@Getter
@Setter
public class ProcessedEvent extends Item{

    @EmbeddedId
    private ProcessedEventId processedEventId;

    @Column
    private String processedAt;
}
