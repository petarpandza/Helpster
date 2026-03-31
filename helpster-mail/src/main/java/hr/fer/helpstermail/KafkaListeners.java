package hr.fer.helpstermail;

import hr.fer.helpstermail.model.MailDTO;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class KafkaListeners {

    @KafkaListener(topics = "emails", groupId = "groupId")
    void emailListener(MailDTO email) {
        System.out.printf("Sending email with subject %s to %s%n", email.getSubject(), email.getReceiverAddresses());
    }

}
