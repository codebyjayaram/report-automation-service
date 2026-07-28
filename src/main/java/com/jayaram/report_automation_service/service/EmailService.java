package com.jayaram.report_automation_service.service;

import com.jayaram.report_automation_service.model.EmailEventEntity;

public interface EmailService {

    String sendEmail(EmailEventEntity event);
}
