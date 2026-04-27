package com.ecommerce.notification_service;

import com.ecommerce.notification_service.config.RabbitMQConfig;
import com.ecommerce.notification_service.event.OrderPlacedEvent;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

/**
 * Verifies that a message is dead-lettered after all retry attempts fail.
 *
 * Infrastructure:
 *   - RabbitMQ  → Testcontainers (real broker; DLX/DLQ declared by Spring context)
 *   - JavaMailSender → @MockitoBean (throws MailSendException on every send)
 *
 * The DeadLetterConsumer listener is stopped before the test so messages remain
 * in the DLQ and can be polled directly via rabbitTemplate.receive().
 */
@SpringBootTest
@Testcontainers
class DlqIntegrationTest {

    @Container
    static final RabbitMQContainer rabbitMQContainer =
            new RabbitMQContainer("rabbitmq:3.13-management-alpine");

    @MockitoBean
    JavaMailSender javaMailSender;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.rabbitmq.host", rabbitMQContainer::getHost);
        registry.add("spring.rabbitmq.port", rabbitMQContainer::getAmqpPort);
        registry.add("spring.rabbitmq.username", () -> "guest");
        registry.add("spring.rabbitmq.password", () -> "guest");

        registry.add("spring.mail.host", () -> "127.0.0.1");
        registry.add("spring.mail.port", () -> "25");
        // @MockitoBean replaces JavaMailSenderImpl with a mock; the mail health
        // contributor requires a concrete implementation, so disable it here.
        registry.add("management.health.mail.enabled", () -> "false");

        // Retry is disabled by default in the test classpath application.yaml (which replaces
        // the production yaml). Explicitly enable it and use fast intervals so the test
        // exhausts retries quickly instead of waiting ~19 s (production: 3 attempts × 10 s).
        registry.add("spring.rabbitmq.listener.simple.retry.enabled",          () -> "true");
        registry.add("spring.rabbitmq.listener.simple.retry.max-attempts",     () -> "2");
        registry.add("spring.rabbitmq.listener.simple.retry.initial-interval", () -> "100ms");
        registry.add("spring.rabbitmq.listener.simple.retry.max-interval",     () -> "200ms");
        registry.add("spring.rabbitmq.listener.simple.retry.multiplier",       () -> "1.0");
    }

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private RabbitListenerEndpointRegistry listenerRegistry;

    @BeforeEach
    void stopDlqConsumer() {
        // Stop the DeadLetterConsumer listener so messages stay in the DLQ
        // and can be polled directly. Spring AMQP captures the original bean
        // reference before any spy/mock wrapper, making spy-based verification
        // unreliable — polling a paused queue is the reliable alternative.
        listenerRegistry.getListenerContainer("dlqListener").stop();
    }

    @Test
    void publishOrderEvent_emailAlwaysFails_messageDeadLetters() {
        // Arrange – simulate SMTP rejection after message construction succeeds
        when(javaMailSender.createMimeMessage())
                .thenReturn(new MimeMessage((Session) null));
        doThrow(new MailSendException("SMTP unavailable — forced for DLQ test"))
                .when(javaMailSender).send(any(MimeMessage.class));

        OrderPlacedEvent event = new OrderPlacedEvent("ORD-DLQ-001", "dlq@test.com");

        // Act – publish to the main queue
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ROUTING_KEY,
                event);

        // Assert – wait up to 15 s for the dead-lettered message to appear in the DLQ.
        // The DLQ consumer is stopped so the message stays until we receive it.
        await()
                .atMost(15, TimeUnit.SECONDS)
                .pollInterval(500, TimeUnit.MILLISECONDS)
                .untilAsserted(() -> {
                    Message deadLettered = rabbitTemplate.receive(RabbitMQConfig.DLQ, 1_000);
                    assertThat(deadLettered)
                            .as("Expected a dead-lettered message in %s", RabbitMQConfig.DLQ)
                            .isNotNull();
                });
    }
}
