package com.jayaram.report_automation_service.controller;

import com.jayaram.report_automation_service.dto.SendEmailResponse;
import com.jayaram.report_automation_service.dto.SendExpenseDetailsEmailRequest;
import com.jayaram.report_automation_service.kafka.KafkaProducer;
import com.jayaram.report_automation_service.model.EmailEventEntity;
import com.jayaram.report_automation_service.service.EmailAddressResolver;
import com.jayaram.report_automation_service.utility.EmailStatus;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/api/v1/email", "/email"})
public class EmailController {

    private static final Logger log = LoggerFactory.getLogger(EmailController.class);

    private final KafkaProducer kafkaProducer;
    private final EmailAddressResolver emailAddressResolver;

    public EmailController(KafkaProducer kafkaProducer, EmailAddressResolver emailAddressResolver) {
        this.kafkaProducer = kafkaProducer;
        this.emailAddressResolver = emailAddressResolver;
    }

    @PostMapping("/sendemailforexpensedetails")
    public ResponseEntity<SendEmailResponse> sendEmailForExpenseDetails(
            @Valid @RequestBody SendExpenseDetailsEmailRequest request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader
    ) {
        log.info("Email request received for async publication: userId={}, startDate={}, endDate={}",
                request.getUserId(), request.getStartDate(), request.getEndDate());

        String toEmail = emailAddressResolver.resolveCurrentUserEmail();
        String attachmentFileName = "expense-report-" + request.getUserId()
                + "-" + request.getStartDate() + "-to-" + request.getEndDate() + ".pdf";

        EmailEventEntity event = EmailEventEntity.builder()
                .eventId(UUID.randomUUID())
                .topicName(com.jayaram.report_automation_service.kafka.KafkaTopics.EMAIL_TOPIC)
                .reportName("expense-report")
                .userId(request.getUserId())
                .recipient(toEmail)
                .subject(resolveSubject(request))
                .body(resolveBody(request))
                .authorizationHeader(authorizationHeader)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .generatedTime(LocalDateTime.now())
                .status(EmailStatus.PENDING)
                .retryCount(0)
                .payload(buildPayload(request, authorizationHeader, toEmail))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        kafkaProducer.publishEmailEvent(event);

        return ResponseEntity.accepted().body(new SendEmailResponse(
                "Email request accepted for asynchronous processing",
                toEmail,
                attachmentFileName
        ));
    }

    private String resolveSubject(SendExpenseDetailsEmailRequest request) {
        return request.getSubject() == null || request.getSubject().isBlank()
                ? "Expense Report (" + request.getStartDate() + " to " + request.getEndDate() + ")"
                : request.getSubject();
    }

    private String resolveBody(SendExpenseDetailsEmailRequest request) {
        return request.getBody() == null || request.getBody().isBlank()
                ? "Please find attached your expense report PDF."
                : request.getBody();
    }

    private String buildPayload(SendExpenseDetailsEmailRequest request, String authorizationHeader, String toEmail) {
        return """
                {"recipient":"%s","userId":%d,"startDate":"%s","endDate":"%s","subject":"%s","body":"%s","authorizationHeader":"%s"}
                """.formatted(
                escape(toEmail),
                request.getUserId(),
                request.getStartDate(),
                request.getEndDate(),
                escape(resolveSubject(request)),
                escape(resolveBody(request)),
                escape(authorizationHeader)
        ).trim();
    }

    private String escape(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
