package com.jayaram.report_automation_service.serviceImpl;

import com.jayaram.report_automation_service.dto.ExpenseDto;
import com.jayaram.report_automation_service.pdf.ExpensePdfGenerator;
import com.jayaram.report_automation_service.service.ExpensePdfService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ExpensePdfServiceImpl implements ExpensePdfService {

    private final ExpensePdfGenerator expensePdfGenerator;

    public ExpensePdfServiceImpl(ExpensePdfGenerator expensePdfGenerator) {
        this.expensePdfGenerator = expensePdfGenerator;
    }

    @Override
    public byte[] generateExpenseReport(List<ExpenseDto> expenses, Long userId, LocalDate startDate, LocalDate endDate) {
        return expensePdfGenerator.generate(expenses, userId, startDate, endDate);
    }

}
