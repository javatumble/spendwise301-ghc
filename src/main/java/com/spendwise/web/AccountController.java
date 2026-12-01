package com.spendwise.web;

import com.spendwise.repository.AccountRepository;
import com.spendwise.service.DomainConflictException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountRepository accountRepository;

    public AccountController(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @GetMapping
    public List<AccountOption> activeAccounts() {
        return accountRepository.findActiveOptions();
    }

    @GetMapping("/manage")
    public List<AccountRecord> allAccounts() {
        return accountRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<Void> create(@Valid @RequestBody AccountRequest request) {
        accountRepository.insert(request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> update(@PathVariable Long id, @Valid @RequestBody AccountRequest request) {
        requireAccount(id);
        accountRepository.update(id, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        requireAccount(id);
        if (accountRepository.hasEntries(id)) {
            throw new DomainConflictException("This account has entries. Deactivate it instead of deleting it.");
        }
        accountRepository.delete(id);
        return ResponseEntity.noContent().build();
    }

    private void requireAccount(Long id) {
        if (!accountRepository.exists(id)) {
            throw new DomainConflictException("Account not found.");
        }
    }
}