package com.jayaram.report_automation_service.service;

import com.jayaram.report_automation_service.dto.ExpenseDto;
import java.time.LocalDate;
import java.util.List;

public interface ExpensePdfService {

    byte[] generateExpenseReport(List<ExpenseDto> expenses, Long userId, LocalDate startDate, LocalDate endDate);

}
