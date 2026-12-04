package ar.mirbla.cotizador.cotizacion.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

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
        String contacto,
        Integer asignadoAId,
        String proyecto,
        boolean garantiaIncluida,
        String unidadPresion,
        String unidadCaudal,
        List<Map<String, Object>> condiciones
) {}
