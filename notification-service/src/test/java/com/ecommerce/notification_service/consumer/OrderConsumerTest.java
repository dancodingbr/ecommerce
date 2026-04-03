package com.ecommerce.notification_service.consumer;

import com.ecommerce.notification_service.event.OrderPlacedEvent;
import com.ecommerce.notification_service.service.EmailService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OrderConsumerTest {

    @Mock
    private EmailService emailService;

    @InjectMocks
    private OrderConsumer orderConsumer;

    // -----------------------------------------------------------------------
    // Test 1 – valid event: delegates email sending with correct arguments
    // -----------------------------------------------------------------------
    @Test
    void consumeOrderPlacedEvent_validEvent_callsEmailService() {
        // Arrange
        OrderPlacedEvent event = new OrderPlacedEvent("ORD-001", "customer@test.com");

        // Act
        orderConsumer.consumeOrderPlacedEvent(event);

        // Assert – EmailService must receive email first, orderReference second
        verify(emailService).sendOrderConfirmation("customer@test.com", "ORD-001");
    }

    // -----------------------------------------------------------------------
    // Test 2 – EmailService throws a RuntimeException (e.g. MailSendException)
    //
    // EmailService only catches MessagingException internally; unchecked
    // exceptions (MailSendException) propagate upward.  OrderConsumer has no
    // try-catch of its own, so the exception reaches the RabbitMQ listener
    // container — which is the intended behavior for retry/DLQ handling.
    // -----------------------------------------------------------------------
    @Test
    void consumeOrderPlacedEvent_emailServiceThrows_exceptionPropagates() {
        // Arrange
        OrderPlacedEvent event = new OrderPlacedEvent("ORD-002", "failing@test.com");
        doThrow(new RuntimeException("SMTP server unreachable"))
                .when(emailService).sendOrderConfirmation("failing@test.com", "ORD-002");

        // Act & Assert – exception must propagate so the listener container
        // can trigger its retry / dead-letter-queue policy
        assertThatThrownBy(() -> orderConsumer.consumeOrderPlacedEvent(event))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("SMTP server unreachable");

        verify(emailService).sendOrderConfirmation("failing@test.com", "ORD-002");
    }

    // -----------------------------------------------------------------------
    // Test 3 – null fields in event: consumer still delegates without crashing
    //
    // Guard against NPE inside the consumer itself; EmailService is responsible
    // for validating / handling null addresses.
    // -----------------------------------------------------------------------
    @Test
    void consumeOrderPlacedEvent_nullFields_delegatesToEmailService() {
        // Arrange
        OrderPlacedEvent event = new OrderPlacedEvent(null, null);

        // Act – consumer must not throw on its own account
        assertThatCode(() -> orderConsumer.consumeOrderPlacedEvent(event))
                .doesNotThrowAnyException();

        // Verify delegation still happens (null values forwarded to EmailService)
        verify(emailService).sendOrderConfirmation(null, null);
    }
}
