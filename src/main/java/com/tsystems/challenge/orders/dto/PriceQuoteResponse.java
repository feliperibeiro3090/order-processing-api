package com.tsystems.challenge.orders.dto;

import java.math.BigDecimal;

public record PriceQuoteResponse(
        String quoteId,
        String productId,
        String country,
        BigDecimal amount,
        String currency,
        String validUntil
) {}