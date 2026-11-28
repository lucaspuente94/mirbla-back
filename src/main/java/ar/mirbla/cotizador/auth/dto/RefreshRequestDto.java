package ar.mirbla.cotizador.auth.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Payload para renovar el token de acceso con un refresh token.
 */
public record RefreshRequestDto(
        @NotBlank String refreshToken
) {}
