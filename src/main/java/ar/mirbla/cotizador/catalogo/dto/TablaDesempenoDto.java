package ar.mirbla.cotizador.catalogo.dto;

import java.math.BigDecimal;

/**
 * Fila de la tabla de desempeño de un modelo de bomba.
 */
public record TablaDesempenoDto(
        Integer id,
        String modeloId,
        int golpesPorMinuto,
        String cabezalCodigo,
        String cabezalDescripcion,
        BigDecimal caudalMinLh,
        BigDecimal caudalMaxLh,
        BigDecimal presionMaxBar
) {}
