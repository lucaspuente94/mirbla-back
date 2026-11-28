package ar.mirbla.cotizador.cotizacion.service;

import ar.mirbla.cotizador.cotizacion.entity.Cotizacion;
import ar.mirbla.cotizador.cotizacion.entity.Item;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Genera los textos de apertura de la oferta técnica.
 *
 * <p>Las reglas replican la lógica de {@code demo/src/domain/cotizacion.js}:
 * <ul>
 *   <li>Oferta firme con PR: "Atendiendo a su estimable P.R. N° X, nos complace …"</li>
 *   <li>Oferta firme sin PR: "Nos complace presentarles nuestra Oferta Técnica N° …"</li>
 *   <li>Oferta budget: "A los efectos de la ingeniería, nos complace presentarles
 *       la siguiente Oferta Presupuestaria N° …"</li>
 *   <li>Si hay nombre de proyecto → "para el proyecto {nombre}."</li>
 * </ul>
 * </p>
 *
 * <p>Ambos métodos son puros (sin acceso a BD) y están pensados para ser llamados
 * desde {@link ar.mirbla.cotizador.pdf.service.PdfTecnicoService} al construir
 * el contexto Thymeleaf, o desde {@link CotizacionService} al guardar el encabezado.</p>
 */
@Service
public class IntroService {

    /**
     * Genera el párrafo de apertura de la oferta técnica.
     *
     * <p>Lógica de ramas:
     * <ol>
     *   <li>tipoPropuesta {@code budget} → texto presupuestario.</li>
     *   <li>tipoPropuesta {@code firme} con prNumero presente → "Atendiendo a su estimable P.R. …"</li>
     *   <li>tipoPropuesta {@code firme} sin prNumero → "Nos complace presentarles …"</li>
     * </ol>
     * En todos los casos, si {@code cotizacion.getProyecto()} no es null ni en blanco,
     * se agrega "para el proyecto {nombreProyecto}" antes del punto final.
     * </p>
     *
     * @param cot cotización de la que se extrae referencia, tipo y proyecto
     * @return párrafo listo para incluir en el documento; nunca null
     */
    public String generarIntro(Cotizacion cot) {
        String ref = cot.getReferenciaInterna() != null ? cot.getReferenciaInterna() : "";
        String proyecto = tieneValor(cot.getProyecto()) ? cot.getProyecto() : null;
        boolean esBudget = "budget".equalsIgnoreCase(cot.getTipoPropuesta());

        if (esBudget) {
            return construirIntroBudget(ref, proyecto);
        }

        // Oferta firme
        boolean tienepr = tieneValor(cot.getPrNumero());
        if (tienepr) {
            return construirIntroFirmeConPr(cot.getPrNumero(), ref, proyecto);
        }
        return construirIntroFirmeSinPr(ref, proyecto);
    }

    /**
     * Genera el texto puente que enlaza el párrafo de apertura con la lista de ítems.
     *
     * <p>Formato: "La presente oferta se estructura en {n} ítem{s} de equipos de
     * dosificación, detallados a continuación:"<br>
     * Se cuentan únicamente los ítems con {@code relacion = "principal"}.</p>
     *
     * @param cot          cotización cuyos ítems se contarán
     * @param itemsPrincipales lista pre-cargada de ítems (solo los principales);
     *                         puede ser null o vacía
     * @return texto puente listo para incluir en el documento; nunca null
     */
    public String generarTextoPuente(Cotizacion cot, List<Item> itemsPrincipales) {
        int n = itemsPrincipales != null
                ? (int) itemsPrincipales.stream()
                        .filter(i -> "principal".equals(i.getRelacion()))
                        .count()
                : 0;
        String plural = n == 1 ? "ítem" : "ítems";
        return "La presente oferta se estructura en " + n + " " + plural
                + " de equipos de dosificación, detallados a continuación:";
    }

    // ── Helpers privados ─────────────────────────────────────────────────────

    private String construirIntroFirmeConPr(String prNumero, String ref, String proyecto) {
        StringBuilder sb = new StringBuilder();
        sb.append("Atendiendo a su estimable P.R. N° ").append(prNumero)
          .append(", nos complace presentarles nuestra Oferta Técnica N° ").append(ref)
          .append(" para la provisión de equipos de dosificación");
        agregarProyecto(sb, proyecto);
        sb.append(".");
        return sb.toString();
    }

    private String construirIntroFirmeSinPr(String ref, String proyecto) {
        StringBuilder sb = new StringBuilder();
        sb.append("Nos complace presentarles nuestra Oferta Técnica N° ").append(ref)
          .append(" para la provisión de equipos de dosificación");
        agregarProyecto(sb, proyecto);
        sb.append(".");
        return sb.toString();
    }

    private String construirIntroBudget(String ref, String proyecto) {
        StringBuilder sb = new StringBuilder();
        sb.append("A los efectos de la ingeniería, nos complace presentarles la siguiente")
          .append(" Oferta Presupuestaria N° ").append(ref)
          .append(" para la provisión de equipos de dosificación");
        agregarProyecto(sb, proyecto);
        sb.append(".");
        return sb.toString();
    }

    private void agregarProyecto(StringBuilder sb, String proyecto) {
        if (proyecto != null) {
            sb.append(" para el proyecto ").append(proyecto);
        }
    }

    private boolean tieneValor(String s) {
        return s != null && !s.isBlank();
    }
}
