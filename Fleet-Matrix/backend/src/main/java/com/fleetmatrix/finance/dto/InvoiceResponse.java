package com.fleetmatrix.finance.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record InvoiceResponse(
        UUID id,
        String invoiceNumber,
        String customer,
        UUID shipmentId,
        BigDecimal amount,
        String currency,
        String status,
        Instant issuedAt,
        Instant dueAt,
        Instant paidAt) {
}
