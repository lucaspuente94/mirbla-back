package ar.mirbla.cotizador.resolucion.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

/**
 * Input para resolver un ítem del catálogo: plantilla + opciones de ejes + bomba + unidades.
 */
public record ItemResolverInputDto(
        @NotBlank String plantillaId,
        Map<String, String> opciones,
        BombaSeleccionadaDto bomba,
        UnidadesDto unidades,
        Map<String, Object> camposAdicionales
) {}
