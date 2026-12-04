
package com.expensetracker.dto;

import org.springframework.format.annotation.DateTimeFormat;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class ExpenseFilterDto {

    @Size(max = 150)
    private String keyword;

    @Size(max = 100)
    private String category;

    @Size(max = 100)
    private String paymentMethod;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    @DecimalMin("0.00")
    @Digits(integer = 12, fraction = 2)
    private BigDecimal minAmount;

    @DecimalMin("0.00")
    @Digits(integer = 12, fraction = 2)
    private BigDecimal maxAmount;

    @Min(0)
    @Max(100000)
    private int page = 0;

    @Min(1)
    @Max(100)
    private int size = 10;

    @Pattern(regexp = "date|amount|title|category")
    private String sortBy = "date";

    @Pattern(regexp = "asc|desc")
    private String sortDir = "desc";

    public ExpenseFilterDto() {
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public BigDecimal getMinAmount() {
        return minAmount;
    }

    public void setMinAmount(BigDecimal minAmount) {
        this.minAmount = minAmount;
    }

    public BigDecimal getMaxAmount() {
        return maxAmount;
    }

    public void setMaxAmount(BigDecimal maxAmount) {
        this.maxAmount = maxAmount;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public String getSortBy() {
        return sortBy;
    }

    public void setSortBy(String sortBy) {
        this.sortBy = sortBy;
    }

    public String getSortDir() {
        return sortDir;
    }

    public void setSortDir(String sortDir) {
        this.sortDir = sortDir;
    }

    @AssertTrue(message = "Start date must not be after end date")
    public boolean isDateRangeValid() {

        return startDate == null
                || endDate == null
                || !startDate.isAfter(endDate);
    }

    @AssertTrue(message = "Minimum amount must not exceed maximum amount")
    public boolean isAmountRangeValid() {

        return minAmount == null
                || maxAmount == null
                || minAmount.compareTo(maxAmount) <= 0;
    }
}
