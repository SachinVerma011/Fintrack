package com.expensetracker.integration;

import com.expensetracker.entity.*;
import com.expensetracker.repository.*;
import com.expensetracker.dto.BudgetDto;
import com.expensetracker.service.*;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.MOCK,
    properties = {
        "spring.datasource.url=jdbc:h2:mem:fintrack_workflow_ch;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.open-in-view=false",
        "spring.thymeleaf.cache=false",
        "springdoc.api-docs.enabled=false",
        "springdoc.swagger-ui.enabled=false",
        "spring.devtools.restart.enabled=false"
    }
)
@ActiveProfiles("test")
@Transactional
abstract class FinancialIntegrationSupport {

    @Autowired WebApplicationContext context;
    @Autowired DataSource dataSource;
    @Autowired UserRepository users;
    @Autowired IncomeRepository incomes;
    @Autowired ExpenseRepository expenses;
    @Autowired IncomeService incomeService;
    @Autowired ExpenseService expenseService;
    @Autowired BudgetService budgetService;

    MockMvc mvc;
    User owner;
    MockHttpSession session;

    static final String PASSWORD = "FinTrack@Test12345";
    static final String DATE = "2098-03-15";
    static final String PERIOD = "?month=3&year=2098";

    @BeforeEach
    void prepareWorkflow() throws Exception {
        try (var connection = dataSource.getConnection()) {
            assertTrue(connection.getMetaData().getURL()
                .startsWith("jdbc:h2:mem:fintrack_workflow_ch"));
        }

        mvc = MockMvcBuilders.webAppContextSetup(context)
            .apply(springSecurity()).build();

        owner = register();
        session = login(owner);
    }

    User register() throws Exception {
        String email = UUID.randomUUID() + "@fintrack.example";

        mvc.perform(post("/register")
            .with(csrf())
            .param("name", "Workflow User")
            .param("email", email)
            .param("password", PASSWORD)
            .param("confirmPassword", PASSWORD))
            .andExpect(redirectedUrl("/login?registered"));

        return users.findByEmail(email).orElseThrow();
    }

    MockHttpSession login(User user) throws Exception {
        var result = mvc.perform(post("/login")
            .with(csrf())
            .param("email", user.getEmail())
            .param("password", PASSWORD))
            .andExpect(redirectedUrl("/"))
            .andReturn();

        var s = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(s);
        return s;
    }

    ResultActions web(String path) throws Exception {
        return mvc.perform(get(path).session(session));
    }

    ResultActions api(String path) throws Exception {
        return mvc.perform(get("/api/v1" + path)
            .with(httpBasic(owner.getEmail(), PASSWORD)));
    }

    MockHttpServletRequestBuilder incomeForm(String source, String amount) {
        return post("/incomes/save")
            .session(session).with(csrf())
            .param("source", source)
            .param("amount", amount)
            .param("category", "Salary")
            .param("date", DATE)
            .param("description", "Integration income");
    }

    Income addIncome(String source, String amount) throws Exception {
        mvc.perform(incomeForm(source, amount))
            .andExpect(redirectedUrl("/incomes"));

        return incomes.findByUserIdOrderByDateDescIdDesc(owner.getId())
            .stream().filter(i -> source.equals(i.getSource()))
            .findFirst().orElseThrow();
    }

    Income seedIncome(User user, String source, String amount, String date) {
        Income income = new Income();
        income.setSource(source);
        income.setAmount(new BigDecimal(amount));
        income.setCategory("Salary");
        income.setDate(LocalDate.parse(date));
        income.setDescription("Workflow fixture");
        return incomeService.saveIncome(income, user);
    }

    Expense seedExpense(User user, String title, String amount, String date) {
        Expense expense = new Expense();
        expense.setTitle(title);
        expense.setAmount(new BigDecimal(amount));
        expense.setCategory("Food");
        expense.setPaymentMethod("UPI");
        expense.setDate(LocalDate.parse(date));
        return expenseService.saveExpense(expense, user);
    }

    void financialData() throws Exception {
        addIncome("Monthly Salary", "10000");
        seedExpense(owner, "Groceries", "2000", DATE);
    }

    MockHttpServletRequestBuilder budgetForm(String category, String amount) {
        return post("/budgets/save")
            .session(session).with(csrf())
            .param("category", category)
            .param("amount", amount)
            .param("month", "3")
            .param("year", "2098");
    }

    Long addBudget(String category, String amount) throws Exception {
        mvc.perform(budgetForm(category, amount))
            .andExpect(redirectedUrl("/budgets?month=3&year=2098"));

        return budgetService.getBudgetSummaries(owner, 3, 2098)
            .stream().filter(b -> category.equals(b.category()))
            .findFirst().orElseThrow().id();
    }

    com.expensetracker.dto.BudgetSummaryDto budget(String category) {
        return budgetService.getBudgetSummaries(owner, 3, 2098)
            .stream().filter(b -> category.equals(b.category()))
            .findFirst().orElseThrow();
    }

    void money(String expected, BigDecimal actual) {
        assertNotNull(actual);
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }

    String csv(String type) throws Exception {
        byte[] bytes = web("/reports/csv/" + type + PERIOD)
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith("text/csv"))
            .andReturn().getResponse().getContentAsByteArray();

        return new String(bytes, StandardCharsets.UTF_8);
    }
}