package com.example.lifeaccounting.dto;

import java.math.BigDecimal;

public record BudgetRequest(Long categoryId, String budgetMonth, BigDecimal amount, BigDecimal alertThreshold) {
}
