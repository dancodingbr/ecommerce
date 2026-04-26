package com.ecommerce.notification_service.consumer;

import com.ecommerce.notification_service.event.OrderPlacedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatCode;

@ExtendWith(MockitoExtension.class)
class DeadLetterConsumerTest {

    @InjectMocks
    private DeadLetterConsumer deadLetterConsumer;

    @Test
    void consumeDeadLetter_validEvent_doesNotThrow() {
        OrderPlacedEvent event = new OrderPlacedEvent("ORD-DEAD-001", "customer@test.com");
        assertThatCode(() -> deadLetterConsumer.consumeDeadLetter(event))
                .doesNotThrowAnyException();
    }

    @Test
    void consumeDeadLetter_nullFields_doesNotThrow() {
        OrderPlacedEvent event = new OrderPlacedEvent(null, null);
        assertThatCode(() -> deadLetterConsumer.consumeDeadLetter(event))
                .doesNotThrowAnyException();
    }
}
