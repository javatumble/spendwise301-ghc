package com.spendwise.web;

import java.math.BigDecimal;

public record MonthlyTotals(BigDecimal income, BigDecimal expenses) {
}