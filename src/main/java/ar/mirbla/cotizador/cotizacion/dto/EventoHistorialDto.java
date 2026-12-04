package ar.mirbla.cotizador.cotizacion.dto;

import java.time.OffsetDateTime;
import java.util.Map;

public record EventoHistorialDto(
        String evento,
        String estadoAnterior,
        String estadoNuevo,
        String usuario,
        Map<String, Object> detalle,
        OffsetDateTime fecha
) {}
