package ar.mirbla.cotizador.admin.catalogo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Request para crear o actualizar un ModeloBomba. */
public record ModeloBombaRequestDto(
        @NotBlank @Size(max = 30) String id,
        @NotBlank String familiaId,
        @NotBlank String nombre,
        boolean altaPresion,
        String dimensionesMm,
        BigDecimal pesoKg,
        BigDecimal potenciaMotorKw
) {}
