package com.expensetracker.service;

import com.expensetracker.dto.BudgetDto;
import com.expensetracker.dto.BudgetSummaryDto;
import com.expensetracker.entity.Budget;
import com.expensetracker.entity.User;
import com.expensetracker.repository.BudgetRepository;
import com.expensetracker.repository.ExpenseRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Budget Service Unit Tests")
class BudgetServiceTest {

    // ==========================================
    // MOCK DEPENDENCIES
    // ==========================================

    @Mock
    private BudgetRepository budgetRepository;

    @Mock
    private ExpenseRepository expenseRepository;

    @InjectMocks
    private BudgetService budgetService;

    // ==========================================
    // TEST CONSTANTS
    // ==========================================

    private static final int MONTH = 12;
    private static final int YEAR = 2026;

    private static final LocalDate START_DATE =
            LocalDate.of(YEAR, MONTH, 1);

    private static final LocalDate END_DATE =
            LocalDate.of(YEAR, MONTH, 31);

    private User user;

    private User anotherUser;

    private Budget overallBudget;

    private Budget foodBudget;

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        user = createUser(
                1L,
                "Test User",
                "test@fintrack.example"
        );

        anotherUser = createUser(
                2L,
                "Another User",
                "another@fintrack.example"
        );

        overallBudget = createBudget(
                101L,
                "Overall",
                "20000.00",
                user
        );

        foodBudget = createBudget(
                102L,
                "Food",
                "5000.00",
                user
        );

    }

    // ==========================================
    // TEST 01 - CREATE BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-01: Create new budget successfully")
    void shouldCreateNewBudget() {

        BudgetDto dto = createBudgetDto(
                null,
                "Travel",
                "8000.00"
        );

        when(budgetRepository
                .findByUserIdAndCategoryAndMonthAndYear(
                        1L, "Travel", MONTH, YEAR))
                .thenReturn(Optional.empty());

        when(budgetRepository.saveAndFlush(any(Budget.class)))
                .thenAnswer(invocation -> {

                    Budget savedBudget =
                            invocation.getArgument(0);

                    savedBudget.setId(103L);

                    return savedBudget;

                });

        budgetService.saveBudget(dto, user);

        ArgumentCaptor<Budget> captor =
                ArgumentCaptor.forClass(Budget.class);

        verify(budgetRepository)
                .saveAndFlush(captor.capture());

        Budget savedBudget = captor.getValue();

        assertAll(

                () -> assertEquals(
                        103L,
                        savedBudget.getId()
                ),

                () -> assertEquals(
                        "Travel",
                        savedBudget.getCategory()
                ),

                () -> assertMoney(
                        "8000.00",
                        savedBudget.getAmount()
                ),

                () -> assertEquals(
                        MONTH,
                        savedBudget.getMonth()
                ),

                () -> assertEquals(
                        YEAR,
                        savedBudget.getYear()
                ),

                () -> assertSame(
                        user,
                        savedBudget.getUser()
                )

        );

    }

    // ==========================================
    // TEST 02 - UPDATE BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-02: Update existing budget")
    void shouldUpdateExistingBudget() {

        BudgetDto dto = createBudgetDto(
                101L,
                "Overall",
                "25000.00"
        );

        when(budgetRepository
                .findByIdAndUserId(101L, 1L))
                .thenReturn(Optional.of(overallBudget));

        when(budgetRepository
                .findByUserIdAndCategoryAndMonthAndYear(
                        1L, "Overall", MONTH, YEAR))
                .thenReturn(Optional.of(overallBudget));

        when(budgetRepository.saveAndFlush(any(Budget.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        budgetService.saveBudget(dto, user);

        assertAll(

                () -> assertMoney(
                        "25000.00",
                        overallBudget.getAmount()
                ),

                () -> assertEquals(
                        "Overall",
                        overallBudget.getCategory()
                ),

                () -> assertSame(
                        user,
                        overallBudget.getUser()
                )

        );

        verify(budgetRepository)
                .findByIdAndUserId(101L, 1L);

        verify(budgetRepository)
                .saveAndFlush(overallBudget);

    }

    // ==========================================
    // TEST 03 - DUPLICATE BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-03: Prevent duplicate monthly budget")
    void shouldPreventDuplicateBudget() {

        BudgetDto dto = createBudgetDto(
                null,
                "Overall",
                "30000.00"
        );

        when(budgetRepository
                .findByUserIdAndCategoryAndMonthAndYear(
                        1L, "Overall", MONTH, YEAR))
                .thenReturn(Optional.of(overallBudget));

        assertThrows(
                IllegalArgumentException.class,
                () -> budgetService.saveBudget(dto, user)
        );

        verify(budgetRepository, never())
                .saveAndFlush(any(Budget.class));

        verify(budgetRepository, never())
                .save(any(Budget.class));

    }

    // ==========================================
    // TEST 04 - FIND BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-04: Find budget by ID")
    void shouldFindBudgetById() {

        when(budgetRepository
                .findByIdAndUserId(101L, 1L))
                .thenReturn(Optional.of(overallBudget));

        Budget result =
                budgetService.getBudgetById(101L, user);

        assertSame(overallBudget, result);

        verify(budgetRepository)
                .findByIdAndUserId(101L, 1L);

    }

    // ==========================================
    // TEST 05 - BUDGET NOT FOUND
    // ==========================================

    @Test
    @DisplayName("TC-05: Throw 404 for missing budget")
    void shouldThrowExceptionWhenBudgetNotFound() {

        when(budgetRepository
                .findByIdAndUserId(999L, 1L))
                .thenReturn(Optional.empty());

        assertNotFound(
                () -> budgetService.getBudgetById(
                        999L, user)
        );

    }

    // ==========================================
    // TEST 06 - BUDGET DTO
    // ==========================================

    @Test
    @DisplayName("TC-06: Convert budget to DTO")
    void shouldConvertBudgetToDto() {

        when(budgetRepository
                .findByIdAndUserId(101L, 1L))
                .thenReturn(Optional.of(overallBudget));

        BudgetDto dto =
                budgetService.getBudgetDto(101L, user);

        assertNotNull(dto);

        assertAll(

                () -> assertEquals(
                        101L,
                        dto.getId()
                ),

                () -> assertEquals(
                        "Overall",
                        dto.getCategory()
                ),

                () -> assertMoney(
                        "20000.00",
                        dto.getAmount()
                ),

                () -> assertEquals(
                        MONTH,
                        dto.getMonth()
                ),

                () -> assertEquals(
                        YEAR,
                        dto.getYear()
                )

        );

    }

    // ==========================================
    // TEST 07 - DELETE BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-07: Delete existing budget")
    void shouldDeleteBudgetSuccessfully() {

        when(budgetRepository
                .findByIdAndUserId(101L, 1L))
                .thenReturn(Optional.of(overallBudget));

        budgetService.deleteBudget(101L, user);

        verify(budgetRepository)
                .findByIdAndUserId(101L, 1L);

        verify(budgetRepository)
                .delete(overallBudget);

    }

    // ==========================================
    // TEST 08 - DELETE MISSING BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-08: Prevent deletion of missing budget")
    void shouldNotDeleteNonexistentBudget() {

        when(budgetRepository
                .findByIdAndUserId(999L, 1L))
                .thenReturn(Optional.empty());

        assertNotFound(
                () -> budgetService.deleteBudget(
                        999L, user)
        );

        verify(budgetRepository, never())
                .delete(any(Budget.class));

        verify(budgetRepository, never())
                .deleteById(anyLong());

    }

    // ==========================================
    // TEST 09 - MONTHLY SPENDING
    // ==========================================

    @Test
    @DisplayName("TC-09: Calculate monthly spending")
    void shouldCalculateMonthlySpending() {

        mockMonthlySpending("12000.00");

        BigDecimal spending =
                budgetService.getMonthlySpending(
                        user, MONTH, YEAR);

        assertMoney("12000.00", spending);

        verify(expenseRepository)
                .calculateMonthlyExpenses(
                        1L, START_DATE, END_DATE);

    }

    // ==========================================
    // TEST 10 - NULL MONTHLY SPENDING
    // ==========================================

    @Test
    @DisplayName("TC-10: Return zero for null monthly spending")
    void shouldHandleNullMonthlySpending() {

        when(expenseRepository
                .calculateMonthlyExpenses(
                        1L, START_DATE, END_DATE))
                .thenReturn(null);

        BigDecimal spending =
                budgetService.getMonthlySpending(
                        user, MONTH, YEAR);

        assertMoney("0.00", spending);

    }

    // ==========================================
    // TEST 11 - CATEGORY SPENDING
    // ==========================================

    @Test
    @DisplayName("TC-11: Calculate category spending")
    void shouldCalculateCategorySpending() {

        mockCategorySpending("Food", "3500.00");

        BigDecimal spending =
                budgetService.getCategorySpending(
                        user, "Food", MONTH, YEAR);

        assertMoney("3500.00", spending);

        verify(expenseRepository)
                .calculateCategoryMonthlyExpenses(
                        1L, "Food", START_DATE, END_DATE);

    }

    // ==========================================
    // TEST 12 - NULL CATEGORY SPENDING
    // ==========================================

    @Test
    @DisplayName("TC-12: Return zero for null category spending")
    void shouldHandleNullCategorySpending() {

        when(expenseRepository
                .calculateCategoryMonthlyExpenses(
                        1L, "Food", START_DATE, END_DATE))
                .thenReturn(null);

        BigDecimal spending =
                budgetService.getCategorySpending(
                        user, "Food", MONTH, YEAR);

        assertMoney("0.00", spending);

    }

    // ==========================================
    // TEST 13 - SAFE STATUS
    // ==========================================

    @Test
    @DisplayName("TC-13: Return SAFE at 60 percent utilization")
    void shouldReturnSafeBudgetStatus() {

        BudgetSummaryDto summary =
                getOverallSummary("12000.00");

        assertSummary(
                summary,
                "SAFE",
                "20000.00",
                "12000.00",
                "8000.00",
                "60.00",
                "60.00"
        );

    }

    // ==========================================
    // TEST 14 - WARNING STATUS
    // ==========================================

    @Test
    @DisplayName("TC-14: Return WARNING at 85 percent utilization")
    void shouldReturnWarningBudgetStatus() {

        BudgetSummaryDto summary =
                getOverallSummary("17000.00");

        assertSummary(
                summary,
                "WARNING",
                "20000.00",
                "17000.00",
                "3000.00",
                "85.00",
                "85.00"
        );

    }

    // ==========================================
    // TEST 15 - LIMIT REACHED
    // ==========================================

    @Test
    @DisplayName("TC-15: Return LIMIT_REACHED at 100 percent")
    void shouldReturnLimitReachedStatus() {

        BudgetSummaryDto summary =
                getOverallSummary("20000.00");

        assertSummary(
                summary,
                "LIMIT_REACHED",
                "20000.00",
                "20000.00",
                "0.00",
                "100.00",
                "100.00"
        );

    }

    // ==========================================
    // TEST 16 - EXCEEDED STATUS
    // ==========================================

    @Test
    @DisplayName("TC-16: Return EXCEEDED above 100 percent")
    void shouldReturnExceededBudgetStatus() {

        BudgetSummaryDto summary =
                getOverallSummary("24000.00");

        assertSummary(
                summary,
                "EXCEEDED",
                "20000.00",
                "24000.00",
                "-4000.00",
                "120.00",
                "100.00"
        );

    }

    // ==========================================
    // TEST 17 - ZERO SPENDING
    // ==========================================

    @Test
    @DisplayName("TC-17: Return SAFE when spending is zero")
    void shouldHandleZeroSpending() {

        BudgetSummaryDto summary =
                getOverallSummary("0.00");

        assertSummary(
                summary,
                "SAFE",
                "20000.00",
                "0.00",
                "20000.00",
                "0.00",
                "0.00"
        );

    }

    // ==========================================
    // TEST 18 - EXACT WARNING BOUNDARY
    // ==========================================

    @Test
    @DisplayName("TC-18: Return WARNING at exactly 80 percent")
    void shouldReturnWarningAtExactBoundary() {

        BudgetSummaryDto summary =
                getOverallSummary("16000.00");

        assertSummary(
                summary,
                "WARNING",
                "20000.00",
                "16000.00",
                "4000.00",
                "80.00",
                "80.00"
        );

    }

    // ==========================================
    // TEST 19 - BELOW WARNING BOUNDARY
    // ==========================================

    @Test
    @DisplayName("TC-19: Return SAFE at 79.99 percent")
    void shouldReturnSafeBelowWarningBoundary() {

        BudgetSummaryDto summary =
                getOverallSummary("15998.00");

        assertSummary(
                summary,
                "SAFE",
                "20000.00",
                "15998.00",
                "4002.00",
                "79.99",
                "79.99"
        );

    }

    // ==========================================
    // TEST 20 - CATEGORY BUDGET SUMMARY
    // ==========================================

    @Test
    @DisplayName("TC-20: Calculate category budget summary")
    void shouldCalculateCategoryBudgetSummary() {

        mockBudgetList(List.of(foodBudget));

        mockCategorySpending("Food", "4500.00");

        List<BudgetSummaryDto> summaries =
                budgetService.getBudgetSummaries(
                        user, MONTH, YEAR);

        assertEquals(1, summaries.size());

        BudgetSummaryDto summary =
                summaries.get(0);

        assertEquals("Food", summary.category());

        assertEquals(102L, summary.id());

        assertSummary(
                summary,
                "WARNING",
                "5000.00",
                "4500.00",
                "500.00",
                "90.00",
                "90.00"
        );

        verify(expenseRepository, never())
                .calculateMonthlyExpenses(
                        anyLong(),
                        any(LocalDate.class),
                        any(LocalDate.class)
                );

    }

    // ==========================================
    // TEST 21 - MULTIPLE BUDGETS
    // ==========================================

    @Test
    @DisplayName("TC-21: Calculate multiple budget summaries")
    void shouldCalculateMultipleBudgetSummaries() {

        mockBudgetList(
                List.of(foodBudget, overallBudget)
        );

        mockMonthlySpending("12000.00");

        mockCategorySpending("Food", "4500.00");

        List<BudgetSummaryDto> summaries =
                budgetService.getBudgetSummaries(
                        user, MONTH, YEAR);

        assertEquals(2, summaries.size());

        BudgetSummaryDto overall =
                summaries.stream()
                        .filter(summary ->
                                "Overall".equals(
                                        summary.category()))
                        .findFirst()
                        .orElseThrow();

        BudgetSummaryDto food =
                summaries.stream()
                        .filter(summary ->
                                "Food".equals(
                                        summary.category()))
                        .findFirst()
                        .orElseThrow();

        assertEquals("SAFE", overall.status());

        assertEquals("WARNING", food.status());

        assertMoney(
                "12000.00",
                overall.spentAmount()
        );

        assertMoney(
                "4500.00",
                food.spentAmount()
        );

        verify(budgetRepository)
                .findByUserIdAndMonthAndYearOrderByCategoryAsc(
                        1L, MONTH, YEAR);

    }

    // ==========================================
    // TEST 22 - EMPTY BUDGET LIST
    // ==========================================

    @Test
    @DisplayName("TC-22: Return empty list when no budgets exist")
    void shouldReturnEmptyBudgetList() {

        mockBudgetList(List.of());

        List<BudgetSummaryDto> summaries =
                budgetService.getBudgetSummaries(
                        user, MONTH, YEAR);

        assertNotNull(summaries);

        assertTrue(summaries.isEmpty());

    }

    // ==========================================
    // TEST 23 - UNAUTHORIZED ACCESS
    // ==========================================

    @Test
    @DisplayName("TC-23: Prevent access to another user's budget")
    void shouldPreventUnauthorizedBudgetAccess() {

        when(budgetRepository
                .findByIdAndUserId(101L, 2L))
                .thenReturn(Optional.empty());

        assertNotFound(
                () -> budgetService.getBudgetById(
                        101L, anotherUser)
        );

        verify(budgetRepository)
                .findByIdAndUserId(101L, 2L);

        verify(budgetRepository, never())
                .findById(anyLong());

    }

    // ==========================================
    // TEST 24 - UNAUTHORIZED UPDATE
    // ==========================================

    @Test
    @DisplayName("TC-24: Prevent updating another user's budget")
    void shouldPreventUnauthorizedBudgetUpdate() {

        BudgetDto dto = createBudgetDto(
                101L,
                "Overall",
                "99999.00"
        );

        when(budgetRepository
                .findByIdAndUserId(101L, 2L))
                .thenReturn(Optional.empty());

        assertNotFound(
                () -> budgetService.saveBudget(
                        dto, anotherUser)
        );

        verify(budgetRepository)
                .findByIdAndUserId(101L, 2L);

        verify(budgetRepository, never())
                .saveAndFlush(any(Budget.class));

        verify(budgetRepository, never())
                .save(any(Budget.class));

    }

    // ==========================================
    // TEST 25 - UNAUTHORIZED DELETE
    // ==========================================

    @Test
    @DisplayName("TC-25: Prevent deleting another user's budget")
    void shouldPreventUnauthorizedBudgetDeletion() {

        when(budgetRepository
                .findByIdAndUserId(101L, 2L))
                .thenReturn(Optional.empty());

        assertNotFound(
                () -> budgetService.deleteBudget(
                        101L, anotherUser)
        );

        verify(budgetRepository)
                .findByIdAndUserId(101L, 2L);

        verify(budgetRepository, never())
                .delete(any(Budget.class));

        verify(budgetRepository, never())
                .deleteById(anyLong());

    }

    // ==========================================
    // HELPER - CREATE USER
    // ==========================================

    private User createUser(
            Long id,
            String name,
            String email
    ) {

        User testUser = new User();

        testUser.setId(id);
        testUser.setName(name);
        testUser.setEmail(email);
        testUser.setPassword("test-password");
        testUser.setRole("ROLE_USER");

        return testUser;

    }

    // ==========================================
    // HELPER - CREATE BUDGET
    // ==========================================

    private Budget createBudget(
            Long id,
            String category,
            String amount,
            User owner
    ) {

        Budget budget = new Budget();

        budget.setId(id);
        budget.setCategory(category);
        budget.setAmount(new BigDecimal(amount));
        budget.setMonth(MONTH);
        budget.setYear(YEAR);
        budget.setUser(owner);

        return budget;

    }

    // ==========================================
    // HELPER - CREATE BUDGET DTO
    // ==========================================

    private BudgetDto createBudgetDto(
            Long id,
            String category,
            String amount
    ) {

        BudgetDto dto = new BudgetDto();

        dto.setId(id);
        dto.setCategory(category);
        dto.setAmount(new BigDecimal(amount));
        dto.setMonth(MONTH);
        dto.setYear(YEAR);

        return dto;

    }

    // ==========================================
    // HELPER - MOCK BUDGET LIST
    // ==========================================

    private void mockBudgetList(
            List<Budget> budgets
    ) {

        when(budgetRepository
                .findByUserIdAndMonthAndYearOrderByCategoryAsc(
                        1L, MONTH, YEAR))
                .thenReturn(budgets);

    }

    // ==========================================
    // HELPER - MOCK MONTHLY SPENDING
    // ==========================================

    private void mockMonthlySpending(
            String amount
    ) {

        when(expenseRepository
                .calculateMonthlyExpenses(
                        1L, START_DATE, END_DATE))
                .thenReturn(new BigDecimal(amount));

    }

    // ==========================================
    // HELPER - MOCK CATEGORY SPENDING
    // ==========================================

    private void mockCategorySpending(
            String category,
            String amount
    ) {

        when(expenseRepository
                .calculateCategoryMonthlyExpenses(
                        1L, category, START_DATE, END_DATE))
                .thenReturn(new BigDecimal(amount));

    }

    // ==========================================
    // HELPER - GET OVERALL SUMMARY
    // ==========================================

    private BudgetSummaryDto getOverallSummary(
            String spending
    ) {

        mockBudgetList(List.of(overallBudget));

        mockMonthlySpending(spending);

        List<BudgetSummaryDto> summaries =
                budgetService.getBudgetSummaries(
                        user, MONTH, YEAR);

        assertEquals(1, summaries.size());

        return summaries.get(0);

    }

    // ==========================================
    // HELPER - ASSERT SUMMARY
    // ==========================================

    private void assertSummary(
            BudgetSummaryDto summary,
            String status,
            String budgetAmount,
            String spentAmount,
            String remainingAmount,
            String utilization,
            String progressPercentage
    ) {

        assertNotNull(summary);

        assertAll(

                () -> assertEquals(
                        status,
                        summary.status()
                ),

                () -> assertMoney(
                        budgetAmount,
                        summary.budgetAmount()
                ),

                () -> assertMoney(
                        spentAmount,
                        summary.spentAmount()
                ),

                () -> assertMoney(
                        remainingAmount,
                        summary.remainingAmount()
                ),

                () -> assertMoney(
                        utilization,
                        summary.utilization()
                ),

                () -> assertMoney(
                        progressPercentage,
                        summary.progressPercentage()
                ),

                () -> assertEquals(
                        MONTH,
                        summary.month()
                ),

                () -> assertEquals(
                        YEAR,
                        summary.year()
                )

        );

    }

    // ==========================================
    // HELPER - MONEY ASSERTION
    // ==========================================

    private void assertMoney(
            String expected,
            BigDecimal actual
    ) {

        assertNotNull(
                actual,
                "Financial amount must not be null"
        );

        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual),
                "Expected: " + expected
                        + ", actual: " + actual
        );

    }

    // ==========================================
    // HELPER - NOT FOUND ASSERTION
    // ==========================================

    private void assertNotFound(
            org.junit.jupiter.api.function.Executable action
    ) {

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        action
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

    }

}
