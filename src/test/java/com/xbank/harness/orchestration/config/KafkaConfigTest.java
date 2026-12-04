package com.xbank.harness.orchestration.config;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class KafkaConfigTest {

    @Test
    void buildsConsumerFactoryAndListenerContainerFactoryWithConfiguredProps() {
        KafkaConfig config = new KafkaConfig("kafka-broker:9092", "xbank-harness-group");

        ConsumerFactory<String, String> consumerFactory = config.consumerFactory();
        Map<String, Object> props = consumerFactory.getConfigurationProperties();

        assertEquals("kafka-broker:9092", props.get(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG));
        assertEquals("xbank-harness-group", props.get(ConsumerConfig.GROUP_ID_CONFIG));
        assertEquals(StringDeserializer.class, props.get(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG));
        assertEquals(StringDeserializer.class, props.get(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG));

        ConcurrentKafkaListenerContainerFactory<String, String> listenerFactory =
                config.kafkaListenerContainerFactory();
        assertNotNull(listenerFactory);
        assertNotNull(listenerFactory.getConsumerFactory());
        assertSame(
                props.get(ConsumerConfig.GROUP_ID_CONFIG),
                listenerFactory.getConsumerFactory().getConfigurationProperties().get(ConsumerConfig.GROUP_ID_CONFIG));
    }
}
