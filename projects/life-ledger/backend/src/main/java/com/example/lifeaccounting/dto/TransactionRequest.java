package com.example.lifeaccounting.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TransactionRequest(
        Long categoryId,
        String type,
        BigDecimal amount,
        LocalDate transactionDate,
        String merchant,
        String note,
        String source,
        Boolean manualCategory
) {
}
