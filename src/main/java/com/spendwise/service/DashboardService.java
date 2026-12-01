package com.spendwise.service;

import com.spendwise.repository.DashboardRepository;
import com.spendwise.web.AccountBalance;
import com.spendwise.web.CategorySpending;
import com.spendwise.web.DashboardSummary;
import com.spendwise.web.MonthlyTotals;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
public class DashboardService {

    private final DashboardRepository dashboardRepository;

    public DashboardService(DashboardRepository dashboardRepository) {
        this.dashboardRepository = dashboardRepository;
    }

    public DashboardSummary getSummary(YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate endExclusive = month.plusMonths(1).atDay(1);
        MonthlyTotals totals = dashboardRepository.findMonthlyTotals(start, endExclusive);
        BigDecimal income = money(totals.income());
        BigDecimal expenses = money(totals.expenses());
        BigDecimal net = income.subtract(expenses).setScale(2, RoundingMode.HALF_UP);
        List<CategorySpending> categorySpending = dashboardRepository
                .findCategorySpending(start, endExclusive)
                .stream()
                .map(item -> new CategorySpending(item.categoryId(), item.categoryName(), item.color(), money(item.spent())))
                .toList();
        List<AccountBalance> accountBalances = dashboardRepository.findAccountBalances()
                .stream()
                .map(item -> new AccountBalance(item.accountId(), item.accountName(), money(item.balance())))
                .toList();
        return new DashboardSummary(month.toString(), income, expenses, net, categorySpending, accountBalances);
    }

    private BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}