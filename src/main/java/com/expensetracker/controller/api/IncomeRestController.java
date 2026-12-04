package com.expensetracker.controller.api;

import java.net.URI;
import java.security.Principal;
import java.util.List;

import com.expensetracker.dto.api.IncomeRequest;
import com.expensetracker.dto.api.IncomeResponse;

import com.expensetracker.entity.Income;
import com.expensetracker.entity.User;

import com.expensetracker.service.IncomeService;
import com.expensetracker.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/incomes")
@Tag(
    name = "Income Management",
    description = "Secure REST APIs for managing personal income"
)
public class IncomeRestController {

    private final IncomeService incomeService;
    private final UserService userService;

    public IncomeRestController(
            IncomeService incomeService,
            UserService userService
    ) {
        this.incomeService = incomeService;
        this.userService = userService;
    }

    // GET ALL INCOMES

    @GetMapping
    @Operation(
        summary = "Get all incomes",
        description = "Returns income records of the authenticated user"
    )
    public ResponseEntity<List<IncomeResponse>> getAllIncomes(
            @Parameter(hidden = true)
            Principal principal
    ) {

        User user = getCurrentUser(principal);

        List<IncomeResponse> incomes =
                incomeService.getAllIncomes(user)
                    .stream()
                    .map(IncomeResponse::from)
                    .toList();

        return ResponseEntity.ok(incomes);
    }

    // GET INCOME BY ID

    @GetMapping("/{id}")
    @Operation(
        summary = "Get income by ID",
        description = "Returns a specific income belonging to the authenticated user"
    )
    public ResponseEntity<IncomeResponse> getIncomeById(
            @PathVariable Long id,
            @Parameter(hidden = true)
            Principal principal
    ) {

        User user = getCurrentUser(principal);

        Income income =
                incomeService.getIncomeById(id, user);

        return ResponseEntity.ok(
                IncomeResponse.from(income)
        );
    }

    // CREATE INCOME

    @PostMapping
    @Operation(
        summary = "Create a new income",
        description = "Creates an income record for the authenticated user"
    )
    public ResponseEntity<IncomeResponse> createIncome(
            @Valid @RequestBody IncomeRequest request,
            @Parameter(hidden = true)
            Principal principal
    ) {

        User user = getCurrentUser(principal);

        Income income = new Income();

        applyRequest(income, request);

        Income savedIncome =
                incomeService.saveIncome(income, user);

        URI location = URI.create(
                "/api/v1/incomes/" + savedIncome.getId()
        );

        return ResponseEntity
                .created(location)
                .body(IncomeResponse.from(savedIncome));
    }

    // UPDATE INCOME

    @PutMapping("/{id}")
    @Operation(
        summary = "Update an income",
        description = "Updates an existing income owned by the authenticated user"
    )
    public ResponseEntity<IncomeResponse> updateIncome(
            @PathVariable Long id,
            @Valid @RequestBody IncomeRequest request,
            @Parameter(hidden = true)
            Principal principal
    ) {

        User user = getCurrentUser(principal);

        Income income =
                incomeService.getIncomeById(id, user);

        applyRequest(income, request);

        Income updatedIncome =
                incomeService.saveIncome(income, user);

        return ResponseEntity.ok(
                IncomeResponse.from(updatedIncome)
        );
    }

    // DELETE INCOME

    @DeleteMapping("/{id}")
    @Operation(
        summary = "Delete an income",
        description = "Deletes an income owned by the authenticated user"
    )
    public ResponseEntity<Void> deleteIncome(
            @PathVariable Long id,
            @Parameter(hidden = true)
            Principal principal
    ) {

        User user = getCurrentUser(principal);

        incomeService.deleteIncome(id, user);

        return ResponseEntity.noContent().build();
    }

    // GET CURRENT AUTHENTICATED USER

    private User getCurrentUser(Principal principal) {

        return userService.findByEmail(
                principal.getName()
        );
    }

    // MAP REQUEST DTO TO ENTITY

    private void applyRequest(
            Income income,
            IncomeRequest request
    ) {

        income.setSource(request.source().trim());
        income.setAmount(request.amount());
        income.setCategory(request.category());
        income.setDate(request.date());

        income.setDescription(
                request.description() == null
                    ? null
                    : request.description().trim()
        );
    }
}