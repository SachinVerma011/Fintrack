
package com.expensetracker.controller;

import com.expensetracker.dto.ExpenseFilterDto;
import com.expensetracker.entity.Expense;
import com.expensetracker.entity.User;

import com.expensetracker.service.TransactionService;
import com.expensetracker.service.UserService;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.validation.BindingResult;

import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;

@Controller
@RequestMapping("/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    private final UserService userService;

    public TransactionController(

            TransactionService transactionService,

            UserService userService

    ) {

        this.transactionService = transactionService;

        this.userService = userService;
    }

    // Restrict Allowed Request Parameters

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

    // Authenticated User

    private User getCurrentUser(Principal principal) {

        return userService.findByEmail(

                principal.getName()
        );
    }

    // Transaction Management Page

    @GetMapping
    public String transactions(

            @Valid
            @ModelAttribute("filter")
            ExpenseFilterDto filter,

            BindingResult bindingResult,

            Principal principal,

            Model model

    ) {

        User user = getCurrentUser(principal);

        model.addAttribute(
                "userName",
                user.getName()
        );

        model.addAttribute(

                "categories",

                List.of(

                        "Food",

                        "Travel",

                        "Shopping",

                        "Education",

                        "Health",

                        "Bills",

                        "Entertainment",

                        "Other"
                )
        );

        model.addAttribute(

                "paymentMethods",

                List.of(

                        "Cash",

                        "UPI",

                        "Debit Card",

                        "Credit Card",

                        "Net Banking"
                )
        );

        // Invalid Filter Parameters

        if (bindingResult.hasErrors()) {

            model.addAttribute(

                    "error",

                    "Please enter valid search and filter values."
            );

            model.addAttribute(

                    "expensePage",

                    new PageImpl<Expense>(List.of())
            );

            model.addAttribute("expenses", List.of());

            model.addAttribute("filteredTotal", BigDecimal.ZERO);

            model.addAttribute("totalElements", 0L);

            model.addAttribute("currentPage", 0);

            model.addAttribute("totalPages", 0);

            model.addAttribute("startRecord", 0L);

            model.addAttribute("endRecord", 0L);

            return "transactions";
        }

        // Search and Pagination

        Page<Expense> expensePage =
                transactionService.searchExpenses(

                        user,

                        filter
                );

        BigDecimal filteredTotal =
                transactionService.calculateFilteredTotal(

                        user,

                        filter
                );

        long startRecord = expensePage.isEmpty()

                ? 0

                : (long) expensePage.getNumber()
                        * expensePage.getSize() + 1;

        long endRecord = expensePage.isEmpty()

                ? 0

                : startRecord
                        + expensePage.getNumberOfElements() - 1;

        // Synchronize Corrected Page Number

        filter.setPage(expensePage.getNumber());

        // Send Data to Thymeleaf

        model.addAttribute("expensePage", expensePage);

        model.addAttribute(

                "expenses",

                expensePage.getContent()
        );

        model.addAttribute(

                "filteredTotal",

                filteredTotal
        );

        model.addAttribute(

                "totalElements",

                expensePage.getTotalElements()
        );

        model.addAttribute(

                "currentPage",

                expensePage.getNumber()
        );

        model.addAttribute(

                "totalPages",

                expensePage.getTotalPages()
        );

        model.addAttribute(

                "startRecord",

                startRecord
        );

        model.addAttribute(

                "endRecord",

                endRecord
        );

        return "transactions";
    }
}
