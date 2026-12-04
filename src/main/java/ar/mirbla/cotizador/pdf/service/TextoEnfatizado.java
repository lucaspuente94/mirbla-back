package ar.mirbla.cotizador.pdf.service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parte un texto del catálogo en tramos normales y en negrita, con las mismas reglas que la
 * vista previa del asistente: {@code **énfasis**}, {@code <b>} guardado por el editor y,
 * en las viñetas, el "Rótulo:" inicial.
 */
public class TextoEnfatizado {

    public record Tramo(String texto, boolean negrita) {}

    private static final Pattern NEGRITA_HTML =
            Pattern.compile("<(strong|b)\\b[^>]*>(.*?)</\\1>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern ETIQUETA = Pattern.compile("<[^>]+>");
    private static final Pattern ROTULO = Pattern.compile("^([^:*]{2,45}?):\\s+(.+)$", Pattern.DOTALL);
    private static final Pattern MARCADO = Pattern.compile("\\*\\*([^*]+)\\*\\*");

    public List<Tramo> tramos(String texto) {
        List<Tramo> tramos = new ArrayList<>();
        agregarMarcados(tramos, limpiar(texto));
        return tramos;
    }

    public List<Tramo> conRotulo(String texto) {
        List<Tramo> tramos = new ArrayList<>();
        String resto = limpiar(texto);
        Matcher rotulo = ROTULO.matcher(resto);
        if (rotulo.matches()) {
            tramos.add(new Tramo(rotulo.group(1) + ":", true));
            resto = " " + rotulo.group(2);
        }
        agregarMarcados(tramos, resto);
        return tramos;
    }

    private static String limpiar(String texto) {
        if (texto == null) return "";
        String marcado = NEGRITA_HTML.matcher(texto).replaceAll("**$2**");
        return ETIQUETA.matcher(marcado).replaceAll("");
    }

    private static void agregarMarcados(List<Tramo> tramos, String texto) {
        Matcher m = MARCADO.matcher(texto);
        int desde = 0;
        while (m.find()) {
            if (m.start() > desde) tramos.add(new Tramo(texto.substring(desde, m.start()), false));
            tramos.add(new Tramo(m.group(1), true));
            desde = m.end();
        }
        if (desde < texto.length()) tramos.add(new Tramo(texto.substring(desde), false));
    }
}
