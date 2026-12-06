package com.campus.trade.dto;

import java.time.LocalDate;

public record U001PurchaseCheckResponse(
        String itemId, String itemName, boolean purchased, String buyerId, String buyerName, LocalDate orderDate) {}
