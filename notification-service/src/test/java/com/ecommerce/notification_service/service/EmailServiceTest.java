package com.ecommerce.notification_service.service;

import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender javaMailSender;

    @InjectMocks
    private EmailService emailService;

    /**
     * @Value fields are not populated by Mockito's @InjectMocks.
     * Inject the 'fromEmail' value manually before each test.
     */
    @BeforeEach
    void injectFromEmail() {
        ReflectionTestUtils.setField(emailService, "fromEmail", "no-reply@ecommerce.com");
    }

    // -----------------------------------------------------------------------
    // Helper – real (empty) MimeMessage backed by a null Session so that
    // MimeMessageHelper can populate headers without NPE.
    // -----------------------------------------------------------------------
    private MimeMessage newRealMimeMessage() {
        return new MimeMessage((Session) null);
    }

    // -----------------------------------------------------------------------
    // Test 1 – happy path: correct recipients/subject and send() is invoked
    // -----------------------------------------------------------------------
    @Test
    void sendOrderConfirmation_success_sendsEmail() throws MessagingException {
        // Arrange
        MimeMessage mimeMessage = newRealMimeMessage();
        when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

        // Act
        emailService.sendOrderConfirmation("customer@example.com", "ORD-12345");

        // Assert – send() must be called exactly once with the same message object
        verify(javaMailSender).send(mimeMessage);

        // Verify the populated message headers
        assertThat(mimeMessage.getSubject()).contains("ORD-12345");
        assertThat(mimeMessage.getAllRecipients()).isNotEmpty();
        assertThat(mimeMessage.getAllRecipients()[0].toString())
                .isEqualTo("customer@example.com");
    }

    // -----------------------------------------------------------------------
    // Test 2 – MessagingException during message construction is rethrown
    //
    // MimeMessageHelper.setTo() eventually calls setRecipients() on the
    // underlying MimeMessage; overriding that method to throw MessagingException
    // exercises the catch block in EmailService.sendOrderConfirmation().
    // The exception must propagate as RuntimeException so the RabbitMQ listener
    // container can trigger its retry / dead-letter-queue policy.
    // -----------------------------------------------------------------------
    @Test
    void sendOrderConfirmation_messagingException_throwsRuntimeException() {
        // Arrange – a MimeMessage that throws MessagingException on setRecipients
        MimeMessage brokenMessage = new MimeMessage((Session) null) {
            @Override
            public void setRecipients(Message.RecipientType type,
                                      jakarta.mail.Address[] addresses) throws MessagingException {
                throw new MessagingException("Simulated construction failure");
            }
        };
        when(javaMailSender.createMimeMessage()).thenReturn(brokenMessage);

        // Act & Assert – MessagingException must be rethrown as RuntimeException
        assertThatThrownBy(() ->
                emailService.sendOrderConfirmation("customer@example.com", "ORD-12345"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Email delivery failed for order: ORD-12345")
                .hasCauseInstanceOf(MessagingException.class);

        // send() must NOT have been reached because construction failed first
        verify(javaMailSender, never()).send(any(MimeMessage.class));
    }

    // -----------------------------------------------------------------------
    // Test 3 – MailSendException (unchecked) from send() propagates correctly
    //
    // MailException is a RuntimeException; the service only catches
    // MessagingException, so callers (OrderConsumer / RabbitMQ retry
    // mechanism) receive the unchecked exception intact.
    // -----------------------------------------------------------------------
    @Test
    void sendOrderConfirmation_mailSendException_propagatesToCaller() {
        // Arrange
        MimeMessage mimeMessage = newRealMimeMessage();
        when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new MailSendException("SMTP server unreachable"))
                .when(javaMailSender).send(any(MimeMessage.class));

        // Act & Assert – MailSendException (RuntimeException) is NOT swallowed
        assertThatThrownBy(() ->
                emailService.sendOrderConfirmation("customer@example.com", "ORD-12345"))
                .isInstanceOf(MailSendException.class)
                .hasMessageContaining("SMTP server unreachable");

        verify(javaMailSender).send(any(MimeMessage.class));
    }
}
