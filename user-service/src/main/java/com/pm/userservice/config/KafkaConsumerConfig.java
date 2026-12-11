package com.pm.userservice.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.pm.contracts.auth.UserRegisteredEvent;
import com.pm.contracts.common.EventEnvelope;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableKafka
public class KafkaConsumerConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${spring.kafka.consumer.group-id:user-service}")
    private String groupId;

    @Bean
    public ConsumerFactory<String, EventEnvelope<UserRegisteredEvent>>
    consumerFactory() {

        Map<String, Object> config = new HashMap<>();

        config.put(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                bootstrapServers
        );

        config.put(
                ConsumerConfig.GROUP_ID_CONFIG,
                groupId
        );

        config.put(
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest"
        );

        config.put(
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,
                false
        );

        ErrorHandlingDeserializer<EventEnvelope<UserRegisteredEvent>> errorHandlingDeserializer = getEventEnvelopeErrorHandlingDeserializer();

        return new DefaultKafkaConsumerFactory<>(
                config,
                new StringDeserializer(),
                errorHandlingDeserializer
        );
    }

    private static ErrorHandlingDeserializer<EventEnvelope<UserRegisteredEvent>> getEventEnvelopeErrorHandlingDeserializer() {
        JsonDeserializer<EventEnvelope<UserRegisteredEvent>>
                jsonDeserializer = new JsonDeserializer<>(
                new TypeReference<EventEnvelope<UserRegisteredEvent>>() {},
                false
        );

        jsonDeserializer.addTrustedPackages(
                "com.pm.contracts.auth",
                "com.pm.contracts.common"
        );

        return new ErrorHandlingDeserializer<>(jsonDeserializer);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<
            String,
            EventEnvelope<UserRegisteredEvent>
            > kafkaListenerContainerFactory(
            ConsumerFactory<String, EventEnvelope<UserRegisteredEvent>>
                    consumerFactory
    ) {

        ConcurrentKafkaListenerContainerFactory<
                String,
                EventEnvelope<UserRegisteredEvent>
                > factory =
                new ConcurrentKafkaListenerContainerFactory<>();

        factory.setConsumerFactory(consumerFactory);

        return factory;
    }
}
