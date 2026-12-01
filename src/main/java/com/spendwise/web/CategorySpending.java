package com.spendwise.web;

import java.math.BigDecimal;

public record CategorySpending(Long categoryId, String categoryName, String color, BigDecimal spent) {
}