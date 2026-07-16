package com.example.economy;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record TransactionRequest(
        @NotNull(message = "Le montant est obligatoire")
        @DecimalMin(value = "0.01", message = "Le montant doit être positif")
        BigDecimal amount,
        @NotBlank(message = "Le type est obligatoire")
        @Pattern(regexp = "CREDIT|DEBIT", message = "Le type doit être CREDIT ou DEBIT")
        String type,
        @Size(max = 200, message = "La raison ne peut pas dépasser 200 caractères")
        String reason) {
}
