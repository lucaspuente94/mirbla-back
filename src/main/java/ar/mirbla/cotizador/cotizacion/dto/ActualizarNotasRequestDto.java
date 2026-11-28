package ar.mirbla.cotizador.cotizacion.dto;

import java.util.List;

/**
 * Request para reemplazar la lista completa de notas de una cotización.
 */
public record ActualizarNotasRequestDto(
        List<NotaInputDto> notas
) {
    public record NotaInputDto(
            String tipo,
            String origen,
            Integer notaBibliotecaId,
            String texto,
            short orden
    ) {}
}
