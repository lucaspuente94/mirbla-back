package ar.mirbla.cotizador.admin.catalogo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request para crear o actualizar una PlantillaSistema. */
public record PlantillaRequestDto(
        @NotBlank @Size(max = 30) String id,
        @NotNull Integer tipoItemId,
        @NotBlank @Size(max = 150) String nombre,
        String descripcion,
        Boolean requiereBomba,
        String svgKey,
        String formulaTitulo,
        String formulaCodigoConfig,
        String formulaIntro,
        String camposAdicionales,
        Boolean soportaEquipos,
        Boolean mandatorio
) {}
