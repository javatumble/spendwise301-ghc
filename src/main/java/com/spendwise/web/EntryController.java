package com.spendwise.web;

import com.spendwise.repository.EntryRepository;
import com.spendwise.service.EntryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import javax.validation.Valid;
import javax.servlet.http.HttpSession;
import com.spendwise.security.AuthenticationFilter;
import com.spendwise.security.SessionUser;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.SessionAttribute;
import java.time.LocalDate;
import java.util.Locale;
import java.util.List;

@RestController
@RequestMapping("/api/entries")
public class EntryController {

    private final EntryRepository entryRepository;
    private final EntryService entryService;

    public EntryController(EntryRepository entryRepository, EntryService entryService) {
        this.entryRepository = entryRepository;
        this.entryService = entryService;
    }

    @GetMapping
    public EntryPage searchEntries(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long accountId,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String entryType,
            @RequestParam(required = false) String merchant,
            @RequestParam(defaultValue = "date") String sort,
            @RequestParam(defaultValue = "desc") String direction,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        validateSearch(from, to, entryType);
        String normalizedType = normalizeType(entryType);
        String normalizedSort = normalizeSort(sort);
        String normalizedDirection = normalizeDirection(direction);
        int normalizedPage = Math.max(page, 0);
        int normalizedSize = Math.min(Math.max(size, 1), 50);
        return entryRepository.search(from, to, accountId, categoryId, normalizedType, merchant,
                normalizedSort, normalizedDirection, normalizedPage, normalizedSize);
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<String> exportEntries(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long accountId,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String entryType,
            @RequestParam(required = false) String merchant,
            @RequestParam(defaultValue = "date") String sort,
            @RequestParam(defaultValue = "desc") String direction) {
        validateSearch(from, to, entryType);
        List<EntryResponse> entries = entryRepository.findForExport(from, to, accountId, categoryId,
                normalizeType(entryType), merchant, normalizeSort(sort), normalizeDirection(direction));
        StringBuilder csv = new StringBuilder("Date,Type,Account,Category,Merchant,Amount,Description\r\n");
        for (EntryResponse entry : entries) {
            csv.append(csv(entry.entryDate().toString())).append(',')
                    .append(csv(entry.entryType())).append(',')
                    .append(csv(entry.accountName())).append(',')
                    .append(csv(entry.categoryName())).append(',')
                    .append(csv(entry.merchant())).append(',')
                    .append(entry.amount().toPlainString()).append(',')
                    .append(csv(entry.description())).append("\r\n");
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=spendwise-entries.csv")
                .contentType(new MediaType("text", "csv"))
                .body(csv.toString());
    }

    private String csv(String value) {
        String safe = value == null ? "" : value;
        if (safe.stripLeading().matches("^[=+@\\-].*")) {
            safe = "'" + safe;
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private void validateSearch(LocalDate from, LocalDate to, String entryType) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Start date must not be after end date.");
        }
        String normalizedType = normalizeType(entryType);
        if (normalizedType != null && !List.of("EXPENSE", "INCOME").contains(normalizedType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Entry type must be EXPENSE or INCOME.");
        }
    }

    private String normalizeType(String entryType) {
        return entryType == null || entryType.isBlank() ? null : entryType.toUpperCase(Locale.ROOT);
    }

    private String normalizeSort(String sort) {
        return "amount".equalsIgnoreCase(sort) ? "amount" : "date";
    }

    private String normalizeDirection(String direction) {
        return "asc".equalsIgnoreCase(direction) ? "asc" : "desc";
    }

    @PostMapping
    public ResponseEntity<Void> createEntry(@Valid @RequestBody EntryRequest request,
                                            @SessionAttribute(AuthenticationFilter.SESSION_USER) SessionUser user) {
        entryService.create(request, user);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> updateEntry(@PathVariable Long id, @Valid @RequestBody EntryRequest request,
                                            @SessionAttribute(AuthenticationFilter.SESSION_USER) SessionUser user) {
        entryService.update(id, request, user);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEntry(@PathVariable Long id,
                                            @SessionAttribute(AuthenticationFilter.SESSION_USER) SessionUser user) {
        entryService.delete(id, user);
        return ResponseEntity.noContent().build();
    }
}