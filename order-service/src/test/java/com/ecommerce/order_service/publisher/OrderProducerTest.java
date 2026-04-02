package com.ecommerce.order_service.publisher;

import com.ecommerce.order_service.config.RabbitMQConfig;
import com.ecommerce.order_service.event.OrderPlacedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OrderProducerTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private OrderProducer orderProducer;

    // -----------------------------------------------------------------------
    // Test 1: happy path — RabbitTemplate.convertAndSend is called with the
    //         correct exchange, routing key, and event payload
    // -----------------------------------------------------------------------
    @Test
    void sendOrderConfirmation_success_publishesToExchange() {
        OrderPlacedEvent event = new OrderPlacedEvent("ORD-2026-0000001", "buyer@example.com");

        orderProducer.sendOrderConfirmation(event);

        verify(rabbitTemplate).convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ROUTING_KEY,
                event
        );
    }

    // -----------------------------------------------------------------------
    // Test 2: RabbitTemplate throws → method swallows the exception (only logs)
    // -----------------------------------------------------------------------
    @Test
    void sendOrderConfirmation_rabbitThrows_logsError() {
        OrderPlacedEvent event = new OrderPlacedEvent("ORD-2026-0000002", "error@example.com");

        doThrow(new RuntimeException("RabbitMQ unavailable"))
                .when(rabbitTemplate)
                .convertAndSend(RabbitMQConfig.EXCHANGE, RabbitMQConfig.ROUTING_KEY, event);

        // The method must NOT rethrow — it only logs the error internally
        assertThatCode(() -> orderProducer.sendOrderConfirmation(event))
                .doesNotThrowAnyException();
    }
}
