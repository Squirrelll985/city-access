package com.campus.trade.dto;

import jakarta.validation.constraints.NotBlank;

public record PurchaseRequest(String buyerId, @NotBlank String itemId) {}
