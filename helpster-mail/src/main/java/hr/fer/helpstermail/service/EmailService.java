package hr.fer.helpstermail.service;

import hr.fer.helpstermail.model.MailDTO;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Log4j2
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${helpster.mail.from}")
    private String fromAddress;

    public void sendEmail(MailDTO mail) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(mail.getSenderAddress() != null ? mail.getSenderAddress() : fromAddress);
            helper.setTo(mail.getReceiverAddresses().toArray(String[]::new));
            helper.setSubject(mail.getSubject());
            helper.setText(mail.getBody(), true);

            if (mail.getCcAddresses() != null && !mail.getCcAddresses().isEmpty()) {
                helper.setCc(mail.getCcAddresses().toArray(String[]::new));
            }
            if (mail.getBccAddresses() != null && !mail.getBccAddresses().isEmpty()) {
                helper.setBcc(mail.getBccAddresses().toArray(String[]::new));
            }

            mailSender.send(message);
            log.info("Email sent to {} with subject '{}'", mail.getReceiverAddresses(), mail.getSubject());
        } catch (MessagingException e) {
            log.error("Failed to send email to {}: {}", mail.getReceiverAddresses(), e.getMessage(), e);
            throw new RuntimeException("Failed to send email", e);
        }
    }
}
