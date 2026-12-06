package com.example.lifeaccounting.service;

import com.example.lifeaccounting.dto.BudgetRequest;
import com.example.lifeaccounting.entity.Budget;
import com.example.lifeaccounting.mapper.BudgetMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

@Service
public class BudgetService {
    private final BudgetMapper budgetMapper;

    public BudgetService(BudgetMapper budgetMapper) {
        this.budgetMapper = budgetMapper;
    }

    public List<Budget> list(Long userId, String month) {
        return budgetMapper.findByUserId(userId, month);
    }

    public Budget create(Long userId, BudgetRequest request) {
        String budgetMonth = request.budgetMonth() == null || request.budgetMonth().isBlank() ? YearMonth.now().toString() : request.budgetMonth();
        BigDecimal alertThreshold = request.alertThreshold() == null ? BigDecimal.valueOf(80) : request.alertThreshold();
        Budget budget = new Budget();
        budget.setUserId(userId);
        budget.setCategoryId(request.categoryId());
        budget.setBudgetMonth(budgetMonth);
        budget.setAmount(request.amount());
        budget.setAlertThreshold(alertThreshold);

        Budget existing = budgetMapper.findExisting(userId, budgetMonth, request.categoryId());
        if (existing != null) {
            existing.setAmount(request.amount());
            existing.setAlertThreshold(alertThreshold);
            budgetMapper.incrementAmount(existing);
            existing.setAmount(existing.getAmount().add(request.amount()));
            return existing;
        }

        budgetMapper.insert(budget);
        return budget;
    }
}
