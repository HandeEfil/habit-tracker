create table if not exists processed_event (
    event_id varchar(255) NOT NULL,
    consumer_name varchar(255) NOT NULL,
    processed_at timestamp(6),
    created_at  timestamp(6) with time zone,
    updated_at  timestamp(6) with time zone,
    created_by  varchar(255),
    updated_by  varchar(255),
    primary key (consumer_name,event_id)
);