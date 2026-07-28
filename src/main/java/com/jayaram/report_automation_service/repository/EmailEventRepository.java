package com.jayaram.report_automation_service.repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jayaram.report_automation_service.model.EmailEventEntity;
import com.jayaram.report_automation_service.utility.EmailStatus;

public interface EmailEventRepository extends JpaRepository<EmailEventEntity, Long> {

    Optional<EmailEventEntity> findByEventId(UUID eventId);

    List<EmailEventEntity> findByStatus(EmailStatus status);

    List<EmailEventEntity> findByRecipient(String recipient);

    List<EmailEventEntity> findByReportName(String reportName);

}