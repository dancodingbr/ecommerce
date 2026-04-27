package com.ecommerce.notification_service.consumer;

import com.ecommerce.notification_service.config.RabbitMQConfig;
import com.ecommerce.notification_service.event.OrderPlacedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class DeadLetterConsumer {

    /**
     * Consumes messages rejected by the main listener after all retry attempts.
     * Logs a structured ERROR for Loki/Grafana alerting and acks the message.
     */
    @RabbitListener(id = "dlqListener", queues = RabbitMQConfig.DLQ)
    public void consumeDeadLetter(OrderPlacedEvent event) {
        log.error("DEAD_LETTER_RECEIVED: orderReference={}, email={}",
                event.orderReference(), event.email());
    }
}
