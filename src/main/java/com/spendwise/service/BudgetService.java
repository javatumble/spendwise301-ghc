package com.spendwise.service;

import com.spendwise.repository.BudgetRepository;
import com.spendwise.repository.CategoryRepository;
import com.spendwise.web.BudgetRequest;
import com.spendwise.web.BudgetStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;

    public BudgetService(BudgetRepository budgetRepository, CategoryRepository categoryRepository) {
        this.budgetRepository = budgetRepository;
        this.categoryRepository = categoryRepository;
    }

    public List<BudgetStatus> findStatuses(YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate endExclusive = month.plusMonths(1).atDay(1);
        return budgetRepository.findStatuses(start, endExclusive).stream().map(status -> {
            BigDecimal spent = status.spent().setScale(2, RoundingMode.HALF_UP);
            BigDecimal percent = spent.multiply(BigDecimal.valueOf(100))
                    .divide(status.monthlyLimit(), 2, RoundingMode.HALF_UP);
            boolean overBudget = spent.compareTo(status.monthlyLimit()) > 0;
                boolean alertReached = spent.multiply(BigDecimal.valueOf(100))
                    .compareTo(status.monthlyLimit().multiply(BigDecimal.valueOf(status.alertPercent()))) >= 0;
            return new BudgetStatus(status.categoryId(), status.categoryName(), status.color(),
                    status.monthlyLimit().setScale(2, RoundingMode.HALF_UP), status.alertPercent(),
                    spent, percent, alertReached, overBudget);
        }).toList();
    }

    public void create(BudgetRequest request) {
        validateExpenseCategory(request.categoryId());
        if (budgetRepository.existsForCategory(request.categoryId())) {
            throw new DomainConflictException("A budget already exists for this category. Update it instead.");
        }
        budgetRepository.insert(request);
    }

    public void update(Long categoryId, BudgetRequest request) {
        if (!categoryId.equals(request.categoryId())) {
            throw new DomainConflictException("Budget category cannot be changed while editing.");
        }
        if (!budgetRepository.existsForCategory(categoryId)) {
            throw new DomainConflictException("Budget not found.");
        }
        validateExpenseCategory(categoryId);
        budgetRepository.update(categoryId, request);
    }

    public void delete(Long categoryId) {
        if (!budgetRepository.existsForCategory(categoryId)) {
            throw new DomainConflictException("Budget not found.");
        }
        budgetRepository.delete(categoryId);
    }

    private void validateExpenseCategory(Long categoryId) {
        String kind = categoryRepository.findKind(categoryId)
                .orElseThrow(() -> new DomainConflictException("Choose an existing category."));
        if (!"EXPENSE".equals(kind)) {
            throw new DomainConflictException("Budgets can only be assigned to expense categories.");
        }
    }
}