package ar.mirbla.cotizador.admin.dto;

/**
 * DTO de respuesta para Cliente y ClienteFinal.
 */
public record ClienteDto(
        Integer id,
        String razonSocial,
        String cuit,
        String email,
        String telefono,
        String ciudad,
        String direccion,
        String provincia,
        String pais,
        String condicionIva,
        String sitioWeb,
        String observaciones,
        boolean activo
) {}
