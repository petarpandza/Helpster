package hr.fer.helpstermail;

import hr.fer.helpstermail.model.MailDTO;
import hr.fer.helpstermail.service.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class KafkaListeners {

    private final EmailService emailService;

    @KafkaListener(topics = "emails", groupId = "groupId")
    void emailListener(MailDTO email) {
        emailService.sendEmail(email);
    }

}
