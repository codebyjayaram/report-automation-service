package com.jayaram.report_automation_service.service;

import java.time.LocalDate;

public interface DocumentService {

    byte[] generateExpenseReportPdf(Long userId, LocalDate startDate, LocalDate endDate, String authorizationHeader);

}
