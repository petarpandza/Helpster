package hr.fer.helpstermail.scheduler;

import hr.fer.helpstermail.model.EmailLog;
import hr.fer.helpstermail.model.EmailStatus;
import hr.fer.helpstermail.repository.EmailLogRepository;
import hr.fer.helpstermail.service.EmailLogService;
import hr.fer.helpstermail.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Log4j2
@Component
@RequiredArgsConstructor
public class EmailRetryScheduler {

    private final EmailLogRepository repository;
    private final EmailLogService emailLogService;
    private final EmailService emailService;

    @Scheduled(fixedDelayString = "${helpster.mail.retry.fixed-delay-ms:60000}")
    public void retryFailedEmails() {
        log.info("Retrying to send emails");
        List<EmailLog> retryable = repository.findByStatusAndNextRetryAtLessThanEqual(
                EmailStatus.FAILED, LocalDateTime.now());

        if (retryable.isEmpty()) {
            log.info("No emails to retry");
            return;
        }

        log.info("Found {} email(s) to retry", retryable.size());
        for (EmailLog entry : retryable) {
            try {
                emailService.sendEmail(emailLogService.toMailDTO(entry));
                emailLogService.markSent(entry);
                log.info("Email id={} resent successfully", entry.getId());
            } catch (RuntimeException e) {
                emailLogService.markFailed(entry, e.getMessage());
            }
        }
    }
}
