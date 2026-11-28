package ar.mirbla.cotizador.resolucion.engine;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Conversión de magnitudes a texto con unidades.
 * Usa locale es-AR (coma decimal, punto de miles) para coincidir con la demo.
 *
 * <p>Esta clase es un plain object — no tiene dependencias de Spring.
 */
public class UnidadesConverter {

    private static final DecimalFormatSymbols SIMBOLOS;
    static {
        SIMBOLOS = new DecimalFormatSymbols(new Locale("es", "AR"));
        SIMBOLOS.setDecimalSeparator(',');
        SIMBOLOS.setGroupingSeparator('.');
    }

    // Factores de presión (1 bar = x unidad)
    private static final double FACTOR_PSI = 14.5038;
    private static final double FACTOR_KGCM2 = 1.01972;

    // Factores de caudal (1 l/h = x unidad)
    private static final double FACTOR_LD = 24.0;
    private static final double FACTOR_M3H = 0.001;

    /**
     * Convierte presión en bar a texto en la unidad indicada.
     * Ejemplos: {@code presionToString(10, "bar")} → "10 bar",
     * {@code presionToString(10, "psi")} → "145,04 PSI"
     *
     * @param bar   presión en bar (unidad canónica)
     * @param unidad "bar" | "psi" | "kgcm2"
     * @return texto formateado con unidad
     */
    public String presionToString(BigDecimal bar, String unidad) {
        if (bar == null) return "—";
        return switch (unidad == null ? "bar" : unidad) {
            case "psi" -> {
                double v = bar.doubleValue() * FACTOR_PSI;
                yield formatEntero(v) + " PSI";
            }
            case "kgcm2" -> {
                double v = bar.doubleValue() * FACTOR_KGCM2;
                yield formatDos(v) + " kg/cm²";
            }
            default -> formatDos(bar.doubleValue()) + " bar";
        };
    }

    /**
     * Convierte caudal en l/h a texto en la unidad indicada.
     * Ejemplos: {@code caudalToString(100, "lh")} → "100 l/h",
     * {@code caudalToString(100, "ld")} → "2.400 l/d"
     */
    public String caudalToString(BigDecimal lh, String unidad) {
        if (lh == null) return "—";
        return switch (unidad == null ? "lh" : unidad) {
            case "ld" -> {
                double v = lh.doubleValue() * FACTOR_LD;
                yield formatDos(v) + " l/d";
            }
            case "m3h" -> {
                double v = lh.doubleValue() * FACTOR_M3H;
                yield formatTres(v) + " m³/h";
            }
            default -> formatDos(lh.doubleValue()) + " l/h";
        };
    }

    /**
     * Formatea potencia en kW.
     * Ejemplo: {@code potenciaToString(0.37, "kw")} → "0,37 kW"
     */
    public String potenciaToString(BigDecimal kw, String unidad) {
        if (kw == null) return "—";
        if ("hp".equalsIgnoreCase(unidad)) {
            double hp = kw.doubleValue() / 0.7457;
            return formatDos(hp) + " HP";
        }
        return formatDos(kw.doubleValue()) + " kW";
    }

    // ── privados ────────────────────────────────────────────────────────────

    private String formatDos(double v) {
        DecimalFormat df = new DecimalFormat("#,##0.##", SIMBOLOS);
        df.setMaximumFractionDigits(2);
        df.setMinimumFractionDigits(0);
        return df.format(v);
    }

    private String formatTres(double v) {
        DecimalFormat df = new DecimalFormat("#,##0.###", SIMBOLOS);
        df.setMaximumFractionDigits(3);
        return df.format(v);
    }

    private String formatEntero(double v) {
        // PSI se muestra sin decimales (psiATexto en la demo usa nfEntero)
        DecimalFormat df = new DecimalFormat("#,##0", SIMBOLOS);
        return df.format(Math.round(v));
    }
}
