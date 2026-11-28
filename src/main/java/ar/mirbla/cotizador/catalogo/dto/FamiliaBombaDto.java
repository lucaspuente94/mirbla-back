package ar.mirbla.cotizador.catalogo.dto;

import java.util.List;
import java.util.Map;

/**
 * DTO de una familia de bomba con sus modelos.
 */
public record FamiliaBombaDto(
        String id,
        String nombre,
        String norma,
        String svgKey,
        String motorEstandar,
        List<String> parrafoEstandar,
        List<String> caracteristicasFijas,
        List<ModeloBombaDto> modelos,
        Map<String, String> cabezales
) {}
