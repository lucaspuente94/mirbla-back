package ar.mirbla.cotizador.nomenclador.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ReglaRequestDto(
        @NotBlank @Size(max = 160) String objetivo,
        @NotBlank @Pattern(regexp = "solo_si|no_si") String tipo,
        @NotBlank String posicionId,
        @NotNull List<@NotBlank String> codigos,
        @Size(max = 300) String nota
) {}
