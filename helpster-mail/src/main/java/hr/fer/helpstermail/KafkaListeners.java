package hr.fer.helpstermail;

import hr.fer.helpstermail.model.EmailLog;
import hr.fer.helpstermail.model.MailDTO;
import hr.fer.helpstermail.service.EmailLogService;
import hr.fer.helpstermail.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Log4j2
@Component
@RequiredArgsConstructor
public class KafkaListeners {

    private final EmailService emailService;
    private final EmailLogService emailLogService;

    @KafkaListener(topics = "emails", groupId = "groupId")
    void emailListener(MailDTO email) {
        EmailLog entry = emailLogService.savePending(email);
        try {
            emailService.sendEmail(email);
            emailLogService.markSent(entry);
        } catch (RuntimeException e) {
            emailLogService.markFailed(entry, e.getMessage());
        }
    }

    @KafkaListener(topics = "emails.DLT", groupId = "groupId")
    void deadLetterListener(MailDTO email) {
        log.error("Email permanently failed (DLT) - to: {}, subject: '{}'",
                email.getReceiverAddresses(), email.getSubject());
        EmailLog entry = emailLogService.savePending(email);
        emailLogService.markAbandoned(entry, "Received on dead-letter topic emails.DLT");
    }

}
