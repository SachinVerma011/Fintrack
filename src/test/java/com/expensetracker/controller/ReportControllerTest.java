
package com.expensetracker.controller;

import com.expensetracker.dto.AnalyticsDto;
import com.expensetracker.entity.User;
import com.expensetracker.service.AnalyticsService;
import com.expensetracker.service.CsvReportService;
import com.expensetracker.service.PdfReportService;
import com.expensetracker.service.UserService;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinTrack Report Controller Tests")
class ReportControllerTest {

    @Mock
    private PdfReportService pdfReportService;

    @Mock
    private CsvReportService csvReportService;

    @Mock
    private UserService userService;

    @Mock
    private AnalyticsService analyticsService;

    @InjectMocks
    private ReportController reportController;

    private MockMvc mockMvc;
    private User user;
    private User anotherUser;
    private Principal principal;

    private static final int TEST_MONTH = 1;
    private static final int TEST_YEAR = 2098;

    private static final String TEST_EMAIL =
            "report-test@fintrack.example";

    private static final String TEST_NAME =
            "FinTrack Report User";

    private static final MediaType CSV_MEDIA_TYPE =
            new MediaType(
                    "text",
                    "csv",
                    StandardCharsets.UTF_8
            );

    private static final DateTimeFormatter PERIOD_FORMAT =
            DateTimeFormatter.ofPattern(
                    "MMMM yyyy",
                    Locale.ENGLISH
            );

    private static final List<String> REPORT_ENDPOINTS =
            List.of(
                    "/reports",
                    "/reports/pdf",
                    "/reports/csv/expenses",
                    "/reports/csv/incomes",
                    "/reports/csv/budgets",
                    "/reports/csv/summary"
            );

    @BeforeEach
    void setUp() {
        user = createUser(
                1L,
                TEST_NAME,
                TEST_EMAIL
        );

        anotherUser = createUser(
                2L,
                "Another Report User",
                "another@fintrack.example"
        );

        principal = () -> TEST_EMAIL;

        InternalResourceViewResolver resolver =
                new InternalResourceViewResolver();

        resolver.setPrefix("/templates/");
        resolver.setSuffix(".html");

        mockMvc = MockMvcBuilders
                .standaloneSetup(reportController)
                .setViewResolvers(resolver)
                .build();
    }

    // TC-01: Reports dashboard

    @Test
    @DisplayName("TC-01: Display reports dashboard")
    void shouldDisplayReportsDashboard() throws Exception {

        AnalyticsDto analytics = createAnalytics();

        mockDashboard(analytics);

        mockMvc.perform(reportRequest("/reports"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists(
                        "userName",
                        "analytics",
                        "selectedMonth",
                        "selectedYear",
                        "monthLabel",
                        "months",
                        "totalTransactions"
                ))
                .andExpect(model().attribute(
                        "analytics", analytics))
                .andExpect(model().attribute(
                        "selectedMonth", TEST_MONTH))
                .andExpect(model().attribute(
                        "selectedYear", TEST_YEAR))
                .andExpect(model().attribute(
                        "monthLabel", "January 2098"))
                .andExpect(model().attribute(
                        "totalTransactions", 14L));

        verify(userService).findByEmail(TEST_EMAIL);

        verify(analyticsService).getAnalytics(
                user, TEST_MONTH, TEST_YEAR);

        verifyNoInteractions(
                pdfReportService,
                csvReportService
        );
    }

    // TC-02: Thymeleaf view

    @Test
    @DisplayName("TC-02: Return correct reports view")
    void shouldReturnReportsView() throws Exception {

        mockDashboard(createAnalytics());

        mockMvc.perform(reportRequest("/reports"))
                .andExpect(status().isOk())
                .andExpect(view().name("reports"))
                .andExpect(forwardedUrl(
                        "/templates/reports.html"));
    }

    // TC-03: Authenticated user and months

    @Test
    @DisplayName("TC-03: Display user and month options")
    void shouldDisplayUserAndMonths() throws Exception {

        mockDashboard(createAnalytics());

        MvcResult result = mockMvc.perform(
                        reportRequest("/reports"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "userName", TEST_NAME))
                .andReturn();

        Month[] months = assertInstanceOf(
                Month[].class,
                getModelAttribute(result, "months")
        );

        assertArrayEquals(Month.values(), months);
        assertEquals(12, months.length);
        assertEquals(Month.JANUARY, months[0]);
        assertEquals(Month.DECEMBER, months[11]);

        verify(userService).findByEmail(TEST_EMAIL);

        verify(userService, never())
                .findByEmail(anotherUser.getEmail());
    }

    // TC-04: Default reporting period

    @Test
    @DisplayName("TC-04: Use current month and year by default")
    void shouldUseDefaultReportingPeriod() throws Exception {

        mockCurrentUser();

        when(analyticsService.getAnalytics(
                eq(user), anyInt(), anyInt()))
                .thenReturn(createAnalytics());

        YearMonth before = YearMonth.now();

        MvcResult result = mockMvc.perform(
                        get("/reports").principal(principal))
                .andExpect(status().isOk())
                .andReturn();

        YearMonth after = YearMonth.now();

        Integer selectedMonth = assertInstanceOf(
                Integer.class,
                getModelAttribute(result, "selectedMonth")
        );

        Integer selectedYear = assertInstanceOf(
                Integer.class,
                getModelAttribute(result, "selectedYear")
        );

        YearMonth selectedPeriod = YearMonth.of(
                selectedYear, selectedMonth);

        assertTrue(
                selectedPeriod.equals(before)
                        || selectedPeriod.equals(after)
        );

        assertEquals(
                selectedPeriod.format(PERIOD_FORMAT),
                getModelAttribute(result, "monthLabel")
        );

        verify(analyticsService).getAnalytics(
                user, selectedMonth, selectedYear);

        verifyNoInteractions(
                pdfReportService,
                csvReportService
        );
    }

    // TC-05: Custom reporting period

    @Test
    @DisplayName("TC-05: Apply custom and partial reporting periods")
    void shouldApplyCustomReportingPeriod() throws Exception {

        mockCurrentUser();

        when(analyticsService.getAnalytics(
                eq(user), anyInt(), anyInt()))
                .thenReturn(createAnalytics());

        mockMvc.perform(
                        get("/reports")
                                .principal(principal)
                                .param("month", "6")
                                .param("year", "2097"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "selectedMonth", 6))
                .andExpect(model().attribute(
                        "selectedYear", 2097))
                .andExpect(model().attribute(
                        "monthLabel", "June 2097"));

        verify(analyticsService)
                .getAnalytics(user, 6, 2097);

        YearMonth beforeMonthOnly = YearMonth.now();

        MvcResult monthOnly = mockMvc.perform(
                        get("/reports")
                                .principal(principal)
                                .param("month", "3"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "selectedMonth", 3))
                .andReturn();

        YearMonth afterMonthOnly = YearMonth.now();

        Integer selectedYear = assertInstanceOf(
                Integer.class,
                getModelAttribute(monthOnly, "selectedYear")
        );

        assertTrue(
                selectedYear == beforeMonthOnly.getYear()
                        || selectedYear == afterMonthOnly.getYear()
        );

        verify(analyticsService)
                .getAnalytics(user, 3, selectedYear);

        YearMonth beforeYearOnly = YearMonth.now();

        MvcResult yearOnly = mockMvc.perform(
                        get("/reports")
                                .principal(principal)
                                .param("year", "2096"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "selectedYear", 2096))
                .andReturn();

        YearMonth afterYearOnly = YearMonth.now();

        Integer selectedMonth = assertInstanceOf(
                Integer.class,
                getModelAttribute(yearOnly, "selectedMonth")
        );

        assertTrue(
                selectedMonth == beforeYearOnly.getMonthValue()
                        || selectedMonth == afterYearOnly.getMonthValue()
        );

        verify(analyticsService)
                .getAnalytics(user, selectedMonth, 2096);

        // Valid minimum and maximum reporting periods.

        mockMvc.perform(
                        get("/reports")
                                .principal(principal)
                                .param("month", "1")
                                .param("year", "2000"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "monthLabel", "January 2000"));

        mockMvc.perform(
                        get("/reports")
                                .principal(principal)
                                .param("month", "12")
                                .param("year", "2100"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "monthLabel", "December 2100"));

        verify(analyticsService)
                .getAnalytics(user, 1, 2000);

        verify(analyticsService)
                .getAnalytics(user, 12, 2100);

        verify(userService, times(5))
                .findByEmail(TEST_EMAIL);
    }

    // TC-06: Invalid month validation

    @Test
    @DisplayName("TC-06: Reject invalid months for all report endpoints")
    void shouldRejectInvalidMonths() throws Exception {

        for (String endpoint : REPORT_ENDPOINTS) {

            for (String month : List.of("0", "13", "-1")) {

                MvcResult result = mockMvc.perform(
                                get(endpoint)
                                        .principal(principal)
                                        .param("month", month)
                                        .param("year", "2098"))
                        .andExpect(status().isBadRequest())
                        .andReturn();

                ResponseStatusException exception =
                        assertInstanceOf(
                                ResponseStatusException.class,
                                result.getResolvedException()
                        );

                assertEquals(
                        "Month must be between 1 and 12",
                        exception.getReason()
                );
            }

            mockMvc.perform(
                            get(endpoint)
                                    .principal(principal)
                                    .param("month", "invalid")
                                    .param("year", "2098"))
                    .andExpect(status().isBadRequest());
        }

        verifyNoInteractions(
                userService,
                analyticsService,
                pdfReportService,
                csvReportService
        );
    }

    // TC-07: Invalid year validation

    @Test
    @DisplayName("TC-07: Reject invalid years for all report endpoints")
    void shouldRejectInvalidYears() throws Exception {

        for (String endpoint : REPORT_ENDPOINTS) {

            for (String year : List.of("1999", "2101", "-1")) {

                MvcResult result = mockMvc.perform(
                                get(endpoint)
                                        .principal(principal)
                                        .param("month", "1")
                                        .param("year", year))
                        .andExpect(status().isBadRequest())
                        .andReturn();

                ResponseStatusException exception =
                        assertInstanceOf(
                                ResponseStatusException.class,
                                result.getResolvedException()
                        );

                assertEquals(
                        "Year must be between 2000 and 2100",
                        exception.getReason()
                );
            }

            mockMvc.perform(
                            get(endpoint)
                                    .principal(principal)
                                    .param("month", "1")
                                    .param("year", "invalid"))
                    .andExpect(status().isBadRequest());
        }

        verifyNoInteractions(
                userService,
                analyticsService,
                pdfReportService,
                csvReportService
        );
    }

    // TC-08: PDF report download

    @Test
    @DisplayName("TC-08: Download monthly PDF report")
    void shouldDownloadPdfReport() throws Exception {

        mockCurrentUser();

        byte[] pdf = createPdfBytes();

        when(pdfReportService.generateMonthlyReport(
                user, TEST_MONTH, TEST_YEAR))
                .thenReturn(pdf);

        assertDownload(
                reportRequest("/reports/pdf"),
                pdf,
                MediaType.APPLICATION_PDF,
                "FinTrack-Financial-Report-2098-01.pdf"
        );

        verify(pdfReportService)
                .generateMonthlyReport(
                        user, TEST_MONTH, TEST_YEAR);

        verify(userService).findByEmail(TEST_EMAIL);

        verifyNoInteractions(
                csvReportService,
                analyticsService
        );
    }

    // TC-09: Expense CSV report

    @Test
    @DisplayName("TC-09: Download expense CSV report")
    void shouldDownloadExpenseCsv() throws Exception {

        mockCurrentUser();

        byte[] csv = createCsvBytes(
                "\"Transaction ID\",\"Date\",\"Title\","
                        + "\"Category\",\"Payment Method\","
                        + "\"Amount (INR)\"\r\n"
                        + "1,\"2098-01-15\",\"Grocery\","
                        + "\"Food\",\"UPI\",2000.00\r\n"
        );

        when(csvReportService.generateExpenseReport(
                user, TEST_MONTH, TEST_YEAR))
                .thenReturn(csv);

        assertDownload(
                reportRequest("/reports/csv/expenses"),
                csv,
                CSV_MEDIA_TYPE,
                "FinTrack-Expense-Report-2098-01.csv"
        );

        verify(csvReportService)
                .generateExpenseReport(
                        user, TEST_MONTH, TEST_YEAR);

        verifyNoMoreInteractions(csvReportService);

        verifyNoInteractions(
                pdfReportService,
                analyticsService
        );
    }

    // TC-10: Income CSV report

    @Test
    @DisplayName("TC-10: Download income CSV report")
    void shouldDownloadIncomeCsv() throws Exception {

        mockCurrentUser();

        byte[] csv = createCsvBytes(
                "\"Transaction ID\",\"Date\",\"Source\","
                        + "\"Category\",\"Description\","
                        + "\"Amount (INR)\"\r\n"
                        + "1,\"2098-01-01\",\"Monthly Salary\","
                        + "\"Salary\",\"January salary\",50000.00\r\n"
        );

        when(csvReportService.generateIncomeReport(
                user, TEST_MONTH, TEST_YEAR))
                .thenReturn(csv);

        assertDownload(
                reportRequest("/reports/csv/incomes"),
                csv,
                CSV_MEDIA_TYPE,
                "FinTrack-Income-Report-2098-01.csv"
        );

        verify(csvReportService)
                .generateIncomeReport(
                        user, TEST_MONTH, TEST_YEAR);

        verifyNoMoreInteractions(csvReportService);

        verifyNoInteractions(
                pdfReportService,
                analyticsService
        );
    }

    // TC-11: Budget CSV report

    @Test
    @DisplayName("TC-11: Download budget CSV report")
    void shouldDownloadBudgetCsv() throws Exception {

        mockCurrentUser();

        byte[] csv = createCsvBytes(
                "\"Budget ID\",\"Month\",\"Year\","
                        + "\"Category\",\"Budget Amount (INR)\","
                        + "\"Spent Amount (INR)\","
                        + "\"Remaining Amount (INR)\","
                        + "\"Utilization (%)\",\"Status\"\r\n"
                        + "1,1,2098,\"Food\",5000.00,"
                        + "2000.00,3000.00,40.00,\"SAFE\"\r\n"
        );

        when(csvReportService.generateBudgetReport(
                user, TEST_MONTH, TEST_YEAR))
                .thenReturn(csv);

        assertDownload(
                reportRequest("/reports/csv/budgets"),
                csv,
                CSV_MEDIA_TYPE,
                "FinTrack-Budget-Report-2098-01.csv"
        );

        verify(csvReportService)
                .generateBudgetReport(
                        user, TEST_MONTH, TEST_YEAR);

        verifyNoMoreInteractions(csvReportService);

        verifyNoInteractions(
                pdfReportService,
                analyticsService
        );
    }

    // TC-12: Financial summary CSV

    @Test
    @DisplayName("TC-12: Download financial summary CSV")
    void shouldDownloadSummaryCsv() throws Exception {

        mockCurrentUser();

        byte[] csv = createCsvBytes(
                "\"Section\",\"Financial Indicator\","
                        + "\"Value\",\"Unit\"\r\n"
                        + "\"Financial Summary\",\"Total Income\","
                        + "50000.00,\"INR\"\r\n"
                        + "\"Financial Summary\",\"Total Expenses\","
                        + "30000.00,\"INR\"\r\n"
                        + "\"Financial Summary\",\"Net Savings\","
                        + "20000.00,\"INR\"\r\n"
        );

        when(csvReportService.generateSummaryReport(
                user, TEST_MONTH, TEST_YEAR))
                .thenReturn(csv);

        assertDownload(
                reportRequest("/reports/csv/summary"),
                csv,
                CSV_MEDIA_TYPE,
                "FinTrack-Financial-Summary-2098-01.csv"
        );

        verify(csvReportService)
                .generateSummaryReport(
                        user, TEST_MONTH, TEST_YEAR);

        verifyNoMoreInteractions(csvReportService);

        verifyNoInteractions(
                pdfReportService,
                analyticsService
        );
    }

    // TC-13: Secure headers and dynamic filenames

    @Test
    @DisplayName("TC-13: Verify secure headers and dynamic filenames")
    void shouldReturnSecureDownloadHeaders() throws Exception {

        mockCurrentUser();

        byte[] pdf = createPdfBytes();

        byte[] csv = createCsvBytes(
                "\"Report\",\"Value\"\r\n"
                        + "\"FinTrack\",100.00\r\n"
        );

        when(pdfReportService.generateMonthlyReport(
                user, 9, 2097))
                .thenReturn(pdf);

        when(csvReportService.generateExpenseReport(
                user, 9, 2097))
                .thenReturn(csv);

        when(csvReportService.generateIncomeReport(
                user, 9, 2097))
                .thenReturn(csv);

        when(csvReportService.generateBudgetReport(
                user, 9, 2097))
                .thenReturn(csv);

        when(csvReportService.generateSummaryReport(
                user, 9, 2097))
                .thenReturn(csv);

        assertDownload(
                customReportRequest("/reports/pdf", 9, 2097),
                pdf,
                MediaType.APPLICATION_PDF,
                "FinTrack-Financial-Report-2097-09.pdf"
        );

        assertDownload(
                customReportRequest(
                        "/reports/csv/expenses", 9, 2097),
                csv,
                CSV_MEDIA_TYPE,
                "FinTrack-Expense-Report-2097-09.csv"
        );

        assertDownload(
                customReportRequest(
                        "/reports/csv/incomes", 9, 2097),
                csv,
                CSV_MEDIA_TYPE,
                "FinTrack-Income-Report-2097-09.csv"
        );

        assertDownload(
                customReportRequest(
                        "/reports/csv/budgets", 9, 2097),
                csv,
                CSV_MEDIA_TYPE,
                "FinTrack-Budget-Report-2097-09.csv"
        );

        assertDownload(
                customReportRequest(
                        "/reports/csv/summary", 9, 2097),
                csv,
                CSV_MEDIA_TYPE,
                "FinTrack-Financial-Summary-2097-09.csv"
        );

        verify(userService, times(5))
                .findByEmail(TEST_EMAIL);

        verify(pdfReportService)
                .generateMonthlyReport(user, 9, 2097);

        verify(csvReportService)
                .generateExpenseReport(user, 9, 2097);

        verify(csvReportService)
                .generateIncomeReport(user, 9, 2097);

        verify(csvReportService)
                .generateBudgetReport(user, 9, 2097);

        verify(csvReportService)
                .generateSummaryReport(user, 9, 2097);

        verifyNoInteractions(analyticsService);

        verifyNoMoreInteractions(
                pdfReportService,
                csvReportService,
                userService
        );
    }

    // TC-14: Unauthenticated access

    @Test
    @DisplayName("TC-14: Reject missing principal on all report endpoints")
    void shouldRejectUnauthenticatedRequests() throws Exception {

        for (String endpoint : REPORT_ENDPOINTS) {

            MvcResult result = mockMvc.perform(
                            get(endpoint)
                                    .param("month", "1")
                                    .param("year", "2098"))
                    .andExpect(status().isUnauthorized())
                    .andReturn();

            ResponseStatusException exception =
                    assertInstanceOf(
                            ResponseStatusException.class,
                            result.getResolvedException()
                    );

            assertEquals(
                    "Authentication is required",
                    exception.getReason()
            );
        }

        verifyNoInteractions(
                userService,
                analyticsService,
                pdfReportService,
                csvReportService
        );
    }

    // TC-15: Authenticated user data isolation

    @Test
    @DisplayName("TC-15: Protect user-specific financial reports")
    void shouldProtectUserSpecificReports() throws Exception {

        mockCurrentUser();

        AnalyticsDto analytics = createAnalytics();

        byte[] pdf = createPdfBytes();

        byte[] csv = createCsvBytes(
                "\"Prepared For\",\"FinTrack Report User\"\r\n"
        );

        when(analyticsService.getAnalytics(
                user, TEST_MONTH, TEST_YEAR))
                .thenReturn(analytics);

        when(pdfReportService.generateMonthlyReport(
                user, TEST_MONTH, TEST_YEAR))
                .thenReturn(pdf);

        when(csvReportService.generateExpenseReport(
                user, TEST_MONTH, TEST_YEAR))
                .thenReturn(csv);

        when(csvReportService.generateIncomeReport(
                user, TEST_MONTH, TEST_YEAR))
                .thenReturn(csv);

        when(csvReportService.generateBudgetReport(
                user, TEST_MONTH, TEST_YEAR))
                .thenReturn(csv);

        when(csvReportService.generateSummaryReport(
                user, TEST_MONTH, TEST_YEAR))
                .thenReturn(csv);

        mockMvc.perform(
                        maliciousRequest("/reports"))
                .andExpect(status().isOk())
                .andExpect(model().attribute(
                        "userName", TEST_NAME))
                .andExpect(model().attribute(
                        "analytics", analytics));

        assertDownload(
                maliciousRequest("/reports/pdf"),
                pdf,
                MediaType.APPLICATION_PDF,
                "FinTrack-Financial-Report-2098-01.pdf"
        );

        assertDownload(
                maliciousRequest("/reports/csv/expenses"),
                csv,
                CSV_MEDIA_TYPE,
                "FinTrack-Expense-Report-2098-01.csv"
        );

        assertDownload(
                maliciousRequest("/reports/csv/incomes"),
                csv,
                CSV_MEDIA_TYPE,
                "FinTrack-Income-Report-2098-01.csv"
        );

        assertDownload(
                maliciousRequest("/reports/csv/budgets"),
                csv,
                CSV_MEDIA_TYPE,
                "FinTrack-Budget-Report-2098-01.csv"
        );

        assertDownload(
                maliciousRequest("/reports/csv/summary"),
                csv,
                CSV_MEDIA_TYPE,
                "FinTrack-Financial-Summary-2098-01.csv"
        );

        InOrder order = inOrder(
                userService,
                analyticsService,
                pdfReportService,
                csvReportService
        );

        order.verify(userService).findByEmail(TEST_EMAIL);

        order.verify(analyticsService)
                .getAnalytics(user, TEST_MONTH, TEST_YEAR);

        order.verify(userService).findByEmail(TEST_EMAIL);

        order.verify(pdfReportService)
                .generateMonthlyReport(
                        user, TEST_MONTH, TEST_YEAR);

        order.verify(userService).findByEmail(TEST_EMAIL);

        order.verify(csvReportService)
                .generateExpenseReport(
                        user, TEST_MONTH, TEST_YEAR);

        order.verify(userService).findByEmail(TEST_EMAIL);

        order.verify(csvReportService)
                .generateIncomeReport(
                        user, TEST_MONTH, TEST_YEAR);

        order.verify(userService).findByEmail(TEST_EMAIL);

        order.verify(csvReportService)
                .generateBudgetReport(
                        user, TEST_MONTH, TEST_YEAR);

        order.verify(userService).findByEmail(TEST_EMAIL);

        order.verify(csvReportService)
                .generateSummaryReport(
                        user, TEST_MONTH, TEST_YEAR);

        verify(userService, never())
                .findByEmail(anotherUser.getEmail());

        verify(analyticsService, never())
                .getAnalytics(
                        eq(anotherUser), anyInt(), anyInt());

        verify(pdfReportService, never())
                .generateMonthlyReport(
                        eq(anotherUser), anyInt(), anyInt());

        verify(csvReportService, never())
                .generateExpenseReport(
                        eq(anotherUser), anyInt(), anyInt());

        verify(csvReportService, never())
                .generateIncomeReport(
                        eq(anotherUser), anyInt(), anyInt());

        verify(csvReportService, never())
                .generateBudgetReport(
                        eq(anotherUser), anyInt(), anyInt());

        verify(csvReportService, never())
                .generateSummaryReport(
                        eq(anotherUser), anyInt(), anyInt());

        verifyNoMoreInteractions(
                userService,
                analyticsService,
                pdfReportService,
                csvReportService
        );
    }

    // Helper methods

    private void mockCurrentUser() {
        when(userService.findByEmail(TEST_EMAIL))
                .thenReturn(user);
    }

    private void mockDashboard(AnalyticsDto analytics) {

        mockCurrentUser();

        when(analyticsService.getAnalytics(
                user, TEST_MONTH, TEST_YEAR))
                .thenReturn(analytics);
    }

    private User createUser(
            Long id,
            String name,
            String email) {

        User result = new User();

        result.setId(id);
        result.setName(name);
        result.setEmail(email);
        result.setPassword("test-encoded-password");
        result.setRole("ROLE_USER");

        return result;
    }

    private AnalyticsDto createAnalytics() {

        return new AnalyticsDto(
                new BigDecimal("50000.00"),
                new BigDecimal("30000.00"),
                new BigDecimal("20000.00"),
                new BigDecimal("40.00"),
                new BigDecimal("967.74"),
                12L,
                2L,
                "Food",
                new BigDecimal("12000.00"),
                "HEALTHY",
                Map.of(
                        "Food", new BigDecimal("12000.00"),
                        "Travel", new BigDecimal("8000.00"),
                        "Bills", new BigDecimal("6000.00"),
                        "Shopping", new BigDecimal("4000.00")
                ),
                Map.of(
                        "Salary", new BigDecimal("40000.00"),
                        "Freelancing", new BigDecimal("10000.00")
                ),
                List.of()
        );
    }

    private byte[] createPdfBytes() {

        // Mock payload for controller response testing.
        // Actual PDF generation is tested separately.

        return "%PDF-1.4\nFinTrack Test Report\n%%EOF"
                .getBytes(StandardCharsets.US_ASCII);
    }

    private byte[] createCsvBytes(String content) {

        return ("\uFEFF" + content)
                .getBytes(StandardCharsets.UTF_8);
    }

    private MockHttpServletRequestBuilder reportRequest(
            String endpoint) {

        return customReportRequest(
                endpoint,
                TEST_MONTH,
                TEST_YEAR
        );
    }

    private MockHttpServletRequestBuilder customReportRequest(
            String endpoint,
            int month,
            int year) {

        return get(endpoint)
                .principal(principal)
                .param("month", String.valueOf(month))
                .param("year", String.valueOf(year));
    }

    private MockHttpServletRequestBuilder maliciousRequest(
            String endpoint) {

        return reportRequest(endpoint)
                .param("userId", "2")
                .param("user.id", "2")
                .param("email", anotherUser.getEmail())
                .param("user.email", anotherUser.getEmail())
                .param("role", "ROLE_ADMIN")
                .param("user.role", "ROLE_ADMIN");
    }

    private Object getModelAttribute(
            MvcResult result,
            String attribute) {

        assertNotNull(result.getModelAndView());

        Map<String, Object> model =
                result.getModelAndView().getModel();

        assertTrue(
                model.containsKey(attribute),
                "Missing model attribute: " + attribute
        );

        return model.get(attribute);
    }

    private void assertDownload(
            MockHttpServletRequestBuilder request,
            byte[] expectedContent,
            MediaType expectedMediaType,
            String expectedFilename) throws Exception {

        MvcResult result = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(content().contentType(
                        expectedMediaType))
                .andExpect(content().bytes(
                        expectedContent))
                .andExpect(header().string(
                        HttpHeaders.CACHE_CONTROL,
                        "no-store"))
                .andExpect(header().string(
                        "X-Content-Type-Options",
                        "nosniff"))
                .andExpect(header().string(
                        HttpHeaders.CONTENT_LENGTH,
                        String.valueOf(expectedContent.length)))
                .andExpect(header().exists(
                        HttpHeaders.CONTENT_DISPOSITION))
                .andReturn();

        String dispositionHeader =
                result.getResponse().getHeader(
                        HttpHeaders.CONTENT_DISPOSITION);

        assertNotNull(dispositionHeader);

        ContentDisposition disposition =
                ContentDisposition.parse(dispositionHeader);

        assertEquals("attachment", disposition.getType());

        assertEquals(
                expectedFilename,
                disposition.getFilename()
        );

        assertArrayEquals(
                expectedContent,
                result.getResponse().getContentAsByteArray()
        );

        if ("csv".equals(expectedMediaType.getSubtype())) {

            assertEquals(
                    StandardCharsets.UTF_8,
                    expectedMediaType.getCharset()
            );

            byte[] actual =
                    result.getResponse().getContentAsByteArray();

            assertTrue(actual.length >= 3);

            assertEquals((byte) 0xEF, actual[0]);
            assertEquals((byte) 0xBB, actual[1]);
            assertEquals((byte) 0xBF, actual[2]);
        }
    }
}
