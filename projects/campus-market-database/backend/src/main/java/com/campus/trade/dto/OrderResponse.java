package com.campus.trade.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OrderResponse(
        String orderId,
        String itemId,
        String itemName,
        BigDecimal price,
        String sellerId,
        String sellerName,
        String buyerId,
        String buyerName,
        LocalDate orderDate) {}
