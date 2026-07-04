package com.jayaram.report_automation_service.pdf;

import com.jayaram.report_automation_service.dto.ExpenseDto;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.pdf.PdfPTable;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class PdfTableBuilder {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DecimalFormat AMOUNT_FORMAT = new DecimalFormat("#,##0.00");

    public PdfPTable buildExpenseTable(List<ExpenseDto> expenses) {
        PdfPTable table = new PdfPTable(PdfConstants.TABLE_HEADERS.length);
        table.setWidthPercentage(100);
        table.setSpacingBefore(8f);
        table.setSpacingAfter(12f);
        try {
            table.setWidths(PdfConstants.COLUMN_WIDTHS);
        } catch (DocumentException ex) {
            throw new IllegalStateException("Failed to set PDF table column widths", ex);
        }

        for (String header : PdfConstants.TABLE_HEADERS) {
            table.addCell(PdfStyleUtil.headerCell(header));
        }

        for (ExpenseDto expense : expenses) {
            table.addCell(PdfStyleUtil.bodyCell(nullSafe(expense.getExpenseName()), Element.ALIGN_LEFT));
            table.addCell(PdfStyleUtil.bodyCell(formatDate(expense), Element.ALIGN_CENTER));
            table.addCell(PdfStyleUtil.bodyCell(formatAmount(expense.getAmount()), Element.ALIGN_RIGHT));
            table.addCell(PdfStyleUtil.bodyCell(nullSafe(expense.getDescription()), Element.ALIGN_LEFT));
            table.addCell(PdfStyleUtil.bodyCell(nullSafe(expense.getPaymentMethod()), Element.ALIGN_CENTER));
            table.addCell(PdfStyleUtil.bodyCell(nullSafe(expense.getExpenseCode()), Element.ALIGN_LEFT));
        }

        if (expenses.isEmpty()) {
            table.addCell(PdfStyleUtil.bodyCell("No expenses found for the selected period.", Element.ALIGN_LEFT));
            for (int i = 1; i < PdfConstants.TABLE_HEADERS.length; i++) {
                table.addCell(PdfStyleUtil.bodyCell("", Element.ALIGN_LEFT));
            }
        }

        return table;
    }

    private String formatDate(ExpenseDto expense) {
        return expense.getExpenseDate() == null ? "" : expense.getExpenseDate().format(DATE_FORMATTER);
    }

    private String formatAmount(BigDecimal amount) {
        return amount == null ? "0.00" : AMOUNT_FORMAT.format(amount);
    }

    private String nullSafe(String value) {
        return value == null ? "" : value;
    }

}
