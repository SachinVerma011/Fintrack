
package com.expensetracker.controller;

import com.expensetracker.dto.BudgetSummaryDto;
import com.expensetracker.entity.Expense;
import com.expensetracker.entity.User;

import com.expensetracker.service.ExpenseService;
import com.expensetracker.service.IncomeService;
import com.expensetracker.service.UserService;
import com.expensetracker.service.BudgetService;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Controller
public class ExpenseController {

    private final ExpenseService expenseService;
    private final UserService userService;
    private final IncomeService incomeService;
    private final BudgetService budgetService;

    public ExpenseController(
            ExpenseService expenseService,
            UserService userService,
            IncomeService incomeService,
            BudgetService budgetService) {

        this.expenseService = expenseService;
        this.userService = userService;
        this.incomeService = incomeService;
        this.budgetService = budgetService;
    }

    @InitBinder("expense")
    public void initBinder(WebDataBinder binder) {

        binder.setAllowedFields(
                "id",
                "title",
                "amount",
                "category",
                "date",
                "paymentMethod"
        );
    }

    private User getCurrentUser(Principal principal) {

        return userService.findByEmail(
                principal.getName());
    }

    // Main Financial Dashboard

    @GetMapping("/")
    public String dashboard(
            Model model, Principal principal) {

        User user = getCurrentUser(principal);

        model.addAttribute(
                "userName", user.getName());

        // Expense information

        model.addAttribute(
                "expenses",
                expenseService.getAllExpenses(user));

        model.addAttribute(
                "totalExpenses",
                expenseService.getTotalExpenses(user));

        model.addAttribute(
                "expenseCount",
                expenseService.getExpenseCount(user));

        model.addAttribute(
                "categoryExpenses",
                expenseService.getCategoryWiseExpenses(user));

        // Income information

        model.addAttribute(
                "totalIncome",
                incomeService.getTotalIncome(user));

        model.addAttribute(
                "netSavings",
                incomeService.getNetSavings(user));

        model.addAttribute(
                "savingsRate",
                incomeService.getSavingsRate(user));

        model.addAttribute(
                "incomeCount",
                incomeService.getIncomeCount(user));

        // Current month budget information

        YearMonth currentMonth = YearMonth.now();

        List<BudgetSummaryDto> budgetSummaries =
                budgetService.getBudgetSummaries(
                        user,
                        currentMonth.getMonthValue(),
                        currentMonth.getYear()
                );

        BudgetSummaryDto overallBudget =
                budgetSummaries.stream()
                        .filter(b ->
                            "Overall".equals(b.category()))
                        .findFirst()
                        .orElse(null);

        List<BudgetSummaryDto> budgetAlerts =
                budgetSummaries.stream()
                        .filter(b ->
                            !"SAFE".equals(b.status()))
                        .toList();

        model.addAttribute(
                "overallBudget", overallBudget);

        model.addAttribute(
                "budgetAlerts", budgetAlerts);

        model.addAttribute(
                "budgetAlertCount", budgetAlerts.size());

        model.addAttribute(
                "currentMonthLabel",
                currentMonth.format(
                    DateTimeFormatter.ofPattern(
                        "MMMM yyyy", Locale.ENGLISH)
                ));

        model.addAttribute(
                "monthlySpending",
                budgetService.getMonthlySpending(
                        user,
                        currentMonth.getMonthValue(),
                        currentMonth.getYear()
                ));

        return "index";
    }

    // Add expense

    @GetMapping("/expenses/add")
    public String addExpenseForm(Model model) {

        Expense expense = new Expense();

        expense.setDate(LocalDate.now());

        model.addAttribute("expense", expense);

        return "add-expense";
    }

    // Save expense

    @PostMapping("/expenses/save")
    public String saveExpense(

            @Valid @ModelAttribute("expense")
            Expense expense,

            BindingResult result,
            Principal principal,
            Model model) {

        User user = getCurrentUser(principal);

        if (expense.getId() != null) {

            expenseService.getExpenseById(
                    expense.getId(), user);
        }

        if (result.hasErrors()) {

            model.addAttribute(
                    "error",
                    "Please enter valid expense details.");

            return expense.getId() == null
                    ? "add-expense"
                    : "edit-expense";
        }

        expenseService.saveExpense(expense, user);

        return "redirect:/";
    }

    // Edit expense

    @GetMapping("/expenses/edit/{id}")
    public String editExpense(

            @PathVariable Long id,
            Model model,
            Principal principal) {

        User user = getCurrentUser(principal);

        model.addAttribute(
                "expense",
                expenseService.getExpenseById(id, user));

        return "edit-expense";
    }

    // Delete expense

    @PostMapping("/expenses/delete/{id}")
    public String deleteExpense(

            @PathVariable Long id,
            Principal principal) {

        User user = getCurrentUser(principal);

        expenseService.deleteExpense(id, user);

        return "redirect:/";
    }
}
