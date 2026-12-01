package com.spendwise.web;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Digits;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.PastOrPresent;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record EntryRequest(
        @NotNull(message = "Choose an account.")
        Long accountId,

        @NotNull(message = "Choose a category.")
        Long categoryId,

        @NotBlank(message = "Choose an entry type.")
        @Pattern(regexp = "EXPENSE|INCOME", message = "Choose Expense or Income.")
        String entryType,

        @NotNull(message = "Enter an amount.")
        @DecimalMin(value = "0.01", message = "Amount must be at least 0.01.")
        @Digits(integer = 10, fraction = 2, message = "Enter an amount with no more than two decimal places.")
        BigDecimal amount,

        @NotNull(message = "Choose a date.")
        @PastOrPresent(message = "Entry date cannot be in the future.")
        LocalDate entryDate,

        @Size(max = 80, message = "Merchant must be 80 characters or fewer.")
        String merchant,

        @Size(max = 200, message = "Description must be 200 characters or fewer.")
        String description,

        String createdBy) {
}