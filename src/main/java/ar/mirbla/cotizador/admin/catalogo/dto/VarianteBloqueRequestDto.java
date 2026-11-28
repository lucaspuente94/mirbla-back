package ar.mirbla.cotizador.admin.catalogo.dto;

import jakarta.validation.constraints.NotBlank;

/** Request para crear o actualizar una VarianteBloque. */
public record VarianteBloqueRequestDto(
        /** JSON: {"eje_id": "local_id", ...} o {} para default. */
        @NotBlank String condicion,
        String parrafos,
        String bullets,
        boolean omitir,
        boolean flagAConfirmar,
        boolean flagNotaImportante,
        boolean flagDesvio,
        short orden
) {}
