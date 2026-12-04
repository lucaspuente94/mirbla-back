package ar.mirbla.cotizador.nomenclador.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Alta o edición de un código o sub-código. En la edición, un {@code codigo} distinto renombra la fila. */
public record CodigoRequestDto(
        @Size(max = 50) @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9 _-]*") String codigo,
        @NotBlank @Size(max = 1000) String descripcionCorta,
        String descripcionComercial,
        Integer valorNumerico,
        Integer listaSubId,
        boolean activo
) {}
