package ar.mirbla.cotizador.catalogo.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO de un modelo de bomba con su tabla de desempeño.
 */
public record ModeloBombaDto(
        String id,
        String familiaId,
        String nombre,
        boolean altaPresion,
        BigDecimal pesoKg,
        BigDecimal potenciaMotorKw,
        List<TablaDesempenoDto> tablaDesempeno
) {}
