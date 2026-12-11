package ar.mirbla.cotizador.admin.catalogo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Fila de la tabla de desempeño de un modelo de bomba.
 */
public record FilaDesempenoRequestDto(
        @NotNull @Positive Integer golpesPorMinuto,
        @NotBlank @Size(max = 5) String cabezalCodigo,
        @Size(max = 100) String cabezalDescripcion,
        @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal caudalMinLh,
        @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal caudalMaxLh,
        @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal presionMaxBar
) {}
