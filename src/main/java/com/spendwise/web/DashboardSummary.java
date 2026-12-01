package com.spendwise.web;

import java.math.BigDecimal;
import java.util.List;

public record DashboardSummary(
        String month,
        BigDecimal income,
        BigDecimal expenses,
        BigDecimal net,
        List<CategorySpending> categorySpending,
        List<AccountBalance> accountBalances) {
}