package com.handegunaydin.habit_tracker.document;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document
@Getter
@Setter
@CompoundIndex(name = "event_consumer_uk", def = "{'eventId' :1 , 'consumerName':1}", unique = true)
public class ProcessedDocument extends BaseDocument{
    private String eventId;
    private String consumerName;
    private String processedAt;
}
