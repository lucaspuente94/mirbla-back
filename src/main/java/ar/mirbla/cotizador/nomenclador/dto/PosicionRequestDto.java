package ar.mirbla.cotizador.nomenclador.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PosicionRequestDto(
        @NotBlank @Size(max = 200) String etiqueta,
        @NotBlank @Pattern(regexp = "unica|multiple") String seleccion,
        boolean activo,
        boolean obligatorio
) {}
