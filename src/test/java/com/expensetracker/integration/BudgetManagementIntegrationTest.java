package com.expensetracker.integration;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BudgetManagementIntegrationTest extends FinancialIntegrationSupport {

    @Test void budgetPage() throws Exception {
        web("/budgets" + PERIOD).andExpect(status().isOk())
            .andExpect(view().name("budgets"));
    }

    @Test void addForm() throws Exception {
        web("/budgets/add").andExpect(status().isOk())
            .andExpect(view().name("add-budget"));
    }

    @Test void createOverallBudget() throws Exception {
        assertNotNull(addBudget("Overall", "10000"));
        money("10000", budget("Overall").budgetAmount());
    }

    @Test void createCategoryBudget() throws Exception {
        addBudget("Food", "3000");
        assertEquals("Food", budget("Food").category());
    }

    @Test void editForm() throws Exception {
        Long id = addBudget("Food", "3000");
        web("/budgets/edit/" + id).andExpect(status().isOk())
            .andExpect(view().name("edit-budget"));
    }

    @Test void updateBudget() throws Exception {
        Long id = addBudget("Food", "3000");
        mvc.perform(budgetForm("Food", "4000")
            .param("id", id.toString()))
            .andExpect(redirectedUrl("/budgets?month=3&year=2098"));
        money("4000", budget("Food").budgetAmount());
    }

    @Test void deleteBudget() throws Exception {
        Long id = addBudget("Food", "3000");
        mvc.perform(post("/budgets/delete/" + id)
            .session(session).with(csrf()))
            .andExpect(redirectedUrl("/budgets?month=3&year=2098"));
        assertTrue(budgetService.getBudgetSummaries(owner, 3, 2098).isEmpty());
    }

    @Test void rejectDuplicateBudget() throws Exception {
        addBudget("Food", "3000");
        mvc.perform(budgetForm("Food", "5000"))
            .andExpect(view().name("add-budget"))
            .andExpect(model().attributeExists("error"));
        assertEquals(1, budgetService.getBudgetSummaries(owner, 3, 2098).size());
    }

    @Test void rejectInvalidAmount() throws Exception {
        mvc.perform(budgetForm("Food", "0"))
            .andExpect(model().attributeHasFieldErrors("budget", "amount"));
    }

    @Test void safeBudget() throws Exception {
        addBudget("Food", "1000");
        seedExpense(owner, "Food", "500", DATE);
        assertEquals("SAFE", budget("Food").status());
    }

    @Test void warningBudget() throws Exception {
        addBudget("Food", "1000");
        seedExpense(owner, "Food", "850", DATE);
        assertEquals("WARNING", budget("Food").status());
    }

    @Test void reachedBudget() throws Exception {
        addBudget("Food", "1000");
        seedExpense(owner, "Food", "1000", DATE);
        assertEquals("LIMIT_REACHED", budget("Food").status());
    }

    @Test void exceededBudget() throws Exception {
        addBudget("Food", "1000");
        seedExpense(owner, "Food", "1200", DATE);
        assertEquals("EXCEEDED", budget("Food").status());
        money("-200", budget("Food").remainingAmount());
    }

    @Test void monthlyBudgetIsolation() throws Exception {
        addBudget("Food", "1000");
        seedExpense(owner, "Previous Month", "800", "2098-02-15");
        money("0", budget("Food").spentAmount());
    }

    @Test void userBudgetIsolation() throws Exception {
        addBudget("Food", "1000");
        seedExpense(register(), "Other User Food", "900", DATE);
        money("0", budget("Food").spentAmount());
    }
}