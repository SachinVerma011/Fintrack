
package com.expensetracker.service;

import com.expensetracker.dto.ExpenseFilterDto;
import com.expensetracker.entity.Expense;
import com.expensetracker.entity.User;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.specification.ExpenseSpecification;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.data.jpa.domain.Specification;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class TransactionService {

    private final ExpenseRepository expenseRepository;

    private final EntityManager entityManager;

    private static final Set<String> ALLOWED_SORT_FIELDS =
            Set.of("date", "amount", "title", "category");

    public TransactionService(

            ExpenseRepository expenseRepository,

            EntityManager entityManager

    ) {

        this.expenseRepository = expenseRepository;

        this.entityManager = entityManager;
    }

    // Search, Filter, Sort and Paginate Expenses

    public Page<Expense> searchExpenses(

            User user,

            ExpenseFilterDto filter

    ) {

        String sortField = filter.getSortBy();

        if (sortField == null
                || !ALLOWED_SORT_FIELDS.contains(sortField)) {

            sortField = "date";
        }

        Sort.Direction direction =
                "asc".equalsIgnoreCase(filter.getSortDir())

                        ? Sort.Direction.ASC

                        : Sort.Direction.DESC;

        int page = Math.max(0, filter.getPage());

        int size = Math.max(
                1,
                Math.min(filter.getSize(), 100)
        );

        Sort sort = Sort.by(direction, sortField)

                .and(Sort.by(Sort.Direction.DESC, "id"));

        Pageable pageable = PageRequest.of(

                page,

                size,

                sort
        );

        Specification<Expense> specification =
                ExpenseSpecification.filterExpenses(

                        user.getId(),

                        filter
                );

        Page<Expense> result =
                expenseRepository.findAll(

                        specification,

                        pageable
                );

        // Handle page numbers outside the available range

        if (page > 0 && page >= result.getTotalPages()) {

            int lastPage = Math.max(
                    0,
                    result.getTotalPages() - 1
            );

            result = expenseRepository.findAll(

                    specification,

                    PageRequest.of(lastPage, size, sort)
            );
        }

        return result;
    }

    // Total Amount of All Matching Expenses

    public BigDecimal calculateFilteredTotal(

            User user,

            ExpenseFilterDto filter

    ) {

        CriteriaBuilder criteriaBuilder =
                entityManager.getCriteriaBuilder();

        CriteriaQuery<BigDecimal> query =
                criteriaBuilder.createQuery(BigDecimal.class);

        Root<Expense> root =
                query.from(Expense.class);

        Specification<Expense> specification =
                ExpenseSpecification.filterExpenses(

                        user.getId(),

                        filter
                );

        Predicate predicate =
                specification.toPredicate(

                        root,

                        query,

                        criteriaBuilder
                );

        query.select(

                criteriaBuilder.coalesce(

                        criteriaBuilder.sum(
                                root.<BigDecimal>get("amount")
                        ),

                        BigDecimal.ZERO
                )
        );

        if (predicate != null) {

            query.where(predicate);
        }

        return entityManager.createQuery(query)
                .getSingleResult();
    }
}
