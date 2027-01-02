
package com.restro.notification.service;

import com.restro.notification.entities.Notification;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    public void sendPaymentConfirmation(
            Notification notification,
            byte[] invoicePdf
    ) throws MessagingException {

        MimeMessage message = mailSender.createMimeMessage();

        MimeMessageHelper helper =
                new MimeMessageHelper(message, true, "UTF-8");

        helper.setTo(notification.getCustomerEmail());

        helper.setSubject(
                "Payment Successful - " + notification.getBillNumber()
        );

        String emailBody = """
                Hello %s,

                Thank you for dining with Restro!

                Your payment has been successfully received.

                Bill Number: %s

                Please find your detailed invoice attached to this email.

                Regards,
                Restro Team
                """.formatted(
                notification.getCustomerName(),
                notification.getBillNumber()
        );

        helper.setText(emailBody, false);

        helper.addAttachment(
                "Invoice-" + notification.getBillNumber() + ".pdf",
                new ByteArrayResource(invoicePdf),
                "application/pdf"
        );

        mailSender.send(message);

        log.info(
                "Payment confirmation email with PDF sent to {} for bill {}",
                notification.getCustomerEmail(),
                notification.getBillNumber()
        );
    }
}
