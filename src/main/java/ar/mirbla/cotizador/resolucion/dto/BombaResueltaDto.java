package ar.mirbla.cotizador.resolucion.dto;

import java.math.BigDecimal;

public record BombaResueltaDto(
        String familiaId,
        String modeloId,
        String nombre,
        int golpes,
        String cabezal,
        String cabezalDescripcion,
        BigDecimal caudalMinLh,
        BigDecimal caudalMaxLh,
        BigDecimal presionMaxBar
) {}
