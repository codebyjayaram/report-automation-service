package com.jayaram.report_automation_service.service;

import com.jayaram.report_automation_service.dto.SendExpenseDetailsEmailRequest;

public interface EmailService {

    String sendEmailForExpenseDetails(SendExpenseDetailsEmailRequest request, String authorizationHeader);
}
