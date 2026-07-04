package com.jayaram.report_automation_service.controller;

import com.jayaram.report_automation_service.dto.SendEmailResponse;
import com.jayaram.report_automation_service.dto.SendExpenseDetailsEmailRequest;
import com.jayaram.report_automation_service.service.EmailService;
import jakarta.validation.Valid;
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

    private final EmailService emailService;

    public EmailController(EmailService emailService) {
        this.emailService = emailService;
    }

    @PostMapping("/sendemailforexpensedetails")
    public ResponseEntity<SendEmailResponse> sendEmailForExpenseDetails(
            @Valid @RequestBody SendExpenseDetailsEmailRequest request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader
    ) {
        log.debug("sendEmailForExpenseDetails request received: userId={}", request.getUserId());

        String toEmail = emailService.sendEmailForExpenseDetails(request, authorizationHeader);

        String attachmentFileName = "expense-report-" + request.getUserId()
                + "-" + request.getStartDate() + "-to-" + request.getEndDate() + ".pdf";
        return ResponseEntity.accepted().body(new SendEmailResponse(
                "Email request accepted",
                toEmail,
                attachmentFileName
        ));
    }
}
