
package com.restro.notification.service;

import com.restro.notification.entities.Notification;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmailServiceTest {

    private JavaMailSender mailSender;
    private EmailService emailService;
    private MimeMessage mimeMessage;
    private Notification notification;

    @BeforeEach
    void setUp() {
        mailSender = mock(JavaMailSender.class);

        mimeMessage = new MimeMessage(
                Session.getInstance(new Properties())
        );

        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        emailService = new EmailService(mailSender);

        notification = Notification.builder()
                .id(UUID.randomUUID())
                .billId(UUID.randomUUID())
                .billNumber("RST-20261231-TEST1234")
                .customerName("Test Customer")
                .customerEmail("test@example.com")
                .notificationType("BILL_PAID_EMAIL")
                .status("PENDING")
                .build();
    }

    @Test
    void shouldSendPaymentConfirmationWithInvoiceAttachment()
            throws Exception {

        byte[] invoicePdf = "%PDF-test-content".getBytes();

        // Execute
        emailService.sendPaymentConfirmation(notification, invoicePdf);

        // Ensure MIME headers and content are finalized
        mimeMessage.saveChanges();

        // Verify recipient
        assertNotNull(mimeMessage.getAllRecipients());
        assertEquals(
                "test@example.com",
                mimeMessage.getAllRecipients()[0].toString()
        );

        // Verify subject
        assertEquals(
                "Payment Successful - RST-20261231-TEST1234",
                mimeMessage.getSubject()
        );

        // Verify multipart content
        Object content = mimeMessage.getContent();

        assertInstanceOf(Multipart.class, content);

        Multipart multipart = (Multipart) content;

        assertEquals(2, multipart.getCount());

        // Verify PDF attachment
        boolean attachmentFound = false;

        for (int i = 0; i < multipart.getCount(); i++) {

            var bodyPart = multipart.getBodyPart(i);

            String fileName = bodyPart.getFileName();
            String disposition = bodyPart.getDisposition();

            if ("Invoice-RST-20261231-TEST1234.pdf"
                    .equals(fileName)
                    && Part.ATTACHMENT.equalsIgnoreCase(disposition)) {

                attachmentFound = true;

                assertTrue(
                        bodyPart.getContentType()
                                .toLowerCase()
                                .contains("application/pdf")
                );

                assertNotNull(bodyPart.getInputStream());
            }
        }

        assertTrue(
                attachmentFound,
                "Invoice PDF attachment was not found"
        );

        // Verify mail sender invocation
        verify(mailSender, times(1)).send(mimeMessage);
    }
}
