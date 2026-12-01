package com.spendwise.web;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Digits;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import java.math.BigDecimal;

public record BudgetRequest(
        @NotNull(message = "Choose a category.")
        Long categoryId,

        @NotNull(message = "Enter a monthly limit.")
        @DecimalMin(value = "1.00", message = "Monthly limit must be at least 1.00.")
        @Digits(integer = 10, fraction = 2, message = "Monthly limit may have at most two decimal places.")
        BigDecimal monthlyLimit,

        @NotNull(message = "Enter an alert percentage.")
        @Min(value = 1, message = "Alert percentage must be from 1 to 100.")
        @Max(value = 100, message = "Alert percentage must be from 1 to 100.")
        Integer alertPercent) {
}