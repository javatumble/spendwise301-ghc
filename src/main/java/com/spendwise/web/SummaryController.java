package com.spendwise.web;

import com.spendwise.service.DashboardService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/api/summary")
public class SummaryController {

    private final DashboardService dashboardService;

    public SummaryController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public DashboardSummary summary(@RequestParam(required = false) String month) {
        try {
            YearMonth selectedMonth = month == null || month.isBlank()
                    ? YearMonth.now()
                    : YearMonth.parse(month);
            return dashboardService.getSummary(selectedMonth);
        } catch (DateTimeParseException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Month must use YYYY-MM format.");
        }
    }
}