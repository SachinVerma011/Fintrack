
package com.expensetracker.service;

import com.expensetracker.entity.Expense;
import com.expensetracker.entity.User;
import com.expensetracker.repository.ExpenseRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Expense Service Unit Tests")
class ExpenseServiceTest {

    // ==========================================
    // MOCK DEPENDENCIES
    // ==========================================

    @Mock
    private ExpenseRepository expenseRepository;

    @InjectMocks
    private ExpenseService expenseService;

    // ==========================================
    // TEST DATA
    // ==========================================

    private User user;

    private User anotherUser;

    private Expense expense;

    private Expense secondExpense;

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        user = new User();
        user.setId(1L);
        user.setName("Test User");
        user.setEmail("test@fintrack.example");
        user.setPassword("test-password");
        user.setRole("ROLE_USER");

        anotherUser = new User();
        anotherUser.setId(2L);
        anotherUser.setName("Another User");
        anotherUser.setEmail("another@fintrack.example");
        anotherUser.setPassword("test-password");
        anotherUser.setRole("ROLE_USER");

        expense = createExpense(
                101L,
                "Grocery Shopping",
                "1500.00",
                "Food",
                user
        );

        secondExpense = createExpense(
                102L,
                "Bus Ticket",
                "500.00",
                "Travel",
                user
        );

    }

    // ==========================================
    // TEST 01 - CREATE EXPENSE
    // ==========================================

    @Test
    @DisplayName("TC-01: Create a new expense successfully")
    void shouldCreateNewExpense() {

        Expense newExpense = createExpense(
                null,
                "  Mobile Recharge  ",
                "299.00",
                "Bills",
                user
        );

        when(expenseRepository.save(any(Expense.class)))
                .thenAnswer(invocation -> {

                    Expense savedExpense =
                            invocation.getArgument(0);

                    savedExpense.setId(103L);

                    return savedExpense;

                });

        expenseService.saveExpense(newExpense, user);

        verify(expenseRepository).save(
                argThat(savedExpense ->

                        Long.valueOf(103L)
                                .equals(savedExpense.getId())

                        && "Mobile Recharge"
                                .equals(savedExpense.getTitle())

                        && new BigDecimal("299.00")
                                .compareTo(savedExpense.getAmount()) == 0

                        && "Bills"
                                .equals(savedExpense.getCategory())

                        && user.equals(savedExpense.getUser())

                )
        );

        verify(expenseRepository, never())
                .findByIdAndUserId(anyLong(), anyLong());

    }

    // ==========================================
    // TEST 02 - UPDATE EXPENSE
    // ==========================================

    @Test
    @DisplayName("TC-02: Update an existing expense")
    void shouldUpdateExistingExpense() {

        Expense updatedExpense = createExpense(
                101L,
                "Updated Grocery Shopping",
                "2000.00",
                "Food",
                user
        );

        when(expenseRepository.findByIdAndUserId(101L, 1L))
                .thenReturn(Optional.of(expense));

        when(expenseRepository.save(any(Expense.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        expenseService.saveExpense(updatedExpense, user);

        assertAll(

                () -> assertEquals(
                        "Updated Grocery Shopping",
                        expense.getTitle()
                ),

                () -> assertEquals(
                        0,
                        new BigDecimal("2000.00")
                                .compareTo(expense.getAmount())
                ),

                () -> assertEquals(
                        "Food",
                        expense.getCategory()
                ),

                () -> assertEquals(
                        user,
                        expense.getUser()
                )

        );

        verify(expenseRepository)
                .findByIdAndUserId(101L, 1L);

        verify(expenseRepository).save(expense);

    }

    // ==========================================
    // TEST 03 - GET ALL USER EXPENSES
    // ==========================================

    @Test
    @DisplayName("TC-03: Retrieve expenses belonging to current user")
    void shouldGetAllExpensesForCurrentUser() {

        when(expenseRepository
                .findByUserIdOrderByDateDescIdDesc(1L))
                .thenReturn(
                        List.of(secondExpense, expense)
                );

        List<Expense> expenses =
                expenseService.getAllExpenses(user);

        assertNotNull(expenses);
        assertEquals(2, expenses.size());

        assertEquals(
                102L,
                expenses.get(0).getId()
        );

        assertTrue(
                expenses.stream()
                        .allMatch(item ->
                                item.getUser()
                                        .getId()
                                        .equals(user.getId()))
        );

        verify(expenseRepository)
                .findByUserIdOrderByDateDescIdDesc(1L);

    }

    // ==========================================
    // TEST 04 - EMPTY EXPENSE LIST
    // ==========================================

    @Test
    @DisplayName("TC-04: Return empty list when no expenses exist")
    void shouldReturnEmptyExpenseList() {

        when(expenseRepository
                .findByUserIdOrderByDateDescIdDesc(1L))
                .thenReturn(List.of());

        List<Expense> expenses =
                expenseService.getAllExpenses(user);

        assertNotNull(expenses);
        assertTrue(expenses.isEmpty());

        verify(expenseRepository)
                .findByUserIdOrderByDateDescIdDesc(1L);

    }

    // ==========================================
    // TEST 05 - GET EXPENSE BY ID
    // ==========================================

    @Test
    @DisplayName("TC-05: Find an existing expense by ID")
    void shouldFindExpenseById() {

        when(expenseRepository
                .findByIdAndUserId(101L, 1L))
                .thenReturn(Optional.of(expense));

        Expense result =
                expenseService.getExpenseById(101L, user);

        assertNotNull(result);

        assertAll(

                () -> assertEquals(
                        101L,
                        result.getId()
                ),

                () -> assertEquals(
                        "Grocery Shopping",
                        result.getTitle()
                ),

                () -> assertEquals(
                        user,
                        result.getUser()
                )

        );

        verify(expenseRepository)
                .findByIdAndUserId(101L, 1L);

    }

    // ==========================================
    // TEST 06 - EXPENSE NOT FOUND
    // ==========================================

    @Test
    @DisplayName("TC-06: Throw 404 when expense does not exist")
    void shouldThrowExceptionWhenExpenseNotFound() {

        when(expenseRepository
                .findByIdAndUserId(999L, 1L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> expenseService
                                .getExpenseById(999L, user)
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verify(expenseRepository)
                .findByIdAndUserId(999L, 1L);

    }

    // ==========================================
    // TEST 07 - DELETE EXPENSE
    // ==========================================

    @Test
    @DisplayName("TC-07: Delete an existing expense")
    void shouldDeleteExpenseSuccessfully() {

        when(expenseRepository
                .findByIdAndUserId(101L, 1L))
                .thenReturn(Optional.of(expense));

        expenseService.deleteExpense(101L, user);

        verify(expenseRepository)
                .findByIdAndUserId(101L, 1L);

        verify(expenseRepository)
                .delete(expense);

    }

    // ==========================================
    // TEST 08 - DELETE INVALID EXPENSE
    // ==========================================

    @Test
    @DisplayName("TC-08: Prevent deletion of nonexistent expense")
    void shouldNotDeleteNonexistentExpense() {

        when(expenseRepository
                .findByIdAndUserId(999L, 1L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> expenseService
                                .deleteExpense(999L, user)
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verify(expenseRepository, never())
                .delete(any(Expense.class));

        verify(expenseRepository, never())
                .deleteById(anyLong());

    }

    // ==========================================
    // TEST 09 - TOTAL EXPENSE CALCULATION
    // ==========================================

    @Test
    @DisplayName("TC-09: Calculate total expense amount correctly")
    void shouldCalculateTotalExpenses() {

        when(expenseRepository
                .findByUserIdOrderByDateDescIdDesc(1L))
                .thenReturn(
                        List.of(expense, secondExpense)
                );

        BigDecimal total =
                expenseService.getTotalExpenses(user);

        assertNotNull(total);

        assertEquals(
                0,
                new BigDecimal("2000.00")
                        .compareTo(total)
        );

    }

    // ==========================================
    // TEST 10 - ZERO TOTAL EXPENSES
    // ==========================================

    @Test
    @DisplayName("TC-10: Return zero when user has no expenses")
    void shouldReturnZeroTotalExpenses() {

        when(expenseRepository
                .findByUserIdOrderByDateDescIdDesc(1L))
                .thenReturn(List.of());

        BigDecimal total =
                expenseService.getTotalExpenses(user);

        assertNotNull(total);

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(total)
        );

    }

    // ==========================================
    // TEST 11 - EXPENSE COUNT
    // ==========================================

    @Test
    @DisplayName("TC-11: Return correct expense count")
    void shouldReturnExpenseCount() {

        when(expenseRepository.countByUserId(1L))
                .thenReturn(2L);

        long count =
                expenseService.getExpenseCount(user);

        assertEquals(2L, count);

        verify(expenseRepository)
                .countByUserId(1L);

    }

    // ==========================================
    // TEST 12 - ZERO EXPENSE COUNT
    // ==========================================

    @Test
    @DisplayName("TC-12: Return zero expense count")
    void shouldReturnZeroExpenseCount() {

        when(expenseRepository.countByUserId(1L))
                .thenReturn(0L);

        long count =
                expenseService.getExpenseCount(user);

        assertEquals(0L, count);

        verify(expenseRepository)
                .countByUserId(1L);

    }

    // ==========================================
    // TEST 13 - CATEGORY-WISE EXPENSES
    // ==========================================

    @Test
    @DisplayName("TC-13: Calculate category-wise expense totals")
    void shouldCalculateCategoryWiseExpenses() {

        Expense additionalFoodExpense =
                createExpense(
                        103L,
                        "Restaurant",
                        "700.00",
                        "Food",
                        user
                );

        when(expenseRepository
                .findByUserIdOrderByDateDescIdDesc(1L))
                .thenReturn(
                        List.of(
                                expense,
                                secondExpense,
                                additionalFoodExpense
                        )
                );

        Map<String, BigDecimal> categoryExpenses =
                expenseService
                        .getCategoryWiseExpenses(user);

        assertNotNull(categoryExpenses);

        assertEquals(
                2,
                categoryExpenses.size()
        );

        assertTrue(
                categoryExpenses.containsKey("Food")
        );

        assertTrue(
                categoryExpenses.containsKey("Travel")
        );

        assertEquals(
                0,
                new BigDecimal("2200.00")
                        .compareTo(
                                categoryExpenses.get("Food")
                        )
        );

        assertEquals(
                0,
                new BigDecimal("500.00")
                        .compareTo(
                                categoryExpenses.get("Travel")
                        )
        );

    }

    // ==========================================
    // TEST 14 - UNAUTHORIZED UPDATE
    // ==========================================

    @Test
    @DisplayName("TC-14: Prevent updating another user's expense")
    void shouldPreventUnauthorizedExpenseUpdate() {

        Expense unauthorizedUpdate =
                createExpense(
                        101L,
                        "Unauthorized Update",
                        "9999.00",
                        "Shopping",
                        anotherUser
                );

        when(expenseRepository
                .findByIdAndUserId(101L, 2L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> expenseService.saveExpense(
                                unauthorizedUpdate,
                                anotherUser
                        )
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verify(expenseRepository)
                .findByIdAndUserId(101L, 2L);

        verify(expenseRepository, never())
                .save(any(Expense.class));

    }

    // ==========================================
    // TEST 15 - UNAUTHORIZED ACCESS
    // ==========================================

    @Test
    @DisplayName("TC-15: Prevent access to another user's expense")
    void shouldPreventUnauthorizedExpenseAccess() {

        when(expenseRepository
                .findByIdAndUserId(101L, 2L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> expenseService.getExpenseById(
                                101L,
                                anotherUser
                        )
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verify(expenseRepository)
                .findByIdAndUserId(101L, 2L);

        verify(expenseRepository, never())
                .findById(anyLong());

    }

    // ==========================================
    // HELPER METHOD - CREATE TEST EXPENSE
    // ==========================================

    private Expense createExpense(
            Long id,
            String title,
            String amount,
            String category,
            User owner
    ) {

        Expense testExpense = new Expense();

        testExpense.setId(id);
        testExpense.setTitle(title);
        testExpense.setAmount(new BigDecimal(amount));
        testExpense.setCategory(category);
        testExpense.setDate(LocalDate.of(2026, 12, 1));
        testExpense.setPaymentMethod("UPI");
        testExpense.setUser(owner);

        return testExpense;

    }

}
