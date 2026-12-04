
package com.expensetracker.service;

import com.expensetracker.entity.Expense;
import com.expensetracker.entity.User;
import com.expensetracker.repository.ExpenseRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;

    public ExpenseService(
            ExpenseRepository expenseRepository) {

        this.expenseRepository = expenseRepository;
    }

    // Get user-specific expenses
    public List<Expense> getAllExpenses(User user) {

        return expenseRepository
                .findByUserIdOrderByDateDescIdDesc(
                        user.getId());
    }

    // Save or update expense securely
    @Transactional
    public Expense saveExpense(Expense expense, User user) {

        Expense target;

        if (expense.getId() != null) {

            // Verify ownership before updating
            target = getExpenseById(
                    expense.getId(), user);

        } else {

            target = new Expense();
        }

        target.setTitle(expense.getTitle().trim());
        target.setAmount(expense.getAmount());
        target.setCategory(expense.getCategory());
        target.setDate(expense.getDate());
        target.setPaymentMethod(
                expense.getPaymentMethod());

        // Assign authenticated user
        target.setUser(user);

        return expenseRepository.save(target);
    }

    // Get expense with ownership verification
    public Expense getExpenseById(Long id, User user) {

        return expenseRepository
                .findByIdAndUserId(id, user.getId())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Expense not found"));
    }

    // Delete user-specific expense
    @Transactional
    public void deleteExpense(Long id, User user) {

        Expense expense = getExpenseById(id, user);

        expenseRepository.delete(expense);
    }

    // Calculate total expenses
    public BigDecimal getTotalExpenses(User user) {

        return getAllExpenses(user)
                .stream()
                .map(Expense::getAmount)
                .reduce(
                        BigDecimal.ZERO,
                        BigDecimal::add);
    }

    // Count transactions
    public long getExpenseCount(User user) {

        return expenseRepository
                .countByUserId(user.getId());
    }

    // Category-wise expenses
    public Map<String, BigDecimal>
            getCategoryWiseExpenses(User user) {

        return getAllExpenses(user)
                .stream()
                .collect(Collectors.groupingBy(
                        Expense::getCategory,
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                Expense::getAmount,
                                BigDecimal::add
                        )
                ));
    }
}
