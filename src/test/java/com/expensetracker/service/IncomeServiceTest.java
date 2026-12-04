
package com.expensetracker.service;

import com.expensetracker.entity.Income;
import com.expensetracker.entity.User;
import com.expensetracker.repository.IncomeRepository;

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
@DisplayName("FinTrack Income Service Unit Tests")
class IncomeServiceTest {

    // ==========================================
    // MOCK DEPENDENCIES
    // ==========================================

    @Mock
    private IncomeRepository incomeRepository;

    @Mock
    private ExpenseService expenseService;

    @InjectMocks
    private IncomeService incomeService;

    // ==========================================
    // TEST DATA
    // ==========================================

    private User user;

    private User anotherUser;

    private Income salaryIncome;

    private Income freelanceIncome;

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

        salaryIncome = createIncome(
                101L,
                "Monthly Salary",
                "50000.00",
                "Salary",
                user
        );

        freelanceIncome = createIncome(
                102L,
                "Freelance Project",
                "10000.00",
                "Freelancing",
                user
        );

    }

    // ==========================================
    // TEST 01 - CREATE INCOME
    // ==========================================

    @Test
    @DisplayName("TC-01: Create new income successfully")
    void shouldCreateNewIncome() {

        Income newIncome = createIncome(
                null,
                "  Rental Income  ",
                "15000.00",
                "Rental",
                anotherUser
        );

        when(incomeRepository.save(any(Income.class)))
                .thenAnswer(invocation -> {

                    Income savedIncome =
                            invocation.getArgument(0);

                    savedIncome.setId(103L);

                    return savedIncome;

                });

        incomeService.saveIncome(newIncome, user);

        ArgumentCaptor<Income> captor =
                ArgumentCaptor.forClass(Income.class);

        verify(incomeRepository).save(captor.capture());

        Income savedIncome = captor.getValue();

        assertAll(

                () -> assertEquals(
                        103L,
                        savedIncome.getId()
                ),

                () -> assertEquals(
                        "Rental Income",
                        savedIncome.getSource()
                ),

                () -> assertMoney(
                        "15000.00",
                        savedIncome.getAmount()
                ),

                () -> assertEquals(
                        "Rental",
                        savedIncome.getCategory()
                ),

                () -> assertEquals(
                        newIncome.getDate(),
                        savedIncome.getDate()
                ),

                () -> assertEquals(
                        newIncome.getDescription(),
                        savedIncome.getDescription()
                ),

                () -> assertSame(
                        user,
                        savedIncome.getUser()
                )

        );

        verify(incomeRepository, never())
                .findByIdAndUserId(anyLong(), anyLong());

    }

    // ==========================================
    // TEST 02 - UPDATE INCOME
    // ==========================================

    @Test
    @DisplayName("TC-02: Update existing income")
    void shouldUpdateExistingIncome() {

        Income updatedIncome = createIncome(
                101L,
                "Updated Monthly Salary",
                "55000.00",
                "Salary",
                user
        );

        updatedIncome.setDescription(
                "Salary after increment"
        );

        updatedIncome.setDate(
                LocalDate.of(2026, 12, 5)
        );

        when(incomeRepository
                .findByIdAndUserId(101L, 1L))
                .thenReturn(Optional.of(salaryIncome));

        when(incomeRepository.save(any(Income.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        incomeService.saveIncome(updatedIncome, user);

        assertAll(

                () -> assertEquals(
                        "Updated Monthly Salary",
                        salaryIncome.getSource()
                ),

                () -> assertMoney(
                        "55000.00",
                        salaryIncome.getAmount()
                ),

                () -> assertEquals(
                        "Salary",
                        salaryIncome.getCategory()
                ),

                () -> assertEquals(
                        "Salary after increment",
                        salaryIncome.getDescription()
                ),

                () -> assertEquals(
                        LocalDate.of(2026, 12, 5),
                        salaryIncome.getDate()
                ),

                () -> assertSame(
                        user,
                        salaryIncome.getUser()
                )

        );

        verify(incomeRepository)
                .findByIdAndUserId(101L, 1L);

        verify(incomeRepository)
                .save(salaryIncome);

    }

    // ==========================================
    // TEST 03 - GET ALL USER INCOMES
    // ==========================================

    @Test
    @DisplayName("TC-03: Retrieve current user's incomes")
    void shouldGetAllIncomesForCurrentUser() {

        when(incomeRepository
                .findByUserIdOrderByDateDescIdDesc(1L))
                .thenReturn(
                        List.of(
                                freelanceIncome,
                                salaryIncome
                        )
                );

        List<Income> incomes =
                incomeService.getAllIncomes(user);

        assertNotNull(incomes);

        assertEquals(2, incomes.size());

        assertEquals(
                102L,
                incomes.get(0).getId()
        );

        assertTrue(
                incomes.stream()
                        .allMatch(income ->
                                income.getUser()
                                        .getId()
                                        .equals(user.getId()))
        );

        verify(incomeRepository)
                .findByUserIdOrderByDateDescIdDesc(1L);

    }

    // ==========================================
    // TEST 04 - EMPTY INCOME LIST
    // ==========================================

    @Test
    @DisplayName("TC-04: Return empty income list")
    void shouldReturnEmptyIncomeList() {

        when(incomeRepository
                .findByUserIdOrderByDateDescIdDesc(1L))
                .thenReturn(List.of());

        List<Income> incomes =
                incomeService.getAllIncomes(user);

        assertNotNull(incomes);

        assertTrue(incomes.isEmpty());

        verify(incomeRepository)
                .findByUserIdOrderByDateDescIdDesc(1L);

    }

    // ==========================================
    // TEST 05 - FIND INCOME BY ID
    // ==========================================

    @Test
    @DisplayName("TC-05: Find income by ID")
    void shouldFindIncomeById() {

        when(incomeRepository
                .findByIdAndUserId(101L, 1L))
                .thenReturn(Optional.of(salaryIncome));

        Income result =
                incomeService.getIncomeById(101L, user);

        assertNotNull(result);

        assertAll(

                () -> assertEquals(
                        101L,
                        result.getId()
                ),

                () -> assertEquals(
                        "Monthly Salary",
                        result.getSource()
                ),

                () -> assertMoney(
                        "50000.00",
                        result.getAmount()
                ),

                () -> assertSame(
                        user,
                        result.getUser()
                )

        );

        verify(incomeRepository)
                .findByIdAndUserId(101L, 1L);

    }

    // ==========================================
    // TEST 06 - INCOME NOT FOUND
    // ==========================================

    @Test
    @DisplayName("TC-06: Throw 404 when income does not exist")
    void shouldThrowExceptionWhenIncomeNotFound() {

        when(incomeRepository
                .findByIdAndUserId(999L, 1L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> incomeService
                                .getIncomeById(999L, user)
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verify(incomeRepository)
                .findByIdAndUserId(999L, 1L);

    }

    // ==========================================
    // TEST 07 - DELETE INCOME
    // ==========================================

    @Test
    @DisplayName("TC-07: Delete existing income")
    void shouldDeleteIncomeSuccessfully() {

        when(incomeRepository
                .findByIdAndUserId(101L, 1L))
                .thenReturn(Optional.of(salaryIncome));

        incomeService.deleteIncome(101L, user);

        verify(incomeRepository)
                .findByIdAndUserId(101L, 1L);

        verify(incomeRepository)
                .delete(salaryIncome);

    }

    // ==========================================
    // TEST 08 - DELETE NONEXISTENT INCOME
    // ==========================================

    @Test
    @DisplayName("TC-08: Prevent deletion of nonexistent income")
    void shouldNotDeleteNonexistentIncome() {

        when(incomeRepository
                .findByIdAndUserId(999L, 1L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> incomeService
                                .deleteIncome(999L, user)
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verify(incomeRepository, never())
                .delete(any(Income.class));

        verify(incomeRepository, never())
                .deleteById(anyLong());

    }

    // ==========================================
    // TEST 09 - TOTAL INCOME
    // ==========================================

    @Test
    @DisplayName("TC-09: Calculate total income correctly")
    void shouldCalculateTotalIncome() {

        when(incomeRepository
                .calculateTotalIncome(1L))
                .thenReturn(
                        new BigDecimal("60000.00")
                );

        BigDecimal totalIncome =
                incomeService.getTotalIncome(user);

        assertMoney(
                "60000.00",
                totalIncome
        );

        verify(incomeRepository)
                .calculateTotalIncome(1L);

    }

    // ==========================================
    // TEST 10 - NULL INCOME TOTAL
    // ==========================================

    @Test
    @DisplayName("TC-10: Return zero when income total is null")
    void shouldReturnZeroWhenIncomeTotalIsNull() {

        when(incomeRepository
                .calculateTotalIncome(1L))
                .thenReturn(null);

        BigDecimal totalIncome =
                incomeService.getTotalIncome(user);

        assertMoney(
                "0.00",
                totalIncome
        );

        verify(incomeRepository)
                .calculateTotalIncome(1L);

    }

    // ==========================================
    // TEST 11 - INCOME COUNT
    // ==========================================

    @Test
    @DisplayName("TC-11: Return correct income count")
    void shouldReturnIncomeCount() {

        when(incomeRepository
                .countByUserId(1L))
                .thenReturn(2L);

        long count =
                incomeService.getIncomeCount(user);

        assertEquals(2L, count);

        verify(incomeRepository)
                .countByUserId(1L);

    }

    // ==========================================
    // TEST 12 - ZERO INCOME COUNT
    // ==========================================

    @Test
    @DisplayName("TC-12: Return zero income count")
    void shouldReturnZeroIncomeCount() {

        when(incomeRepository
                .countByUserId(1L))
                .thenReturn(0L);

        long count =
                incomeService.getIncomeCount(user);

        assertEquals(0L, count);

        verify(incomeRepository)
                .countByUserId(1L);

    }

    // ==========================================
    // TEST 13 - POSITIVE NET SAVINGS
    // ==========================================

    @Test
    @DisplayName("TC-13: Calculate positive net savings")
    void shouldCalculatePositiveNetSavings() {

        when(incomeRepository
                .calculateTotalIncome(1L))
                .thenReturn(
                        new BigDecimal("60000.00")
                );

        when(expenseService
                .getTotalExpenses(user))
                .thenReturn(
                        new BigDecimal("35000.00")
                );

        BigDecimal netSavings =
                incomeService.getNetSavings(user);

        assertMoney(
                "25000.00",
                netSavings
        );

        verify(incomeRepository)
                .calculateTotalIncome(1L);

        verify(expenseService)
                .getTotalExpenses(user);

    }

    // ==========================================
    // TEST 14 - NEGATIVE NET SAVINGS
    // ==========================================

    @Test
    @DisplayName("TC-14: Calculate negative net savings")
    void shouldCalculateNegativeNetSavings() {

        when(incomeRepository
                .calculateTotalIncome(1L))
                .thenReturn(
                        new BigDecimal("30000.00")
                );

        when(expenseService
                .getTotalExpenses(user))
                .thenReturn(
                        new BigDecimal("40000.00")
                );

        BigDecimal netSavings =
                incomeService.getNetSavings(user);

        assertMoney(
                "-10000.00",
                netSavings
        );

    }

    // ==========================================
    // TEST 15 - SAVINGS RATE
    // ==========================================

    @Test
    @DisplayName("TC-15: Calculate savings rate with rounding")
    void shouldCalculateSavingsRate() {

        when(incomeRepository
                .calculateTotalIncome(1L))
                .thenReturn(
                        new BigDecimal("60000.00")
                );

        when(expenseService
                .getTotalExpenses(user))
                .thenReturn(
                        new BigDecimal("35000.00")
                );

        BigDecimal savingsRate =
                incomeService.getSavingsRate(user);

        assertMoney(
                "41.67",
                savingsRate
        );

        assertEquals(
                2,
                savingsRate.scale()
        );

    }

    // ==========================================
    // TEST 16 - ZERO INCOME SAVINGS RATE
    // ==========================================

    @Test
    @DisplayName("TC-16: Handle zero income without division error")
    void shouldReturnZeroSavingsRateWhenIncomeIsZero() {

        when(incomeRepository
                .calculateTotalIncome(1L))
                .thenReturn(BigDecimal.ZERO);

        BigDecimal savingsRate =
                assertDoesNotThrow(
                        () -> incomeService
                                .getSavingsRate(user)
                );

        assertMoney(
                "0.00",
                savingsRate
        );

    }

    // ==========================================
    // TEST 17 - NEGATIVE SAVINGS RATE
    // ==========================================

    @Test
    @DisplayName("TC-17: Calculate negative savings rate")
    void shouldCalculateNegativeSavingsRate() {

        when(incomeRepository
                .calculateTotalIncome(1L))
                .thenReturn(
                        new BigDecimal("30000.00")
                );

        when(expenseService
                .getTotalExpenses(user))
                .thenReturn(
                        new BigDecimal("40000.00")
                );

        BigDecimal savingsRate =
                incomeService.getSavingsRate(user);

        assertMoney(
                "-33.33",
                savingsRate
        );

    }

    // ==========================================
    // TEST 18 - UNAUTHORIZED ACCESS
    // ==========================================

    @Test
    @DisplayName("TC-18: Prevent access to another user's income")
    void shouldPreventUnauthorizedIncomeAccess() {

        when(incomeRepository
                .findByIdAndUserId(101L, 2L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> incomeService.getIncomeById(
                                101L,
                                anotherUser
                        )
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verify(incomeRepository)
                .findByIdAndUserId(101L, 2L);

        verify(incomeRepository, never())
                .findById(anyLong());

    }

    // ==========================================
    // TEST 19 - UNAUTHORIZED UPDATE
    // ==========================================

    @Test
    @DisplayName("TC-19: Prevent updating another user's income")
    void shouldPreventUnauthorizedIncomeUpdate() {

        Income unauthorizedUpdate = createIncome(
                101L,
                "Unauthorized Update",
                "99999.00",
                "Salary",
                anotherUser
        );

        when(incomeRepository
                .findByIdAndUserId(101L, 2L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> incomeService.saveIncome(
                                unauthorizedUpdate,
                                anotherUser
                        )
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verify(incomeRepository)
                .findByIdAndUserId(101L, 2L);

        verify(incomeRepository, never())
                .save(any(Income.class));

    }

    // ==========================================
    // TEST 20 - UNAUTHORIZED DELETE
    // ==========================================

    @Test
    @DisplayName("TC-20: Prevent deleting another user's income")
    void shouldPreventUnauthorizedIncomeDeletion() {

        when(incomeRepository
                .findByIdAndUserId(101L, 2L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> incomeService.deleteIncome(
                                101L,
                                anotherUser
                        )
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verify(incomeRepository)
                .findByIdAndUserId(101L, 2L);

        verify(incomeRepository, never())
                .delete(any(Income.class));

        verify(incomeRepository, never())
                .deleteById(anyLong());

    }

    // ==========================================
    // HELPER METHOD - CREATE USER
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
    // HELPER METHOD - CREATE INCOME
    // ==========================================

    private Income createIncome(
            Long id,
            String source,
            String amount,
            String category,
            User owner
    ) {

        Income testIncome = new Income();

        testIncome.setId(id);
        testIncome.setSource(source);
        testIncome.setAmount(new BigDecimal(amount));
        testIncome.setCategory(category);
        testIncome.setDate(LocalDate.of(2026, 12, 1));
        testIncome.setDescription("Automated test income");
        testIncome.setUser(owner);

        return testIncome;

    }

    // ==========================================
    // HELPER METHOD - MONEY ASSERTION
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
                "Expected financial amount: " + expected
                        + ", actual: " + actual
        );

    }

}
