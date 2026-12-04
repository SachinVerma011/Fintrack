package com.expensetracker.integration;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MultiUserLifecycleIntegrationTest extends FinancialIntegrationSupport {

    @Test void independentAccounts() throws Exception {
        var other = register();
        assertNotEquals(owner.getId(), other.getId());
        assertNotEquals(owner.getEmail(), other.getEmail());
    }

    @Test void independentSessions() throws Exception {
        var otherSession = login(register());
        assertNotEquals(session.getId(), otherSession.getId());
    }

    @Test void completeFinancialWorkflow() throws Exception {
        financialData();
        addBudget("Overall", "5000");

        api("/analytics" + PERIOD)
            .andExpect(jsonPath("$.netSavings").value(8000));

        money("3000", budget("Overall").remainingAmount());
        assertTrue(csv("expenses").contains("Groceries"));
    }

    @Test void separateIncomeTotals() throws Exception {
        financialData();
        var other = register();
        seedIncome(other, "Other Salary", "50000", DATE);

        money("10000", incomeService.getTotalIncome(owner));
        money("50000", incomeService.getTotalIncome(other));
    }

    @Test void separateExpenseTotals() throws Exception {
        financialData();
        var other = register();
        seedExpense(other, "Private Expense", "7000", DATE);

        money("2000", expenseService.getTotalExpenses(owner));
        money("7000", expenseService.getTotalExpenses(other));
    }

    @Test void foreignExpenseRejected() throws Exception {
        var expense = seedExpense(register(), "Private", "500", DATE);
        api("/expenses/" + expense.getId())
            .andExpect(status().isNotFound());
    }

    @Test void foreignIncomeEditRejected() throws Exception {
        var income = seedIncome(register(), "Private", "500", DATE);
        web("/incomes/edit/" + income.getId())
            .andExpect(status().isNotFound());
    }

    @Test void foreignBudgetRejected() throws Exception {
        Long id = addBudget("Food", "1000");
        var other = register();

        mvc.perform(get("/api/v1/budgets/" + id)
            .with(httpBasic(other.getEmail(), PASSWORD)))
            .andExpect(status().isNotFound());
    }

    @Test void logoutDoesNotAffectOtherUser() throws Exception {
        var other = register();
        var otherSession = login(other);

        mvc.perform(post("/logout").session(session).with(csrf()))
            .andExpect(redirectedUrl("/login?logout"));

        assertTrue(session.isInvalid());
        assertFalse(otherSession.isInvalid());

        mvc.perform(get("/incomes").session(otherSession))
            .andExpect(status().isOk());
    }

    @Test void updatedIncomeChangesAnalytics() throws Exception {
        var income = addIncome("Salary", "10000");
        seedExpense(owner, "Food", "2000", DATE);

        mvc.perform(incomeForm("Salary", "15000")
            .param("id", income.getId().toString()))
            .andExpect(redirectedUrl("/incomes"));

        api("/analytics" + PERIOD)
            .andExpect(jsonPath("$.totalIncome").value(15000))
            .andExpect(jsonPath("$.netSavings").value(13000));
    }
}