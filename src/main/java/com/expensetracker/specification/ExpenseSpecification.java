
package com.expensetracker.specification;

import com.expensetracker.dto.ExpenseFilterDto;
import com.expensetracker.entity.Expense;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ExpenseSpecification {

    private ExpenseSpecification() {
    }

    public static Specification<Expense> filterExpenses(

            Long userId,

            ExpenseFilterDto filter

    ) {

        return (root, query, criteriaBuilder) -> {

            List<Predicate> predicates =
                    new ArrayList<>();

            // 1. Mandatory User Isolation

            predicates.add(

                    criteriaBuilder.equal(

                            root.get("user").get("id"),

                            userId
                    )
            );

            // 2. Keyword Search

            if (hasText(filter.getKeyword())) {

                String keyword = filter.getKeyword()
                        .trim()
                        .toLowerCase(Locale.ROOT);

                keyword = escapeLike(keyword);

                String pattern = "%" + keyword + "%";

                Predicate titleSearch =
                        criteriaBuilder.like(

                                criteriaBuilder.lower(
                                        root.<String>get("title")
                                ),

                                pattern,

                                '\\'
                        );

                Predicate categorySearch =
                        criteriaBuilder.like(

                                criteriaBuilder.lower(
                                        root.<String>get("category")
                                ),

                                pattern,

                                '\\'
                        );

                Predicate paymentSearch =
                        criteriaBuilder.like(

                                criteriaBuilder.lower(
                                        root.<String>get("paymentMethod")
                                ),

                                pattern,

                                '\\'
                        );

                predicates.add(

                        criteriaBuilder.or(

                                titleSearch,

                                categorySearch,

                                paymentSearch
                        )
                );
            }

            // 3. Category Filter

            if (hasText(filter.getCategory())) {

                predicates.add(

                        criteriaBuilder.equal(

                                root.get("category"),

                                filter.getCategory().trim()
                        )
                );
            }

            // 4. Payment Method Filter

            if (hasText(filter.getPaymentMethod())) {

                predicates.add(

                        criteriaBuilder.equal(

                                root.get("paymentMethod"),

                                filter.getPaymentMethod().trim()
                        )
                );
            }

            // 5. Start Date Filter

            if (filter.getStartDate() != null) {

                predicates.add(

                        criteriaBuilder.greaterThanOrEqualTo(

                                root.<LocalDate>get("date"),

                                filter.getStartDate()
                        )
                );
            }

            // 6. End Date Filter

            if (filter.getEndDate() != null) {

                predicates.add(

                        criteriaBuilder.lessThanOrEqualTo(

                                root.<LocalDate>get("date"),

                                filter.getEndDate()
                        )
                );
            }

            // 7. Minimum Amount Filter

            if (filter.getMinAmount() != null) {

                predicates.add(

                        criteriaBuilder.greaterThanOrEqualTo(

                                root.<BigDecimal>get("amount"),

                                filter.getMinAmount()
                        )
                );
            }

            // 8. Maximum Amount Filter

            if (filter.getMaxAmount() != null) {

                predicates.add(

                        criteriaBuilder.lessThanOrEqualTo(

                                root.<BigDecimal>get("amount"),

                                filter.getMaxAmount()
                        )
                );
            }

            // Combine All Filters

            return criteriaBuilder.and(

                    predicates.toArray(new Predicate[0])
            );
        };
    }

    private static boolean hasText(String value) {

        return value != null && !value.isBlank();
    }

    private static String escapeLike(String value) {

        return value.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
