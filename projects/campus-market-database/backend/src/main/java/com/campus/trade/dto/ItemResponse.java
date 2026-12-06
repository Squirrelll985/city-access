package com.campus.trade.dto;

import java.math.BigDecimal;

public record ItemResponse(
        String itemId,
        String itemName,
        String category,
        BigDecimal price,
        int status,
        String sellerId,
        String sellerName,
        String imageUrl) {}
