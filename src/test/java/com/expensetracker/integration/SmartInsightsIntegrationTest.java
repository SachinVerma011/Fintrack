package com.expensetracker.integration;

import org.junit.jupiter.api.Test;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SmartInsightsIntegrationTest extends FinancialIntegrationSupport {

    @Test void insightsDashboard() throws Exception {
        financialData();
        web("/insights" + PERIOD)
            .andExpect(status().isOk())
            .andExpect(model().attributeExists("financialInsights", "healthScore"));
    }

    @Test void noFinancialData() throws Exception {
        api("/insights" + PERIOD)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.insights[0].code")
                .value("NO_FINANCIAL_DATA"));
    }

    @Test void insufficientHealthData() throws Exception {
        api("/insights/health-score" + PERIOD)
            .andExpect(jsonPath("$.status").value("INSUFFICIENT_DATA"));
    }

    @Test void calculatedHealthScore() throws Exception {
        financialData();
        api("/insights/health-score" + PERIOD)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.score").isNumber());
    }

    @Test void insightsSavings() throws Exception {
        financialData();
        api("/insights" + PERIOD)
            .andExpect(jsonPath("$.netSavings").value(8000))
            .andExpect(jsonPath("$.savingsRate").value(80));
    }

    @Test void monthlyComparison() throws Exception {
        financialData();
        seedIncome(owner, "Previous Salary", "5000", "2098-02-15");
        api("/insights/comparison" + PERIOD)
            .andExpect(jsonPath("$.currentIncome").value(10000))
            .andExpect(jsonPath("$.previousIncome").value(5000));
    }

    @Test void recommendations() throws Exception {
        financialData();
        api("/insights/recommendations" + PERIOD)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());
    }

    @Test void deficitAlerts() throws Exception {
        addIncome("Salary", "1000");
        seedExpense(owner, "High Expense", "5000", DATE);
        api("/insights/alerts" + PERIOD)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0]").exists());
    }

    @Test void invalidPeriod() throws Exception {
        api("/insights?month=0&year=2098")
            .andExpect(status().isBadRequest());
    }

    @Test void privateInsights() throws Exception {
        financialData();
        seedIncome(register(), "Private Salary", "90000", DATE);
        api("/insights" + PERIOD)
            .andExpect(jsonPath("$.totalIncome").value(10000))
            .andExpect(jsonPath("$.totalExpenses").value(2000));
    }
}