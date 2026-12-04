package ar.mirbla.cotizador.nomenclador.dto;

import java.time.OffsetDateTime;

public record HistorialDto(
        Long id,
        String entidad,
        String entidadId,
        String accion,
        String antes,
        String despues,
        String usuario,
        OffsetDateTime fecha
) {}
