package com.handegunaydin.habit_tracker.config;

import com.handegunaydin.habit_tracker.dto.SecurityEvent;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;

import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableKafka
@RequiredArgsConstructor
public class AuditKafkaConsumerConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String server;

    @Value("${spring.kafka.trusted.package}")
    private String trustedPath;

    @Bean
    public ConsumerFactory<String, SecurityEvent> consumerFactory() {
        Map<String, Object> config = new HashMap<>();
        config.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, server);
        config.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        config.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JacksonJsonDeserializer.class);
        config.put(JacksonJsonDeserializer.TRUSTED_PACKAGES, trustedPath);
        return new DefaultKafkaConsumerFactory<>(config, new StringDeserializer(),
                new JacksonJsonDeserializer<>(SecurityEvent.class));

    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, SecurityEvent> kafkaListenerContainerFactory(KafkaTemplate<String, SecurityEvent> kafkaTemplate) {
        ConcurrentKafkaListenerContainerFactory<String, SecurityEvent> factory = new ConcurrentKafkaListenerContainerFactory<String, SecurityEvent>();
        factory.setConsumerFactory(consumerFactory());
        return factory;
    }

}
