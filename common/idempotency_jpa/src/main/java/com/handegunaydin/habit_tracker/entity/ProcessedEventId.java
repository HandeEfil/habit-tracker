package com.handegunaydin.habit_tracker.entity;

import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

@Embeddable
@Getter
@Setter
@EqualsAndHashCode
@AllArgsConstructor
@NoArgsConstructor
public class ProcessedEventId implements Serializable {

    private String eventId;
    private String consumerName;


}
