package com.example.lifeaccounting.service;

import com.example.lifeaccounting.entity.Alert;
import com.example.lifeaccounting.entity.Budget;
import com.example.lifeaccounting.mapper.AlertMapper;
import com.example.lifeaccounting.mapper.BudgetMapper;
import com.example.lifeaccounting.mapper.StatisticsMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class StatisticsService {
    private final StatisticsMapper statisticsMapper;
    private final AlertMapper alertMapper;
    private final BudgetMapper budgetMapper;

    public StatisticsService(StatisticsMapper statisticsMapper, AlertMapper alertMapper, BudgetMapper budgetMapper) {
        this.statisticsMapper = statisticsMapper;
        this.alertMapper = alertMapper;
        this.budgetMapper = budgetMapper;
    }

    public Map<String, Object> summary(Long userId) {
        String month = YearMonth.now().toString();
        var income = statisticsMapper.sumByType(userId, "INCOME", month);
        var expense = statisticsMapper.sumByType(userId, "EXPENSE", month);
        return Map.of("month", month, "income", income, "expense", expense, "balance", income.subtract(expense));
    }

    public Object trend(Long userId) {
        return statisticsMapper.trend(userId);
    }

    public Object category(Long userId) {
        return statisticsMapper.category(userId);
    }

    public Object alerts(Long userId) {
        List<Alert> alerts = new ArrayList<>();
        for (Budget budget : budgetMapper.findByUserId(userId, YearMonth.now().toString())) {
            if (budget.getAmount() == null || budget.getAmount().compareTo(BigDecimal.ZERO) <= 0 || budget.getUsedAmount() == null) {
                continue;
            }
            BigDecimal percent = budget.getUsedAmount()
                    .multiply(BigDecimal.valueOf(100))
                    .divide(budget.getAmount(), 2, RoundingMode.HALF_UP);
            if (percent.compareTo(BigDecimal.valueOf(100)) >= 0) {
                alerts.add(toAlert(userId, budget, "DANGER", "预算已超支", percent));
            } else if (budget.getAlertThreshold() != null && percent.compareTo(budget.getAlertThreshold()) >= 0) {
                alerts.add(toAlert(userId, budget, "WARNING", "预算接近上限", percent));
            }
        }
        alerts.addAll(alertMapper.findByUserId(userId));
        return alerts;
    }

    private Alert toAlert(Long userId, Budget budget, String level, String title, BigDecimal percent) {
        String categoryName = budget.getCategoryName() == null ? "总预算" : budget.getCategoryName();
        Alert alert = new Alert();
        alert.setUserId(userId);
        alert.setBudgetId(budget.getId());
        alert.setTitle(categoryName + title);
        alert.setContent(categoryName + "已使用 ¥" + budget.getUsedAmount() + " / ¥" + budget.getAmount() + "，使用率 " + percent + "%");
        alert.setLevel(level);
        alert.setReadStatus(false);
        return alert;
    }
}
