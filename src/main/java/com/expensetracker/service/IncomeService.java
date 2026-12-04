
package com.expensetracker.service;

import com.expensetracker.entity.Income;
import com.expensetracker.entity.User;
import com.expensetracker.repository.IncomeRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class IncomeService {

    private final IncomeRepository incomeRepository;
    private final ExpenseService expenseService;

    public IncomeService(
            IncomeRepository incomeRepository,
            ExpenseService expenseService) {

        this.incomeRepository = incomeRepository;
        this.expenseService = expenseService;
    }

    // Get all incomes of logged-in user
    public List<Income> getAllIncomes(User user) {

        return incomeRepository
                .findByUserIdOrderByDateDescIdDesc(
                        user.getId());
    }

    // Get income with ownership verification
    public Income getIncomeById(Long id, User user) {

        return incomeRepository
                .findByIdAndUserId(id, user.getId())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Income not found"));
    }

    // Add or update income
    @Transactional
    public Income saveIncome(Income income, User user) {

        Income target;

        if (income.getId() != null) {

            target = getIncomeById(
                    income.getId(), user);

        } else {

            target = new Income();
        }

        target.setSource(income.getSource().trim());
        target.setAmount(income.getAmount());
        target.setCategory(income.getCategory());
        target.setDate(income.getDate());
        target.setDescription(income.getDescription());

        // Assign authenticated user
        target.setUser(user);

        return incomeRepository.save(target);
    }

    // Delete income securely
    @Transactional
    public void deleteIncome(Long id, User user) {

        Income income = getIncomeById(id, user);

        incomeRepository.delete(income);
    }

    // Calculate total income
    public BigDecimal getTotalIncome(User user) {

        BigDecimal total =
                incomeRepository.calculateTotalIncome(
                        user.getId());

        return total != null
                ? total
                : BigDecimal.ZERO;
    }

    // Count income transactions
    public long getIncomeCount(User user) {

        return incomeRepository
                .countByUserId(user.getId());
    }

    // Calculate net savings
    public BigDecimal getNetSavings(User user) {

        BigDecimal totalIncome =
                getTotalIncome(user);

        BigDecimal totalExpenses =
                expenseService.getTotalExpenses(user);

        return totalIncome.subtract(totalExpenses);
    }

    // Calculate savings rate
    public BigDecimal getSavingsRate(User user) {

        BigDecimal totalIncome =
                getTotalIncome(user);

        if (totalIncome.compareTo(BigDecimal.ZERO) == 0) {

            return BigDecimal.ZERO;
        }

        BigDecimal totalExpenses =
                expenseService.getTotalExpenses(user);

        BigDecimal savings =
                totalIncome.subtract(totalExpenses);

        return savings
                .multiply(BigDecimal.valueOf(100))
                .divide(totalIncome, 2, RoundingMode.HALF_UP);
    }
}
