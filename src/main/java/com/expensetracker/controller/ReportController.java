
package com.expensetracker.controller;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.YearMonth;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import com.expensetracker.dto.AnalyticsDto;
import com.expensetracker.entity.User;
import com.expensetracker.service.AnalyticsService;
import com.expensetracker.service.CsvReportService;
import com.expensetracker.service.PdfReportService;
import com.expensetracker.service.UserService;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/reports")
public class ReportController {

    private final PdfReportService pdfReportService;
    private final CsvReportService csvReportService;
    private final UserService userService;
    private final AnalyticsService analyticsService;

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

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public ReportController(
            PdfReportService pdfReportService,
            CsvReportService csvReportService,
            UserService userService,
            AnalyticsService analyticsService
    ) {

        this.pdfReportService = pdfReportService;
        this.csvReportService = csvReportService;
        this.userService = userService;
        this.analyticsService = analyticsService;
    }

    // ==========================================
    // 1. REPORTS DASHBOARD
    // ==========================================

    @GetMapping
    public String showReportsDashboard(

            @RequestParam(required = false)
            Integer month,

            @RequestParam(required = false)
            Integer year,

            Principal principal,

            Model model
    ) {

        YearMonth period = resolvePeriod(month, year);

        User user = getCurrentUser(principal);

        AnalyticsDto analytics =
                analyticsService.getAnalytics(
                        user,
                        period.getMonthValue(),
                        period.getYear()
                );

        model.addAttribute(
                "userName",
                user.getName()
        );

        model.addAttribute(
                "analytics",
                analytics
        );

        model.addAttribute(
                "selectedMonth",
                period.getMonthValue()
        );

        model.addAttribute(
                "selectedYear",
                period.getYear()
        );

        model.addAttribute(
                "monthLabel",
                period.format(PERIOD_FORMAT)
        );

        model.addAttribute(
                "months",
                Month.values()
        );

        model.addAttribute(
                "totalTransactions",
                analytics.expenseCount()
                        + analytics.incomeCount()
        );

        return "reports";
    }

    // ==========================================
    // 2. MONTHLY PDF REPORT
    // ==========================================

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> downloadPdfReport(

            @RequestParam(required = false)
            Integer month,

            @RequestParam(required = false)
            Integer year,

            Principal principal
    ) {

        YearMonth period = resolvePeriod(month, year);

        User user = getCurrentUser(principal);

        byte[] pdfContent =
                pdfReportService.generateMonthlyReport(
                        user,
                        period.getMonthValue(),
                        period.getYear()
                );

        String fileName = createFileName(
                "Financial-Report",
                period,
                "pdf"
        );

        return createDownloadResponse(
                pdfContent,
                fileName,
                MediaType.APPLICATION_PDF
        );
    }

    // ==========================================
    // 3. EXPENSE CSV REPORT
    // ==========================================

    @GetMapping("/csv/expenses")
    public ResponseEntity<byte[]> downloadExpenseCsv(

            @RequestParam(required = false)
            Integer month,

            @RequestParam(required = false)
            Integer year,

            Principal principal
    ) {

        YearMonth period = resolvePeriod(month, year);

        User user = getCurrentUser(principal);

        byte[] csvContent =
                csvReportService.generateExpenseReport(
                        user,
                        period.getMonthValue(),
                        period.getYear()
                );

        return createDownloadResponse(
                csvContent,
                createFileName(
                        "Expense-Report",
                        period,
                        "csv"
                ),
                CSV_MEDIA_TYPE
        );
    }

    // ==========================================
    // 4. INCOME CSV REPORT
    // ==========================================

    @GetMapping("/csv/incomes")
    public ResponseEntity<byte[]> downloadIncomeCsv(

            @RequestParam(required = false)
            Integer month,

            @RequestParam(required = false)
            Integer year,

            Principal principal
    ) {

        YearMonth period = resolvePeriod(month, year);

        User user = getCurrentUser(principal);

        byte[] csvContent =
                csvReportService.generateIncomeReport(
                        user,
                        period.getMonthValue(),
                        period.getYear()
                );

        return createDownloadResponse(
                csvContent,
                createFileName(
                        "Income-Report",
                        period,
                        "csv"
                ),
                CSV_MEDIA_TYPE
        );
    }

    // ==========================================
    // 5. BUDGET CSV REPORT
    // ==========================================

    @GetMapping("/csv/budgets")
    public ResponseEntity<byte[]> downloadBudgetCsv(

            @RequestParam(required = false)
            Integer month,

            @RequestParam(required = false)
            Integer year,

            Principal principal
    ) {

        YearMonth period = resolvePeriod(month, year);

        User user = getCurrentUser(principal);

        byte[] csvContent =
                csvReportService.generateBudgetReport(
                        user,
                        period.getMonthValue(),
                        period.getYear()
                );

        return createDownloadResponse(
                csvContent,
                createFileName(
                        "Budget-Report",
                        period,
                        "csv"
                ),
                CSV_MEDIA_TYPE
        );
    }

    // ==========================================
    // 6. FINANCIAL SUMMARY CSV REPORT
    // ==========================================

    @GetMapping("/csv/summary")
    public ResponseEntity<byte[]> downloadSummaryCsv(

            @RequestParam(required = false)
            Integer month,

            @RequestParam(required = false)
            Integer year,

            Principal principal
    ) {

        YearMonth period = resolvePeriod(month, year);

        User user = getCurrentUser(principal);

        byte[] csvContent =
                csvReportService.generateSummaryReport(
                        user,
                        period.getMonthValue(),
                        period.getYear()
                );

        return createDownloadResponse(
                csvContent,
                createFileName(
                        "Financial-Summary",
                        period,
                        "csv"
                ),
                CSV_MEDIA_TYPE
        );
    }

    // ==========================================
    // GET AUTHENTICATED USER
    // ==========================================

    private User getCurrentUser(Principal principal) {

        if (principal == null) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required"
            );
        }

        return userService.findByEmail(
                principal.getName()
        );
    }

    // ==========================================
    // VALIDATE REPORTING PERIOD
    // ==========================================

    private YearMonth resolvePeriod(
            Integer month,
            Integer year
    ) {

        YearMonth currentPeriod = YearMonth.now();

        int selectedMonth =
                month == null
                        ? currentPeriod.getMonthValue()
                        : month;

        int selectedYear =
                year == null
                        ? currentPeriod.getYear()
                        : year;

        if (selectedMonth < 1 || selectedMonth > 12) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Month must be between 1 and 12"
            );
        }

        if (selectedYear < 2000 || selectedYear > 2100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Year must be between 2000 and 2100"
            );
        }

        return YearMonth.of(
                selectedYear,
                selectedMonth
        );
    }

    // ==========================================
    // GENERATE DOWNLOAD FILE NAME
    // ==========================================

    private String createFileName(
            String reportType,
            YearMonth period,
            String extension
    ) {

        return String.format(
                Locale.ROOT,
                "FinTrack-%s-%04d-%02d.%s",
                reportType,
                period.getYear(),
                period.getMonthValue(),
                extension
        );
    }

    // ==========================================
    // SECURE DOWNLOAD RESPONSE
    // ==========================================

    private ResponseEntity<byte[]> createDownloadResponse(
            byte[] content,
            String fileName,
            MediaType mediaType
    ) {

        ContentDisposition disposition =
                ContentDisposition.attachment()
                        .filename(fileName)
                        .build();

        return ResponseEntity.ok()

                .contentType(mediaType)

                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        disposition.toString()
                )

                .header(
                        "X-Content-Type-Options",
                        "nosniff"
                )

                .cacheControl(CacheControl.noStore())

                .contentLength(content.length)

                .body(content);
    }
}
