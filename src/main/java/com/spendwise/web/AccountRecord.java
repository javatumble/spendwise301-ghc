package com.spendwise.web;

import java.math.BigDecimal;

public record AccountRecord(Long id, String name, String accountType, BigDecimal openingBalance, boolean active) {
}