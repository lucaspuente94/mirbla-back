package ar.mirbla.cotizador.admin.catalogo.dto;

/** Request para agregar/quitar relaciones de plantilla (familia, eje, bloque). */
public record PlantillaRelacionRequestDto(
        String familiaId,
        String ejeId,
        String bloqueId,
        String defaultValorId,
        short orden,
        boolean incluidoDefault
) {}
