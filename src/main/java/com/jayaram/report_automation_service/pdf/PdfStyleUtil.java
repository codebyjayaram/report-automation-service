package com.jayaram.report_automation_service.pdf;

import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import java.awt.Color;

public final class PdfStyleUtil {

    private PdfStyleUtil() {
    }

    public static Font titleFont() {
        return FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, Color.BLACK);
    }

    public static Font subTitleFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
    }

    public static Font headerFont() {
        return FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
    }

    public static Font rowFont() {
        return FontFactory.getFont(FontFactory.HELVETICA, 9, Color.BLACK);
    }

    public static Paragraph paragraph(String value, Font font, float spacingAfter) {
        Paragraph paragraph = new Paragraph(value, font);
        paragraph.setSpacingAfter(spacingAfter);
        return paragraph;
    }

    public static PdfPCell headerCell(String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, headerFont()));
        cell.setHorizontalAlignment(PdfPCell.ALIGN_CENTER);
        cell.setVerticalAlignment(PdfPCell.ALIGN_MIDDLE);
        cell.setPadding(7f);
        cell.setBackgroundColor(new Color(26, 76, 141));
        cell.setBorderColor(new Color(210, 210, 210));
        return cell;
    }

    public static PdfPCell bodyCell(String text, int horizontalAlignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, rowFont()));
        cell.setHorizontalAlignment(horizontalAlignment);
        cell.setVerticalAlignment(PdfPCell.ALIGN_MIDDLE);
        cell.setPadding(6f);
        cell.setBorderColor(new Color(225, 225, 225));
        cell.setUseAscender(true);
        cell.setUseDescender(true);
        cell.setNoWrap(false);
        return cell;
    }

    public static PdfPCell summaryCell(String text, Font font, int horizontalAlignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(horizontalAlignment);
        cell.setVerticalAlignment(PdfPCell.ALIGN_MIDDLE);
        cell.setPadding(8f);
        cell.setBorder(Rectangle.NO_BORDER);
        return cell;
    }

}
