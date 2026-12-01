package com.spendwise.web;

import java.util.List;

public record EntryPage(
        List<EntryResponse> entries,
        int page,
        int size,
        long totalElements,
        int totalPages) {
}