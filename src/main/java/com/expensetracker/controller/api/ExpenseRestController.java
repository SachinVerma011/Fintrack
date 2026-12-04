
package com.expensetracker.controller.api;

import com.expensetracker.dto.ExpenseFilterDto;

import com.expensetracker.dto.api.ExpenseRequest;
import com.expensetracker.dto.api.ExpenseResponse;
import com.expensetracker.dto.api.PageResponse;

import com.expensetracker.entity.Expense;
import com.expensetracker.entity.User;

import com.expensetracker.service.ExpenseService;
import com.expensetracker.service.TransactionService;
import com.expensetracker.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springdoc.core.annotations.ParameterObject;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;

import org.springframework.http.ResponseEntity;

import org.springframework.security.web.csrf.CsrfToken;

import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;
import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@Tag(
        name = "Expense Management",
        description = "REST APIs for managing expense transactions"
)
public class ExpenseRestController {

    private final ExpenseService expenseService;

    private final TransactionService transactionService;

    private final UserService userService;

    public ExpenseRestController(

            ExpenseService expenseService,

            TransactionService transactionService,

            UserService userService

    ) {

        this.expenseService = expenseService;

        this.transactionService = transactionService;

        this.userService = userService;
    }

    // Restrict filter binding

    @InitBinder("filter")
    public void initBinder(WebDataBinder binder) {

        binder.setAllowedFields(

                "keyword",
                "category",
                "paymentMethod",
                "startDate",
                "endDate",
                "minAmount",
                "maxAmount",
                "page",
                "size",
                "sortBy",
                "sortDir"
        );
    }

    // Get authenticated user

    private User getCurrentUser(Principal principal) {

        return userService.findByEmail(
                principal.getName()
        );
    }

    // CSRF Token for API Write Operations

    @GetMapping("/csrf")

    @Operation(
            summary = "Get CSRF token",
            description = "Get the token required for API write requests"
    )

    public ResponseEntity<Map<String, String>> csrf(

            @Parameter(hidden = true)
            CsrfToken csrfToken

    ) {

        return ResponseEntity.ok(

                Map.of(

                        "headerName", csrfToken.getHeaderName(),

                        "token", csrfToken.getToken()
                )
        );
    }

    // GET: Search and list expenses

    @GetMapping("/expenses")

    @Operation(
            summary = "Get all expenses",
            description = """
                    Search, filter, sort and paginate
                    the authenticated user's expenses.
                    """
    )

    public ResponseEntity<PageResponse<ExpenseResponse>> getExpenses(

            @Valid
            @ParameterObject
            @ModelAttribute("filter")
            ExpenseFilterDto filter,

            @Parameter(hidden = true)
            Principal principal

    ) {

        User user = getCurrentUser(principal);

        Page<ExpenseResponse> expenses =

                transactionService

                        .searchExpenses(user, filter)

                        .map(ExpenseResponse::from);

        BigDecimal filteredTotal =

                transactionService.calculateFilteredTotal(

                        user,

                        filter
                );

        return ResponseEntity.ok(

                PageResponse.from(

                        expenses,

                        filteredTotal
                )
        );
    }

    // GET: Retrieve single expense

    @GetMapping("/expenses/{id}")

    @Operation(
            summary = "Get expense by ID"
    )

    public ResponseEntity<ExpenseResponse> getExpense(

            @PathVariable Long id,

            @Parameter(hidden = true)
            Principal principal

    ) {

        User user = getCurrentUser(principal);

        Expense expense =

                expenseService.getExpenseById(

                        id,

                        user
                );

        return ResponseEntity.ok(

                ExpenseResponse.from(expense)
        );
    }

    // POST: Create expense

    @PostMapping("/expenses")

    @Operation(
            summary = "Create new expense"
    )

    public ResponseEntity<ExpenseResponse> createExpense(

            @Valid
            @RequestBody
            ExpenseRequest request,

            @Parameter(hidden = true)
            Principal principal

    ) {

        User user = getCurrentUser(principal);

        Expense expense = new Expense();

        applyRequest(expense, request);

        Expense savedExpense =

                expenseService.saveExpense(

                        expense,

                        user
                );

        URI location = URI.create(

                "/api/v1/expenses/" + savedExpense.getId()
        );

        return ResponseEntity

                .created(location)

                .body(
                        ExpenseResponse.from(savedExpense)
                );
    }

    // PUT: Update expense

    @PutMapping("/expenses/{id}")

    @Operation(
            summary = "Update existing expense"
    )

    public ResponseEntity<ExpenseResponse> updateExpense(

            @PathVariable Long id,

            @Valid
            @RequestBody
            ExpenseRequest request,

            @Parameter(hidden = true)
            Principal principal

    ) {

        User user = getCurrentUser(principal);

        Expense expense =

                expenseService.getExpenseById(

                        id,

                        user
                );

        applyRequest(expense, request);

        Expense updatedExpense =

                expenseService.saveExpense(

                        expense,

                        user
                );

        return ResponseEntity.ok(

                ExpenseResponse.from(updatedExpense)
        );
    }

    // DELETE: Remove expense

    @DeleteMapping("/expenses/{id}")

    @Operation(
            summary = "Delete expense"
    )

    public ResponseEntity<Void> deleteExpense(

            @PathVariable Long id,

            @Parameter(hidden = true)
            Principal principal

    ) {

        User user = getCurrentUser(principal);

        expenseService.deleteExpense(

                id,

                user
        );

        return ResponseEntity

                .noContent()

                .build();
    }

    // Request DTO to Entity Mapping

    private void applyRequest(

            Expense expense,

            ExpenseRequest request

    ) {

        expense.setTitle(request.title().trim());

        expense.setAmount(request.amount());

        expense.setCategory(request.category());

        expense.setDate(request.date());

        expense.setPaymentMethod(request.paymentMethod());
    }
}
