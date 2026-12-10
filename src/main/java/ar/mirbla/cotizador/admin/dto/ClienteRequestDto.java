package ar.mirbla.cotizador.admin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request para crear o actualizar un cliente.
 */
public record ClienteRequestDto(
        @NotBlank @Size(max = 200) String razonSocial,
        @Size(max = 20) String cuit,
        @Email @Size(max = 200) String email,
        @Size(max = 50) String telefono,
        @Size(max = 100) String ciudad,
        String direccion,
        @Size(max = 100) String provincia,
        @Size(max = 100) String pais,
        @Pattern(regexp = "responsable_inscripto|monotributo|exento|consumidor_final|exterior") String condicionIva,
        @Size(max = 200) String sitioWeb,
        String observaciones
) {}
