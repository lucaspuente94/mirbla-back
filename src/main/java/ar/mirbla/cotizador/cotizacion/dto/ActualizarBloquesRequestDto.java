package ar.mirbla.cotizador.cotizacion.dto;

import java.util.List;

/**
 * Request para actualizar flags e incluido de bloques de un ítem sin re-resolver.
 */
public record ActualizarBloquesRequestDto(
        List<BloqueUpdateDto> bloques
) {
    public record BloqueUpdateDto(
            Integer bloqueResueltoId,
            boolean incluido,
            String detallePuntual
    ) {}
}
