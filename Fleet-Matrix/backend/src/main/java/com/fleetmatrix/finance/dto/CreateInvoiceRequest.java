package com.fleetmatrix.finance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CreateInvoiceRequest(
        String invoiceNumber,
        @NotBlank String customer,
        UUID shipmentId,
        @NotNull BigDecimal amount,
        String currency,
        Instant issuedAt,
        Instant dueAt) {
}
