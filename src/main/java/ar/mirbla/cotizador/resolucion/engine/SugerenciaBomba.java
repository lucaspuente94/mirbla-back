package ar.mirbla.cotizador.resolucion.engine;

import ar.mirbla.cotizador.catalogo.dto.TablaDesempenoDto;
import ar.mirbla.cotizador.resolucion.dto.SugerenciaBombaResultDto;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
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
     * @param familiaPorModelo familia de cada modelo candidato
     * @param tablas           filas de desempeño candidatas, ya acotadas a las familias permitidas
     * @return la mejor sugerencia, o empty si no hay candidata
     */
    public Optional<SugerenciaBombaResultDto> sugerir(
            BigDecimal caudalReqMin,
            BigDecimal caudalReqMax,
            BigDecimal presionBar,
            Map<String, String> familiaPorModelo,
            List<TablaDesempenoDto> tablas
    ) {
        double reqMax = caudalReqMax != null ? caudalReqMax.doubleValue() : 0.0;
        double reqMin = caudalReqMin != null ? caudalReqMin.doubleValue() : 0.0;
        double pres = presionBar != null ? presionBar.doubleValue() : 0.0;

        Optional<TablaDesempenoDto> mejor = tablas.stream()
                .filter(t -> t.caudalMaxLh().doubleValue() >= reqMax)
                .filter(t -> t.presionMaxBar().doubleValue() > pres)
                .min(Comparator
                        .comparingDouble((TablaDesempenoDto t) -> t.caudalMaxLh().doubleValue())
                        .thenComparing(t -> "FA".equals(familiaPorModelo.get(t.modeloId())) ? 0 : 1)
                );

        return mejor.map(t -> new SugerenciaBombaResultDto(
                familiaPorModelo.get(t.modeloId()),
                t.modeloId(),
                t.golpesPorMinuto(),
                t.cabezalCodigo(),
                t.caudalMinLh().doubleValue() <= reqMin || reqMin == 0
        ));
    }
}
