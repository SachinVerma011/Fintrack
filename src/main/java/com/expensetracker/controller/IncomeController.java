
package com.expensetracker.controller;

import com.expensetracker.entity.Income;
import com.expensetracker.entity.User;
import com.expensetracker.service.IncomeService;
import com.expensetracker.service.UserService;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;

@Controller
@RequestMapping("/incomes")
public class IncomeController {

    private final IncomeService incomeService;
    private final UserService userService;

    public IncomeController(
            IncomeService incomeService,
            UserService userService) {

        this.incomeService = incomeService;
        this.userService = userService;
    }

    // Prevent unauthorized field binding
    @InitBinder("income")
    public void initBinder(WebDataBinder binder) {

        binder.setAllowedFields(
                "id",
                "source",
                "amount",
                "category",
                "date",
                "description"
        );
    }

    // Get currently authenticated user
    private User getCurrentUser(Principal principal) {

        return userService.findByEmail(
                principal.getName());
    }

    // Income history page
    @GetMapping
    public String incomePage(
            Model model,
            Principal principal) {

        User user = getCurrentUser(principal);

        model.addAttribute(
                "userName", user.getName());

        model.addAttribute(
                "incomes",
                incomeService.getAllIncomes(user));

        model.addAttribute(
                "totalIncome",
                incomeService.getTotalIncome(user));

        model.addAttribute(
                "incomeCount",
                incomeService.getIncomeCount(user));

        model.addAttribute(
                "netSavings",
                incomeService.getNetSavings(user));

        model.addAttribute(
                "savingsRate",
                incomeService.getSavingsRate(user));

        return "income";
    }

    // Add income form
    @GetMapping("/add")
    public String addIncomeForm(Model model) {

        Income income = new Income();

        income.setDate(LocalDate.now());

        model.addAttribute("income", income);

        return "add-income";
    }

    // Save or update income
    @PostMapping("/save")
    public String saveIncome(

            @Valid @ModelAttribute("income")
            Income income,

            BindingResult result,
            Principal principal,
            Model model) {

        User user = getCurrentUser(principal);

        if (income.getId() != null) {

            incomeService.getIncomeById(
                    income.getId(), user);
        }

        if (result.hasErrors()) {

            model.addAttribute(
                    "error",
                    "Please enter valid income details.");

            return income.getId() == null
                    ? "add-income"
                    : "edit-income";
        }

        incomeService.saveIncome(income, user);

        return "redirect:/incomes";
    }

    // Edit income form
    @GetMapping("/edit/{id}")
    public String editIncome(

            @PathVariable Long id,
            Model model,
            Principal principal) {

        User user = getCurrentUser(principal);

        model.addAttribute(
                "income",
                incomeService.getIncomeById(id, user));

        return "edit-income";
    }

    // Delete income
    @PostMapping("/delete/{id}")
    public String deleteIncome(

            @PathVariable Long id,
            Principal principal) {

        User user = getCurrentUser(principal);

        incomeService.deleteIncome(id, user);

        return "redirect:/incomes";
    }
}
