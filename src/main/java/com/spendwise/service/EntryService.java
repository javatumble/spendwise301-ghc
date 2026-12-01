package com.spendwise.service;

import com.spendwise.repository.AccountRepository;
import com.spendwise.repository.CategoryRepository;
import com.spendwise.repository.EntryRepository;
import com.spendwise.web.EntryRequest;
import com.spendwise.security.SessionUser;
import org.springframework.stereotype.Service;

@Service
public class EntryService {

    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final EntryRepository entryRepository;

    public EntryService(AccountRepository accountRepository,
                        CategoryRepository categoryRepository,
                        EntryRepository entryRepository) {
        this.accountRepository = accountRepository;
        this.categoryRepository = categoryRepository;
        this.entryRepository = entryRepository;
    }

    public void create(EntryRequest request, SessionUser user) {
        validateReferences(request);
        entryRepository.insert(withCreator(request, user.username()));
    }

    public void update(Long id, EntryRequest request, SessionUser user) {
        if (!entryRepository.exists(id)) {
            throw new DomainConflictException("Entry not found.");
        }
        enforceOwnership(id, user);
        validateReferences(request);
        entryRepository.update(id, request);
    }

    public void delete(Long id, SessionUser user) {
        if (!entryRepository.exists(id)) {
            throw new DomainConflictException("Entry not found.");
        }
        enforceOwnership(id, user);
        entryRepository.delete(id);
    }

    private EntryRequest withCreator(EntryRequest request, String username) {
        return new EntryRequest(request.accountId(), request.categoryId(), request.entryType(), request.amount(),
                request.entryDate(), request.merchant(), request.description(), username);
    }

    private void enforceOwnership(Long id, SessionUser user) {
        if ("OWNER".equals(user.role())) return;
        String creator = entryRepository.findCreator(id);
        if (!"CONTRIBUTOR".equals(user.role()) || !user.username().equals(creator)) {
            throw new DomainConflictException("You can only edit your own entries.");
        }
    }

    private void validateReferences(EntryRequest request) {
        if (!accountRepository.isActive(request.accountId())) {
            throw new EntryValidationException("accountId", "Choose an active account.");
        }

        String categoryKind = categoryRepository.findKind(request.categoryId())
                .orElseThrow(() -> new EntryValidationException(
                        "categoryId", "Choose an existing category."));
        if (!categoryKind.equals(request.entryType())) {
            throw new EntryValidationException(
                    "categoryId", "Choose a category that matches the entry type.");
        }

    }
}