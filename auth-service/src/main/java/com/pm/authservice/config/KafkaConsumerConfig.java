package com.pm.authservice.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.pm.contracts.common.EventEnvelope;
import com.pm.contracts.provider.ProviderCreatedEvent;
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

    @Value("${spring.kafka.consumer.provider-role-group-id:auth-service-provider-role-grant}")
    private String providerRoleGroupId;

    @Bean
    public ConsumerFactory<String, EventEnvelope<ProviderCreatedEvent>>
    providerCreatedEventConsumerFactory() {

        Map<String, Object> config = new HashMap<>();

        config.put(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                bootstrapServers
        );

        config.put(
                ConsumerConfig.GROUP_ID_CONFIG,
                providerRoleGroupId
        );

        config.put(
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest"
        );

        config.put(
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,
                false
        );

        JsonDeserializer<EventEnvelope<ProviderCreatedEvent>>
                jsonDeserializer = new JsonDeserializer<>(
                new TypeReference<>() {},
                false
        );

        jsonDeserializer.addTrustedPackages(
                "com.pm.contracts.provider",
                "com.pm.contracts.common"
        );

        ErrorHandlingDeserializer<EventEnvelope<ProviderCreatedEvent>>
                errorHandlingDeserializer =
                new ErrorHandlingDeserializer<>(jsonDeserializer);

        return new DefaultKafkaConsumerFactory<>(
                config,
                new StringDeserializer(),
                errorHandlingDeserializer
        );
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<
            String,
            EventEnvelope<ProviderCreatedEvent>
            > providerCreatedEventKafkaListenerContainerFactory(
            ConsumerFactory<
                    String,
                    EventEnvelope<ProviderCreatedEvent>
                    > providerCreatedEventConsumerFactory
    ) {

        ConcurrentKafkaListenerContainerFactory<
                String,
                EventEnvelope<ProviderCreatedEvent>
                > factory =
                new ConcurrentKafkaListenerContainerFactory<>();

        factory.setConsumerFactory(
                providerCreatedEventConsumerFactory
        );

        return factory;
    }
}