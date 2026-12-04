package com.expensetracker.repository;

import com.expensetracker.entity.Budget;
import com.expensetracker.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import jakarta.persistence.EntityManager;

import javax.sql.DataSource;

import java.sql.Connection;
import java.sql.SQLException;

import java.math.BigDecimal;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:fintrack_repository_test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
@DisplayName("FinTrack Budget Repository Tests")
class BudgetRepositoryTest {

    @Autowired
    private BudgetRepository budgetRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private DataSource dataSource;

    private static final int TEST_MONTH = 1;

    private static final int TEST_YEAR = 2098;

    private User user;

    private User anotherUser;

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() throws SQLException {

        verifyTestDatabase();

        user = createUser(
                "Budget Test User",
                "budget-user@fintrack.example"
        );

        anotherUser = createUser(
                "Another Budget User",
                "budget-other@fintrack.example"
        );
    }

    // ==========================================
    // TC-01: SAVE BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-01: Save budget successfully")
    void shouldSaveBudgetSuccessfully() {

        Budget saved = saveBudget(
                user,
                "Overall",
                "50000.50",
                TEST_MONTH,
                TEST_YEAR
        );

        Long budgetId = saved.getId();

        entityManager.clear();

        Budget stored =
                budgetRepository.findById(budgetId)
                        .orElseThrow();

        assertAll(
                () -> assertNotNull(
                        stored.getId()
                ),

                () -> assertEquals(
                        "Overall",
                        stored.getCategory()
                ),

                () -> assertMoney(
                        "50000.50",
                        stored.getAmount()
                ),

                () -> assertEquals(
                        Integer.valueOf(TEST_MONTH),
                        stored.getMonth()
                ),

                () -> assertEquals(
                        Integer.valueOf(TEST_YEAR),
                        stored.getYear()
                ),

                () -> assertEquals(
                        user.getId(),
                        stored.getUser().getId()
                )
        );
    }

    // ==========================================
    // TC-02: GENERATED BUDGET IDS
    // ==========================================

    @Test
    @DisplayName("TC-02: Generate unique budget IDs")
    void shouldGenerateUniqueBudgetIds() {

        Budget first = createBudget(
                user,
                "Food",
                "10000",
                TEST_MONTH,
                TEST_YEAR
        );

        Budget second = createBudget(
                user,
                "Travel",
                "5000",
                TEST_MONTH,
                TEST_YEAR
        );

        assertNull(first.getId());

        assertNull(second.getId());

        Budget savedFirst =
                budgetRepository.saveAndFlush(first);

        Budget savedSecond =
                budgetRepository.saveAndFlush(second);

        assertNotNull(savedFirst.getId());

        assertNotNull(savedSecond.getId());

        assertTrue(savedFirst.getId() > 0);

        assertTrue(savedSecond.getId() > 0);

        assertNotEquals(
                savedFirst.getId(),
                savedSecond.getId()
        );
    }

    // ==========================================
    // TC-03: FIND OWNED BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-03: Find budget by ID and user ID")
    void shouldFindOwnedBudget() {

        Budget saved = saveBudget(
                user,
                "Food",
                "12000",
                TEST_MONTH,
                TEST_YEAR
        );

        Long budgetId = saved.getId();

        entityManager.clear();

        Optional<Budget> result =
                budgetRepository.findByIdAndUserId(
                        budgetId,
                        user.getId()
                );

        assertTrue(result.isPresent());

        Budget found = result.orElseThrow();

        assertEquals(
                budgetId,
                found.getId()
        );

        assertEquals(
                user.getId(),
                found.getUser().getId()
        );

        assertEquals(
                "Food",
                found.getCategory()
        );

        assertMoney(
                "12000",
                found.getAmount()
        );
    }

    // ==========================================
    // TC-04: CROSS-USER BUDGET ISOLATION
    // ==========================================

    @Test
    @DisplayName("TC-04: Prevent cross-user budget lookup")
    void shouldPreventCrossUserBudgetLookup() {

        Budget saved = saveBudget(
                anotherUser,
                "Overall",
                "90000",
                TEST_MONTH,
                TEST_YEAR
        );

        Long budgetId = saved.getId();

        entityManager.clear();

        Optional<Budget> unauthorizedResult =
                budgetRepository.findByIdAndUserId(
                        budgetId,
                        user.getId()
                );

        assertTrue(
                unauthorizedResult.isEmpty()
        );

        Optional<Budget> authorizedResult =
                budgetRepository.findByIdAndUserId(
                        budgetId,
                        anotherUser.getId()
                );

        assertTrue(
                authorizedResult.isPresent()
        );

        assertMoney(
                "90000",
                authorizedResult.orElseThrow()
                        .getAmount()
        );
    }

    // ==========================================
    // TC-05: NONEXISTENT BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-05: Return empty for nonexistent budget")
    void shouldReturnEmptyForNonexistentBudget() {

        Optional<Budget> result =
                budgetRepository.findByIdAndUserId(
                        Long.MAX_VALUE,
                        user.getId()
                );

        assertNotNull(result);

        assertTrue(result.isEmpty());
    }

    // ==========================================
    // TC-06: MONTHLY USER-SPECIFIC BUDGETS
    // ==========================================

    @Test
    @DisplayName("TC-06: Retrieve monthly user-specific budgets")
    void shouldRetrieveMonthlyUserSpecificBudgets() {

        saveBudget(
                user,
                "Overall",
                "50000",
                TEST_MONTH,
                TEST_YEAR
        );

        saveBudget(
                user,
                "Food",
                "10000",
                TEST_MONTH,
                TEST_YEAR
        );

        saveBudget(
                user,
                "Travel",
                "5000",
                TEST_MONTH,
                TEST_YEAR
        );

        // Different month

        saveBudget(
                user,
                "Shopping",
                "8000",
                2,
                TEST_YEAR
        );

        // Different year

        saveBudget(
                user,
                "Education",
                "15000",
                TEST_MONTH,
                TEST_YEAR - 1
        );

        // Different user

        saveBudget(
                anotherUser,
                "Overall",
                "100000",
                TEST_MONTH,
                TEST_YEAR
        );

        entityManager.clear();

        List<Budget> budgets =
                getMonthlyBudgets(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        assertEquals(
                3,
                budgets.size()
        );

        assertTrue(
                budgets.stream()
                        .allMatch(
                                budget -> user.getId()
                                        .equals(
                                                budget.getUser()
                                                        .getId()
                                        )
                        )
        );

        assertTrue(
                budgets.stream()
                        .allMatch(
                                budget ->
                                        budget.getMonth()
                                                .equals(TEST_MONTH)
                                        &&
                                        budget.getYear()
                                                .equals(TEST_YEAR)
                        )
        );

        assertEquals(
                List.of(
                        "Food",
                        "Overall",
                        "Travel"
                ),

                budgets.stream()
                        .map(Budget::getCategory)
                        .toList()
        );

        assertMoney(
                "50000",
                budgets.stream()
                        .filter(
                                budget -> "Overall"
                                        .equals(
                                                budget.getCategory()
                                        )
                        )
                        .findFirst()
                        .orElseThrow()
                        .getAmount()
        );
    }

    // ==========================================
    // TC-07: CATEGORY ASCENDING SORT
    // ==========================================

    @Test
    @DisplayName("TC-07: Sort budgets by category ascending")
    void shouldSortBudgetsByCategoryAscending() {

        saveBudget(
                user,
                "Travel",
                "5000",
                TEST_MONTH,
                TEST_YEAR
        );

        saveBudget(
                user,
                "Shopping",
                "8000",
                TEST_MONTH,
                TEST_YEAR
        );

        saveBudget(
                user,
                "Food",
                "10000",
                TEST_MONTH,
                TEST_YEAR
        );

        saveBudget(
                user,
                "Bills",
                "7000",
                TEST_MONTH,
                TEST_YEAR
        );

        saveBudget(
                user,
                "Overall",
                "50000",
                TEST_MONTH,
                TEST_YEAR
        );

        entityManager.clear();

        List<Budget> budgets =
                getMonthlyBudgets(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        assertEquals(
                5,
                budgets.size()
        );

        assertEquals(
                List.of(
                        "Bills",
                        "Food",
                        "Overall",
                        "Shopping",
                        "Travel"
                ),

                budgets.stream()
                        .map(Budget::getCategory)
                        .toList()
        );
    }

    // ==========================================
    // TC-08: EMPTY MONTHLY BUDGET LIST
    // ==========================================

    @Test
    @DisplayName("TC-08: Return empty monthly budget list")
    void shouldReturnEmptyMonthlyBudgetList() {

        saveBudget(
                anotherUser,
                "Food",
                "20000",
                TEST_MONTH,
                TEST_YEAR
        );

        saveBudget(
                user,
                "Food",
                "10000",
                2,
                TEST_YEAR
        );

        saveBudget(
                user,
                "Food",
                "8000",
                TEST_MONTH,
                TEST_YEAR - 1
        );

        entityManager.clear();

        List<Budget> budgets =
                getMonthlyBudgets(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        assertNotNull(budgets);

        assertTrue(budgets.isEmpty());
    }

    // ==========================================
    // TC-09: COMPOSITE BUDGET LOOKUP
    // ==========================================

    @Test
    @DisplayName("TC-09: Find budget by user, category, month and year")
    void shouldFindBudgetByCompositeFields() {

        Budget target = saveBudget(
                user,
                "Food",
                "12000",
                TEST_MONTH,
                TEST_YEAR
        );

        saveBudget(
                user,
                "Travel",
                "5000",
                TEST_MONTH,
                TEST_YEAR
        );

        saveBudget(
                user,
                "Food",
                "15000",
                2,
                TEST_YEAR
        );

        saveBudget(
                user,
                "Food",
                "9000",
                TEST_MONTH,
                TEST_YEAR - 1
        );

        saveBudget(
                anotherUser,
                "Food",
                "25000",
                TEST_MONTH,
                TEST_YEAR
        );

        entityManager.clear();

        Optional<Budget> result =
                budgetRepository
                        .findByUserIdAndCategoryAndMonthAndYear(
                                user.getId(),
                                "Food",
                                TEST_MONTH,
                                TEST_YEAR
                        );

        assertTrue(result.isPresent());

        Budget found = result.orElseThrow();

        assertAll(
                () -> assertEquals(
                        target.getId(),
                        found.getId()
                ),

                () -> assertEquals(
                        user.getId(),
                        found.getUser().getId()
                ),

                () -> assertEquals(
                        "Food",
                        found.getCategory()
                ),

                () -> assertMoney(
                        "12000",
                        found.getAmount()
                ),

                () -> assertEquals(
                        Integer.valueOf(TEST_MONTH),
                        found.getMonth()
                ),

                () -> assertEquals(
                        Integer.valueOf(TEST_YEAR),
                        found.getYear()
                )
        );

        assertTrue(
                budgetRepository
                        .findByUserIdAndCategoryAndMonthAndYear(
                                user.getId(),
                                "Health",
                                TEST_MONTH,
                                TEST_YEAR
                        )
                        .isEmpty()
        );

        assertTrue(
                budgetRepository
                        .findByUserIdAndCategoryAndMonthAndYear(
                                user.getId(),
                                "Food",
                                3,
                                TEST_YEAR
                        )
                        .isEmpty()
        );
    }

    // ==========================================
    // TC-10: DUPLICATE BUDGET CONSTRAINT
    // ==========================================

    @Test
    @DisplayName("TC-10: Reject duplicate budget")
    void shouldRejectDuplicateBudget() {

        saveBudget(
                user,
                "Food",
                "10000",
                TEST_MONTH,
                TEST_YEAR
        );

        Budget duplicate = createBudget(
                user,
                "Food",
                "15000",
                TEST_MONTH,
                TEST_YEAR
        );

        assertThrows(
                DataIntegrityViolationException.class,

                () -> budgetRepository.saveAndFlush(
                        duplicate
                )
        );
    }

    // ==========================================
    // TC-11: SAME CATEGORY DIFFERENT MONTHS
    // ==========================================

    @Test
    @DisplayName("TC-11: Allow same category in different months")
    void shouldAllowSameCategoryInDifferentMonths() {

        Budget january = saveBudget(
                user,
                "Food",
                "10000",
                1,
                TEST_YEAR
        );

        Budget february = saveBudget(
                user,
                "Food",
                "12000",
                2,
                TEST_YEAR
        );

        assertNotEquals(
                january.getId(),
                february.getId()
        );

        entityManager.clear();

        Budget storedJanuary =
                budgetRepository
                        .findByUserIdAndCategoryAndMonthAndYear(
                                user.getId(),
                                "Food",
                                1,
                                TEST_YEAR
                        )
                        .orElseThrow();

        Budget storedFebruary =
                budgetRepository
                        .findByUserIdAndCategoryAndMonthAndYear(
                                user.getId(),
                                "Food",
                                2,
                                TEST_YEAR
                        )
                        .orElseThrow();

        assertMoney(
                "10000",
                storedJanuary.getAmount()
        );

        assertMoney(
                "12000",
                storedFebruary.getAmount()
        );

        assertEquals(
                1,
                getMonthlyBudgets(
                        user,
                        1,
                        TEST_YEAR
                ).size()
        );

        assertEquals(
                1,
                getMonthlyBudgets(
                        user,
                        2,
                        TEST_YEAR
                ).size()
        );
    }

    // ==========================================
    // TC-12: SAME CATEGORY DIFFERENT YEARS
    // ==========================================

    @Test
    @DisplayName("TC-12: Allow same category in different years")
    void shouldAllowSameCategoryInDifferentYears() {

        Budget firstYear = saveBudget(
                user,
                "Food",
                "10000",
                TEST_MONTH,
                TEST_YEAR
        );

        Budget secondYear = saveBudget(
                user,
                "Food",
                "14000",
                TEST_MONTH,
                TEST_YEAR + 1
        );

        assertNotEquals(
                firstYear.getId(),
                secondYear.getId()
        );

        entityManager.clear();

        Budget storedFirstYear =
                budgetRepository
                        .findByUserIdAndCategoryAndMonthAndYear(
                                user.getId(),
                                "Food",
                                TEST_MONTH,
                                TEST_YEAR
                        )
                        .orElseThrow();

        Budget storedSecondYear =
                budgetRepository
                        .findByUserIdAndCategoryAndMonthAndYear(
                                user.getId(),
                                "Food",
                                TEST_MONTH,
                                TEST_YEAR + 1
                        )
                        .orElseThrow();

        assertMoney(
                "10000",
                storedFirstYear.getAmount()
        );

        assertMoney(
                "14000",
                storedSecondYear.getAmount()
        );

        assertEquals(
                Integer.valueOf(TEST_YEAR),
                storedFirstYear.getYear()
        );

        assertEquals(
                Integer.valueOf(TEST_YEAR + 1),
                storedSecondYear.getYear()
        );
    }

    // ==========================================
    // TC-13: SAME BUDGET DIFFERENT USERS
    // ==========================================

    @Test
    @DisplayName("TC-13: Allow identical budgets for different users")
    void shouldAllowIdenticalBudgetsForDifferentUsers() {

        Budget firstUserBudget = saveBudget(
                user,
                "Food",
                "10000",
                TEST_MONTH,
                TEST_YEAR
        );

        Budget secondUserBudget = saveBudget(
                anotherUser,
                "Food",
                "10000",
                TEST_MONTH,
                TEST_YEAR
        );

        assertNotEquals(
                firstUserBudget.getId(),
                secondUserBudget.getId()
        );

        entityManager.clear();

        Budget storedFirst =
                budgetRepository
                        .findByUserIdAndCategoryAndMonthAndYear(
                                user.getId(),
                                "Food",
                                TEST_MONTH,
                                TEST_YEAR
                        )
                        .orElseThrow();

        Budget storedSecond =
                budgetRepository
                        .findByUserIdAndCategoryAndMonthAndYear(
                                anotherUser.getId(),
                                "Food",
                                TEST_MONTH,
                                TEST_YEAR
                        )
                        .orElseThrow();

        assertEquals(
                firstUserBudget.getId(),
                storedFirst.getId()
        );

        assertEquals(
                secondUserBudget.getId(),
                storedSecond.getId()
        );

        assertEquals(
                user.getId(),
                storedFirst.getUser().getId()
        );

        assertEquals(
                anotherUser.getId(),
                storedSecond.getUser().getId()
        );

        assertMoney(
                "10000",
                storedFirst.getAmount()
        );

        assertMoney(
                "10000",
                storedSecond.getAmount()
        );

        assertEquals(
                1,
                getMonthlyBudgets(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                ).size()
        );

        assertEquals(
                1,
                getMonthlyBudgets(
                        anotherUser,
                        TEST_MONTH,
                        TEST_YEAR
                ).size()
        );
    }

    // ==========================================
    // TC-14: UPDATE EXISTING BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-14: Update existing budget successfully")
    void shouldUpdateExistingBudget() {

        Budget saved = saveBudget(
                user,
                "Food",
                "10000",
                TEST_MONTH,
                TEST_YEAR
        );

        Long budgetId = saved.getId();

        saved.setCategory("Shopping");

        saved.setAmount(
                new BigDecimal("18000.75")
        );

        saved.setMonth(2);

        saved.setYear(TEST_YEAR + 1);

        budgetRepository.saveAndFlush(saved);

        entityManager.clear();

        Budget updated =
                budgetRepository.findByIdAndUserId(
                        budgetId,
                        user.getId()
                )
                .orElseThrow();

        assertAll(
                () -> assertEquals(
                        budgetId,
                        updated.getId()
                ),

                () -> assertEquals(
                        "Shopping",
                        updated.getCategory()
                ),

                () -> assertMoney(
                        "18000.75",
                        updated.getAmount()
                ),

                () -> assertEquals(
                        Integer.valueOf(2),
                        updated.getMonth()
                ),

                () -> assertEquals(
                        Integer.valueOf(TEST_YEAR + 1),
                        updated.getYear()
                ),

                () -> assertEquals(
                        user.getId(),
                        updated.getUser().getId()
                )
        );

        assertTrue(
                budgetRepository
                        .findByUserIdAndCategoryAndMonthAndYear(
                                user.getId(),
                                "Food",
                                TEST_MONTH,
                                TEST_YEAR
                        )
                        .isEmpty()
        );

        Budget updatedLookup =
                budgetRepository
                        .findByUserIdAndCategoryAndMonthAndYear(
                                user.getId(),
                                "Shopping",
                                2,
                                TEST_YEAR + 1
                        )
                        .orElseThrow();

        assertEquals(
                budgetId,
                updatedLookup.getId()
        );

        assertTrue(
                getMonthlyBudgets(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                ).isEmpty()
        );

        assertEquals(
                1,
                getMonthlyBudgets(
                        user,
                        2,
                        TEST_YEAR + 1
                ).size()
        );
    }

    // ==========================================
    // TC-15: DELETE BUDGET
    // ==========================================

    @Test
    @DisplayName("TC-15: Delete budget without affecting other user")
    void shouldDeleteBudgetSuccessfully() {

        Budget ownBudget = saveBudget(
                user,
                "Food",
                "10000",
                TEST_MONTH,
                TEST_YEAR
        );

        Budget remainingBudget = saveBudget(
                user,
                "Travel",
                "5000",
                TEST_MONTH,
                TEST_YEAR
        );

        Budget otherBudget = saveBudget(
                anotherUser,
                "Food",
                "20000",
                TEST_MONTH,
                TEST_YEAR
        );

        Long ownBudgetId =
                ownBudget.getId();

        Long remainingBudgetId =
                remainingBudget.getId();

        Long otherBudgetId =
                otherBudget.getId();

        budgetRepository.deleteById(
                ownBudgetId
        );

        budgetRepository.flush();

        entityManager.clear();

        assertFalse(
                budgetRepository.existsById(
                        ownBudgetId
                )
        );

        assertTrue(
                budgetRepository.existsById(
                        remainingBudgetId
                )
        );

        assertTrue(
                budgetRepository.existsById(
                        otherBudgetId
                )
        );

        assertTrue(
                budgetRepository.findByIdAndUserId(
                        ownBudgetId,
                        user.getId()
                ).isEmpty()
        );

        assertTrue(
                budgetRepository
                        .findByUserIdAndCategoryAndMonthAndYear(
                                user.getId(),
                                "Food",
                                TEST_MONTH,
                                TEST_YEAR
                        )
                        .isEmpty()
        );

        List<Budget> remaining =
                getMonthlyBudgets(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                );

        assertEquals(
                1,
                remaining.size()
        );

        assertEquals(
                "Travel",
                remaining.get(0).getCategory()
        );

        assertMoney(
                "5000",
                remaining.get(0).getAmount()
        );

        List<Budget> otherUserBudgets =
                getMonthlyBudgets(
                        anotherUser,
                        TEST_MONTH,
                        TEST_YEAR
                );

        assertEquals(
                1,
                otherUserBudgets.size()
        );

        assertEquals(
                otherBudgetId,
                otherUserBudgets.get(0).getId()
        );

        assertMoney(
                "20000",
                otherUserBudgets.get(0).getAmount()
        );

        // Verify that the deleted budget's
        // composite key can be reused.

        Budget recreated = saveBudget(
                user,
                "Food",
                "12000",
                TEST_MONTH,
                TEST_YEAR
        );

        assertNotNull(
                recreated.getId()
        );

        entityManager.clear();

        Budget storedRecreated =
                budgetRepository
                        .findByUserIdAndCategoryAndMonthAndYear(
                                user.getId(),
                                "Food",
                                TEST_MONTH,
                                TEST_YEAR
                        )
                        .orElseThrow();

        assertMoney(
                "12000",
                storedRecreated.getAmount()
        );

        assertEquals(
                2,
                getMonthlyBudgets(
                        user,
                        TEST_MONTH,
                        TEST_YEAR
                ).size()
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
    // HELPER: CREATE BUDGET
    // ==========================================

    private Budget createBudget(
            User owner,
            String category,
            String amount,
            int month,
            int year
    ) {

        Budget budget = new Budget();

        budget.setCategory(category);

        budget.setAmount(
                new BigDecimal(amount)
        );

        budget.setMonth(month);

        budget.setYear(year);

        budget.setUser(owner);

        return budget;
    }

    // ==========================================
    // HELPER: SAVE BUDGET
    // ==========================================

    private Budget saveBudget(
            User owner,
            String category,
            String amount,
            int month,
            int year
    ) {

        Budget budget = createBudget(
                owner,
                category,
                amount,
                month,
                year
        );

        return budgetRepository.saveAndFlush(
                budget
        );
    }

    // ==========================================
    // HELPER: GET MONTHLY BUDGETS
    // ==========================================

    private List<Budget> getMonthlyBudgets(
            User owner,
            int month,
            int year
    ) {

        return budgetRepository
                .findByUserIdAndMonthAndYearOrderByCategoryAsc(
                        owner.getId(),
                        month,
                        year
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
    // HELPER: ASSERT BIGDECIMAL AMOUNTS
    // ==========================================

    private void assertMoney(
            String expected,
            BigDecimal actual
    ) {

        assertNotNull(
                actual,
                "Budget amount must not be null"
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