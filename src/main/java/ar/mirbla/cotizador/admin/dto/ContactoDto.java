package ar.mirbla.cotizador.admin.dto;

/**
 * DTO de respuesta para Contacto.
 */
public record ContactoDto(
        Integer id,
        Integer clienteId,
        String nombre,
        String email,
        String telefono,
        String cargo
) {}
