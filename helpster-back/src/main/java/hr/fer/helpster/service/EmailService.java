package hr.fer.helpster.service;

import hr.fer.helpster.models.MailDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Log4j2
@Service
@RequiredArgsConstructor
public class EmailService {

    private final KafkaTemplate<String, MailDTO> emailTemplate;

    private static final String EMAIL_TOPIC = "emails";

    private static final String NOREPLY_ADDRESS = "noreply@helpster.com";

    private static final long SEND_TIMEOUT_SECONDS = 5;

    public void sendEmail(String receiverAddress, String subject, String body) {
        sendEmail(NOREPLY_ADDRESS, receiverAddress, subject, body);
    }

    public void sendEmail(String senderAddress, String receiverAddress, String subject, String body) {
        sendEmail(senderAddress, List.of(receiverAddress), subject, body);
    }

    public void sendEmail(List<String> receiverAddresses, String subject, String body) {
        sendEmail(NOREPLY_ADDRESS, receiverAddresses, new ArrayList<>(), new ArrayList<>(), subject, body);
    }

    public void sendEmail(String senderAddress, List<String> receiverAddresses, String subject, String body) {
        sendEmail(senderAddress, receiverAddresses, new ArrayList<>(), new ArrayList<>(), subject, body);
    }

    public void sendEmail(String senderAddress, List<String> receiverAddresses, List<String> ccAddresses, List<String> bccAddresses, String subject, String body) {
        MailDTO mailDTO = new MailDTO(senderAddress, receiverAddresses, ccAddresses, bccAddresses, subject, body);
        sendEmail(mailDTO);
    }

    public void sendEmail(MailDTO mailDTO) {
        try {
            emailTemplate.send(EMAIL_TOPIC, mailDTO).get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.error("Failed to send email via Kafka within {}s: {}", SEND_TIMEOUT_SECONDS, e.getMessage());
        }
    }

}
