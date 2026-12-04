package ar.mirbla.cotizador.admin.catalogo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request para crear o actualizar un ValorEje. */
public record ValorEjeRequestDto(
        @NotBlank @Size(max = 100) String id,
        @NotBlank String etiqueta,
        String codigoCorto,
        String textoComercial,
        boolean textoDraft,
        String subCodigo,
        java.util.Map<String, String> condicion,
        short orden
) {}
