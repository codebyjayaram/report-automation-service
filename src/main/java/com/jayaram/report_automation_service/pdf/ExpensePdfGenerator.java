package com.jayaram.report_automation_service.pdf;

import com.jayaram.report_automation_service.dto.ExpenseDto;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.PageSize;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ExpensePdfGenerator {

    private static final DateTimeFormatter TS_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DecimalFormat AMOUNT_FORMAT = new DecimalFormat("#,##0.00");

    private final PdfTableBuilder pdfTableBuilder;

    public ExpensePdfGenerator(PdfTableBuilder pdfTableBuilder) {
        this.pdfTableBuilder = pdfTableBuilder;
    }

    public byte[] generate(List<ExpenseDto> expenses, Long userId, LocalDate startDate, LocalDate endDate) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Document document = new Document(
                    PageSize.A4.rotate(),
                    PdfConstants.PAGE_MARGIN_LEFT,
                    PdfConstants.PAGE_MARGIN_RIGHT,
                    PdfConstants.PAGE_MARGIN_TOP,
                    PdfConstants.PAGE_MARGIN_BOTTOM
            );

            PdfWriter.getInstance(document, outputStream);
            document.open();

            document.add(PdfStyleUtil.paragraph(PdfConstants.REPORT_TITLE, PdfStyleUtil.titleFont(), 4f));
            document.add(PdfStyleUtil.paragraph(
                    "User ID: " + userId + " | Period: " + startDate + " to " + endDate,
                    PdfStyleUtil.subTitleFont(),
                    2f
            ));
            document.add(PdfStyleUtil.paragraph(
                    "Generated at: " + LocalDateTime.now().format(TS_FORMATTER),
                    PdfStyleUtil.subTitleFont(),
                    10f
            ));

            PdfPTable table = pdfTableBuilder.buildExpenseTable(expenses);
            document.add(table);

            document.add(buildSummaryTable(expenses));
            document.close();
            return outputStream.toByteArray();
        } catch (DocumentException ex) {
            throw new IllegalStateException("Failed to generate expense report PDF", ex);
        } catch (Exception ex) {
            throw new IllegalStateException("Unexpected error during PDF generation", ex);
        }
    }

    private PdfPTable buildSummaryTable(List<ExpenseDto> expenses) {
        BigDecimal total = expenses.stream()
                .map(ExpenseDto::getAmount)
                .filter(amount -> amount != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        PdfPTable summary = new PdfPTable(2);
        summary.setWidthPercentage(45);
        summary.setHorizontalAlignment(Element.ALIGN_RIGHT);
        summary.getDefaultCell().setBorder(0);

        summary.addCell(PdfStyleUtil.summaryCell("Total Expenses", PdfStyleUtil.titleFont(), Element.ALIGN_LEFT));
        summary.addCell(PdfStyleUtil.summaryCell("INR " + AMOUNT_FORMAT.format(total), PdfStyleUtil.titleFont(), Element.ALIGN_RIGHT));
        return summary;
    }

}
