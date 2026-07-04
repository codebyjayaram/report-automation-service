package com.jayaram.report_automation_service.serviceImpl;

import com.jayaram.report_automation_service.dto.SendExpenseDetailsEmailRequest;
import com.jayaram.report_automation_service.exception.EmailSendException;
import com.jayaram.report_automation_service.exception.PdfGenerationException;
import com.jayaram.report_automation_service.security.AuthenticatedUserPrincipal;
import com.jayaram.report_automation_service.service.DocumentService;
import org.springframework.stereotype.Service;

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
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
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
    public String sendEmailForExpenseDetails(SendExpenseDetailsEmailRequest request, String authorizationHeader) {
        validateDateRange(request.getStartDate(), request.getEndDate());

        String toEmail = resolveAuthenticatedEmail();

        Long userId = request.getUserId();
        LocalDate startDate = request.getStartDate();
        LocalDate endDate = request.getEndDate();

        String attachmentFileName = "expense-report-" + userId + "-" + startDate + "-to-" + endDate + ".pdf";
        String subject = (request.getSubject() == null || request.getSubject().isBlank())
                ? "Expense Report (" + startDate + " to " + endDate + ")"
                : request.getSubject();
        String body = (request.getBody() == null || request.getBody().isBlank())
                ? "Please find attached your expense report PDF."
                : request.getBody();

        log.info("Sending expense report email: to={}, userId={}, startDate={}, endDate={}", toEmail, userId,
                startDate, endDate);

        byte[] pdf;
        try {
            pdf = documentService.generateExpenseReportPdf(userId, startDate, endDate, authorizationHeader);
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

            String resolvedFrom = resolveFromAddress()
                    .orElseThrow(() -> new ResponseStatusException(
                            org.springframework.http.HttpStatus.BAD_REQUEST,
                            "Email 'from' address not configured. Set app.email.from or spring.mail.username."
                    ));
            helper.setFrom(resolvedFrom);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(body, false);
            helper.addAttachment(attachmentFileName, new ByteArrayResource(pdf), "application/pdf");

            mailSender.send(mimeMessage);
            log.info("Expense report email sent: to={}, attachment={}, pdfBytes={}", toEmail,
                    attachmentFileName, pdf.length);
            return toEmail;
        } catch (MailException | MessagingException ex) {
            throw new EmailSendException("Failed to send email", ex);
        }
    }

    private String resolveAuthenticatedEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthenticated");
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof AuthenticatedUserPrincipal userPrincipal) {
            String email = userPrincipal.getEmail();
            if (email != null && !email.isBlank()) {
                return email.trim();
            }
        }

        if (principal instanceof UserDetails userDetails) {
            String username = userDetails.getUsername();
            if (username != null && username.contains("@")) {
                return username.trim();
            }
        }

        if (principal instanceof String text && text.contains("@")) {
            return text.trim();
        }

        String name = authentication.getName();
        if (name != null && name.contains("@")) {
            return name.trim();
        }

        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user email not available in token");
    }

    private Optional<String> resolveFromAddress() {
        if (fromAddress != null && !fromAddress.isBlank()) {
            return Optional.of(fromAddress.trim());
        }
        if (mailSender instanceof JavaMailSenderImpl impl) {
            String username = impl.getUsername();
            if (username != null && !username.isBlank()) {
                return Optional.of(username.trim());
            }
        }
        return Optional.empty();
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "startDate must be before or equal to endDate"
            );
        }
    }
}
