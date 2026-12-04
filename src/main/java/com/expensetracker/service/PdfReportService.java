
package com.expensetracker.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.expensetracker.dto.AnalyticsDto;
import com.expensetracker.dto.BudgetSummaryDto;
import com.expensetracker.dto.FinancialReportDto;
import com.expensetracker.dto.api.ExpenseResponse;
import com.expensetracker.dto.api.IncomeResponse;
import com.expensetracker.entity.User;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PdfReportService {

    private final ExpenseService expenseService;
    private final IncomeService incomeService;
    private final AnalyticsService analyticsService;
    private final BudgetService budgetService;

    // ==========================================
    // BRANDING
    // ==========================================

    private static final String BRAND_NAME = "FinTrack";

    private static final String BRAND_TAGLINE =
            "Financial Clarity. Smarter Decisions.";

    // ==========================================
    // REPORT COLORS
    // ==========================================

    private static final Color NAVY = new Color(20, 44, 73);
    private static final Color BLUE = new Color(37, 99, 235);
    private static final Color GREEN = new Color(21, 128, 61);
    private static final Color RED = new Color(220, 38, 38);
    private static final Color ORANGE = new Color(180, 83, 9);
    private static final Color GRAY = new Color(100, 116, 139);
    private static final Color DARK = new Color(30, 41, 59);
    private static final Color LIGHT = new Color(241, 245, 249);
    private static final Color BORDER = new Color(226, 232, 240);
    private static final Color WHITE = Color.WHITE;

    // ==========================================
    // DATE FORMATS
    // ==========================================

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern(
                    "dd MMM yyyy", Locale.ENGLISH
            );

    private static final DateTimeFormatter PERIOD_FORMAT =
            DateTimeFormatter.ofPattern(
                    "MMMM yyyy", Locale.ENGLISH
            );

    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern(
                    "dd MMM yyyy, hh:mm a", Locale.ENGLISH
            );

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public PdfReportService(
            ExpenseService expenseService,
            IncomeService incomeService,
            AnalyticsService analyticsService,
            BudgetService budgetService
    ) {
        this.expenseService = expenseService;
        this.incomeService = incomeService;
        this.analyticsService = analyticsService;
        this.budgetService = budgetService;
    }

    // ==========================================
    // GENERATE MONTHLY FINANCIAL REPORT
    // ==========================================

    @Transactional(readOnly = true)
    public byte[] generateMonthlyReport(
            User user,
            int month,
            int year
    ) {

        YearMonth period = YearMonth.of(year, month);

        FinancialReportDto report =
                collectReportData(user, period);

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        Document document = new Document(
                PageSize.A4,
                36,
                36,
                36,
                50
        );

        try {

            PdfWriter writer =
                    PdfWriter.getInstance(document, output);

            writer.setPageEvent(new ReportFooter());

            document.addTitle(
                    BRAND_NAME + " | Monthly Financial Report"
            );

            document.addAuthor(BRAND_NAME);

            document.addSubject(
                    "Financial Report - "
                    + period.format(PERIOD_FORMAT)
            );

            document.addCreator(
                    "FinTrack Report Engine"
            );

            document.open();

            addReportHeader(document, report);

            addFinancialSummary(document, report);

            addFinancialHealth(document, report);

            addExpenseBreakdown(document, report);

            addIncomeBreakdown(document, report);

            addExpenseTransactions(document, report);

            addIncomeTransactions(document, report);

            addBudgetOverview(document, report);

            addClosingNote(document);

        } catch (DocumentException exception) {

            throw new IllegalStateException(
                    "Unable to generate financial PDF report",
                    exception
            );

        } finally {

            if (document.isOpen()) {
                document.close();
            }
        }

        return output.toByteArray();
    }

    // ==========================================
    // COLLECT USER-SPECIFIC FINANCIAL DATA
    // ==========================================

    private FinancialReportDto collectReportData(
            User user,
            YearMonth period
    ) {

        LocalDate startDate = period.atDay(1);

        LocalDate endDate = period.atEndOfMonth();

        AnalyticsDto analytics =
                analyticsService.getAnalytics(
                        user,
                        period.getMonthValue(),
                        period.getYear()
                );

        List<ExpenseResponse> expenses =
                expenseService.getAllExpenses(user)
                        .stream()
                        .filter(expense ->
                                isWithinPeriod(
                                        expense.getDate(),
                                        startDate,
                                        endDate
                                )
                        )
                        .map(ExpenseResponse::from)
                        .toList();

        List<IncomeResponse> incomes =
                incomeService.getAllIncomes(user)
                        .stream()
                        .filter(income ->
                                isWithinPeriod(
                                        income.getDate(),
                                        startDate,
                                        endDate
                                )
                        )
                        .map(IncomeResponse::from)
                        .toList();

        List<BudgetSummaryDto> budgets =
                budgetService.getBudgetSummaries(
                        user,
                        period.getMonthValue(),
                        period.getYear()
                );

        return new FinancialReportDto(
                user.getName(),
                period,
                LocalDateTime.now(),
                analytics,
                expenses,
                incomes,
                budgets
        );
    }

    // ==========================================
    // PROFESSIONAL REPORT HEADER
    // ==========================================

    private void addReportHeader(
            Document document,
            FinancialReportDto report
    ) throws DocumentException {

        PdfPTable banner = new PdfPTable(1);

        banner.setWidthPercentage(100);
        banner.setKeepTogether(true);
        banner.setSpacingAfter(12);

        PdfPCell bannerCell = new PdfPCell();

        bannerCell.setBackgroundColor(NAVY);
        bannerCell.setBorder(PdfPCell.NO_BORDER);
        bannerCell.setPadding(18);

        Paragraph brand = new Paragraph(
                BRAND_NAME,
                font(27, Font.BOLD, WHITE)
        );

        brand.setLeading(32);

        Paragraph subtitle = new Paragraph(
                BRAND_TAGLINE,
                font(10, Font.NORMAL, WHITE)
        );

        subtitle.setLeading(14);
        subtitle.setSpacingBefore(3);

        bannerCell.addElement(brand);
        bannerCell.addElement(subtitle);

        banner.addCell(bannerCell);

        document.add(banner);

        Paragraph title = new Paragraph(
                "Monthly Financial Report",
                font(20, Font.BOLD, NAVY)
        );

        title.setLeading(26);
        title.setSpacingAfter(8);

        document.add(title);

        Paragraph preparedFor = new Paragraph(
                "Prepared for: " + safeText(report.userName()),
                font(11, Font.BOLD, DARK)
        );

        preparedFor.setLeading(15);

        document.add(preparedFor);

        Paragraph reportingPeriod = new Paragraph(
                "Reporting period: "
                        + report.reportingPeriod()
                                .format(PERIOD_FORMAT),
                font(10, Font.NORMAL, GRAY)
        );

        reportingPeriod.setLeading(14);

        document.add(reportingPeriod);

        Paragraph generatedOn = new Paragraph(
                "Generated on: "
                        + report.generatedAt()
                                .format(TIMESTAMP_FORMAT),
                font(10, Font.NORMAL, GRAY)
        );

        generatedOn.setLeading(14);
        generatedOn.setSpacingAfter(8);

        document.add(generatedOn);
    }

    // ==========================================
    // 1. FINANCIAL SUMMARY
    // ==========================================

    private void addFinancialSummary(
            Document document,
            FinancialReportDto report
    ) throws DocumentException {

        AnalyticsDto analytics = report.analytics();

        PdfPTable table = new PdfPTable(2);

        table.setWidthPercentage(100);
        table.setSpacingBefore(10);
        table.setSpacingAfter(5);
        table.setKeepTogether(true);

        addSectionHeading(
                table,
                "1. Financial Summary"
        );

        addMetricCell(
                table,
                "TOTAL INCOME",
                money(analytics.totalIncome()),
                GREEN
        );

        addMetricCell(
                table,
                "TOTAL EXPENSES",
                money(analytics.totalExpenses()),
                RED
        );

        addMetricCell(
                table,
                "NET SAVINGS",
                money(analytics.netSavings()),
                analytics.netSavings().signum() < 0
                        ? RED
                        : GREEN
        );

        addMetricCell(
                table,
                "SAVINGS RATE",
                percentage(analytics.savingsRate()),
                BLUE
        );

        addMetricCell(
                table,
                "EXPENSE TRANSACTIONS",
                String.valueOf(analytics.expenseCount()),
                NAVY
        );

        addMetricCell(
                table,
                "INCOME TRANSACTIONS",
                String.valueOf(analytics.incomeCount()),
                NAVY
        );

        document.add(table);
    }

    // ==========================================
    // 2. FINANCIAL HEALTH
    // ==========================================

    private void addFinancialHealth(
            Document document,
            FinancialReportDto report
    ) throws DocumentException {

        AnalyticsDto analytics = report.analytics();

        PdfPTable table = createTable(
                "2. Financial Health",
                new float[]{2, 3},
                "Financial Indicator",
                "Result"
        );

        table.setKeepTogether(true);

        addDataCell(
                table,
                "Financial status",
                0,
                Element.ALIGN_LEFT
        );

        addDataCell(
                table,
                formatStatus(analytics.financialStatus()),
                0,
                Element.ALIGN_LEFT,
                statusColor(analytics.financialStatus())
        );

        addDataCell(
                table,
                "Average daily spending",
                1,
                Element.ALIGN_LEFT
        );

        addDataCell(
                table,
                money(analytics.averageDailySpending()),
                1,
                Element.ALIGN_RIGHT
        );

        addDataCell(
                table,
                "Highest spending category",
                2,
                Element.ALIGN_LEFT
        );

        addDataCell(
                table,
                analytics.highestSpendingCategory(),
                2,
                Element.ALIGN_LEFT
        );

        addDataCell(
                table,
                "Highest category amount",
                3,
                Element.ALIGN_LEFT
        );

        addDataCell(
                table,
                money(analytics.highestCategoryAmount()),
                3,
                Element.ALIGN_RIGHT
        );

        document.add(table);
    }

    // ==========================================
    // 3. EXPENSE BREAKDOWN
    // ==========================================

    private void addExpenseBreakdown(
            Document document,
            FinancialReportDto report
    ) throws DocumentException {

        addCategoryTable(
                document,
                "3. Expense Breakdown",
                report.analytics().categoryExpenses(),
                report.analytics().totalExpenses(),
                "No expense records for this period."
        );
    }

    // ==========================================
    // 4. INCOME BREAKDOWN
    // ==========================================

    private void addIncomeBreakdown(
            Document document,
            FinancialReportDto report
    ) throws DocumentException {

        addCategoryTable(
                document,
                "4. Income Breakdown",
                report.analytics().incomeSources(),
                report.analytics().totalIncome(),
                "No income records for this period."
        );
    }

    // ==========================================
    // COMMON CATEGORY TABLE
    // ==========================================

    private void addCategoryTable(
            Document document,
            String sectionTitle,
            Map<String, BigDecimal> categories,
            BigDecimal total,
            String emptyMessage
    ) throws DocumentException {

        PdfPTable table = createTable(
                sectionTitle,
                new float[]{3, 2, 2},
                "Category",
                "Amount",
                "Share"
        );

        if (categories == null || categories.isEmpty()) {

            addEmptyRow(
                    table,
                    emptyMessage,
                    3
            );

        } else {

            int row = 0;

            for (Map.Entry<String, BigDecimal> entry
                    : categories.entrySet()) {

                BigDecimal amount = entry.getValue();

                BigDecimal share =
                        calculatePercentage(amount, total);

                addDataCell(
                        table,
                        entry.getKey(),
                        row,
                        Element.ALIGN_LEFT
                );

                addDataCell(
                        table,
                        money(amount),
                        row,
                        Element.ALIGN_RIGHT
                );

                addDataCell(
                        table,
                        percentage(share),
                        row,
                        Element.ALIGN_RIGHT
                );

                row++;
            }
        }

        document.add(table);
    }

    // ==========================================
    // 5. EXPENSE TRANSACTIONS
    // ==========================================

    private void addExpenseTransactions(
            Document document,
            FinancialReportDto report
    ) throws DocumentException {

        PdfPTable table = createTable(
                "5. Expense Transactions",
                new float[]{2, 3, 2, 2, 2.5f},
                "Date",
                "Title",
                "Category",
                "Payment",
                "Amount"
        );

        if (report.expenses().isEmpty()) {

            addEmptyRow(
                    table,
                    "No expenses found for this month.",
                    5
            );

        } else {

            int row = 0;

            for (ExpenseResponse expense
                    : report.expenses()) {

                addDataCell(
                        table,
                        formatDate(expense.date()),
                        row,
                        Element.ALIGN_LEFT
                );

                addDataCell(
                        table,
                        expense.title(),
                        row,
                        Element.ALIGN_LEFT
                );

                addDataCell(
                        table,
                        expense.category(),
                        row,
                        Element.ALIGN_LEFT
                );

                addDataCell(
                        table,
                        expense.paymentMethod(),
                        row,
                        Element.ALIGN_LEFT
                );

                addDataCell(
                        table,
                        money(expense.amount()),
                        row,
                        Element.ALIGN_RIGHT,
                        RED
                );

                row++;
            }
        }

        addTotalRow(
                table,
                "Total Expenses",
                money(report.analytics().totalExpenses()),
                5,
                RED
        );

        document.add(table);
    }

    // ==========================================
    // 6. INCOME TRANSACTIONS
    // ==========================================

    private void addIncomeTransactions(
            Document document,
            FinancialReportDto report
    ) throws DocumentException {

        PdfPTable table = createTable(
                "6. Income Transactions",
                new float[]{2, 2.5f, 2, 3, 2.5f},
                "Date",
                "Source",
                "Category",
                "Description",
                "Amount"
        );

        if (report.incomes().isEmpty()) {

            addEmptyRow(
                    table,
                    "No income records found for this month.",
                    5
            );

        } else {

            int row = 0;

            for (IncomeResponse income
                    : report.incomes()) {

                addDataCell(
                        table,
                        formatDate(income.date()),
                        row,
                        Element.ALIGN_LEFT
                );

                addDataCell(
                        table,
                        income.source(),
                        row,
                        Element.ALIGN_LEFT
                );

                addDataCell(
                        table,
                        income.category(),
                        row,
                        Element.ALIGN_LEFT
                );

                addDataCell(
                        table,
                        income.description(),
                        row,
                        Element.ALIGN_LEFT
                );

                addDataCell(
                        table,
                        money(income.amount()),
                        row,
                        Element.ALIGN_RIGHT,
                        GREEN
                );

                row++;
            }
        }

        addTotalRow(
                table,
                "Total Income",
                money(report.analytics().totalIncome()),
                5,
                GREEN
        );

        document.add(table);
    }

    // ==========================================
    // 7. BUDGET OVERVIEW
    // ==========================================

    private void addBudgetOverview(
            Document document,
            FinancialReportDto report
    ) throws DocumentException {

        PdfPTable table = createTable(
                "7. Budget Overview",
                new float[]{2, 2.3f, 2.3f, 2.3f, 1.5f, 2},
                "Category",
                "Budget",
                "Spent",
                "Remaining",
                "Used",
                "Status"
        );

        if (report.budgets().isEmpty()) {

            addEmptyRow(
                    table,
                    "No budgets configured for this month.",
                    6
            );

        } else {

            int row = 0;

            for (BudgetSummaryDto budget
                    : report.budgets()) {

                addDataCell(
                        table,
                        budget.category(),
                        row,
                        Element.ALIGN_LEFT
                );

                addDataCell(
                        table,
                        money(budget.budgetAmount()),
                        row,
                        Element.ALIGN_RIGHT
                );

                addDataCell(
                        table,
                        money(budget.spentAmount()),
                        row,
                        Element.ALIGN_RIGHT
                );

                addDataCell(
                        table,
                        money(budget.remainingAmount()),
                        row,
                        Element.ALIGN_RIGHT,
                        budget.remainingAmount().signum() < 0
                                ? RED
                                : GREEN
                );

                addDataCell(
                        table,
                        percentage(budget.utilization()),
                        row,
                        Element.ALIGN_RIGHT
                );

                addDataCell(
                        table,
                        formatStatus(budget.status()),
                        row,
                        Element.ALIGN_LEFT,
                        statusColor(budget.status())
                );

                row++;
            }
        }

        document.add(table);
    }

    // ==========================================
    // CLOSING NOTE
    // ==========================================

    private void addClosingNote(
            Document document
    ) throws DocumentException {

        Paragraph note = new Paragraph(
                "This report is automatically generated "
                        + "from your recorded financial transactions. "
                        + "It is intended for personal financial "
                        + "tracking and planning.",
                font(9, Font.ITALIC, GRAY)
        );

        note.setLeading(13);
        note.setSpacingBefore(12);
        note.setKeepTogether(true);

        document.add(note);
    }

    // ==========================================
    // SECTION HEADING
    // ==========================================

    private void addSectionHeading(
            PdfPTable table,
            String title
    ) {

        PdfPCell cell = new PdfPCell(
                new Phrase(
                        title,
                        font(14, Font.BOLD, NAVY)
                )
        );

        cell.setColspan(table.getNumberOfColumns());
        cell.setBorder(PdfPCell.NO_BORDER);

        cell.setPaddingTop(5);
        cell.setPaddingBottom(9);
        cell.setPaddingLeft(0);
        cell.setPaddingRight(0);

        cell.setUseAscender(true);
        cell.setUseDescender(true);

        table.addCell(cell);
    }

    // ==========================================
    // CREATE PROFESSIONAL TABLE
    // ==========================================

    private PdfPTable createTable(
            String sectionTitle,
            float[] widths,
            String... headers
    ) throws DocumentException {

        PdfPTable table = new PdfPTable(widths);

        table.setWidthPercentage(100);
        table.setSpacingBefore(10);
        table.setSpacingAfter(5);

        table.setSplitRows(true);
        table.setSplitLate(false);

        addSectionHeading(
                table,
                sectionTitle
        );

        for (String header : headers) {

            PdfPCell cell = new PdfPCell(
                    new Phrase(
                            header,
                            font(9, Font.BOLD, WHITE)
                    )
            );

            cell.setBackgroundColor(NAVY);
            cell.setBorderColor(NAVY);

            cell.setPadding(8);

            cell.setUseAscender(true);
            cell.setUseDescender(true);

            cell.setVerticalAlignment(
                    Element.ALIGN_MIDDLE
            );

            table.addCell(cell);
        }

        // Repeat section title and column headers
        // on subsequent pages.

        table.setHeaderRows(2);

        return table;
    }

    // ==========================================
    // FINANCIAL METRIC CARD
    // ==========================================

    private void addMetricCell(
            PdfPTable table,
            String label,
            String value,
            Color valueColor
    ) {

        PdfPCell cell = new PdfPCell();

        cell.setBackgroundColor(LIGHT);
        cell.setBorderColor(WHITE);
        cell.setBorderWidth(3);
        cell.setPadding(10);

        Paragraph labelParagraph = new Paragraph(
                label,
                font(9, Font.BOLD, GRAY)
        );

        labelParagraph.setLeading(12);

        Paragraph valueParagraph = new Paragraph(
                value,
                font(16, Font.BOLD, valueColor)
        );

        valueParagraph.setLeading(21);
        valueParagraph.setSpacingBefore(4);

        cell.addElement(labelParagraph);
        cell.addElement(valueParagraph);

        table.addCell(cell);
    }

    // ==========================================
    // STANDARD DATA CELL
    // ==========================================

    private void addDataCell(
            PdfPTable table,
            String value,
            int row,
            int alignment
    ) {

        addDataCell(
                table,
                value,
                row,
                alignment,
                DARK
        );
    }

    // ==========================================
    // COLORED DATA CELL
    // ==========================================

    private void addDataCell(
            PdfPTable table,
            String value,
            int row,
            int alignment,
            Color textColor
    ) {

        PdfPCell cell = new PdfPCell(
                new Phrase(
                        safeText(value),
                        font(8, Font.NORMAL, textColor)
                )
        );

        cell.setBackgroundColor(
                row % 2 == 0
                        ? WHITE
                        : LIGHT
        );

        cell.setBorderColor(BORDER);
        cell.setPadding(6);

        cell.setUseAscender(true);
        cell.setUseDescender(true);

        cell.setHorizontalAlignment(alignment);

        cell.setVerticalAlignment(
                Element.ALIGN_MIDDLE
        );

        table.addCell(cell);
    }

    // ==========================================
    // EMPTY TABLE MESSAGE
    // ==========================================

    private void addEmptyRow(
            PdfPTable table,
            String message,
            int columns
    ) {

        PdfPCell cell = new PdfPCell(
                new Phrase(
                        message,
                        font(10, Font.ITALIC, GRAY)
                )
        );

        cell.setColspan(columns);

        cell.setBackgroundColor(LIGHT);
        cell.setBorderColor(BORDER);

        cell.setPadding(10);

        cell.setUseAscender(true);
        cell.setUseDescender(true);

        cell.setHorizontalAlignment(
                Element.ALIGN_CENTER
        );

        table.addCell(cell);
    }

    // ==========================================
    // TOTAL ROW
    // ==========================================

    private void addTotalRow(
            PdfPTable table,
            String label,
            String value,
            int columns,
            Color color
    ) {

        PdfPCell labelCell = new PdfPCell(
                new Phrase(
                        label,
                        font(10, Font.BOLD, NAVY)
                )
        );

        labelCell.setColspan(columns - 1);

        labelCell.setBackgroundColor(LIGHT);
        labelCell.setBorderColor(BORDER);
        labelCell.setPadding(9);

        labelCell.setUseAscender(true);
        labelCell.setUseDescender(true);

        table.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(
                new Phrase(
                        value,
                        font(9, Font.BOLD, color)
                )
        );

        valueCell.setBackgroundColor(LIGHT);
        valueCell.setBorderColor(BORDER);
        valueCell.setPadding(9);

        valueCell.setUseAscender(true);
        valueCell.setUseDescender(true);

        valueCell.setHorizontalAlignment(
                Element.ALIGN_RIGHT
        );

        table.addCell(valueCell);
    }

    // ==========================================
    // FONT HELPER
    // ==========================================

    private static Font font(
            float size,
            int style,
            Color color
    ) {

        return FontFactory.getFont(
                FontFactory.HELVETICA,
                size,
                style,
                color
        );
    }

    // ==========================================
    // FORMAT MONEY
    // ==========================================

    private String money(BigDecimal amount) {

        BigDecimal value =
                amount == null
                        ? BigDecimal.ZERO
                        : amount;

        return "INR " + String.format(
                Locale.US,
                "%,.2f",
                value
        );
    }

    // ==========================================
    // FORMAT PERCENTAGE
    // ==========================================

    private String percentage(BigDecimal value) {

        if (value == null) {
            return "0.00%";
        }

        return value.setScale(
                2,
                RoundingMode.HALF_UP
        ).toPlainString() + "%";
    }

    // ==========================================
    // CALCULATE CATEGORY PERCENTAGE
    // ==========================================

    private BigDecimal calculatePercentage(
            BigDecimal amount,
            BigDecimal total
    ) {

        if (amount == null
                || total == null
                || total.signum() <= 0) {

            return BigDecimal.ZERO;
        }

        return amount
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        total,
                        2,
                        RoundingMode.HALF_UP
                );
    }

    // ==========================================
    // CHECK REPORTING DATE RANGE
    // ==========================================

    private boolean isWithinPeriod(
            LocalDate date,
            LocalDate start,
            LocalDate end
    ) {

        return date != null
                && !date.isBefore(start)
                && !date.isAfter(end);
    }

    // ==========================================
    // FORMAT DATE
    // ==========================================

    private String formatDate(LocalDate date) {

        return date == null
                ? "-"
                : date.format(DATE_FORMAT);
    }

    // ==========================================
    // HANDLE EMPTY TEXT
    // ==========================================

    private String safeText(String value) {

        return value == null || value.isBlank()
                ? "-"
                : value;
    }

    // ==========================================
    // FORMAT FINANCIAL STATUS
    // ==========================================

    private String formatStatus(String status) {

        return safeText(status)
                .replace("_", " ");
    }

    // ==========================================
    // FINANCIAL STATUS COLORS
    // ==========================================

    private Color statusColor(String status) {

        if (status == null) {
            return GRAY;
        }

        return switch (status) {

            case "SAFE",
                 "HEALTHY" -> GREEN;

            case "WARNING",
                 "MODERATE",
                 "NEEDS_ATTENTION" -> ORANGE;

            case "EXCEEDED",
                 "LIMIT_REACHED",
                 "DEFICIT",
                 "NO_INCOME" -> RED;

            default -> GRAY;
        };
    }

    // ==========================================
    // PROFESSIONAL PAGE FOOTER
    // ==========================================

    private static class ReportFooter
            extends PdfPageEventHelper {

        @Override
        public void onEndPage(
                PdfWriter writer,
                Document document
        ) {

            Phrase footer = new Phrase(
                    BRAND_NAME
                            + " | Confidential Financial Report",
                    font(8, Font.NORMAL, GRAY)
            );

            ColumnText.showTextAligned(
                    writer.getDirectContent(),
                    Element.ALIGN_LEFT,
                    footer,
                    document.left(),
                    25,
                    0
            );

            Phrase pageNumber = new Phrase(
                    "Page " + writer.getPageNumber(),
                    font(8, Font.NORMAL, GRAY)
            );

            ColumnText.showTextAligned(
                    writer.getDirectContent(),
                    Element.ALIGN_RIGHT,
                    pageNumber,
                    document.right(),
                    25,
                    0
            );
        }
    }
}
