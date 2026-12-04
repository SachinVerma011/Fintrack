
package com.expensetracker.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class BudgetDto {

    private Long id;

    @NotBlank(message = "Category is required")
    @Pattern(
        regexp = "Overall|Food|Travel|Shopping|Education|Health|Bills|Entertainment|Other",
        message = "Invalid budget category"
    )
    private String category;

    @NotNull(message = "Budget amount is required")
    @DecimalMin(
        value = "0.01",
        message = "Budget amount must be positive"
    )
    @Digits(integer = 12, fraction = 2)
    private BigDecimal amount;

    @NotNull(message = "Month is required")
    @Min(value = 1, message = "Invalid month")
    @Max(value = 12, message = "Invalid month")
    private Integer month;

    @NotNull(message = "Year is required")
    @Min(value = 2000, message = "Invalid year")
    @Max(value = 2100, message = "Invalid year")
    private Integer year;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Integer getMonth() {
        return month;
    }

    public void setMonth(Integer month) {
        this.month = month;
    }

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
    }
}
