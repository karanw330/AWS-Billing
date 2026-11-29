package com.billing.aws;

import com.billing.aws.calculation.AWSService;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.timeout;

/**
 * M1.4: verify the real Kafka listener/error-handler/DLT path.
 * An embedded broker is used; no locally running Redpanda is required.
 * Each test gets a fresh Spring context so in-memory deduplication and Kafka
 * consumer state do not leak between scenarios.
 */
@SpringBootTest(properties = {
        "spring.kafka.consumer.auto-offset-reset=earliest",
        "spring.kafka.listener.concurrency=1"
})
@EmbeddedKafka(
        partitions = 1,
        topics = {"project", "project.DLT"},
        bootstrapServersProperty = "spring.kafka.bootstrap-servers"
)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class KafkaFailureIntegrationTest {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Autowired
    private EmbeddedKafkaBroker embeddedKafka;

    // Replace one service handler, not Kafka itself: the listener and the
    // DefaultErrorHandler are real and can be exercised end to end.
    @MockitoBean(name = "AmazonEC2")
    private AWSService ec2;

    private void publish(String payload) throws Exception {
        Map<String, Object> config = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers,
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class
        );
        try (KafkaProducer<String, String> producer = new KafkaProducer<>(config)) {
            producer.send(new ProducerRecord<>("project", payload)).get(10, TimeUnit.SECONDS);
        }
    }

    private String event(String service, String eventId) {
        return """
                {"service_code":"%s","sku":"test","operation":"test",
                 "usage_type":"test","unit":"hours","tenant_id":"tenant-test",
                 "event_id":"%s","usage_amount":100000,"timestamp":1730000000}
                """.formatted(service, eventId);
    }

    private Consumer<String, byte[]> dltConsumer() {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers,
                ConsumerConfig.GROUP_ID_CONFIG, "dlt-check-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class
        );
        Consumer<String, byte[]> consumer =
                new DefaultKafkaConsumerFactory<String, byte[]>(config).createConsumer();
        consumer.subscribe(java.util.List.of("project.DLT"));
        return consumer;
    }

    private void assertDltRecord(Consumer<String, byte[]> consumer) {
        var record = KafkaTestUtils.getSingleRecord(
                consumer, "project.DLT", Duration.ofSeconds(15));
        assertEquals("project.DLT", record.topic());
    }

    @Test
    void malformedJsonIsSkippedAndNextValidMessageStillProcesses() throws Exception {
        String id = UUID.randomUUID().toString();
        try (Consumer<String, byte[]> dlt = dltConsumer()) {
            publish("{invalid-json");
            publish(event("AmazonEC2", id));

            verify(ec2, timeout(10_000).times(1))
                    .process(argThat(log -> id.equals(log.event_id())));
            // Current KafkaErrorConfig intentionally skips deserialization failures.
            assertTrue(dlt.poll(Duration.ofMillis(700)).isEmpty());
        }
    }

    @Test
    void unknownServiceEventuallyGoesToDlt() throws Exception {
        // Current LogProcessor dereferences a missing registry entry, causing
        // NullPointerException. This test documents existing behavior.
        try (Consumer<String, byte[]> dlt = dltConsumer()) {
            publish(event("UnknownService", UUID.randomUUID().toString()));
            assertDltRecord(dlt);
        }
    }

    @Test
    void nonRetryableExceptionGoesDirectlyToDlt() throws Exception {
        String id = UUID.randomUUID().toString();
        doThrow(new IllegalArgumentException("invalid usage"))
                .when(ec2).process(org.mockito.ArgumentMatchers.any());
        try (Consumer<String, byte[]> dlt = dltConsumer()) {
            publish(event("AmazonEC2", id));
            assertDltRecord(dlt);
            verify(ec2, times(1))
                    .process(argThat(log -> id.equals(log.event_id())));
        }
    }

    @Test
    void transientExceptionRetriesAndEventuallyProcesses() throws Exception {
        String id = UUID.randomUUID().toString();
        doThrow(new IllegalStateException("temporary error"))
                .doThrow(new IllegalStateException("temporary error"))
                .doNothing()
                .when(ec2).process(org.mockito.ArgumentMatchers.any());

        try (Consumer<String, byte[]> dlt = dltConsumer()) {
            publish(event("AmazonEC2", id));
            verify(ec2, timeout(10_000).times(3))
                    .process(argThat(log -> id.equals(log.event_id())));
            assertTrue(dlt.poll(Duration.ofMillis(700)).isEmpty());
        }
    }

    @Test
    void exhaustedRetriesSendEventToDlt() throws Exception {
        String id = UUID.randomUUID().toString();
        doThrow(new IllegalStateException("persistent failure"))
                .when(ec2).process(org.mockito.ArgumentMatchers.any());

        try (Consumer<String, byte[]> dlt = dltConsumer()) {
            publish(event("AmazonEC2", id));
            assertDltRecord(dlt);
            // ExponentialBackOffWithMaxRetries(3) means initial try + 3 retries.
            verify(ec2, times(4))
                    .process(argThat(log -> id.equals(log.event_id())));
        }
    }
}
