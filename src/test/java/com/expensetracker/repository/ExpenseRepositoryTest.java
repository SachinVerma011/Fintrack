package com.expensetracker.repository;

import com.expensetracker.entity.Expense;
import com.expensetracker.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import org.springframework.test.context.ActiveProfiles;

import jakarta.persistence.EntityManager;

import javax.sql.DataSource;

import java.sql.Connection;
import java.sql.SQLException;

import java.math.BigDecimal;
import java.time.LocalDate;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:fintrack_repository_test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
@DisplayName("FinTrack Expense Repository Tests")
class ExpenseRepositoryTest {

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private DataSource dataSource;

    private static final LocalDate MONTH_START =
            LocalDate.of(2098, 1, 1);

    private static final LocalDate MONTH_END =
            LocalDate.of(2098, 1, 31);

    private static final LocalDate TEST_DATE =
            LocalDate.of(2098, 1, 15);

    private User user;

    private User anotherUser;

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() throws SQLException {

        verifyTestDatabase();

        user = createUser(
                "Expense Test User",
                "expense-user@fintrack.example"
        );

        anotherUser = createUser(
                "Another Expense User",
                "expense-other@fintrack.example"
        );
    }

    // ==========================================
    // TC-01: SAVE EXPENSE
    // ==========================================

    @Test
    @DisplayName("TC-01: Save expense successfully")
    void shouldSaveExpenseSuccessfully() {

        Expense saved = saveExpense(
                user,
                "Grocery Shopping",
                "1500.50",
                "Food",
                TEST_DATE
        );

        Long expenseId = saved.getId();

        entityManager.clear();

        Expense stored =
                expenseRepository.findById(expenseId)
                        .orElseThrow();

        assertAll(
                () -> assertNotNull(stored.getId()),

                () -> assertEquals(
                        "Grocery Shopping",
                        stored.getTitle()
                ),

                () -> assertMoney(
                        "1500.50",
                        stored.getAmount()
                ),

                () -> assertEquals(
                        "Food",
                        stored.getCategory()
                ),

                () -> assertEquals(
                        TEST_DATE,
                        stored.getDate()
                ),

                () -> assertEquals(
                        "UPI",
                        stored.getPaymentMethod()
                ),

                () -> assertEquals(
                        user.getId(),
                        stored.getUser().getId()
                )
        );
    }

    // ==========================================
    // TC-02: GENERATED EXPENSE IDS
    // ==========================================

    @Test
    @DisplayName("TC-02: Generate unique expense IDs")
    void shouldGenerateUniqueExpenseIds() {

        Expense first = createExpense(
                user,
                "First Expense",
                "500",
                "Food",
                TEST_DATE
        );

        Expense second = createExpense(
                user,
                "Second Expense",
                "1000",
                "Travel",
                TEST_DATE
        );

        assertNull(first.getId());

        assertNull(second.getId());

        expenseRepository.saveAndFlush(first);

        expenseRepository.saveAndFlush(second);

        assertNotNull(first.getId());

        assertNotNull(second.getId());

        assertTrue(first.getId() > 0);

        assertTrue(second.getId() > 0);

        assertNotEquals(
                first.getId(),
                second.getId()
        );
    }

    // ==========================================
    // TC-03: FIND OWNED EXPENSE
    // ==========================================

    @Test
    @DisplayName("TC-03: Find expense by ID and user ID")
    void shouldFindOwnedExpense() {

        Expense saved = saveExpense(
                user,
                "Electricity Bill",
                "2500",
                "Bills",
                TEST_DATE
        );

        Long expenseId = saved.getId();

        entityManager.clear();

        Optional<Expense> result =
                expenseRepository.findByIdAndUserId(
                        expenseId,
                        user.getId()
                );

        assertTrue(result.isPresent());

        Expense found = result.orElseThrow();

        assertEquals(
                expenseId,
                found.getId()
        );

        assertEquals(
                user.getId(),
                found.getUser().getId()
        );

        assertMoney(
                "2500",
                found.getAmount()
        );
    }

    // ==========================================
    // TC-04: USER DATA ISOLATION
    // ==========================================

    @Test
    @DisplayName("TC-04: Reject another user's expense lookup")
    void shouldRejectAnotherUsersExpenseLookup() {

        Expense saved = saveExpense(
                anotherUser,
                "Private Expense",
                "5000",
                "Shopping",
                TEST_DATE
        );

        Long expenseId = saved.getId();

        entityManager.clear();

        Optional<Expense> result =
                expenseRepository.findByIdAndUserId(
                        expenseId,
                        user.getId()
                );

        assertTrue(result.isEmpty());

        assertTrue(
                expenseRepository.findByIdAndUserId(
                        expenseId,
                        anotherUser.getId()
                ).isPresent()
        );
    }

    // ==========================================
    // TC-05: NONEXISTENT EXPENSE
    // ==========================================

    @Test
    @DisplayName("TC-05: Return empty for nonexistent expense")
    void shouldReturnEmptyForNonexistentExpense() {

        Optional<Expense> result =
                expenseRepository.findByIdAndUserId(
                        Long.MAX_VALUE,
                        user.getId()
                );

        assertTrue(result.isEmpty());
    }

    // ==========================================
    // TC-06: USER-SPECIFIC EXPENSE LIST
    // ==========================================

    @Test
    @DisplayName("TC-06: Retrieve only current user's expenses")
    void shouldRetrieveOnlyCurrentUsersExpenses() {

        saveExpense(
                user,
                "Food Expense",
                "1000",
                "Food",
                TEST_DATE
        );

        saveExpense(
                user,
                "Travel Expense",
                "2000",
                "Travel",
                TEST_DATE
        );

        saveExpense(
                anotherUser,
                "Other User Expense",
                "9000",
                "Shopping",
                TEST_DATE
        );

        entityManager.clear();

        List<Expense> expenses =
                expenseRepository
                        .findByUserIdOrderByDateDescIdDesc(
                                user.getId()
                        );

        assertEquals(2, expenses.size());

        assertTrue(
                expenses.stream().allMatch(
                        expense -> user.getId().equals(
                                expense.getUser().getId()
                        )
                )
        );

        assertFalse(
                expenses.stream().anyMatch(
                        expense -> "Other User Expense"
                                .equals(expense.getTitle())
                )
        );
    }

    // ==========================================
    // TC-07: DATE DESCENDING SORT
    // ==========================================

    @Test
    @DisplayName("TC-07: Sort expenses by date descending")
    void shouldSortExpensesByDateDescending() {

        saveExpense(
                user,
                "Oldest Expense",
                "100",
                "Food",
                LocalDate.of(2098, 1, 1)
        );

        saveExpense(
                user,
                "Newest Expense",
                "300",
                "Food",
                LocalDate.of(2098, 1, 31)
        );

        saveExpense(
                user,
                "Middle Expense",
                "200",
                "Food",
                LocalDate.of(2098, 1, 15)
        );

        entityManager.clear();

        List<Expense> expenses =
                expenseRepository
                        .findByUserIdOrderByDateDescIdDesc(
                                user.getId()
                        );

        assertEquals(3, expenses.size());

        assertEquals(
                List.of(
                        "Newest Expense",
                        "Middle Expense",
                        "Oldest Expense"
                ),

                expenses.stream()
                        .map(Expense::getTitle)
                        .toList()
        );
    }

    // ==========================================
    // TC-08: SECONDARY ID SORT
    // ==========================================

    @Test
    @DisplayName("TC-08: Sort same-date expenses by ID descending")
    void shouldSortSameDateExpensesByIdDescending() {

        Expense first = saveExpense(
                user,
                "First Expense",
                "100",
                "Food",
                TEST_DATE
        );

        Expense second = saveExpense(
                user,
                "Second Expense",
                "200",
                "Food",
                TEST_DATE
        );

        Expense third = saveExpense(
                user,
                "Third Expense",
                "300",
                "Food",
                TEST_DATE
        );

        entityManager.clear();

        List<Expense> expenses =
                expenseRepository
                        .findByUserIdOrderByDateDescIdDesc(
                                user.getId()
                        );

        assertEquals(
                List.of(
                        third.getId(),
                        second.getId(),
                        first.getId()
                ),

                expenses.stream()
                        .map(Expense::getId)
                        .toList()
        );
    }

    // ==========================================
    // TC-09: EMPTY EXPENSE LIST
    // ==========================================

    @Test
    @DisplayName("TC-09: Return empty list for user without expenses")
    void shouldReturnEmptyExpenseList() {

        saveExpense(
                anotherUser,
                "Other Expense",
                "500",
                "Food",
                TEST_DATE
        );

        entityManager.clear();

        List<Expense> expenses =
                expenseRepository
                        .findByUserIdOrderByDateDescIdDesc(
                                user.getId()
                        );

        assertNotNull(expenses);

        assertTrue(expenses.isEmpty());
    }

    // ==========================================
    // TC-10: COUNT USER EXPENSES
    // ==========================================

    @Test
    @DisplayName("TC-10: Count only current user's expenses")
    void shouldCountOnlyCurrentUsersExpenses() {

        saveExpense(
                user,
                "Expense One",
                "100",
                "Food",
                TEST_DATE
        );

        saveExpense(
                user,
                "Expense Two",
                "200",
                "Travel",
                TEST_DATE
        );

        saveExpense(
                user,
                "Expense Three",
                "300",
                "Bills",
                TEST_DATE
        );

        saveExpense(
                anotherUser,
                "Other Expense",
                "500",
                "Shopping",
                TEST_DATE
        );

        entityManager.clear();

        assertEquals(
                3L,
                expenseRepository.countByUserId(
                        user.getId()
                )
        );

        assertEquals(
                1L,
                expenseRepository.countByUserId(
                        anotherUser.getId()
                )
        );
    }

    // ==========================================
    // TC-11: ZERO EXPENSE COUNT
    // ==========================================

    @Test
    @DisplayName("TC-11: Return zero count for empty account")
    void shouldReturnZeroExpenseCount() {

        saveExpense(
                anotherUser,
                "Other Expense",
                "1000",
                "Food",
                TEST_DATE
        );

        assertEquals(
                0L,
                expenseRepository.countByUserId(
                        user.getId()
                )
        );
    }

    // ==========================================
    // TC-12: MONTHLY EXPENSE AGGREGATION
    // ==========================================

    @Test
    @DisplayName("TC-12: Calculate monthly expenses accurately")
    void shouldCalculateMonthlyExpenses() {

        saveExpense(
                user,
                "Groceries",
                "1500.25",
                "Food",
                TEST_DATE
        );

        saveExpense(
                user,
                "Transport",
                "750.50",
                "Travel",
                TEST_DATE
        );

        saveExpense(
                user,
                "Internet Bill",
                "499.25",
                "Bills",
                TEST_DATE
        );

        saveExpense(
                anotherUser,
                "Other User Expense",
                "9999",
                "Food",
                TEST_DATE
        );

        entityManager.clear();

        BigDecimal total =
                expenseRepository.calculateMonthlyExpenses(
                        user.getId(),
                        MONTH_START,
                        MONTH_END
                );

        assertMoney("2750.00", total);
    }

    // ==========================================
    // TC-13: MONTHLY DATE BOUNDARIES
    // ==========================================

    @Test
    @DisplayName("TC-13: Include start and end dates only within range")
    void shouldRespectMonthlyDateBoundaries() {

        saveExpense(
                user,
                "Previous Month",
                "9000",
                "Food",
                MONTH_START.minusDays(1)
        );

        saveExpense(
                user,
                "First Day",
                "1000",
                "Food",
                MONTH_START
        );

        saveExpense(
                user,
                "Middle Day",
                "2000",
                "Travel",
                TEST_DATE
        );

        saveExpense(
                user,
                "Last Day",
                "3000",
                "Bills",
                MONTH_END
        );

        saveExpense(
                user,
                "Next Month",
                "8000",
                "Shopping",
                MONTH_END.plusDays(1)
        );

        entityManager.clear();

        BigDecimal total =
                expenseRepository.calculateMonthlyExpenses(
                        user.getId(),
                        MONTH_START,
                        MONTH_END
                );

        assertMoney("6000", total);
    }

    // ==========================================
    // TC-14: EMPTY MONTHLY AGGREGATION
    // ==========================================

    @Test
    @DisplayName("TC-14: Handle monthly sum without matching expenses")
    void shouldHandleEmptyMonthlyAggregation() {

        saveExpense(
                user,
                "Previous Month Expense",
                "1000",
                "Food",
                MONTH_START.minusDays(1)
        );

        saveExpense(
                anotherUser,
                "Other User Expense",
                "5000",
                "Food",
                TEST_DATE
        );

        entityManager.clear();

        BigDecimal total =
                expenseRepository.calculateMonthlyExpenses(
                        user.getId(),
                        MONTH_START,
                        MONTH_END
                );

        // Supports SUM returning null or
        // COALESCE(SUM(...), 0) returning zero.

        assertMoney(
                "0",
                total == null
                        ? BigDecimal.ZERO
                        : total
        );
    }

    // ==========================================
    // TC-15: CATEGORY MONTHLY AGGREGATION
    // ==========================================

    @Test
    @DisplayName("TC-15: Calculate category-specific monthly expenses")
    void shouldCalculateCategoryMonthlyExpenses() {

        saveExpense(
                user,
                "Groceries",
                "1200",
                "Food",
                TEST_DATE
        );

        saveExpense(
                user,
                "Restaurant",
                "800",
                "Food",
                TEST_DATE
        );

        saveExpense(
                user,
                "Transport",
                "1500",
                "Travel",
                TEST_DATE
        );

        saveExpense(
                user,
                "Previous Month Food",
                "7000",
                "Food",
                MONTH_START.minusDays(1)
        );

        saveExpense(
                anotherUser,
                "Other User Food",
                "9000",
                "Food",
                TEST_DATE
        );

        entityManager.clear();

        BigDecimal foodTotal =
                expenseRepository
                        .calculateCategoryMonthlyExpenses(
                                user.getId(),
                                "Food",
                                MONTH_START,
                                MONTH_END
                        );

        BigDecimal travelTotal =
                expenseRepository
                        .calculateCategoryMonthlyExpenses(
                                user.getId(),
                                "Travel",
                                MONTH_START,
                                MONTH_END
                        );

        assertMoney("2000", foodTotal);

        assertMoney("1500", travelTotal);
    }

    // ==========================================
    // TC-16: MONTHLY EXPENSE COUNT
    // ==========================================

    @Test
    @DisplayName("TC-16: Count transactions within monthly boundaries")
    void shouldCountMonthlyTransactions() {

        saveExpense(
                user,
                "First Day Expense",
                "100",
                "Food",
                MONTH_START
        );

        saveExpense(
                user,
                "Middle Day Expense",
                "200",
                "Travel",
                TEST_DATE
        );

        saveExpense(
                user,
                "Last Day Expense",
                "300",
                "Bills",
                MONTH_END
        );

        saveExpense(
                user,
                "Previous Month Expense",
                "400",
                "Food",
                MONTH_START.minusDays(1)
        );

        saveExpense(
                user,
                "Next Month Expense",
                "500",
                "Food",
                MONTH_END.plusDays(1)
        );

        saveExpense(
                anotherUser,
                "Other User Expense",
                "600",
                "Food",
                TEST_DATE
        );

        entityManager.clear();

        long count =
                expenseRepository.countByUserIdAndDateBetween(
                        user.getId(),
                        MONTH_START,
                        MONTH_END
                );

        assertEquals(3L, count);
    }

    // ==========================================
    // TC-17: CATEGORY-WISE GROUPED EXPENSES
    // ==========================================

    @Test
    @DisplayName("TC-17: Group monthly expenses by category")
    void shouldGroupMonthlyExpensesByCategory() {

        saveExpense(
                user,
                "Groceries",
                "1500",
                "Food",
                TEST_DATE
        );

        saveExpense(
                user,
                "Restaurant",
                "1000",
                "Food",
                TEST_DATE
        );

        saveExpense(
                user,
                "Transport",
                "1200",
                "Travel",
                TEST_DATE
        );

        saveExpense(
                user,
                "Internet",
                "800",
                "Bills",
                TEST_DATE
        );

        saveExpense(
                anotherUser,
                "Other User Food",
                "9000",
                "Food",
                TEST_DATE
        );

        saveExpense(
                user,
                "Previous Month Shopping",
                "7000",
                "Shopping",
                MONTH_START.minusDays(1)
        );

        entityManager.clear();

        List<Object[]> rows =
                expenseRepository
                        .getCategoryWiseMonthlyExpenses(
                                user.getId(),
                                MONTH_START,
                                MONTH_END
                        );

        assertEquals(3, rows.size());

        Map<String, BigDecimal> totals =
                rows.stream()
                        .collect(
                                Collectors.toMap(
                                        row -> (String) row[0],

                                        row -> (BigDecimal) row[1]
                                )
                        );

        assertMoney(
                "2500",
                totals.get("Food")
        );

        assertMoney(
                "1200",
                totals.get("Travel")
        );

        assertMoney(
                "800",
                totals.get("Bills")
        );

        assertFalse(
                totals.containsKey("Shopping")
        );

        // Verify descending aggregate order.

        assertEquals("Food", rows.get(0)[0]);

        assertEquals("Travel", rows.get(1)[0]);

        assertEquals("Bills", rows.get(2)[0]);
    }

    // ==========================================
    // TC-18: UPDATE EXPENSE
    // ==========================================

    @Test
    @DisplayName("TC-18: Update existing expense successfully")
    void shouldUpdateExistingExpense() {

        Expense saved = saveExpense(
                user,
                "Original Expense",
                "1000",
                "Food",
                TEST_DATE
        );

        Long expenseId = saved.getId();

        saved.setTitle("Updated Expense");

        saved.setAmount(
                new BigDecimal("2500.75")
        );

        saved.setCategory("Shopping");

        saved.setPaymentMethod("Cash");

        saved.setDate(
                LocalDate.of(2098, 1, 20)
        );

        expenseRepository.saveAndFlush(saved);

        entityManager.clear();

        Expense updated =
                expenseRepository.findByIdAndUserId(
                        expenseId,
                        user.getId()
                ).orElseThrow();

        assertAll(
                () -> assertEquals(
                        expenseId,
                        updated.getId()
                ),

                () -> assertEquals(
                        "Updated Expense",
                        updated.getTitle()
                ),

                () -> assertMoney(
                        "2500.75",
                        updated.getAmount()
                ),

                () -> assertEquals(
                        "Shopping",
                        updated.getCategory()
                ),

                () -> assertEquals(
                        "Cash",
                        updated.getPaymentMethod()
                ),

                () -> assertEquals(
                        LocalDate.of(2098, 1, 20),
                        updated.getDate()
                ),

                () -> assertEquals(
                        user.getId(),
                        updated.getUser().getId()
                )
        );

        assertEquals(
                1L,
                expenseRepository.countByUserId(
                        user.getId()
                )
        );
    }

    // ==========================================
    // TC-19: DELETE EXPENSE
    // ==========================================

    @Test
    @DisplayName("TC-19: Delete expense without affecting other user")
    void shouldDeleteExpenseSuccessfully() {

        Expense ownExpense = saveExpense(
                user,
                "Delete Expense",
                "1000",
                "Food",
                TEST_DATE
        );

        Expense otherExpense = saveExpense(
                anotherUser,
                "Keep Expense",
                "2000",
                "Travel",
                TEST_DATE
        );

        Long ownExpenseId = ownExpense.getId();

        Long otherExpenseId = otherExpense.getId();

        expenseRepository.deleteById(
                ownExpenseId
        );

        expenseRepository.flush();

        entityManager.clear();

        assertFalse(
                expenseRepository.existsById(
                        ownExpenseId
                )
        );

        assertTrue(
                expenseRepository.existsById(
                        otherExpenseId
                )
        );

        assertEquals(
                0L,
                expenseRepository.countByUserId(
                        user.getId()
                )
        );

        assertEquals(
                1L,
                expenseRepository.countByUserId(
                        anotherUser.getId()
                )
        );
    }

    // ==========================================
    // TC-20: SPECIFICATION AND PAGINATION
    // ==========================================

    @Test
    @DisplayName("TC-20: Filter and paginate user-specific expenses")
    void shouldFilterAndPaginateExpenses() {

        saveExpense(
                user,
                "Food Small",
                "100",
                "Food",
                TEST_DATE
        );

        saveExpense(
                user,
                "Food Medium",
                "500",
                "Food",
                TEST_DATE
        );

        saveExpense(
                user,
                "Food Large",
                "1000",
                "Food",
                TEST_DATE
        );

        saveExpense(
                user,
                "Travel Expense",
                "3000",
                "Travel",
                TEST_DATE
        );

        saveExpense(
                anotherUser,
                "Other User Food",
                "9000",
                "Food",
                TEST_DATE
        );

        entityManager.clear();

        Specification<Expense> specification =
                (root, query, criteriaBuilder) ->
                        criteriaBuilder.and(

                                criteriaBuilder.equal(
                                        root.get("user").get("id"),
                                        user.getId()
                                ),

                                criteriaBuilder.equal(
                                        root.get("category"),
                                        "Food"
                                )
                        );

        Sort sort = Sort.by(
                Sort.Order.desc("amount"),
                Sort.Order.desc("id")
        );

        PageRequest firstPageRequest =
                PageRequest.of(
                        0,
                        2,
                        sort
                );

        Page<Expense> firstPage =
                expenseRepository.findAll(
                        specification,
                        firstPageRequest
                );

        assertEquals(
                3L,
                firstPage.getTotalElements()
        );

        assertEquals(
                2,
                firstPage.getTotalPages()
        );

        assertEquals(
                2,
                firstPage.getNumberOfElements()
        );

        assertTrue(firstPage.isFirst());

        assertFalse(firstPage.isLast());

        assertMoney(
                "1000",
                firstPage.getContent()
                        .get(0)
                        .getAmount()
        );

        assertMoney(
                "500",
                firstPage.getContent()
                        .get(1)
                        .getAmount()
        );

        Page<Expense> secondPage =
                expenseRepository.findAll(
                        specification,
                        PageRequest.of(1, 2, sort)
                );

        assertEquals(
                1,
                secondPage.getNumberOfElements()
        );

        assertTrue(secondPage.isLast());

        assertMoney(
                "100",
                secondPage.getContent()
                        .get(0)
                        .getAmount()
        );

        assertTrue(
                firstPage.getContent()
                        .stream()
                        .allMatch(
                                expense -> user.getId()
                                        .equals(
                                                expense.getUser()
                                                        .getId()
                                        )
                        )
        );

        assertTrue(
                secondPage.getContent()
                        .stream()
                        .allMatch(
                                expense -> user.getId()
                                        .equals(
                                                expense.getUser()
                                                        .getId()
                                        )
                        )
        );
    }

    // ==========================================
    // HELPER: CREATE AND SAVE USER
    // ==========================================

    private User createUser(
            String name,
            String email
    ) {

        User result = new User();

        result.setName(name);

        result.setEmail(email);

        result.setPassword(
                "test-encoded-password"
        );

        result.setRole("ROLE_USER");

        return userRepository.saveAndFlush(
                result
        );
    }

    // ==========================================
    // HELPER: CREATE EXPENSE
    // ==========================================

    private Expense createExpense(
            User owner,
            String title,
            String amount,
            String category,
            LocalDate date
    ) {

        Expense expense = new Expense();

        expense.setTitle(title);

        expense.setAmount(
                new BigDecimal(amount)
        );

        expense.setCategory(category);

        expense.setDate(date);

        expense.setPaymentMethod("UPI");

        expense.setUser(owner);

        return expense;
    }

    // ==========================================
    // HELPER: SAVE EXPENSE
    // ==========================================

    private Expense saveExpense(
            User owner,
            String title,
            String amount,
            String category,
            LocalDate date
    ) {

        Expense expense = createExpense(
                owner,
                title,
                amount,
                category,
                date
        );

        return expenseRepository.saveAndFlush(
                expense
        );
    }

    // ==========================================
    // HELPER: VERIFY TEST DATABASE
    // ==========================================

    private void verifyTestDatabase()
            throws SQLException {

        try (Connection connection =
                     dataSource.getConnection()) {

            String databaseUrl =
                    connection.getMetaData()
                            .getURL();

            assertNotNull(databaseUrl);

            assertTrue(
                    databaseUrl.startsWith(
                            "jdbc:h2:mem:"
                    ),

                    "Tests must use an in-memory H2 database"
            );

            assertFalse(
                    databaseUrl.startsWith(
                            "jdbc:h2:file:"
                    ),

                    "Production database must not be used"
            );
        }
    }

    // ==========================================
    // HELPER: ASSERT BIGDECIMAL VALUES
    // ==========================================

    private void assertMoney(
            String expected,
            BigDecimal actual
    ) {

        assertNotNull(
                actual,
                "Expense amount must not be null"
        );

        BigDecimal expectedAmount =
                new BigDecimal(expected);

        assertEquals(
                0,
                expectedAmount.compareTo(actual),

                "Expected: " + expectedAmount
                        + ", Actual: " + actual
        );
    }
}