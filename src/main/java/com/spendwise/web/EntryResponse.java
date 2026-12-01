package com.spendwise.web;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EntryResponse(
        Long id,
        Long accountId,
        Long categoryId,
        String accountName,
        String categoryName,
        String merchant,
        String description,
        String createdBy,
        BigDecimal amount,
        LocalDate entryDate,
        String entryType) {
}