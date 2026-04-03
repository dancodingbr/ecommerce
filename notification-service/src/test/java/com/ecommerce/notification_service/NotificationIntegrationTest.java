package com.ecommerce.notification_service;

import com.ecommerce.notification_service.config.RabbitMQConfig;
import com.ecommerce.notification_service.event.OrderPlacedEvent;
import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.ServerSetup;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Full-stack integration test.
 *
 * Infrastructure:
 *   - RabbitMQ  → Testcontainers (real broker)
 *   - SMTP      → GreenMail      (in-process embedded server, port 0 = OS-assigned)
 *   - Eureka    → disabled via application.yaml in test/resources
 *
 * Flow under test:
 *   RabbitTemplate.convertAndSend()
 *       → OrderConsumer.consumeOrderPlacedEvent()
 *       → EmailService.sendOrderConfirmation()
 *       → GreenMail captures the resulting MimeMessage
 */
@SpringBootTest
@Testcontainers
class NotificationIntegrationTest {

    // ------------------------------------------------------------------
    // GreenMail – started in a static initializer so that its dynamic port
    // is available when @DynamicPropertySource runs (which happens before
    // @BeforeAll).
    // ------------------------------------------------------------------
    static final GreenMail greenMail;

    static {
        greenMail = new GreenMail(new ServerSetup(0, "127.0.0.1", ServerSetup.PROTOCOL_SMTP));
        greenMail.setUser("no-reply@ecommerce.com", "no-reply@ecommerce.com", "test-password");
        greenMail.start();
    }

    @AfterAll
    static void stopGreenMail() {
        if (greenMail != null) {
            greenMail.stop();
        }
    }

    // ------------------------------------------------------------------
    // RabbitMQ – Testcontainers (real broker, dynamically mapped port)
    // ------------------------------------------------------------------
    @Container
    static final RabbitMQContainer rabbitMQContainer =
            new RabbitMQContainer("rabbitmq:3.13-management-alpine");

    // ------------------------------------------------------------------
    // Override Spring properties with the dynamic ports chosen at runtime
    // ------------------------------------------------------------------
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        // RabbitMQ
        registry.add("spring.rabbitmq.host", rabbitMQContainer::getHost);
        registry.add("spring.rabbitmq.port", rabbitMQContainer::getAmqpPort);
        registry.add("spring.rabbitmq.username", () -> "guest");
        registry.add("spring.rabbitmq.password", () -> "guest");

        // JavaMailSender → GreenMail
        registry.add("spring.mail.host", () -> "127.0.0.1");
        registry.add("spring.mail.port",
                () -> String.valueOf(greenMail.getSmtp().getPort()));
        registry.add("spring.mail.username", () -> "no-reply@ecommerce.com");
        registry.add("spring.mail.password", () -> "test-password");
        registry.add("spring.mail.properties.mail.smtp.auth", () -> "true");
        registry.add("spring.mail.properties.mail.smtp.starttls.enable", () -> "false");
    }

    @Autowired
    private RabbitTemplate rabbitTemplate;

    // ------------------------------------------------------------------
    // Tests
    // ------------------------------------------------------------------

    @BeforeAll
    static void resetMailbox() {
        greenMail.reset();
    }

    /**
     * Publishes an OrderPlacedEvent to the real RabbitMQ broker and verifies
     * that the asynchronous consumer delivers a correctly-addressed email
     * to the in-process GreenMail server within 10 seconds.
     */
    @Test
    void publishOrderEvent_listenerReceivesIt_sendsEmail() {
        // Arrange
        OrderPlacedEvent event = new OrderPlacedEvent("ORD-INTEG-001", "integ@test.com");

        // Act – publish to the real broker; the listener picks it up asynchronously
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ROUTING_KEY,
                event);

        // Assert – wait up to 10 s for GreenMail to capture the email
        await()
                .atMost(10, TimeUnit.SECONDS)
                .pollInterval(200, TimeUnit.MILLISECONDS)
                .untilAsserted(() -> {
                    MimeMessage[] received = greenMail.getReceivedMessages();
                    assertThat(received)
                            .as("Expected exactly one email to be delivered")
                            .hasSize(1);

                    MimeMessage mail = received[0];
                    assertThat(mail.getSubject())
                            .as("Subject should mention the order reference")
                            .contains("ORD-INTEG-001");

                    assertThat(mail.getAllRecipients())
                            .as("Email must be addressed to the customer")
                            .isNotEmpty();
                    assertThat(mail.getAllRecipients()[0].toString())
                            .isEqualTo("integ@test.com");
                });
    }
}
