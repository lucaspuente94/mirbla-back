package ar.mirbla.cotizador.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CambiarPasswordRequestDto(
        @NotBlank @Size(min = 4) String nuevaPassword
) {}
