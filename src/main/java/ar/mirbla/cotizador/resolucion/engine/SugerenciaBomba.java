package ar.mirbla.cotizador.resolucion.engine;

import ar.mirbla.cotizador.catalogo.dto.TablaDesempenoDto;
import ar.mirbla.cotizador.resolucion.dto.SugerenciaBombaResultDto;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Sugerencia automática de bomba según caudal y presión requeridos.
 * Traducción directa de {@code sugerirBomba} en {@code demo/src/domain/resolver.js}.
 *
 * <p>Criterio:
 * <ol>
 *   <li>Filtra filas con {@code caudal_max >= caudalReqMax} y {@code presion_max > presionBar}.
 *   <li>Ordena por menor {@code caudal_max}; en empate, prefiere FA.
 *   <li>El flag {@code alcanzaCaudalMinimo} indica si {@code caudalMin <= caudalReqMin}.
 * </ol>
 *
 * <p>Esta clase es un plain object — no tiene dependencias de Spring.
 */
public class SugerenciaBomba {

    /**
     * Sugiere la bomba óptima para el caudal y presión requeridos.
     *
     * @param caudalReqMin     caudal mínimo requerido (l/h)
     * @param caudalReqMax     caudal máximo requerido (l/h)
     * @param presionBar       presión requerida (bar)
     * @param familiasPermitidas lista de familiaId permitidos; null para todas
     * @param tablas           filas de desempeño candidatas
     * @return la mejor sugerencia, o empty si no hay candidata
     */
    public Optional<SugerenciaBombaResultDto> sugerir(
            BigDecimal caudalReqMin,
            BigDecimal caudalReqMax,
            BigDecimal presionBar,
            List<String> familiasPermitidas,
            List<TablaDesempenoDto> tablas
    ) {
        double reqMax = caudalReqMax != null ? caudalReqMax.doubleValue() : 0.0;
        double reqMin = caudalReqMin != null ? caudalReqMin.doubleValue() : 0.0;
        double pres = presionBar != null ? presionBar.doubleValue() : 0.0;

        Optional<TablaDesempenoDto> mejor = tablas.stream()
                .filter(t -> familiasPermitidas == null || familiasPermitidas.stream()
                        .anyMatch(f -> t.modeloId().startsWith(f)))
                .filter(t -> t.caudalMaxLh().doubleValue() >= reqMax)
                .filter(t -> t.presionMaxBar().doubleValue() > pres)
                .min(Comparator
                        .comparingDouble((TablaDesempenoDto t) -> t.caudalMaxLh().doubleValue())
                        .thenComparing(t -> t.modeloId().startsWith("FA") ? 0 : 1)
                );

        return mejor.map(t -> {
            // Inferir familiaId desde el modeloId (tomar la parte antes del primer espacio)
            String familiaId = inferirFamiliaId(t.modeloId(), familiasPermitidas);
            boolean alcanzaMin = t.caudalMinLh().doubleValue() <= reqMin || reqMin == 0;
            return new SugerenciaBombaResultDto(
                    familiaId,
                    t.modeloId(),
                    t.golpesPorMinuto(),
                    t.cabezalCodigo(),
                    alcanzaMin
            );
        });
    }

    private String inferirFamiliaId(String modeloId, List<String> familiasPermitidas) {
        if (familiasPermitidas != null) {
            return familiasPermitidas.stream()
                    .filter(modeloId::startsWith)
                    .findFirst()
                    .orElse(modeloId.split(" ")[0]);
        }
        // Heurística: "FA 6" → "FA", "BE2 12 AP" → "BE2AP", "SVM 9" → "SVM", "BE5H 100" → "BE5H"
        if (modeloId.startsWith("FA")) return "FA";
        if (modeloId.startsWith("BE2")) return "BE2AP";
        if (modeloId.startsWith("SVM")) return "SVM";
        if (modeloId.startsWith("BE5H")) return "BE5H";
        return modeloId.split(" ")[0];
    }
}
