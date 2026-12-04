
package com.expensetracker.controller;

import com.expensetracker.dto.BudgetDto;
import com.expensetracker.dto.BudgetSummaryDto;
import com.expensetracker.entity.User;
import com.expensetracker.service.BudgetService;
import com.expensetracker.service.UserService;

import jakarta.validation.Valid;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.security.Principal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/budgets")
public class BudgetController {

    private final BudgetService budgetService;
    private final UserService userService;

    public BudgetController(
            BudgetService budgetService,
            UserService userService) {

        this.budgetService = budgetService;
        this.userService = userService;
    }

    private User getCurrentUser(Principal principal) {

        return userService.findByEmail(
                principal.getName());
    }

    // Budget dashboard

    @GetMapping
    public String budgetPage(

            @RequestParam(required = false)
            Integer month,

            @RequestParam(required = false)
            Integer year,

            Model model,

            Principal principal) {

        User user = getCurrentUser(principal);

        YearMonth current = YearMonth.now();

        int selectedMonth = month == null
                ? current.getMonthValue()
                : month;

        int selectedYear = year == null
                ? current.getYear()
                : year;

        if (selectedMonth < 1
                || selectedMonth > 12
                || selectedYear < 2000
                || selectedYear > 2100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid month or year");
        }

        YearMonth selectedPeriod =
                YearMonth.of(selectedYear, selectedMonth);

        List<BudgetSummaryDto> summaries =
                budgetService.getBudgetSummaries(
                        user,
                        selectedMonth,
                        selectedYear
                );

        BudgetSummaryDto overallBudget =
                summaries.stream()
                        .filter(b ->
                            "Overall".equals(b.category()))
                        .findFirst()
                        .orElse(null);

        List<BudgetSummaryDto> categoryBudgets =
                summaries.stream()
                        .filter(b ->
                            !"Overall".equals(b.category()))
                        .toList();

        long alertCount = summaries.stream()
                .filter(b ->
                    !"SAFE".equals(b.status()))
                .count();

        model.addAttribute(
                "userName", user.getName());

        model.addAttribute(
                "overallBudget", overallBudget);

        model.addAttribute(
                "categoryBudgets", categoryBudgets);

        model.addAttribute(
                "monthlySpending",
                budgetService.getMonthlySpending(
                        user,
                        selectedMonth,
                        selectedYear
                ));

        model.addAttribute(
                "alertCount", alertCount);

        model.addAttribute(
                "selectedMonth", selectedMonth);

        model.addAttribute(
                "selectedYear", selectedYear);

        model.addAttribute(
                "monthLabel",
                selectedPeriod.format(
                    DateTimeFormatter.ofPattern(
                        "MMMM yyyy", Locale.ENGLISH)
                ));

        return "budgets";
    }

    // Add budget form

    @GetMapping("/add")
    public String addBudgetForm(Model model) {

        YearMonth current = YearMonth.now();

        BudgetDto budget = new BudgetDto();

        budget.setMonth(current.getMonthValue());
        budget.setYear(current.getYear());

        model.addAttribute("budget", budget);

        return "add-budget";
    }

    // Save budget

    @PostMapping("/save")
    public String saveBudget(

            @Valid @ModelAttribute("budget")
            BudgetDto budget,

            BindingResult result,

            Model model,

            Principal principal) {

        User user = getCurrentUser(principal);

        if (budget.getId() != null) {

            budgetService.getBudgetById(
                    budget.getId(), user);
        }

        String formPage = budget.getId() == null
                ? "add-budget"
                : "edit-budget";

        if (result.hasErrors()) {

            model.addAttribute(
                    "error",
                    "Please enter valid budget details.");

            return formPage;
        }

        try {

            budgetService.saveBudget(budget, user);

        } catch (IllegalArgumentException ex) {

            model.addAttribute(
                    "error", ex.getMessage());

            return formPage;

        } catch (DataIntegrityViolationException ex) {

            model.addAttribute(
                    "error",
                    "Unable to save budget. A matching budget may already exist.");

            return formPage;
        }

        return "redirect:/budgets?month="
                + budget.getMonth()
                + "&year="
                + budget.getYear();
    }

    // Edit budget form

    @GetMapping("/edit/{id}")
    public String editBudget(

            @PathVariable Long id,

            Model model,

            Principal principal) {

        User user = getCurrentUser(principal);

        model.addAttribute(
                "budget",
                budgetService.getBudgetDto(id, user));

        return "edit-budget";
    }

    // Delete budget

    @PostMapping("/delete/{id}")
    public String deleteBudget(

            @PathVariable Long id,

            Principal principal) {

        User user = getCurrentUser(principal);

        BudgetDto budget =
                budgetService.getBudgetDto(id, user);

        budgetService.deleteBudget(id, user);

        return "redirect:/budgets?month="
                + budget.getMonth()
                + "&year="
                + budget.getYear();
    }
}
