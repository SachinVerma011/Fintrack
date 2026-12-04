
package com.expensetracker;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
            "spring.datasource.url=jdbc:h2:mem:fintrack_test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
            "spring.jpa.hibernate.ddl-auto=create-drop"
        }
)
@ActiveProfiles("test")
@DisplayName("FinTrack Application Tests")
class ExpenseTrackerApplicationTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private Environment environment;

    // ==========================================
    // TEST 1 - APPLICATION CONTEXT
    // ==========================================

    @Test
    @DisplayName("Application context loads successfully")
    void contextLoads() {

        assertNotNull(
                applicationContext,
                "Application context must not be null"
        );

    }

    // ==========================================
    // TEST 2 - TEST PROFILE
    // ==========================================

    @Test
    @DisplayName("Test profile is active")
    void testProfileIsActive() {

        boolean testProfileActive =
                Arrays.asList(
                        environment.getActiveProfiles()
                ).contains("test");

        assertTrue(
                testProfileActive,
                "Test profile must be active"
        );

    }

    // ==========================================
    // TEST 3 - DATABASE ISOLATION
    // ==========================================

    @Test
    @DisplayName("Tests use isolated H2 in-memory database")
    void testDatabaseIsIsolated() throws SQLException {

        assertNotNull(dataSource);

        try (Connection connection =
                     dataSource.getConnection()) {

            String databaseUrl =
                    connection.getMetaData().getURL();

            assertNotNull(databaseUrl);

            assertTrue(
                    databaseUrl.startsWith(
                            "jdbc:h2:mem:fintrack_test"
                    ),
                    "Tests must use in-memory database"
            );

            assertFalse(
                    databaseUrl.contains("jdbc:h2:file:"),
                    "Tests must not use actual database"
            );

        }

    }

    // ==========================================
    // TEST 4 - CORE SERVICE BEANS
    // ==========================================

    @Test
    @DisplayName("All core FinTrack services are available")
    void coreServiceBeansAreAvailable() {

        assertAll(

                () -> assertTrue(
                        applicationContext.containsBean(
                                "expenseService"
                        )
                ),

                () -> assertTrue(
                        applicationContext.containsBean(
                                "incomeService"
                        )
                ),

                () -> assertTrue(
                        applicationContext.containsBean(
                                "budgetService"
                        )
                ),

                () -> assertTrue(
                        applicationContext.containsBean(
                                "userService"
                        )
                ),

                () -> assertTrue(
                        applicationContext.containsBean(
                                "analyticsService"
                        )
                ),

                () -> assertTrue(
                        applicationContext.containsBean(
                                "financialInsightsService"
                        )
                )

        );

    }

}
