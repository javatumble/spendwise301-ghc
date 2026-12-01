package com.spendwise.web;

import java.math.BigDecimal;

public record AccountBalance(Long accountId, String accountName, BigDecimal balance) {
}