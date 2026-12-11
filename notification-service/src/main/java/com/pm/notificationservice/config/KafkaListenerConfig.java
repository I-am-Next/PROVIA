package com.pm.notificationservice.config;

import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaListenerConfig {

    private static final Logger log =
            LoggerFactory.getLogger(KafkaListenerConfig.class);

    private final KafkaTemplate<String, String> kafkaTemplate;

    public KafkaListenerConfig(
            KafkaTemplate<String, String> kafkaTemplate
    ) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler() {

        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        kafkaTemplate,
                        (record, exception) -> {
                            String dltTopic = record.topic() + ".DLT";

                            log.error(
                                    "Publishing failed Kafka message to dead-letter topic. sourceTopic={}, dltTopic={}, partition={}, offset={}",
                                    record.topic(),
                                    dltTopic,
                                    record.partition(),
                                    record.offset(),
                                    exception
                            );

                            return new TopicPartition(
                                    dltTopic,
                                    record.partition()
                            );
                        }
                );

        FixedBackOff backOff =
                new FixedBackOff(3000L, 3L);

        DefaultErrorHandler errorHandler =
                new DefaultErrorHandler(recoverer, backOff);

        errorHandler.setRetryListeners(
                (record, exception, deliveryAttempt) -> {

                    log.error(
                            "Kafka message processing failed. attempt={}, topic={}, partition={}, offset={}, key={}, exceptionType={}, error={}",
                            deliveryAttempt,
                            record.topic(),
                            record.partition(),
                            record.offset(),
                            record.key(),
                            exception.getClass().getName(),
                            exception.getMessage(),
                            exception
                    );

                }
        );

        return errorHandler;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String>
    kafkaListenerContainerFactory(
            ConsumerFactory<String, String> consumerFactory,
            DefaultErrorHandler kafkaErrorHandler
    ) {

        ConcurrentKafkaListenerContainerFactory<String, String> factory =
                new ConcurrentKafkaListenerContainerFactory<>();

        factory.setConsumerFactory(consumerFactory);

        factory.getContainerProperties()
                .setAckMode(ContainerProperties.AckMode.RECORD);

        factory.setCommonErrorHandler(kafkaErrorHandler);

        return factory;
    }
}
