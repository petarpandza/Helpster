package hr.fer.helpstermail.service;

import hr.fer.helpstermail.model.EmailLog;
import hr.fer.helpstermail.model.EmailStatus;
import hr.fer.helpstermail.model.MailDTO;
import hr.fer.helpstermail.repository.EmailLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;

@Log4j2
@Service
@RequiredArgsConstructor
public class EmailLogService {

    private static final String JSON_EMPTY_ARRAY = "[]";

    private final EmailLogRepository repository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${helpster.mail.retry.max-retries:5}")
    private int maxRetries;

    public EmailLog savePending(MailDTO mail) {
        EmailLog entry = EmailLog.builder()
                .senderAddress(mail.getSenderAddress())
                .recipientAddresses(toJson(mail.getReceiverAddresses()))
                .ccAddresses(toJson(mail.getCcAddresses()))
                .bccAddresses(toJson(mail.getBccAddresses()))
                .subject(mail.getSubject())
                .body(mail.getBody())
                .status(EmailStatus.PENDING)
                .retryCount(0)
                .maxRetries(maxRetries)
                .build();
        return repository.save(entry);
    }

    public void markSent(EmailLog entry) {
        entry.setStatus(EmailStatus.SENT);
        entry.setErrorMessage(null);
        entry.setNextRetryAt(null);
        repository.save(entry);
    }

    public void markFailed(EmailLog entry, String errorMessage) {
        entry.setRetryCount(entry.getRetryCount() + 1);
        entry.setErrorMessage(truncate(errorMessage, 4000));

        if (entry.getRetryCount() >= entry.getMaxRetries()) {
            entry.setStatus(EmailStatus.ABANDONED);
            entry.setNextRetryAt(null);
            log.error("Email id={} ABANDONED after {} attempts; subject='{}'",
                    entry.getId(), entry.getRetryCount(), entry.getSubject());
        } else {
            entry.setStatus(EmailStatus.FAILED);
            long backoffMinutes = (long) Math.pow(2, entry.getRetryCount()); // 2, 4, 8, 16, 32 minutes
            entry.setNextRetryAt(LocalDateTime.now().plusMinutes(backoffMinutes));
            log.warn("Email id={} FAILED (attempt {}/{}); next retry at {}; cause: {}",
                    entry.getId(), entry.getRetryCount(), entry.getMaxRetries(),
                    entry.getNextRetryAt(), errorMessage);
        }
        repository.save(entry);
    }

    public void markAbandoned(EmailLog entry, String reason) {
        entry.setStatus(EmailStatus.ABANDONED);
        entry.setErrorMessage(truncate(reason, 4000));
        entry.setNextRetryAt(null);
        repository.save(entry);
    }

    public MailDTO toMailDTO(EmailLog entry) {
        return new MailDTO(
                entry.getSenderAddress(),
                fromJson(entry.getRecipientAddresses()),
                fromJson(entry.getCcAddresses()),
                fromJson(entry.getBccAddresses()),
                entry.getSubject(),
                entry.getBody()
        );
    }

    private String toJson(List<String> values) {
        if (values == null || values.isEmpty()) {
            return JSON_EMPTY_ARRAY;
        }
        try {
            return objectMapper.writeValueAsString(values);
        } catch (JacksonException e) {
            log.error("Failed to serialize addresses to JSON", e);
            return JSON_EMPTY_ARRAY;
        }
    }

    private List<String> fromJson(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, objectMapper.getTypeFactory()
                    .constructCollectionType(List.class, String.class));
        } catch (JacksonException e) {
            log.error("Failed to deserialize addresses from JSON: {}", json, e);
            return List.of();
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
