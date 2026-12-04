package com.expensetracker.integration;

import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ReportsExportIntegrationTest extends FinancialIntegrationSupport {

    @Test void reportsPage() throws Exception {
        financialData();
        web("/reports" + PERIOD)
            .andExpect(status().isOk())
            .andExpect(view().name("reports"));
    }

    @Test void pdfGeneration() throws Exception {
        financialData();
        byte[] pdf = web("/reports/pdf" + PERIOD)
            .andExpect(status().isOk())
            .andExpect(content().contentType("application/pdf"))
            .andReturn().getResponse().getContentAsByteArray();

        assertTrue(pdf.length > 100);
        assertTrue(new String(pdf, StandardCharsets.ISO_8859_1)
            .startsWith("%PDF-"));
    }

    @Test void pdfAttachment() throws Exception {
        web("/reports/pdf" + PERIOD)
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Disposition",
                org.hamcrest.Matchers.containsString("attachment")));
    }

    @Test void expenseCsv() throws Exception {
        financialData();
        String report = csv("expenses");
        assertTrue(report.contains("Groceries"));
        assertTrue(report.contains("2000"));
    }

    @Test void incomeCsv() throws Exception {
        financialData();
        String report = csv("incomes");
        assertTrue(report.contains("Monthly Salary"));
        assertTrue(report.contains("10000"));
    }

    @Test void budgetCsv() throws Exception {
        addBudget("Food", "3000");
        String report = csv("budgets");
        assertTrue(report.contains("Food"));
        assertTrue(report.contains("3000"));
    }

    @Test void summaryCsv() throws Exception {
        financialData();
        String report = csv("summary");
        assertTrue(report.contains("10000"));
        assertTrue(report.contains("8000"));
    }

    @Test void csvEncoding() throws Exception {
        assertTrue(csv("expenses").startsWith("\uFEFF"));
    }

    @Test void invalidReportPeriod() throws Exception {
        web("/reports/pdf?month=13&year=2098")
            .andExpect(status().isBadRequest());
    }

    @Test void privateReportIsolation() throws Exception {
        financialData();
        seedExpense(register(), "Secret Other Expense", "9000", DATE);
        String report = csv("expenses");
        assertTrue(report.contains("Groceries"));
        assertFalse(report.contains("Secret Other Expense"));
    }
}