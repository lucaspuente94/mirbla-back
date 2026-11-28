package ar.mirbla.cotizador.cotizacion.dto;

import java.time.LocalDate;

/**
 * Request para actualizar el encabezado de una cotización.
 */
public record ActualizarEncabezadoRequestDto(
        String prNumero,
        LocalDate fecha,
        String ciudad,
        String tipoPropuesta,
        String alcance,
        Integer clienteId,
        Integer clienteFinalId,
        Integer contactoId,
        Integer asignadoAId,
        String proyecto,
        boolean garantiaIncluida,
        String unidadPresion,
        String unidadCaudal
) {}
