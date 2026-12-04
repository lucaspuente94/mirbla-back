package ar.mirbla.cotizador.nomenclador.dto;

import java.util.List;

/** Cómo queda el ítem en la oferta con el borrador actual y una combinación de ejemplo. */
public record VistaPreviaDto(String codigo, List<SeccionDto> secciones) {

    public record SeccionDto(String posicionId, String titulo, List<String> parrafos) {}
}
