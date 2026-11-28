package ar.mirbla.cotizador.shared.dto;

import java.time.Instant;

/**
 * DTO de respuesta de error estándar para todos los endpoints.
 * Nunca expone stack traces al cliente.
 */
public record ErrorResponseDto(
        String error,
        String codigo,
        Instant timestamp
) {
    public static ErrorResponseDto of(String error, String codigo) {
        return new ErrorResponseDto(error, codigo, Instant.now());
    }
}
