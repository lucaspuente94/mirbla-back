package ar.mirbla.cotizador.resolucion.engine;

import ar.mirbla.cotizador.resolucion.dto.ItemNumeracionInputDto;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Numeración de ítems según su tipo de relación.
 * Traducción directa de {@code demo/src/domain/numeracion.js}.
 *
 * <ul>
 *   <li>principal → ITEM n
 *   <li>alternativa → comparte n con el principal; todo el grupo recibe letra (1a, 1b, ...)
 *   <li>opcional → número propio con letra: "ITEM n – OPCIONAL A / B"
 * </ul>
 */
@Component
public class NumeracionService {

    private static final String LETRAS = "abcdefghijklmnopqrstuvwxyz";

    /**
     * Numera una lista de ítems y retorna sus etiquetas en el mismo orden.
     *
     * @param items lista de ítems con id y relación
     * @return lista de etiquetas ("ITEM 1", "ITEM 1a", "ITEM 2 – OPCIONAL A", etc.)
     */
    public List<String> numerar(List<ItemNumeracionInputDto> items) {
        if (items == null || items.isEmpty()) return List.of();

        List<String> etiquetas = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) etiquetas.add(null);

        int n = 0;
        int i = 0;
        String ultimoPrincipal = "";

        while (i < items.size()) {
            String tipo = tipoRelacion(items.get(i));

            if ("opcional".equals(tipo)) {
                n++;
                int letra = 0;
                while (i < items.size() && "opcional".equals(tipoRelacion(items.get(i)))) {
                    String L = String.valueOf(LETRAS.charAt(letra++)).toUpperCase();
                    etiquetas.set(i, "ITEM " + n + " – OPCIONAL " + L);
                    i++;
                }
                continue;
            }

            n++;
            int grupoInicio = i;
            int j = i + 1;
            while (j < items.size() && "alternativa".equals(tipoRelacion(items.get(j)))) {
                j++;
            }

            int tamGrupo = j - grupoInicio;
            if (tamGrupo == 1) {
                etiquetas.set(i, "ITEM " + n);
                ultimoPrincipal = "ITEM " + n;
            } else {
                for (int k = 0; k < tamGrupo; k++) {
                    etiquetas.set(grupoInicio + k, "ITEM " + n + LETRAS.charAt(k));
                }
                ultimoPrincipal = "ITEM " + n + "a";
            }
            i = j;
        }

        return etiquetas;
    }

    private String tipoRelacion(ItemNumeracionInputDto item) {
        if (item.relacion() == null) return "principal";
        return "alternativa_de".equals(item.relacion()) ? "alternativa" : item.relacion();
    }
}
