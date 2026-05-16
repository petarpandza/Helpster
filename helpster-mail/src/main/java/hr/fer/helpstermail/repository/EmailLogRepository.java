package hr.fer.helpstermail.repository;

import hr.fer.helpstermail.model.EmailLog;
import hr.fer.helpstermail.model.EmailStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface EmailLogRepository extends JpaRepository<EmailLog, Long> {

    List<EmailLog> findByStatusAndNextRetryAtLessThanEqual(EmailStatus status, LocalDateTime now);
}
