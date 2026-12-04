package com.expensetracker.repository;

import com.expensetracker.entity.Income;
import com.expensetracker.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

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
@DisplayName("FinTrack Income Repository Tests")
class IncomeRepositoryTest {

    @Autowired
    private IncomeRepository incomeRepository;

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
                "Income Test User",
                "income-user@fintrack.example"
        );

        anotherUser = createUser(
                "Another Income User",
                "income-other@fintrack.example"
        );
    }

    // ==========================================
    // TC-01: SAVE INCOME
    // ==========================================

    @Test
    @DisplayName("TC-01: Save income successfully")
    void shouldSaveIncomeSuccessfully() {

        Income saved = saveIncome(
                user,
                "Monthly Salary",
                "50000.50",
                "Salary",
                TEST_DATE
        );

        Long incomeId = saved.getId();

        entityManager.clear();

        Income stored =
                incomeRepository.findById(incomeId)
                        .orElseThrow();

        assertAll(
                () -> assertNotNull(
                        stored.getId()
                ),

                () -> assertEquals(
                        "Monthly Salary",
                        stored.getSource()
                ),

                () -> assertMoney(
                        "50000.50",
                        stored.getAmount()
                ),

                () -> assertEquals(
                        "Salary",
                        stored.getCategory()
                ),

                () -> assertEquals(
                        TEST_DATE,
                        stored.getDate()
                ),

                () -> assertEquals(
                        "Repository test income",
                        stored.getDescription()
                ),

                () -> assertEquals(
                        user.getId(),
                        stored.getUser().getId()
                )
        );
    }

    // ==========================================
    // TC-02: GENERATED INCOME IDS
    // ==========================================

    @Test
    @DisplayName("TC-02: Generate unique income IDs")
    void shouldGenerateUniqueIncomeIds() {

        Income first = createIncome(
                user,
                "Salary Income",
                "50000",
                "Salary",
                TEST_DATE
        );

        Income second = createIncome(
                user,
                "Freelance Income",
                "10000",
                "Freelancing",
                TEST_DATE
        );

        assertNull(first.getId());

        assertNull(second.getId());

        Income savedFirst =
                incomeRepository.saveAndFlush(first);

        Income savedSecond =
                incomeRepository.saveAndFlush(second);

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
    // TC-03: FIND OWNED INCOME
    // ==========================================

    @Test
    @DisplayName("TC-03: Find income by ID and user ID")
    void shouldFindOwnedIncome() {

        Income saved = saveIncome(
                user,
                "Freelance Project",
                "15000",
                "Freelancing",
                TEST_DATE
        );

        Long incomeId = saved.getId();

        entityManager.clear();

        Optional<Income> result =
                incomeRepository.findByIdAndUserId(
                        incomeId,
                        user.getId()
                );

        assertTrue(result.isPresent());

        Income found = result.orElseThrow();

        assertEquals(
                incomeId,
                found.getId()
        );

        assertEquals(
                user.getId(),
                found.getUser().getId()
        );

        assertEquals(
                "Freelance Project",
                found.getSource()
        );

        assertMoney(
                "15000",
                found.getAmount()
        );
    }

    // ==========================================
    // TC-04: CROSS-USER INCOME ISOLATION
    // ==========================================

    @Test
    @DisplayName("TC-04: Prevent cross-user income lookup")
    void shouldPreventCrossUserIncomeLookup() {

        Income saved = saveIncome(
                anotherUser,
                "Private Salary",
                "90000",
                "Salary",
                TEST_DATE
        );

        Long incomeId = saved.getId();

        entityManager.clear();

        Optional<Income> unauthorizedResult =
                incomeRepository.findByIdAndUserId(
                        incomeId,
                        user.getId()
                );

        assertTrue(
                unauthorizedResult.isEmpty()
        );

        Optional<Income> authorizedResult =
                incomeRepository.findByIdAndUserId(
                        incomeId,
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
    // TC-05: NONEXISTENT INCOME
    // ==========================================

    @Test
    @DisplayName("TC-05: Return empty for nonexistent income")
    void shouldReturnEmptyForNonexistentIncome() {

        Optional<Income> result =
                incomeRepository.findByIdAndUserId(
                        Long.MAX_VALUE,
                        user.getId()
                );

        assertNotNull(result);

        assertTrue(result.isEmpty());
    }

    // ==========================================
    // TC-06: USER-SPECIFIC LIST AND SORTING
    // ==========================================

    @Test
    @DisplayName("TC-06: Retrieve and sort user-specific incomes")
    void shouldRetrieveAndSortUserSpecificIncomes() {

        Income oldest = saveIncome(
                user,
                "Old Salary",
                "40000",
                "Salary",
                MONTH_START
        );

        Income newestFirst = saveIncome(
                user,
                "Business Income",
                "20000",
                "Business",
                MONTH_END
        );

        Income middle = saveIncome(
                user,
                "Freelance Income",
                "15000",
                "Freelancing",
                TEST_DATE
        );

        Income newestSecond = saveIncome(
                user,
                "Investment Income",
                "5000",
                "Investment",
                MONTH_END
        );

        saveIncome(
                anotherUser,
                "Other User Salary",
                "100000",
                "Salary",
                MONTH_END
        );

        entityManager.clear();

        List<Income> incomes =
                incomeRepository
                        .findByUserIdOrderByDateDescIdDesc(
                                user.getId()
                        );

        assertEquals(
                4,
                incomes.size()
        );

        assertEquals(
                List.of(
                        newestSecond.getId(),
                        newestFirst.getId(),
                        middle.getId(),
                        oldest.getId()
                ),

                incomes.stream()
                        .map(Income::getId)
                        .toList()
        );

        assertTrue(
                incomes.stream()
                        .allMatch(
                                income -> user.getId()
                                        .equals(
                                                income.getUser()
                                                        .getId()
                                        )
                        )
        );

        assertFalse(
                incomes.stream()
                        .anyMatch(
                                income ->
                                        "Other User Salary"
                                                .equals(
                                                        income.getSource()
                                                )
                        )
        );
    }

    // ==========================================
    // TC-07: EMPTY INCOME LIST
    // ==========================================

    @Test
    @DisplayName("TC-07: Return empty list for user without income")
    void shouldReturnEmptyIncomeList() {

        saveIncome(
                anotherUser,
                "Other User Income",
                "50000",
                "Salary",
                TEST_DATE
        );

        entityManager.clear();

        List<Income> incomes =
                incomeRepository
                        .findByUserIdOrderByDateDescIdDesc(
                                user.getId()
                        );

        assertNotNull(incomes);

        assertTrue(incomes.isEmpty());
    }

    // ==========================================
    // TC-08: USER-SPECIFIC INCOME COUNT
    // ==========================================

    @Test
    @DisplayName("TC-08: Count user-specific income records")
    void shouldCountUserSpecificIncomes() {

        assertEquals(
                0L,
                incomeRepository.countByUserId(
                        user.getId()
                )
        );

        saveIncome(
                user,
                "Salary",
                "50000",
                "Salary",
                TEST_DATE
        );

        saveIncome(
                user,
                "Freelancing",
                "10000",
                "Freelancing",
                TEST_DATE
        );

        saveIncome(
                user,
                "Business",
                "15000",
                "Business",
                TEST_DATE
        );

        saveIncome(
                anotherUser,
                "Other Salary",
                "90000",
                "Salary",
                TEST_DATE
        );

        entityManager.clear();

        assertEquals(
                3L,
                incomeRepository.countByUserId(
                        user.getId()
                )
        );

        assertEquals(
                1L,
                incomeRepository.countByUserId(
                        anotherUser.getId()
                )
        );
    }

    // ==========================================
    // TC-09: TOTAL INCOME AGGREGATION
    // ==========================================

    @Test
    @DisplayName("TC-09: Calculate total income accurately")
    void shouldCalculateTotalIncome() {

        saveIncome(
                user,
                "Monthly Salary",
                "50000.25",
                "Salary",
                TEST_DATE
        );

        saveIncome(
                user,
                "Freelance Payment",
                "12500.50",
                "Freelancing",
                TEST_DATE
        );

        saveIncome(
                user,
                "Investment Return",
                "2499.25",
                "Investment",
                MONTH_START.minusDays(1)
        );

        saveIncome(
                anotherUser,
                "Other User Salary",
                "100000",
                "Salary",
                TEST_DATE
        );

        entityManager.clear();

        BigDecimal totalIncome =
                incomeRepository.calculateTotalIncome(
                        user.getId()
                );

        BigDecimal otherTotalIncome =
                incomeRepository.calculateTotalIncome(
                        anotherUser.getId()
                );

        assertMoney(
                "65000.00",
                totalIncome
        );

        assertMoney(
                "100000.00",
                otherTotalIncome
        );
    }

    // ==========================================
    // TC-10: MONTHLY INCOME AGGREGATION
    // ==========================================

    @Test
    @DisplayName("TC-10: Calculate monthly income with date boundaries")
    void shouldCalculateMonthlyIncome() {

        saveIncome(
                user,
                "Previous Month Salary",
                "40000",
                "Salary",
                MONTH_START.minusDays(1)
        );

        saveIncome(
                user,
                "First Day Salary",
                "50000",
                "Salary",
                MONTH_START
        );

        saveIncome(
                user,
                "Middle Day Freelancing",
                "10000",
                "Freelancing",
                TEST_DATE
        );

        saveIncome(
                user,
                "Last Day Investment",
                "5000",
                "Investment",
                MONTH_END
        );

        saveIncome(
                user,
                "Next Month Salary",
                "55000",
                "Salary",
                MONTH_END.plusDays(1)
        );

        saveIncome(
                anotherUser,
                "Other User Income",
                "120000",
                "Salary",
                TEST_DATE
        );

        entityManager.clear();

        BigDecimal monthlyIncome =
                incomeRepository.calculateMonthlyIncome(
                        user.getId(),
                        MONTH_START,
                        MONTH_END
                );

        assertMoney(
                "65000",
                monthlyIncome
        );

        BigDecimal totalIncome =
                incomeRepository.calculateTotalIncome(
                        user.getId()
                );

        assertMoney(
                "160000",
                totalIncome
        );
    }

    // ==========================================
    // TC-11: EMPTY INCOME AGGREGATION
    // ==========================================

    @Test
    @DisplayName("TC-11: Handle empty income aggregation")
    void shouldHandleEmptyIncomeAggregation() {

        saveIncome(
                anotherUser,
                "Other User Income",
                "50000",
                "Salary",
                TEST_DATE
        );

        entityManager.clear();

        BigDecimal totalIncome =
                incomeRepository.calculateTotalIncome(
                        user.getId()
                );

        BigDecimal monthlyIncome =
                incomeRepository.calculateMonthlyIncome(
                        user.getId(),
                        MONTH_START,
                        MONTH_END
                );

        assertMoney(
                "0",
                totalIncome == null
                        ? BigDecimal.ZERO
                        : totalIncome
        );

        assertMoney(
                "0",
                monthlyIncome == null
                        ? BigDecimal.ZERO
                        : monthlyIncome
        );

        // Verify a user with income outside
        // the selected reporting period.

        saveIncome(
                user,
                "Previous Month Income",
                "30000",
                "Salary",
                MONTH_START.minusDays(1)
        );

        entityManager.clear();

        BigDecimal outsidePeriodTotal =
                incomeRepository.calculateTotalIncome(
                        user.getId()
                );

        BigDecimal selectedMonthTotal =
                incomeRepository.calculateMonthlyIncome(
                        user.getId(),
                        MONTH_START,
                        MONTH_END
                );

        assertMoney(
                "30000",
                outsidePeriodTotal
        );

        assertMoney(
                "0",
                selectedMonthTotal == null
                        ? BigDecimal.ZERO
                        : selectedMonthTotal
        );
    }

    // ==========================================
    // TC-12: MONTHLY INCOME COUNT
    // ==========================================

    @Test
    @DisplayName("TC-12: Count monthly income transactions")
    void shouldCountMonthlyIncomeTransactions() {

        saveIncome(
                user,
                "First Day Income",
                "50000",
                "Salary",
                MONTH_START
        );

        saveIncome(
                user,
                "Middle Day Income",
                "10000",
                "Freelancing",
                TEST_DATE
        );

        saveIncome(
                user,
                "Last Day Income",
                "5000",
                "Investment",
                MONTH_END
        );

        saveIncome(
                user,
                "Previous Month Income",
                "40000",
                "Salary",
                MONTH_START.minusDays(1)
        );

        saveIncome(
                user,
                "Next Month Income",
                "55000",
                "Salary",
                MONTH_END.plusDays(1)
        );

        saveIncome(
                anotherUser,
                "Other User Income",
                "100000",
                "Salary",
                TEST_DATE
        );

        entityManager.clear();

        long monthlyCount =
                incomeRepository
                        .countByUserIdAndDateBetween(
                                user.getId(),
                                MONTH_START,
                                MONTH_END
                        );

        assertEquals(
                3L,
                monthlyCount
        );

        long otherUserCount =
                incomeRepository
                        .countByUserIdAndDateBetween(
                                anotherUser.getId(),
                                MONTH_START,
                                MONTH_END
                        );

        assertEquals(
                1L,
                otherUserCount
        );

        long emptyPeriodCount =
                incomeRepository
                        .countByUserIdAndDateBetween(
                                user.getId(),
                                LocalDate.of(2098, 3, 1),
                                LocalDate.of(2098, 3, 31)
                        );

        assertEquals(
                0L,
                emptyPeriodCount
        );
    }

    // ==========================================
    // TC-13: CATEGORY-WISE INCOME AGGREGATION
    // ==========================================

    @Test
    @DisplayName("TC-13: Group monthly income by category")
    void shouldGroupMonthlyIncomeByCategory() {

        saveIncome(
                user,
                "Primary Salary",
                "40000",
                "Salary",
                TEST_DATE
        );

        saveIncome(
                user,
                "Salary Bonus",
                "10000",
                "Salary",
                TEST_DATE
        );

        saveIncome(
                user,
                "Freelance Project",
                "12000",
                "Freelancing",
                TEST_DATE
        );

        saveIncome(
                user,
                "Business Profit",
                "8000",
                "Business",
                TEST_DATE
        );

        saveIncome(
                user,
                "Previous Month Rental",
                "20000",
                "Rental",
                MONTH_START.minusDays(1)
        );

        saveIncome(
                anotherUser,
                "Other User Salary",
                "100000",
                "Salary",
                TEST_DATE
        );

        entityManager.clear();

        List<Object[]> rows =
                incomeRepository
                        .getCategoryWiseMonthlyIncome(
                                user.getId(),
                                MONTH_START,
                                MONTH_END
                        );

        assertEquals(
                3,
                rows.size()
        );

        Map<String, BigDecimal> totals =
                rows.stream()
                        .collect(
                                Collectors.toMap(
                                        row -> (String) row[0],

                                        row -> (BigDecimal) row[1]
                                )
                        );

        assertMoney(
                "50000",
                totals.get("Salary")
        );

        assertMoney(
                "12000",
                totals.get("Freelancing")
        );

        assertMoney(
                "8000",
                totals.get("Business")
        );

        assertFalse(
                totals.containsKey("Rental")
        );

        BigDecimal groupedTotal =
                totals.values()
                        .stream()
                        .reduce(
                                BigDecimal.ZERO,
                                BigDecimal::add
                        );

        assertMoney(
                "70000",
                groupedTotal
        );

        BigDecimal monthlyTotal =
                incomeRepository.calculateMonthlyIncome(
                        user.getId(),
                        MONTH_START,
                        MONTH_END
                );

        assertEquals(
                0,
                groupedTotal.compareTo(monthlyTotal)
        );

        List<Object[]> emptyRows =
                incomeRepository
                        .getCategoryWiseMonthlyIncome(
                                user.getId(),
                                LocalDate.of(2098, 3, 1),
                                LocalDate.of(2098, 3, 31)
                        );

        assertNotNull(emptyRows);

        assertTrue(emptyRows.isEmpty());
    }

    // ==========================================
    // TC-14: UPDATE INCOME
    // ==========================================

    @Test
    @DisplayName("TC-14: Update existing income successfully")
    void shouldUpdateExistingIncome() {

        Income saved = saveIncome(
                user,
                "Original Salary",
                "40000",
                "Salary",
                TEST_DATE
        );

        Long incomeId = saved.getId();

        saved.setSource(
                "Updated Freelance Payment"
        );

        saved.setAmount(
                new BigDecimal("55000.75")
        );

        saved.setCategory(
                "Freelancing"
        );

        saved.setDate(
                LocalDate.of(2098, 1, 20)
        );

        saved.setDescription(
                "Updated income description"
        );

        incomeRepository.saveAndFlush(saved);

        entityManager.clear();

        Income updated =
                incomeRepository.findByIdAndUserId(
                        incomeId,
                        user.getId()
                ).orElseThrow();

        assertAll(
                () -> assertEquals(
                        incomeId,
                        updated.getId()
                ),

                () -> assertEquals(
                        "Updated Freelance Payment",
                        updated.getSource()
                ),

                () -> assertMoney(
                        "55000.75",
                        updated.getAmount()
                ),

                () -> assertEquals(
                        "Freelancing",
                        updated.getCategory()
                ),

                () -> assertEquals(
                        LocalDate.of(2098, 1, 20),
                        updated.getDate()
                ),

                () -> assertEquals(
                        "Updated income description",
                        updated.getDescription()
                ),

                () -> assertEquals(
                        user.getId(),
                        updated.getUser().getId()
                )
        );

        assertEquals(
                1L,
                incomeRepository.countByUserId(
                        user.getId()
                )
        );

        assertMoney(
                "55000.75",
                incomeRepository.calculateTotalIncome(
                        user.getId()
                )
        );
    }

    // ==========================================
    // TC-15: DELETE INCOME
    // ==========================================

    @Test
    @DisplayName("TC-15: Delete income without affecting other user")
    void shouldDeleteIncomeSuccessfully() {

        Income ownIncome = saveIncome(
                user,
                "Income To Delete",
                "50000",
                "Salary",
                TEST_DATE
        );

        Income remainingIncome = saveIncome(
                user,
                "Income To Keep",
                "10000",
                "Freelancing",
                TEST_DATE
        );

        Income otherIncome = saveIncome(
                anotherUser,
                "Other User Income",
                "90000",
                "Salary",
                TEST_DATE
        );

        Long ownIncomeId =
                ownIncome.getId();

        Long remainingIncomeId =
                remainingIncome.getId();

        Long otherIncomeId =
                otherIncome.getId();

        incomeRepository.deleteById(
                ownIncomeId
        );

        incomeRepository.flush();

        entityManager.clear();

        assertFalse(
                incomeRepository.existsById(
                        ownIncomeId
                )
        );

        assertTrue(
                incomeRepository.existsById(
                        remainingIncomeId
                )
        );

        assertTrue(
                incomeRepository.existsById(
                        otherIncomeId
                )
        );

        assertTrue(
                incomeRepository.findByIdAndUserId(
                        ownIncomeId,
                        user.getId()
                ).isEmpty()
        );

        assertEquals(
                1L,
                incomeRepository.countByUserId(
                        user.getId()
                )
        );

        assertEquals(
                1L,
                incomeRepository.countByUserId(
                        anotherUser.getId()
                )
        );

        assertMoney(
                "10000",
                incomeRepository.calculateTotalIncome(
                        user.getId()
                )
        );

        assertMoney(
                "90000",
                incomeRepository.calculateTotalIncome(
                        anotherUser.getId()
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
    // HELPER: CREATE INCOME
    // ==========================================

    private Income createIncome(
            User owner,
            String source,
            String amount,
            String category,
            LocalDate date
    ) {

        Income income = new Income();

        income.setSource(source);

        income.setAmount(
                new BigDecimal(amount)
        );

        income.setCategory(category);

        income.setDate(date);

        income.setDescription(
                "Repository test income"
        );

        income.setUser(owner);

        return income;
    }

    // ==========================================
    // HELPER: SAVE INCOME
    // ==========================================

    private Income saveIncome(
            User owner,
            String source,
            String amount,
            String category,
            LocalDate date
    ) {

        Income income = createIncome(
                owner,
                source,
                amount,
                category,
                date
        );

        return incomeRepository.saveAndFlush(
                income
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
                "Income amount must not be null"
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