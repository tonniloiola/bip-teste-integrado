package com.example.backend.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

// ── Response ─────────────────────────────────────────────────

public final class BeneficioDTO {

    public record Response(
        Long id,
        String nome,
        String descricao,
        BigDecimal valor,
        Boolean ativo,
        Long version,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
    ) {}

    // ── Create Request ────────────────────────────────────────

    public record CreateRequest(
        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 100)
        String nome,

        @Size(max = 255)
        String descricao,

        @NotNull(message = "Valor é obrigatório")
        @DecimalMin(value = "0.00", message = "Valor não pode ser negativo")
        BigDecimal valor,

        Boolean ativo
    ) {}

    // ── Update Request ────────────────────────────────────────

    public record UpdateRequest(
        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 100)
        String nome,

        @Size(max = 255)
        String descricao,

        @NotNull(message = "Valor é obrigatório")
        @DecimalMin(value = "0.00")
        BigDecimal valor,

        Boolean ativo
    ) {}

    // ── Transfer Request ──────────────────────────────────────

    public record TransferRequest(
        @NotNull Long fromId,
        @NotNull Long toId,
        @NotNull @DecimalMin(value = "0.01", message = "Valor deve ser positivo") BigDecimal amount
    ) {}

    // ── Error Response ────────────────────────────────────────

    public record ErrorResponse(String error, String message, int status) {}
}
