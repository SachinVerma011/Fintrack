package com.expensetracker.integration;

import org.junit.jupiter.api.Test;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class FinancialAnalyticsIntegrationTest extends FinancialIntegrationSupport {

    @Test void analyticsPage() throws Exception {
        web("/analytics" + PERIOD)
            .andExpect(status().isOk())
            .andExpect(model().attributeExists("analytics", "trendLabels"));
    }

    @Test void monthlyIncome() throws Exception {
        financialData();
        api("/analytics" + PERIOD)
            .andExpect(jsonPath("$.totalIncome").value(10000));
    }

    @Test void monthlyExpenses() throws Exception {
        financialData();
        api("/analytics" + PERIOD)
            .andExpect(jsonPath("$.totalExpenses").value(2000));
    }

    @Test void monthlySavings() throws Exception {
        financialData();
        api("/analytics" + PERIOD)
            .andExpect(jsonPath("$.netSavings").value(8000));
    }

    @Test void savingsRate() throws Exception {
        financialData();
        api("/analytics" + PERIOD)
            .andExpect(jsonPath("$.savingsRate").value(80));
    }

    @Test void expenseCount() throws Exception {
        financialData();
        api("/analytics" + PERIOD)
            .andExpect(jsonPath("$.expenseCount").value(1));
    }

    @Test void incomeCount() throws Exception {
        financialData();
        api("/analytics" + PERIOD)
            .andExpect(jsonPath("$.incomeCount").value(1));
    }

    @Test void highestCategory() throws Exception {
        financialData();
        api("/analytics" + PERIOD)
            .andExpect(jsonPath("$.highestSpendingCategory").value("Food"))
            .andExpect(jsonPath("$.highestCategoryAmount").value(2000));
    }

    @Test void expenseBreakdown() throws Exception {
        financialData();
        api("/analytics/expenses" + PERIOD)
            .andExpect(jsonPath("$.Food").value(2000));
    }

    @Test void incomeBreakdown() throws Exception {
        financialData();
        api("/analytics/incomes" + PERIOD)
            .andExpect(jsonPath("$.Salary").value(10000));
    }

    @Test void sixMonthTrend() throws Exception {
        financialData();
        api("/analytics/trends" + PERIOD)
            .andExpect(jsonPath("$.length()").value(6))
            .andExpect(jsonPath("$[5].income").value(10000))
            .andExpect(jsonPath("$[5].expenses").value(2000));
    }

    @Test void healthyStatus() throws Exception {
        financialData();
        api("/analytics" + PERIOD)
            .andExpect(jsonPath("$.financialStatus").value("HEALTHY"));
    }

    @Test void deficitStatus() throws Exception {
        addIncome("Salary", "1000");
        seedExpense(owner, "Food", "2000", DATE);
        api("/analytics" + PERIOD)
            .andExpect(jsonPath("$.financialStatus").value("DEFICIT"));
    }

    @Test void invalidMonth() throws Exception {
        api("/analytics?month=13&year=2098")
            .andExpect(status().isBadRequest());
    }

    @Test void analyticsIsolation() throws Exception {
        financialData();
        seedIncome(register(), "Private Salary", "50000", DATE);
        seedExpense(owner, "Old Expense", "9000", "2098-02-15");
        api("/analytics" + PERIOD)
            .andExpect(jsonPath("$.totalIncome").value(10000))
            .andExpect(jsonPath("$.totalExpenses").value(2000));
    }
}