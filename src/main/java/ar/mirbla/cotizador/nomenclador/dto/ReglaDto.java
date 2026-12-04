package ar.mirbla.cotizador.nomenclador.dto;

import java.util.List;

public record ReglaDto(
        Integer id,
        String objetivo,
        String tipo,
        String posicionId,
        List<String> codigos,
        String nota
) {}
