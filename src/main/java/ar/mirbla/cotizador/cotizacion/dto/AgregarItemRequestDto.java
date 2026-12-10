package ar.mirbla.cotizador.cotizacion.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;
import java.util.Map;

/**
 * Request para agregar o actualizar un ítem de una cotización.
 *
 * @param campos           datos propios del ítem que completan los textos
 * @param bloquesExcluidos ids de las secciones que el usuario sacó del documento
 * @param detallesBloque   aclaración puntual por id de sección
 */
public record AgregarItemRequestDto(
        @NotBlank String plantillaId,
        String relacion,
        Integer itemPadreId,
        short cantidad,
        String tag,
        String detallePuntual,
        Map<String, String> opciones,
        BombaInputDto bomba,
        Map<String, Object> campos,
        List<String> bloquesExcluidos,
        Map<String, String> detallesBloque,
        Map<String, String> textosEditados,
        String imagenClave
) {}
