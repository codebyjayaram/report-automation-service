package com.jayaram.report_automation_service.serviceImpl;

import com.jayaram.report_automation_service.exception.EmailSendException;
import com.jayaram.report_automation_service.exception.PdfGenerationException;
import com.jayaram.report_automation_service.model.EmailEventEntity;
import com.jayaram.report_automation_service.service.DocumentService;
import com.jayaram.report_automation_service.service.EmailService;
import jakarta.mail.MessagingException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final JavaMailSender mailSender;
    private final DocumentService documentService;

    @Value("${app.email.from:}")
    private String fromAddress;

    public EmailServiceImpl(JavaMailSender mailSender, DocumentService documentService) {
        this.mailSender = mailSender;
        this.documentService = documentService;
    }

    @Override
    public String sendEmail(EmailEventEntity event) {
        validateEvent(event);

        Long userId = event.getUserId();
        LocalDate startDate = event.getStartDate();
        LocalDate endDate = event.getEndDate();
        String toEmail = event.getRecipient().trim();
        String subject = StringUtils.hasText(event.getSubject())
                ? event.getSubject()
                : "Expense Report (" + startDate + " to " + endDate + ")";
        String body = StringUtils.hasText(event.getBody())
                ? event.getBody()
                : "Please find attached your expense report PDF.";
        String attachmentFileName = "expense-report-" + userId + "-" + startDate + "-to-" + endDate + ".pdf";

        log.info("Sending email for eventId={}, recipient={}, userId={}", event.getEventId(), toEmail, userId);

        byte[] pdf;
        try {
            pdf = documentService.generateExpenseReportPdf(userId, startDate, endDate, event.getAuthorizationHeader());
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new PdfGenerationException("Failed to generate expense PDF", ex);
        }

        if (pdf == null || pdf.length == 0) {
            throw new PdfGenerationException("Generated PDF is empty");
        }

        try {
            var mimeMessage = mailSender.createMimeMessage();
            var helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
            helper.setFrom(resolveFromAddress().orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Email 'from' address not configured. Set app.email.from or spring.mail.username."
            )));
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(body, false);
            helper.addAttachment(attachmentFileName, new ByteArrayResource(pdf), "application/pdf");

            mailSender.send(mimeMessage);
            log.info("Email sent successfully: eventId={}, recipient={}, attachment={}",
                    event.getEventId(), toEmail, attachmentFileName);
            return toEmail;
        } catch (MailException | MessagingException ex) {
            throw new EmailSendException("Failed to send email", ex);
        }
    }

    private Optional<String> resolveFromAddress() {
        if (StringUtils.hasText(fromAddress)) {
            return Optional.of(fromAddress.trim());
        }
        if (mailSender instanceof JavaMailSenderImpl impl && StringUtils.hasText(impl.getUsername())) {
            return Optional.of(impl.getUsername().trim());
        }
        return Optional.empty();
    }

    private void validateEvent(EmailEventEntity event) {
        if (event == null) {
            throw new IllegalArgumentException("Email event must not be null");
        }
        if (!StringUtils.hasText(event.getRecipient())) {
            throw new IllegalArgumentException("Email recipient must not be blank");
        }
        if (event.getUserId() == null) {
            throw new IllegalArgumentException("Email event userId must not be null");
        }
        if (event.getStartDate() == null || event.getEndDate() == null) {
            throw new IllegalArgumentException("Email event startDate and endDate must not be null");
        }
        if (event.getStartDate().isAfter(event.getEndDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "startDate must be before or equal to endDate");
        }
        if (!StringUtils.hasText(event.getAuthorizationHeader())) {
            throw new IllegalArgumentException("Authorization header must not be blank");
        }
    }
}
