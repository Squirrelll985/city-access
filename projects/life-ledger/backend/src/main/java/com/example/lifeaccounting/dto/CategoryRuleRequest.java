package com.example.lifeaccounting.dto;

public record CategoryRuleRequest(Long categoryId, String keyword, String merchant, java.math.BigDecimal minAmount, java.math.BigDecimal maxAmount) {
}
