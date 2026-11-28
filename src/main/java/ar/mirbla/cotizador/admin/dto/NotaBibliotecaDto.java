package ar.mirbla.cotizador.admin.dto;

/**
 * DTO de respuesta para NotaBiblioteca.
 */
public record NotaBibliotecaDto(
        Integer id,
        String titulo,
        String texto,
        String tipo,
        boolean activo
) {}
