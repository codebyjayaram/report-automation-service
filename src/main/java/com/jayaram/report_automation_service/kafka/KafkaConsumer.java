package com.jayaram.report_automation_service.kafka;

import com.jayaram.report_automation_service.model.EmailEventEntity;
import com.jayaram.report_automation_service.repository.EmailEventRepository;
import com.jayaram.report_automation_service.service.EmailService;
import com.jayaram.report_automation_service.utility.EmailStatus;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class KafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaConsumer.class);

    private final EmailEventRepository emailEventRepository;
    private final EmailService emailService;

    public KafkaConsumer(EmailEventRepository emailEventRepository, EmailService emailService) {
        this.emailEventRepository = emailEventRepository;
        this.emailService = emailService;
    }

    @KafkaListener(
            topics = KafkaTopics.EMAIL_TOPIC,
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    @Transactional
    public void consumeEmailEvent(
            @Payload EmailEventEntity event,
            @Header(name = KafkaHeaders.RECEIVED_PARTITION, required = false) Integer partition,
            @Header(name = KafkaHeaders.OFFSET, required = false) Long offset
    ) {
        log.info("Message received from Kafka: eventId={}, topic={}, partition={}, offset={}",
                event.getEventId(), event.getTopicName(), partition, offset);
        EmailEventEntity entity = emailEventRepository.findByEventId(event.getEventId()).orElse(event);

        log.info("Updating PROCESSING status: eventId={}", entity.getEventId());
        entity.setStatus(EmailStatus.PROCESSING);
        entity.setProcessingAt(LocalDateTime.now());
        entity.setKafkaPartition(partition);
        entity.setKafkaOffset(offset);
        entity.setUpdatedAt(LocalDateTime.now());
        emailEventRepository.save(entity);

        try {
            log.info("Sending email: eventId={}, recipient={}", entity.getEventId(), entity.getRecipient());
            emailService.sendEmail(entity);

            entity.setStatus(EmailStatus.SENT);
            entity.setSentAt(LocalDateTime.now());
            entity.setKafkaPartition(partition);
            entity.setKafkaOffset(offset);
            entity.setUpdatedAt(LocalDateTime.now());
            emailEventRepository.save(entity);
            log.info("Email sent successfully: eventId={}", entity.getEventId());
        } catch (Exception ex) {
            log.error("Email failure: eventId={}, message={}", entity.getEventId(), ex.getMessage(), ex);
            entity.setStatus(EmailStatus.FAILED);
            entity.setRetryCount(entity.getRetryCount() == null ? 1 : entity.getRetryCount() + 1);
            entity.setErrorMessage(ex.toString());
            entity.setUpdatedAt(LocalDateTime.now());
            emailEventRepository.save(entity);
            throw ex;
        }
    }
}
