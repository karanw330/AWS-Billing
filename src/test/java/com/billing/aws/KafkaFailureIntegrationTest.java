package com.billing.aws;

import com.billing.aws.calculation.AmazonEC2;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class KafkaFailureIntegrationTest {

    // M1.4: basic failure-category unit tests.
    // No Spring context, Kafka broker or Mockito is needed.
    private final LogParser parser = new LogParser(
            new ObjectMapper(),
            new IdempotencyManager(),
            new LogProcessor(Map.of("AmazonEC2", new AmazonEC2()))
    );

    private final BillingLogListener listener = new BillingLogListener(parser);

    private final String validJson = """
            {"service_code":"AmazonEC2","sku":"test","operation":"test",
             "usage_type":"test","unit":"hours","tenant_id":"tenant-test",
             "event_id":"event-1","usage_amount":100000,"timestamp":1730000000}
            """;

    @Test
    void validMessageProcessesSuccessfully() throws Exception {
        RawUsageLogDTO log = parser.parse(validJson);

        assertEquals("AmazonEC2", log.service_code());
        assertEquals(100000L, log.usage_amount());
        assertDoesNotThrow(() -> listener.listen(log));
    }

    @Test
    void malformedJsonThrowsException() {
        assertThrows(JsonProcessingException.class,
                () -> parser.parse("{invalid-json"));
    }

    @Test
    void invalidUsageAmountTypeThrowsException() {
        String invalidJson = validJson.replace("100000", "\"not-a-number\"");

        assertThrows(JsonProcessingException.class,
                () -> parser.parse(invalidJson));
    }

    @Test
    void unknownServiceCodeThrowsException() throws Exception {
        String invalidJson = validJson.replace("AmazonEC2", "UnknownService");
        RawUsageLogDTO log = parser.parse(invalidJson);

        // Current LogProcessor dereferences a missing registry entry.
        // This documents existing behavior; it is not explicit input validation.
        assertThrows(NullPointerException.class, () -> listener.listen(log));
    }

    @Test
    void emptyServiceCodeThrowsException() throws Exception {
        String invalidJson = validJson.replace("AmazonEC2", "");
        RawUsageLogDTO log = parser.parse(invalidJson);

        assertThrows(NullPointerException.class, () -> listener.listen(log));
    }
}
