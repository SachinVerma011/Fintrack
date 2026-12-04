package com.expensetracker.controller.api;

import java.net.URI;
import java.security.Principal;
import java.time.YearMonth;
import java.util.List;

import com.expensetracker.dto.BudgetDto;

import com.expensetracker.dto.api.BudgetRequest;
import com.expensetracker.dto.api.BudgetResponse;
import com.expensetracker.dto.api.BudgetOverviewResponse;

import com.expensetracker.entity.User;

import com.expensetracker.service.BudgetService;
import com.expensetracker.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/budgets")
@Tag(
    name = "Budget Management",
    description = "Secure REST APIs for budgets, spending limits and financial alerts"
)
public class BudgetRestController {

    private final BudgetService budgetService;
    private final UserService userService;

    public BudgetRestController(
            BudgetService budgetService,
            UserService userService
    ) {
        this.budgetService = budgetService;
        this.userService = userService;
    }

    // GET ALL MONTHLY BUDGETS

    @GetMapping
    @Operation(
        summary = "Get monthly budgets",
        description = "Returns budgets belonging to the authenticated user"
    )
    public ResponseEntity<List<BudgetResponse>> getBudgets(

            @RequestParam(required = false)
            Integer month,

            @RequestParam(required = false)
            Integer year,

            @Parameter(hidden = true)
            Principal principal
    ) {

        User user = getCurrentUser(principal);

        YearMonth period = resolvePeriod(month, year);

        List<BudgetResponse> budgets =
                getMonthlyBudgets(user, period);

        return ResponseEntity.ok(budgets);
    }

    // GET BUDGET BY ID

    @GetMapping("/{id}")
    @Operation(
        summary = "Get budget by ID",
        description = "Returns an individual budget with calculated spending"
    )
    public ResponseEntity<BudgetResponse> getBudgetById(

            @PathVariable Long id,

            @Parameter(hidden = true)
            Principal principal
    ) {

        User user = getCurrentUser(principal);

        BudgetResponse budget =
                findBudgetResponse(id, user);

        return ResponseEntity.ok(budget);
    }

    // CREATE BUDGET

    @PostMapping
    @Operation(
        summary = "Create a new budget",
        description = "Creates a monthly budget for the authenticated user"
    )
    public ResponseEntity<BudgetResponse> createBudget(

            @Valid @RequestBody BudgetRequest request,

            @Parameter(hidden = true)
            Principal principal
    ) {

        User user = getCurrentUser(principal);

        BudgetDto budgetDto =
                toBudgetDto(request, null);

        budgetService.saveBudget(budgetDto, user);

        YearMonth period = YearMonth.of(
                request.year(),
                request.month()
        );

        BudgetResponse savedBudget =
                getMonthlyBudgets(user, period)
                    .stream()
                    .filter(budget ->
                        budget.category().equals(
                            request.category()
                        )
                    )
                    .findFirst()
                    .orElseThrow(() ->
                        new ResponseStatusException(
                            HttpStatus.INTERNAL_SERVER_ERROR,
                            "Unable to retrieve saved budget"
                        )
                    );

        URI location = URI.create(
                "/api/v1/budgets/" + savedBudget.id()
        );

        return ResponseEntity
                .created(location)
                .body(savedBudget);
    }

    // UPDATE BUDGET

    @PutMapping("/{id}")
    @Operation(
        summary = "Update an existing budget",
        description = "Updates a budget owned by the authenticated user"
    )
    public ResponseEntity<BudgetResponse> updateBudget(

            @PathVariable Long id,

            @Valid @RequestBody BudgetRequest request,

            @Parameter(hidden = true)
            Principal principal
    ) {

        User user = getCurrentUser(principal);

        // Verify ownership before updating.

        budgetService.getBudgetById(id, user);

        BudgetDto budgetDto =
                toBudgetDto(request, id);

        budgetService.saveBudget(budgetDto, user);

        BudgetResponse updatedBudget =
                findBudgetResponse(id, user);

        return ResponseEntity.ok(updatedBudget);
    }

    // DELETE BUDGET

    @DeleteMapping("/{id}")
    @Operation(
        summary = "Delete a budget",
        description = "Deletes a budget belonging to the authenticated user"
    )
    public ResponseEntity<Void> deleteBudget(

            @PathVariable Long id,

            @Parameter(hidden = true)
            Principal principal
    ) {

        User user = getCurrentUser(principal);

        budgetService.deleteBudget(id, user);

        return ResponseEntity.noContent().build();
    }

    // MONTHLY BUDGET SUMMARY

    @GetMapping("/summary")
    @Operation(
        summary = "Get monthly budget summary",
        description = "Returns spending, overall budget, category budgets and alert statistics"
    )
    public ResponseEntity<BudgetOverviewResponse> getBudgetSummary(

            @RequestParam(required = false)
            Integer month,

            @RequestParam(required = false)
            Integer year,

            @Parameter(hidden = true)
            Principal principal
    ) {

        User user = getCurrentUser(principal);

        YearMonth period = resolvePeriod(month, year);

        List<BudgetResponse> budgets =
                getMonthlyBudgets(user, period);

        BudgetResponse overallBudget =
                budgets.stream()
                    .filter(budget ->
                        "Overall".equals(budget.category())
                    )
                    .findFirst()
                    .orElse(null);

        List<BudgetResponse> categoryBudgets =
                budgets.stream()
                    .filter(budget ->
                        !"Overall".equals(budget.category())
                    )
                    .toList();

        long safeCount =
                countByStatus(budgets, "SAFE");

        long warningCount =
                countByStatus(budgets, "WARNING");

        long limitReachedCount =
                countByStatus(budgets, "LIMIT_REACHED");

        long exceededCount =
                countByStatus(budgets, "EXCEEDED");

        long alertCount =
                warningCount
                + limitReachedCount
                + exceededCount;

        BudgetOverviewResponse response =
                new BudgetOverviewResponse(

                    period.getMonthValue(),

                    period.getYear(),

                    budgetService.getMonthlySpending(
                        user,
                        period.getMonthValue(),
                        period.getYear()
                    ),

                    overallBudget,

                    categoryBudgets,

                    budgets.size(),

                    safeCount,

                    warningCount,

                    limitReachedCount,

                    exceededCount,

                    alertCount
                );

        return ResponseEntity.ok(response);
    }

    // GET BUDGET ALERTS

    @GetMapping("/alerts")
    @Operation(
        summary = "Get monthly budget alerts",
        description = "Returns budgets approaching or exceeding their spending limits"
    )
    public ResponseEntity<List<BudgetResponse>> getBudgetAlerts(

            @RequestParam(required = false)
            Integer month,

            @RequestParam(required = false)
            Integer year,

            @Parameter(hidden = true)
            Principal principal
    ) {

        User user = getCurrentUser(principal);

        YearMonth period = resolvePeriod(month, year);

        List<BudgetResponse> alerts =
                getMonthlyBudgets(user, period)
                    .stream()
                    .filter(budget ->
                        "WARNING".equals(budget.status())
                        || "LIMIT_REACHED".equals(budget.status())
                        || "EXCEEDED".equals(budget.status())
                    )
                    .toList();

        return ResponseEntity.ok(alerts);
    }

    // GET AUTHENTICATED USER

    private User getCurrentUser(Principal principal) {

        return userService.findByEmail(
                principal.getName()
        );
    }

    // RESOLVE AND VALIDATE MONTH AND YEAR

    private YearMonth resolvePeriod(
            Integer month,
            Integer year
    ) {

        YearMonth current = YearMonth.now();

        int selectedMonth =
                month == null
                    ? current.getMonthValue()
                    : month;

        int selectedYear =
                year == null
                    ? current.getYear()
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

    // GET MONTHLY BUDGET RESPONSES

    private List<BudgetResponse> getMonthlyBudgets(
            User user,
            YearMonth period
    ) {

        return budgetService.getBudgetSummaries(
                    user,
                    period.getMonthValue(),
                    period.getYear()
                )
                .stream()
                .map(BudgetResponse::from)
                .toList();
    }

    // FIND INDIVIDUAL BUDGET RESPONSE

    private BudgetResponse findBudgetResponse(
            Long id,
            User user
    ) {

        BudgetDto budgetDto =
                budgetService.getBudgetDto(id, user);

        YearMonth period = YearMonth.of(
                budgetDto.getYear(),
                budgetDto.getMonth()
        );

        return getMonthlyBudgets(user, period)
                .stream()
                .filter(budget ->
                    id.equals(budget.id())
                )
                .findFirst()
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Budget not found"
                    )
                );
    }

    // CONVERT REQUEST TO EXISTING BUDGET DTO

    private BudgetDto toBudgetDto(
            BudgetRequest request,
            Long id
    ) {

        BudgetDto budgetDto = new BudgetDto();

        budgetDto.setId(id);

        budgetDto.setCategory(
                request.category()
        );

        budgetDto.setAmount(
                request.amount()
        );

        budgetDto.setMonth(
                request.month()
        );

        budgetDto.setYear(
                request.year()
        );

        return budgetDto;
    }

    // COUNT BUDGETS BY STATUS

    private long countByStatus(
            List<BudgetResponse> budgets,
            String status
    ) {

        return budgets.stream()
                .filter(budget ->
                    status.equals(budget.status())
                )
                .count();
    }
}