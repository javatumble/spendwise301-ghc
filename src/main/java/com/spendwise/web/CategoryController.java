package com.spendwise.web;

import com.spendwise.repository.CategoryRepository;
import com.spendwise.service.DomainConflictException;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryRepository categoryRepository;

    public CategoryController(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @GetMapping
    public List<CategoryOption> categories() {
        return categoryRepository.findOptions();
    }

    @GetMapping("/manage")
    public List<CategoryRecord> allCategories() {
        return categoryRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<Void> create(@Valid @RequestBody CategoryRequest request) {
        categoryRepository.insert(request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> update(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        requireCategory(id);
        String currentKind = categoryRepository.findKind(id).orElseThrow();
        if (categoryRepository.hasEntries(id) && !currentKind.equals(request.kind())) {
            throw new DomainConflictException("Category kind cannot change while the category has entries.");
        }
        categoryRepository.update(id, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        requireCategory(id);
        if (categoryRepository.hasEntries(id)) {
            throw new DomainConflictException("This category has entries and cannot be deleted.");
        }
        categoryRepository.delete(id);
        return ResponseEntity.noContent().build();
    }

    private void requireCategory(Long id) {
        if (!categoryRepository.exists(id)) {
            throw new DomainConflictException("Category not found.");
        }
    }
}