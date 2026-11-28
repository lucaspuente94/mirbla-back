package ar.mirbla.cotizador.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload para cambio de contraseña.
 */
public record CambiarPasswordRequestDto(
        @NotBlank String actual,
        @NotBlank @Size(min = 8) String nueva
) {}
