
package com.expensetracker.service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import com.expensetracker.dto.AnalyticsDto;
import com.expensetracker.dto.BudgetSummaryDto;
import com.expensetracker.entity.Expense;
import com.expensetracker.entity.Income;
import com.expensetracker.entity.User;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CsvReportService {

    private final ExpenseService expenseService;
    private final IncomeService incomeService;
    private final BudgetService budgetService;
    private final AnalyticsService analyticsService;

    private static final String NEW_LINE = "\r\n";

    // UTF-8 BOM for Microsoft Excel compatibility
    private static final String UTF8_BOM = "\uFEFF";

    public CsvReportService(
            ExpenseService expenseService,
            IncomeService incomeService,
            BudgetService budgetService,
            AnalyticsService analyticsService
    ) {
        this.expenseService = expenseService;
        this.incomeService = incomeService;
        this.budgetService = budgetService;
        this.analyticsService = analyticsService;
    }

    // ==========================================
    // 1. EXPENSE CSV REPORT
    // ==========================================

    public byte[] generateExpenseReport(
            User user,
            int month,
            int year
    ) {

        YearMonth period = YearMonth.of(year, month);

        LocalDate startDate = period.atDay(1);
        LocalDate endDate = period.atEndOfMonth();

        List<Expense> expenses =
                expenseService.getAllExpenses(user)
                        .stream()
                        .filter(expense ->
                                isWithinPeriod(
                                        expense.getDate(),
                                        startDate,
                                        endDate
                                )
                        )
                        .toList();

        StringBuilder csv = createCsv();

        appendRow(
                csv,
                "Transaction ID",
                "Date",
                "Title",
                "Category",
                "Payment Method",
                "Amount (INR)"
        );

        for (Expense expense : expenses) {

            appendRow(
                    csv,
                    expense.getId(),
                    expense.getDate(),
                    expense.getTitle(),
                    expense.getCategory(),
                    expense.getPaymentMethod(),
                    expense.getAmount()
            );
        }

        return toBytes(csv);
    }

    // ==========================================
    // 2. INCOME CSV REPORT
    // ==========================================

    public byte[] generateIncomeReport(
            User user,
            int month,
            int year
    ) {

        YearMonth period = YearMonth.of(year, month);

        LocalDate startDate = period.atDay(1);
        LocalDate endDate = period.atEndOfMonth();

        List<Income> incomes =
                incomeService.getAllIncomes(user)
                        .stream()
                        .filter(income ->
                                isWithinPeriod(
                                        income.getDate(),
                                        startDate,
                                        endDate
                                )
                        )
                        .toList();

        StringBuilder csv = createCsv();

        appendRow(
                csv,
                "Transaction ID",
                "Date",
                "Source",
                "Category",
                "Description",
                "Amount (INR)"
        );

        for (Income income : incomes) {

            appendRow(
                    csv,
                    income.getId(),
                    income.getDate(),
                    income.getSource(),
                    income.getCategory(),
                    income.getDescription(),
                    income.getAmount()
            );
        }

        return toBytes(csv);
    }

    // ==========================================
    // 3. BUDGET CSV REPORT
    // ==========================================

    public byte[] generateBudgetReport(
            User user,
            int month,
            int year
    ) {

        YearMonth period = YearMonth.of(year, month);

        List<BudgetSummaryDto> budgets =
                budgetService.getBudgetSummaries(
                        user,
                        period.getMonthValue(),
                        period.getYear()
                );

        StringBuilder csv = createCsv();

        appendRow(
                csv,
                "Budget ID",
                "Month",
                "Year",
                "Category",
                "Budget Amount (INR)",
                "Spent Amount (INR)",
                "Remaining Amount (INR)",
                "Utilization (%)",
                "Status"
        );

        for (BudgetSummaryDto budget : budgets) {

            appendRow(
                    csv,
                    budget.id(),
                    budget.month(),
                    budget.year(),
                    budget.category(),
                    budget.budgetAmount(),
                    budget.spentAmount(),
                    budget.remainingAmount(),
                    budget.utilization(),
                    formatStatus(budget.status())
            );
        }

        return toBytes(csv);
    }

    // ==========================================
    // 4. FINANCIAL SUMMARY CSV REPORT
    // ==========================================

    public byte[] generateSummaryReport(
            User user,
            int month,
            int year
    ) {

        YearMonth period = YearMonth.of(year, month);

        AnalyticsDto analytics =
                analyticsService.getAnalytics(
                        user,
                        period.getMonthValue(),
                        period.getYear()
                );

        StringBuilder csv = createCsv();

        appendRow(
                csv,
                "Section",
                "Financial Indicator",
                "Value",
                "Unit"
        );

        appendRow(
                csv,
                "Report Information",
                "Platform",
                "FinTrack",
                ""
        );

        appendRow(
                csv,
                "Report Information",
                "Tagline",
                "Financial Clarity. Smarter Decisions.",
                ""
        );

        appendRow(
                csv,
                "Report Information",
                "Prepared For",
                user.getName(),
                ""
        );

        appendRow(
                csv,
                "Report Information",
                "Reporting Period",
                period.toString(),
                ""
        );

        // Financial summary

        appendRow(
                csv,
                "Financial Summary",
                "Total Income",
                analytics.totalIncome(),
                "INR"
        );

        appendRow(
                csv,
                "Financial Summary",
                "Total Expenses",
                analytics.totalExpenses(),
                "INR"
        );

        appendRow(
                csv,
                "Financial Summary",
                "Net Savings",
                analytics.netSavings(),
                "INR"
        );

        appendRow(
                csv,
                "Financial Summary",
                "Savings Rate",
                analytics.savingsRate(),
                "%"
        );

        appendRow(
                csv,
                "Financial Summary",
                "Expense Transactions",
                analytics.expenseCount(),
                "Count"
        );

        appendRow(
                csv,
                "Financial Summary",
                "Income Transactions",
                analytics.incomeCount(),
                "Count"
        );

        // Financial health

        appendRow(
                csv,
                "Financial Health",
                "Financial Status",
                formatStatus(analytics.financialStatus()),
                ""
        );

        appendRow(
                csv,
                "Financial Health",
                "Average Daily Spending",
                analytics.averageDailySpending(),
                "INR"
        );

        appendRow(
                csv,
                "Financial Health",
                "Highest Spending Category",
                analytics.highestSpendingCategory(),
                ""
        );

        appendRow(
                csv,
                "Financial Health",
                "Highest Category Amount",
                analytics.highestCategoryAmount(),
                "INR"
        );

        // Category-wise expenses

        appendCategoryBreakdown(
                csv,
                "Expense Breakdown",
                analytics.categoryExpenses()
        );

        // Category-wise income

        appendCategoryBreakdown(
                csv,
                "Income Breakdown",
                analytics.incomeSources()
        );

        return toBytes(csv);
    }

    // ==========================================
    // CATEGORY BREAKDOWN HELPER
    // ==========================================

    private void appendCategoryBreakdown(
            StringBuilder csv,
            String section,
            Map<String, BigDecimal> categories
    ) {

        if (categories == null || categories.isEmpty()) {

            appendRow(
                    csv,
                    section,
                    "No Data",
                    "",
                    ""
            );

            return;
        }

        for (Map.Entry<String, BigDecimal> entry
                : categories.entrySet()) {

            appendRow(
                    csv,
                    section,
                    entry.getKey(),
                    entry.getValue(),
                    "INR"
            );
        }
    }

    // ==========================================
    // CREATE CSV WITH UTF-8 BOM
    // ==========================================

    private StringBuilder createCsv() {

        return new StringBuilder(UTF8_BOM);
    }

    // ==========================================
    // APPEND CSV ROW
    // ==========================================

    private void appendRow(
            StringBuilder csv,
            Object... values
    ) {

        for (int index = 0;
                index < values.length;
                index++) {

            if (index > 0) {
                csv.append(",");
            }

            csv.append(escapeCsv(values[index]));
        }

        csv.append(NEW_LINE);
    }

    // ==========================================
    // CSV ESCAPING AND INJECTION PROTECTION
    // ==========================================

    private String escapeCsv(Object value) {

        if (value == null) {
            return "\"\"";
        }

        // Preserve genuine financial numbers,
        // including negative savings and balances.

        if (value instanceof BigDecimal decimal) {
            return decimal.toPlainString();
        }

        if (value instanceof Number number) {
            return number.toString();
        }

        String text = value.toString();

        // Protect text fields from spreadsheet
        // formula injection.

        if (value instanceof CharSequence) {
            text = protectFromFormulaInjection(text);
        }

        // Escape double quotes according to
        // standard CSV formatting.

        text = text.replace("\"", "\"\"");

        return "\"" + text + "\"";
    }

    // ==========================================
    // SPREADSHEET FORMULA INJECTION PROTECTION
    // ==========================================

    private String protectFromFormulaInjection(
            String text
    ) {

        if (text == null || text.isEmpty()) {
            return "";
        }

        int index = 0;

        while (index < text.length()) {

            char character = text.charAt(index);

            if (character == '\t'
                    || character == '\r'
                    || character == '\n') {

                return "'" + text;
            }

            if (Character.isWhitespace(character)
                    || Character.isSpaceChar(character)
                    || Character.isISOControl(character)
                    || character == '\uFEFF') {

                index++;

            } else {
                break;
            }
        }

        if (index < text.length()) {

            char first = text.charAt(index);

            if (first == '='
                    || first == '+'
                    || first == '-'
                    || first == '@'
                    || first == '\uFF1D'
                    || first == '\uFF0B'
                    || first == '\uFF0D'
                    || first == '\uFF20') {

                return "'" + text;
            }
        }

        return text;
    }

    // ==========================================
    // DATE RANGE VALIDATION
    // ==========================================

    private boolean isWithinPeriod(
            LocalDate date,
            LocalDate startDate,
            LocalDate endDate
    ) {

        return date != null
                && !date.isBefore(startDate)
                && !date.isAfter(endDate);
    }

    // ==========================================
    // FORMAT STATUS
    // ==========================================

    private String formatStatus(String status) {

        if (status == null || status.isBlank()) {
            return "Unknown";
        }

        return status.replace("_", " ");
    }

    // ==========================================
    // CONVERT CSV TO UTF-8 BYTES
    // ==========================================

    private byte[] toBytes(StringBuilder csv) {

        return csv.toString()
                .getBytes(StandardCharsets.UTF_8);
    }
}
