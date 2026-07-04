package com.jayaram.report_automation_service.pdf;

public class PdfConstants {

    public static final String REPORT_TITLE = "Expense Report";
    public static final String[] TABLE_HEADERS = {
            "Expense Name",
            "Expense Date",
            "Amount",
            "Description",
            "Payment Method",
            "Expense Code"
    };
    public static final float[] COLUMN_WIDTHS = {3.6f, 1.8f, 1.4f, 3.2f, 1.8f, 2.8f};

    public static final int PAGE_MARGIN_LEFT = 24;
    public static final int PAGE_MARGIN_RIGHT = 24;
    public static final int PAGE_MARGIN_TOP = 36;
    public static final int PAGE_MARGIN_BOTTOM = 24;

    private PdfConstants() {
    }

}
