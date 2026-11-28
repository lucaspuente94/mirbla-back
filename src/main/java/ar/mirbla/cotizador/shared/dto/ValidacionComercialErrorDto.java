package ar.mirbla.cotizador.shared.dto;

import java.time.Instant;
import java.util.List;

/**
 * DTO de error de validación comercial.
 * Extiende la respuesta estándar con la lista de ítems sin precio.
 *
 * @param error         mensaje de error
 * @param codigo        código de error
 * @param itemsSinPrecio lista de {@code numero_display} de ítems sin precio
 */
public record ValidacionComercialErrorDto(
        String error,
        String codigo,
        Instant timestamp,
        List<String> itemsSinPrecio
) {
    public ValidacionComercialErrorDto(String error, String codigo, List<String> itemsSinPrecio) {
        this(error, codigo, Instant.now(), itemsSinPrecio);
    }
}
