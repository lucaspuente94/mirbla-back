package ar.mirbla.cotizador.catalogo.dto;

import java.util.List;
import java.util.Map;

public record PlantillaDto(
        String id,
        String tipoId,
        String nombre,
        String descripcion,
        boolean requiereBomba,
        String svgKey,
        String formulaTitulo,
        String formulaCodigoConfig,
        String formulaIntro,
        Map<String, Object> camposAdicionales,
        List<String> ejes,
        List<String> bloques,
        List<String> familiasPermitidas,
        Map<String, String> defaults,
        boolean usaNomenclador,
        boolean mandatorio
) {}
