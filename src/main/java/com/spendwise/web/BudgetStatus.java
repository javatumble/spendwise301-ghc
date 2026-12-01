package com.spendwise.web;

import java.math.BigDecimal;

public record BudgetStatus(
        Long categoryId,
        String categoryName,
        String color,
        BigDecimal monthlyLimit,
        Integer alertPercent,
        BigDecimal spent,
        BigDecimal spentPercent,
        boolean alertReached,
        boolean overBudget) {
}