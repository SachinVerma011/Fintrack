package com.expensetracker.service;

import com.expensetracker.dto.AnalyticsDto;
import com.expensetracker.dto.MonthlyTrendDto;

import com.expensetracker.entity.User;

import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.IncomeRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import java.time.LocalDate;
import java.time.YearMonth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Analytics Service Unit Tests")
class AnalyticsServiceTest {

    @Mock
    private ExpenseRepository expenseRepository;

    @Mock
    private IncomeRepository incomeRepository;

    @InjectMocks
    private AnalyticsService analyticsService;

    private User user;

    private User anotherUser;

    private static final int MONTH = 12;

    private static final int YEAR = 2026;

    private static final YearMonth PERIOD =
            YearMonth.of(YEAR, MONTH);

    private static final LocalDate START_DATE =
            PERIOD.atDay(1);

    private static final LocalDate END_DATE =
            PERIOD.atEndOfMonth();

    @BeforeEach
    void setUp() {

        user = new User();

        user.setId(1L);
        user.setName("FinTrack Test User");
        user.setEmail("test@fintrack.example");
        user.setPassword("test-password");
        user.setRole("ROLE_USER");

        anotherUser = new User();

        anotherUser.setId(2L);
        anotherUser.setName("Another User");
        anotherUser.setEmail("another@fintrack.example");
        anotherUser.setPassword("test-password");
        anotherUser.setRole("ROLE_USER");
    }

    // ==========================================
    // MONTHLY INCOME TESTS
    // ==========================================

    @Test
    @DisplayName("TC-01: Calculate monthly income")
    void shouldCalculateMonthlyIncome() {

        when(incomeRepository.calculateMonthlyIncome(
                user.getId(),
                START_DATE,
                END_DATE
        )).thenReturn(new BigDecimal("60000.00"));

        BigDecimal result =
                analyticsService.getMonthlyIncome(
                        user,
                        PERIOD
                );

        assertMoney("60000.00", result);

        verify(incomeRepository).calculateMonthlyIncome(
                user.getId(),
                START_DATE,
                END_DATE
        );
    }

    @Test
    @DisplayName("TC-02: Return zero for null monthly income")
    void shouldReturnZeroForNullMonthlyIncome() {

        when(incomeRepository.calculateMonthlyIncome(
                user.getId(),
                START_DATE,
                END_DATE
        )).thenReturn(null);

        BigDecimal result =
                analyticsService.getMonthlyIncome(
                        user,
                        PERIOD
                );

        assertMoney("0", result);
    }

    @Test
    @DisplayName("TC-03: Return zero for zero monthly income")
    void shouldReturnZeroMonthlyIncome() {

        when(incomeRepository.calculateMonthlyIncome(
                user.getId(),
                START_DATE,
                END_DATE
        )).thenReturn(BigDecimal.ZERO);

        BigDecimal result =
                analyticsService.getMonthlyIncome(
                        user,
                        PERIOD
                );

        assertMoney("0", result);
    }

    // ==========================================
    // MONTHLY EXPENSE TESTS
    // ==========================================

    @Test
    @DisplayName("TC-04: Calculate monthly expenses")
    void shouldCalculateMonthlyExpenses() {

        when(expenseRepository.calculateMonthlyExpenses(
                user.getId(),
                START_DATE,
                END_DATE
        )).thenReturn(new BigDecimal("35000.00"));

        BigDecimal result =
                analyticsService.getMonthlyExpenses(
                        user,
                        PERIOD
                );

        assertMoney("35000.00", result);

        verify(expenseRepository).calculateMonthlyExpenses(
                user.getId(),
                START_DATE,
                END_DATE
        );
    }

    @Test
    @DisplayName("TC-05: Return zero for null monthly expenses")
    void shouldReturnZeroForNullMonthlyExpenses() {

        when(expenseRepository.calculateMonthlyExpenses(
                user.getId(),
                START_DATE,
                END_DATE
        )).thenReturn(null);

        BigDecimal result =
                analyticsService.getMonthlyExpenses(
                        user,
                        PERIOD
                );

        assertMoney("0", result);
    }

    @Test
    @DisplayName("TC-06: Return zero monthly expenses")
    void shouldReturnZeroMonthlyExpenses() {

        when(expenseRepository.calculateMonthlyExpenses(
                user.getId(),
                START_DATE,
                END_DATE
        )).thenReturn(BigDecimal.ZERO);

        BigDecimal result =
                analyticsService.getMonthlyExpenses(
                        user,
                        PERIOD
                );

        assertMoney("0", result);
    }

    // ==========================================
    // NET SAVINGS TESTS
    // ==========================================

    @Test
    @DisplayName("TC-07: Calculate positive net savings")
    void shouldCalculatePositiveNetSavings() {

        mockMonthlyAmounts(
                PERIOD,
                "60000",
                "35000"
        );

        AnalyticsDto result =
                analyticsService.getAnalytics(
                        user,
                        MONTH,
                        YEAR
                );

        assertMoney("60000", result.totalIncome());

        assertMoney("35000", result.totalExpenses());

        assertMoney("25000", result.netSavings());
    }

    @Test
    @DisplayName("TC-08: Calculate negative net savings")
    void shouldCalculateNegativeNetSavings() {

        mockMonthlyAmounts(
                PERIOD,
                "30000",
                "40000"
        );

        AnalyticsDto result =
                analyticsService.getAnalytics(
                        user,
                        MONTH,
                        YEAR
                );

        assertMoney("-10000", result.netSavings());
    }

    @Test
    @DisplayName("TC-09: Calculate zero net savings")
    void shouldCalculateZeroNetSavings() {

        mockMonthlyAmounts(
                PERIOD,
                "40000",
                "40000"
        );

        AnalyticsDto result =
                analyticsService.getAnalytics(
                        user,
                        MONTH,
                        YEAR
                );

        assertMoney("0", result.netSavings());
    }

    // ==========================================
    // SAVINGS RATE TESTS
    // ==========================================

    @Test
    @DisplayName("TC-10: Calculate positive savings rate")
    void shouldCalculatePositiveSavingsRate() {

        mockMonthlyAmounts(
                PERIOD,
                "60000",
                "35000"
        );

        AnalyticsDto result =
                analyticsService.getAnalytics(
                        user,
                        MONTH,
                        YEAR
                );

        assertMoney("41.67", result.savingsRate());

        assertEquals(2, result.savingsRate().scale());
    }

    @Test
    @DisplayName("TC-11: Return zero savings rate without income")
    void shouldReturnZeroSavingsRateWithoutIncome() {

        mockMonthlyAmounts(
                PERIOD,
                "0",
                "5000"
        );

        AnalyticsDto result =
                analyticsService.getAnalytics(
                        user,
                        MONTH,
                        YEAR
                );

        assertMoney("0", result.savingsRate());

        assertMoney("-5000", result.netSavings());
    }

    @Test
    @DisplayName("TC-12: Calculate negative savings rate")
    void shouldCalculateNegativeSavingsRate() {

        mockMonthlyAmounts(
                PERIOD,
                "30000",
                "40000"
        );

        AnalyticsDto result =
                analyticsService.getAnalytics(
                        user,
                        MONTH,
                        YEAR
                );

        assertMoney("-33.33", result.savingsRate());

        assertEquals(2, result.savingsRate().scale());
    }

    // ==========================================
    // AVERAGE DAILY SPENDING TESTS
    // ==========================================

    @Test
    @DisplayName("TC-13: Calculate average spending for 31 days")
    void shouldCalculateAverageDailySpending() {

        mockMonthlyAmounts(
                PERIOD,
                "50000",
                "10000"
        );

        AnalyticsDto result =
                analyticsService.getAnalytics(
                        user,
                        MONTH,
                        YEAR
                );

        assertMoney(
                "322.58",
                result.averageDailySpending()
        );

        assertEquals(
                2,
                result.averageDailySpending().scale()
        );
    }

    @Test
    @DisplayName("TC-14: Calculate leap year February average")
    void shouldCalculateLeapYearFebruaryAverage() {

        YearMonth leapMonth =
                YearMonth.of(2024, 2);

        mockMonthlyAmounts(
                leapMonth,
                "50000",
                "29000"
        );

        AnalyticsDto result =
                analyticsService.getAnalytics(
                        user,
                        2,
                        2024
                );

        assertEquals(29, leapMonth.lengthOfMonth());

        assertMoney(
                "1000.00",
                result.averageDailySpending()
        );

        verify(expenseRepository, times(2))
                .calculateMonthlyExpenses(
                        user.getId(),
                        LocalDate.of(2024, 2, 1),
                        LocalDate.of(2024, 2, 29)
                );
    }

    // ==========================================
    // EXPENSE BREAKDOWN TESTS
    // ==========================================

    @Test
    @DisplayName("TC-15: Generate category-wise expense breakdown")
    void shouldGenerateExpenseBreakdown() {

        List<Object[]> rows = List.of(

                new Object[]{
                        "Food",
                        new BigDecimal("10000")
                },

                new Object[]{
                        "Travel",
                        new BigDecimal("5000")
                },

                new Object[]{
                        "Shopping",
                        new BigDecimal("3000")
                }
        );

        when(expenseRepository
                .getCategoryWiseMonthlyExpenses(
                        user.getId(),
                        START_DATE,
                        END_DATE
                )).thenReturn(rows);

        Map<String, BigDecimal> result =
                analyticsService.getExpenseBreakdown(
                        user,
                        PERIOD
                );

        assertEquals(3, result.size());

        assertMoney("10000", result.get("Food"));

        assertMoney("5000", result.get("Travel"));

        assertMoney("3000", result.get("Shopping"));

        assertEquals(
                List.of("Food", "Travel", "Shopping"),
                new ArrayList<>(result.keySet())
        );
    }

    @Test
    @DisplayName("TC-16: Handle empty expense breakdown")
    void shouldHandleEmptyExpenseBreakdown() {

        when(expenseRepository
                .getCategoryWiseMonthlyExpenses(
                        user.getId(),
                        START_DATE,
                        END_DATE
                )).thenReturn(Collections.emptyList());

        Map<String, BigDecimal> result =
                analyticsService.getExpenseBreakdown(
                        user,
                        PERIOD
                );

        assertNotNull(result);

        assertTrue(result.isEmpty());
    }

    // ==========================================
    // INCOME BREAKDOWN TESTS
    // ==========================================

    @Test
    @DisplayName("TC-17: Generate income source breakdown")
    void shouldGenerateIncomeBreakdown() {

        List<Object[]> rows = List.of(

                new Object[]{
                        "Salary",
                        new BigDecimal("50000")
                },

                new Object[]{
                        "Freelancing",
                        new BigDecimal("10000")
                }
        );

        when(incomeRepository
                .getCategoryWiseMonthlyIncome(
                        user.getId(),
                        START_DATE,
                        END_DATE
                )).thenReturn(rows);

        Map<String, BigDecimal> result =
                analyticsService.getIncomeBreakdown(
                        user,
                        PERIOD
                );

        assertEquals(2, result.size());

        assertMoney("50000", result.get("Salary"));

        assertMoney(
                "10000",
                result.get("Freelancing")
        );
    }

    @Test
    @DisplayName("TC-18: Handle empty and null income amounts")
    void shouldHandleEmptyAndNullIncomeAmounts() {

        when(incomeRepository
                .getCategoryWiseMonthlyIncome(
                        user.getId(),
                        START_DATE,
                        END_DATE
                )).thenReturn(
                        Collections.emptyList(),
                        Collections.singletonList(
                                new Object[]{"Other", null}
                        )
                );

        Map<String, BigDecimal> emptyResult =
                analyticsService.getIncomeBreakdown(
                        user,
                        PERIOD
                );

        assertNotNull(emptyResult);

        assertTrue(emptyResult.isEmpty());

        Map<String, BigDecimal> nullAmountResult =
                analyticsService.getIncomeBreakdown(
                        user,
                        PERIOD
                );

        assertEquals(1, nullAmountResult.size());

        assertMoney(
                "0",
                nullAmountResult.get("Other")
        );
    }

    // ==========================================
    // HIGHEST SPENDING CATEGORY TESTS
    // ==========================================

    @Test
    @DisplayName("TC-19: Identify highest spending category")
    void shouldIdentifyHighestSpendingCategory() {

        mockMonthlyAmounts(
                PERIOD,
                "60000",
                "30000"
        );

        List<Object[]> rows = List.of(

                new Object[]{
                        "Food",
                        new BigDecimal("10000")
                },

                new Object[]{
                        "Shopping",
                        new BigDecimal("15000")
                },

                new Object[]{
                        "Travel",
                        new BigDecimal("5000")
                }
        );

        when(expenseRepository
                .getCategoryWiseMonthlyExpenses(
                        user.getId(),
                        START_DATE,
                        END_DATE
                )).thenReturn(rows);

        AnalyticsDto result =
                analyticsService.getAnalytics(
                        user,
                        MONTH,
                        YEAR
                );

        assertEquals(
                "Shopping",
                result.highestSpendingCategory()
        );

        assertMoney(
                "15000",
                result.highestCategoryAmount()
        );

        assertEquals(
                3,
                result.categoryExpenses().size()
        );
    }

    @Test
    @DisplayName("TC-20: Handle missing highest spending category")
    void shouldHandleMissingHighestSpendingCategory() {

        when(expenseRepository
                .getCategoryWiseMonthlyExpenses(
                        user.getId(),
                        START_DATE,
                        END_DATE
                )).thenReturn(Collections.emptyList());

        AnalyticsDto result =
                analyticsService.getAnalytics(
                        user,
                        MONTH,
                        YEAR
                );

        assertEquals(
                "No Data",
                result.highestSpendingCategory()
        );

        assertMoney(
                "0",
                result.highestCategoryAmount()
        );

        assertTrue(
                result.categoryExpenses().isEmpty()
        );
    }

    // ==========================================
    // SIX-MONTH FINANCIAL TREND TESTS
    // ==========================================

    @Test
    @DisplayName("TC-21: Generate exactly six monthly trends")
    void shouldGenerateSixMonthlyTrends() {

        List<MonthlyTrendDto> result =
                analyticsService.getMonthlyTrends(
                        user,
                        PERIOD
                );

        assertNotNull(result);

        assertEquals(6, result.size());

        List<String> expectedMonths = List.of(
                "Jul 2026",
                "Aug 2026",
                "Sep 2026",
                "Oct 2026",
                "Nov 2026",
                "Dec 2026"
        );

        List<String> actualMonths =
                result.stream()
                        .map(MonthlyTrendDto::month)
                        .toList();

        assertEquals(
                expectedMonths,
                actualMonths
        );

        verify(incomeRepository, times(6))
                .calculateMonthlyIncome(
                        eq(user.getId()),
                        any(LocalDate.class),
                        any(LocalDate.class)
                );

        verify(expenseRepository, times(6))
                .calculateMonthlyExpenses(
                        eq(user.getId()),
                        any(LocalDate.class),
                        any(LocalDate.class)
                );
    }

    @Test
    @DisplayName("TC-22: Calculate monthly trend amounts")
    void shouldCalculateMonthlyTrendAmounts() {

        for (int i = 0; i < 6; i++) {

            YearMonth month =
                    PERIOD.minusMonths(5 - i);

            BigDecimal income =
                    BigDecimal.valueOf(
                            40000L + i * 2000L
                    );

            BigDecimal expenses =
                    BigDecimal.valueOf(
                            20000L + i * 1000L
                    );

            mockMonthlyAmounts(
                    month,
                    income.toPlainString(),
                    expenses.toPlainString()
            );
        }

        List<MonthlyTrendDto> result =
                analyticsService.getMonthlyTrends(
                        user,
                        PERIOD
                );

        assertEquals(6, result.size());

        for (int i = 0; i < 6; i++) {

            MonthlyTrendDto trend = result.get(i);

            assertMoney(
                    String.valueOf(40000L + i * 2000L),
                    trend.income()
            );

            assertMoney(
                    String.valueOf(20000L + i * 1000L),
                    trend.expenses()
            );

            assertMoney(
                    String.valueOf(20000L + i * 1000L),
                    trend.savings()
            );
        }
    }

    @Test
    @DisplayName("TC-23: Generate trends across year boundary")
    void shouldGenerateTrendsAcrossYearBoundary() {

        YearMonth selectedMonth =
                YearMonth.of(2026, 2);

        mockMonthlyAmounts(
                YearMonth.of(2025, 9),
                "40000",
                "25000"
        );

        mockMonthlyAmounts(
                YearMonth.of(2025, 10),
                "0",
                "0"
        );

        mockMonthlyAmounts(
                YearMonth.of(2025, 11),
                "0",
                "0"
        );

        mockMonthlyAmounts(
                YearMonth.of(2025, 12),
                "0",
                "0"
        );

        mockMonthlyAmounts(
                YearMonth.of(2026, 1),
                "0",
                "0"
        );

        mockMonthlyAmounts(
                selectedMonth,
                "50000",
                "30000"
        );

        List<MonthlyTrendDto> result =
                analyticsService.getMonthlyTrends(
                        user,
                        selectedMonth
                );

        assertEquals(6, result.size());

        List<String> expectedMonths = List.of(
                "Sep 2025",
                "Oct 2025",
                "Nov 2025",
                "Dec 2025",
                "Jan 2026",
                "Feb 2026"
        );

        assertEquals(
                expectedMonths,
                result.stream()
                        .map(MonthlyTrendDto::month)
                        .toList()
        );

        assertMoney(
                "15000",
                result.get(0).savings()
        );

        assertMoney(
                "20000",
                result.get(5).savings()
        );

        assertMoney(
                "0",
                result.get(1).savings()
        );
    }

    // ==========================================
    // FINANCIAL STATUS TESTS
    // ==========================================

    @Test
    @DisplayName("TC-24: Return NO_DATA financial status")
    void shouldReturnNoDataStatus() {

        mockMonthlyAmounts(
                PERIOD,
                "0",
                "0"
        );

        AnalyticsDto result =
                analyticsService.getAnalytics(
                        user,
                        MONTH,
                        YEAR
                );

        assertEquals(
                "NO_DATA",
                result.financialStatus()
        );

        assertMoney("0", result.netSavings());

        assertMoney("0", result.savingsRate());

        assertMoney(
                "0",
                result.averageDailySpending()
        );

        assertEquals(0L, result.expenseCount());

        assertEquals(0L, result.incomeCount());
    }

    @Test
    @DisplayName("TC-25: Return NO_INCOME financial status")
    void shouldReturnNoIncomeStatus() {

        mockMonthlyAmounts(
                PERIOD,
                "0",
                "5000"
        );

        AnalyticsDto result =
                analyticsService.getAnalytics(
                        user,
                        MONTH,
                        YEAR
                );

        assertEquals(
                "NO_INCOME",
                result.financialStatus()
        );

        assertMoney("-5000", result.netSavings());

        assertMoney("0", result.savingsRate());
    }

    @Test
    @DisplayName("TC-26: Return DEFICIT financial status")
    void shouldReturnDeficitStatus() {

        mockMonthlyAmounts(
                PERIOD,
                "30000",
                "40000"
        );

        AnalyticsDto result =
                analyticsService.getAnalytics(
                        user,
                        MONTH,
                        YEAR
                );

        assertEquals(
                "DEFICIT",
                result.financialStatus()
        );

        assertMoney("-10000", result.netSavings());

        assertMoney("-33.33", result.savingsRate());
    }

    @Test
    @DisplayName("TC-27: Return HEALTHY at 20 percent boundary")
    void shouldReturnHealthyStatus() {

        mockMonthlyAmounts(
                PERIOD,
                "50000",
                "40000"
        );

        AnalyticsDto result =
                analyticsService.getAnalytics(
                        user,
                        MONTH,
                        YEAR
                );

        assertEquals(
                "HEALTHY",
                result.financialStatus()
        );

        assertMoney("10000", result.netSavings());

        assertMoney("20.00", result.savingsRate());
    }

    @Test
    @DisplayName("TC-28: Return MODERATE at 10 percent boundary")
    void shouldReturnModerateStatus() {

        mockMonthlyAmounts(
                PERIOD,
                "50000",
                "45000"
        );

        AnalyticsDto result =
                analyticsService.getAnalytics(
                        user,
                        MONTH,
                        YEAR
                );

        assertEquals(
                "MODERATE",
                result.financialStatus()
        );

        assertMoney("5000", result.netSavings());

        assertMoney("10.00", result.savingsRate());
    }

    @Test
    @DisplayName("TC-29: Return NEEDS_ATTENTION below 10 percent")
    void shouldReturnNeedsAttentionStatus() {

        mockMonthlyAmounts(
                PERIOD,
                "50000",
                "47500"
        );

        AnalyticsDto result =
                analyticsService.getAnalytics(
                        user,
                        MONTH,
                        YEAR
                );

        assertEquals(
                "NEEDS_ATTENTION",
                result.financialStatus()
        );

        assertMoney("2500", result.netSavings());

        assertMoney("5.00", result.savingsRate());
    }

    // ==========================================
    // USER DATA ISOLATION TEST
    // ==========================================

    @Test
    @DisplayName("TC-30: Verify user-scoped analytics and counts")
    void shouldMaintainUserDataIsolation() {

        mockMonthlyAmounts(
                PERIOD,
                "60000",
                "35000"
        );

        when(expenseRepository
                .countByUserIdAndDateBetween(
                        user.getId(),
                        START_DATE,
                        END_DATE
                )).thenReturn(12L);

        when(incomeRepository
                .countByUserIdAndDateBetween(
                        user.getId(),
                        START_DATE,
                        END_DATE
                )).thenReturn(3L);

        when(expenseRepository
                .getCategoryWiseMonthlyExpenses(
                        user.getId(),
                        START_DATE,
                        END_DATE
                )).thenReturn(
                        Collections.singletonList(
                                new Object[]{
                                        "Food",
                                        new BigDecimal("35000")
                                }
                        )
                );

        when(incomeRepository
                .getCategoryWiseMonthlyIncome(
                        user.getId(),
                        START_DATE,
                        END_DATE
                )).thenReturn(
                        Collections.singletonList(
                                new Object[]{
                                        "Salary",
                                        new BigDecimal("60000")
                                }
                        )
                );

        AnalyticsDto result =
                analyticsService.getAnalytics(
                        user,
                        MONTH,
                        YEAR
                );

        assertMoney("60000", result.totalIncome());

        assertMoney("35000", result.totalExpenses());

        assertMoney("25000", result.netSavings());

        assertEquals(12L, result.expenseCount());

        assertEquals(3L, result.incomeCount());

        assertMoney(
                "35000",
                result.categoryExpenses().get("Food")
        );

        assertMoney(
                "60000",
                result.incomeSources().get("Salary")
        );

        assertEquals(
                6,
                result.monthlyTrends().size()
        );

        verify(incomeRepository, times(7))
                .calculateMonthlyIncome(
                        eq(user.getId()),
                        any(LocalDate.class),
                        any(LocalDate.class)
                );

        verify(expenseRepository, times(7))
                .calculateMonthlyExpenses(
                        eq(user.getId()),
                        any(LocalDate.class),
                        any(LocalDate.class)
                );

        verify(expenseRepository)
                .countByUserIdAndDateBetween(
                        user.getId(),
                        START_DATE,
                        END_DATE
                );

        verify(incomeRepository)
                .countByUserIdAndDateBetween(
                        user.getId(),
                        START_DATE,
                        END_DATE
                );

        verify(expenseRepository)
                .getCategoryWiseMonthlyExpenses(
                        user.getId(),
                        START_DATE,
                        END_DATE
                );

        verify(incomeRepository)
                .getCategoryWiseMonthlyIncome(
                        user.getId(),
                        START_DATE,
                        END_DATE
                );

        verify(expenseRepository, never())
                .calculateMonthlyExpenses(
                        eq(anotherUser.getId()),
                        any(LocalDate.class),
                        any(LocalDate.class)
                );

        verify(incomeRepository, never())
                .calculateMonthlyIncome(
                        eq(anotherUser.getId()),
                        any(LocalDate.class),
                        any(LocalDate.class)
                );

        verify(expenseRepository, never())
                .countByUserIdAndDateBetween(
                        eq(anotherUser.getId()),
                        any(LocalDate.class),
                        any(LocalDate.class)
                );

        verify(incomeRepository, never())
                .countByUserIdAndDateBetween(
                        eq(anotherUser.getId()),
                        any(LocalDate.class),
                        any(LocalDate.class)
                );

        verify(expenseRepository, never())
                .getCategoryWiseMonthlyExpenses(
                        eq(anotherUser.getId()),
                        any(LocalDate.class),
                        any(LocalDate.class)
                );

        verify(incomeRepository, never())
                .getCategoryWiseMonthlyIncome(
                        eq(anotherUser.getId()),
                        any(LocalDate.class),
                        any(LocalDate.class)
                );

        verifyNoMoreInteractions(
                expenseRepository,
                incomeRepository
        );
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private void mockMonthlyAmounts(
            YearMonth period,
            String income,
            String expenses
    ) {

        LocalDate startDate =
                period.atDay(1);

        LocalDate endDate =
                period.atEndOfMonth();

        when(incomeRepository.calculateMonthlyIncome(
                user.getId(),
                startDate,
                endDate
        )).thenReturn(new BigDecimal(income));

        when(expenseRepository.calculateMonthlyExpenses(
                user.getId(),
                startDate,
                endDate
        )).thenReturn(new BigDecimal(expenses));
    }

    private void assertMoney(
            String expected,
            BigDecimal actual
    ) {

        assertNotNull(
                actual,
                "Financial amount must not be null"
        );

        BigDecimal expectedAmount =
                new BigDecimal(expected);

        assertEquals(
                0,
                expectedAmount.compareTo(actual),
                "Expected amount: " + expectedAmount
                        + ", Actual amount: " + actual
        );
    }
}
