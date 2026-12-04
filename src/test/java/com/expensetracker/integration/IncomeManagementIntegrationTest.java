package com.expensetracker.integration;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class IncomeManagementIntegrationTest extends FinancialIntegrationSupport {

    @Test void incomePage() throws Exception {
        web("/incomes").andExpect(status().isOk())
            .andExpect(model().attributeExists("incomes", "totalIncome"));
    }

    @Test void addForm() throws Exception {
        web("/incomes/add").andExpect(status().isOk())
            .andExpect(view().name("add-income"));
    }

    @Test void createIncome() throws Exception {
        var income = addIncome("Salary", "5000");
        assertNotNull(income.getId());
        money("5000", income.getAmount());
    }

    @Test void editForm() throws Exception {
        var income = addIncome("Salary", "5000");
        web("/incomes/edit/" + income.getId())
            .andExpect(status().isOk())
            .andExpect(view().name("edit-income"));
    }

    @Test void updateIncome() throws Exception {
        var income = addIncome("Salary", "5000");
        mvc.perform(incomeForm("Updated Salary", "6000")
            .param("id", income.getId().toString()))
            .andExpect(redirectedUrl("/incomes"));

        var updated = incomes.findById(income.getId()).orElseThrow();
        assertEquals("Updated Salary", updated.getSource());
        money("6000", updated.getAmount());
    }

    @Test void deleteIncome() throws Exception {
        var income = addIncome("Salary", "5000");
        mvc.perform(post("/incomes/delete/" + income.getId())
            .session(session).with(csrf()))
            .andExpect(redirectedUrl("/incomes"));
        assertFalse(incomes.existsById(income.getId()));
    }

    @Test void rejectZeroAmount() throws Exception {
        mvc.perform(incomeForm("Salary", "0"))
            .andExpect(model().attributeHasFieldErrors("income", "amount"));
        assertEquals(0, incomes.countByUserId(owner.getId()));
    }

    @Test void rejectNegativeAmount() throws Exception {
        mvc.perform(incomeForm("Salary", "-100"))
            .andExpect(model().attributeHasFieldErrors("income", "amount"));
        assertEquals(0, incomes.countByUserId(owner.getId()));
    }

    @Test void rejectBlankSource() throws Exception {
        mvc.perform(incomeForm("", "500"))
            .andExpect(model().attributeHasFieldErrors("income", "source"));
    }

    @Test void aggregateIncome() throws Exception {
        addIncome("Salary A", "5000");
        addIncome("Salary B", "3000");
        money("8000", incomeService.getTotalIncome(owner));
    }

    @Test void calculateSavings() throws Exception {
        financialData();
        money("8000", incomeService.getNetSavings(owner));
    }

    @Test void calculateSavingsRate() throws Exception {
        financialData();
        money("80", incomeService.getSavingsRate(owner));
    }

    @Test void apiReadsCreatedIncome() throws Exception {
        var income = addIncome("Salary", "5000");
        api("/incomes/" + income.getId())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.source").value("Salary"))
            .andExpect(jsonPath("$.amount").value(5000));
    }

    @Test void rejectForeignIncome() throws Exception {
        var other = register();
        var income = seedIncome(other, "Private", "9000", DATE);
        api("/incomes/" + income.getId())
            .andExpect(status().isNotFound());
    }

    @Test void incomeIsolation() throws Exception {
        addIncome("Own Salary", "5000");
        seedIncome(register(), "Other Salary", "9000", DATE);
        money("5000", incomeService.getTotalIncome(owner));
        assertEquals(1, incomes.countByUserId(owner.getId()));
    }
}