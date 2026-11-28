package ar.mirbla.cotizador.resolucion.engine;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Motor de reemplazo de placeholders {@code {nombre}} en texto.
 *
 * <p>Soporta notación de punto: {@code {eje.campo}} navega {@code contexto.get("eje").campo}.
 * Si el valor no existe en el contexto, el placeholder se mantiene sin modificar
 * (el llamador decide si lanzar excepción).
 *
 * <p>Esta clase es un plain object — no tiene dependencias de Spring.
 */
public class PlaceholderEngine {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([\\w.]+)}");

    /**
     * Reemplaza todos los placeholders {@code {nombre}} en {@code texto} con los valores del contexto.
     *
     * @param texto   texto con placeholders
     * @param contexto mapa de valores disponibles
     * @return texto con placeholders reemplazados
     * @throws PlaceholderSinResolverException si queda algún {@code {...}} sin resolver
     */
    public String resolver(String texto, Map<String, Object> contexto) {
        if (texto == null || texto.isBlank()) return texto == null ? "" : texto;

        Matcher matcher = PLACEHOLDER.matcher(texto);
        StringBuilder sb = new StringBuilder();

        while (matcher.find()) {
            String key = matcher.group(1);
            Object valor = resolverClave(key, contexto);
            if (valor == null) {
                // Mantiene el placeholder; al final se verifica si quedan sin resolver
                matcher.appendReplacement(sb, Matcher.quoteReplacement("{" + key + "}"));
            } else {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(String.valueOf(valor)));
            }
        }
        matcher.appendTail(sb);

        String resultado = sb.toString();

        // Verificar si quedaron placeholders sin resolver
        Matcher check = PLACEHOLDER.matcher(resultado);
        if (check.find()) {
            String pendiente = check.group(1);
            throw new PlaceholderSinResolverException(pendiente, texto);
        }

        return resultado;
    }

    /**
     * Variante que no lanza excepción: si un placeholder no se resuelve, lo deja como está.
     */
    public String resolverPermisivo(String texto, Map<String, Object> contexto) {
        if (texto == null || texto.isBlank()) return texto == null ? "" : texto;

        Matcher matcher = PLACEHOLDER.matcher(texto);
        StringBuilder sb = new StringBuilder();

        while (matcher.find()) {
            String key = matcher.group(1);
            Object valor = resolverClave(key, contexto);
            if (valor == null) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement("{" + key + "}"));
            } else {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(String.valueOf(valor)));
            }
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    // ── privados ────────────────────────────────────────────────────────────

    /**
     * Resuelve una clave con notación de punto navegando el contexto.
     * {@code "eje.campo"} → {@code ((Map) contexto.get("eje")).get("campo")}
     */
    @SuppressWarnings("unchecked")
    private Object resolverClave(String key, Map<String, Object> contexto) {
        String[] partes = key.split("\\.");
        Object actual = contexto.get(partes[0]);
        if (actual == null) return null;

        for (int i = 1; i < partes.length; i++) {
            if (actual instanceof Map) {
                actual = ((Map<String, Object>) actual).get(partes[i]);
            } else {
                // Intentar reflexión para acceder a campos de POJOs/records
                try {
                    var field = actual.getClass().getDeclaredField(partes[i]);
                    field.setAccessible(true);
                    actual = field.get(actual);
                } catch (Exception e) {
                    // Intentar getter
                    try {
                        String getterName = "get" + Character.toUpperCase(partes[i].charAt(0)) + partes[i].substring(1);
                        var method = actual.getClass().getMethod(getterName);
                        actual = method.invoke(actual);
                    } catch (Exception ex) {
                        return null;
                    }
                }
            }
            if (actual == null) return null;
        }

        return actual;
    }
}
