package ar.mirbla.cotizador.cotizacion.dto;

import java.util.List;

/**
 * Wrapper de paginación genérico para respuestas de API.
 */
public record PageDto<T>(
        List<T> content,
        long totalElements,
        int totalPages,
        int page,
        int size
) {}
