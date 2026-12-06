package com.campus.trade.dto;

import java.time.LocalDate;

public record OrderDetailJoinResponse(String itemName, String buyerName, LocalDate orderDate) {}
