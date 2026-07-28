package com.jayaram.report_automation_service.kafka;

import com.jayaram.report_automation_service.model.EmailEventEntity;
import com.jayaram.report_automation_service.repository.EmailEventRepository;
import com.jayaram.report_automation_service.utility.EmailStatus;
import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Component
public class KafkaProducer {

    private static final Logger log = LoggerFactory.getLogger(KafkaProducer.class);

    private final KafkaTemplate<String, EmailEventEntity> kafkaTemplate;
    private final EmailEventRepository emailEventRepository;

    public KafkaProducer(KafkaTemplate<String, EmailEventEntity> kafkaTemplate,
                         EmailEventRepository emailEventRepository) {
        this.kafkaTemplate = kafkaTemplate;
        this.emailEventRepository = emailEventRepository;
    }

    @Transactional
    public CompletableFuture<SendResult<String, EmailEventEntity>> publishEmailEvent(EmailEventEntity event) {
        validate(event);

        log.info("Preparing message for Kafka publish: eventId={}, topic={}, recipient={}",
                event.getEventId(), event.getTopicName(), event.getRecipient());
        log.info("Saving DB record for email event: eventId={}", event.getEventId());

        event.setStatus(EmailStatus.PENDING);
        event.setRetryCount(event.getRetryCount() == null ? 0 : event.getRetryCount());
        event.setCreatedAt(event.getCreatedAt() == null ? LocalDateTime.now() : event.getCreatedAt());
        event.setUpdatedAt(LocalDateTime.now());

        EmailEventEntity saved = emailEventRepository.save(event);

        log.info("Publishing message to Kafka: eventId={}, topic={}", saved.getEventId(), saved.getTopicName());
        CompletableFuture<SendResult<String, EmailEventEntity>> future =
                kafkaTemplate.send(saved.getTopicName(), saved.getEventId().toString(), saved);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Publish failure: eventId={}, topic={}", saved.getEventId(), saved.getTopicName(), ex);
                updateFailure(saved.getId(), ex.getMessage());
                return;
            }

            if (result != null) {
                log.info("Publish success: eventId={}, topic={}, partition={}, offset={}",
                        saved.getEventId(),
                        result.getRecordMetadata().topic(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
                updatePublished(saved.getId(), result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
            }
        });
        return future;
    }

    private void updatePublished(Long id, Integer partition, Long offset) {
        emailEventRepository.findById(id).ifPresent(entity -> {
            entity.setStatus(EmailStatus.PUBLISHED);
            entity.setKafkaPartition(partition);
            entity.setKafkaOffset(offset);
            entity.setPublishedAt(LocalDateTime.now());
            entity.setUpdatedAt(LocalDateTime.now());
            emailEventRepository.save(entity);
        });
    }

    private void updateFailure(Long id, String errorMessage) {
        emailEventRepository.findById(id).ifPresent(entity -> {
            entity.setStatus(EmailStatus.FAILED);
            entity.setErrorMessage(errorMessage);
            entity.setUpdatedAt(LocalDateTime.now());
            emailEventRepository.save(entity);
        });
    }

    private void validate(EmailEventEntity event) {
        if (event == null) {
            throw new IllegalArgumentException("Email event must not be null");
        }
        if (event.getEventId() == null) {
            throw new IllegalArgumentException("Email eventId must not be null");
        }
        if (!StringUtils.hasText(event.getTopicName())) {
            throw new IllegalArgumentException("Email topicName must not be blank");
        }
        if (!StringUtils.hasText(event.getRecipient())) {
            throw new IllegalArgumentException("Email recipient must not be blank");
        }
        if (!StringUtils.hasText(event.getSubject())) {
            throw new IllegalArgumentException("Email subject must not be blank");
        }
    }
}
