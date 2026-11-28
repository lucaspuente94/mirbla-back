package ar.mirbla.cotizador.resolucion.engine;

/**
 * Lanzada cuando un texto contiene placeholders {@code {nombre}} que no pudieron ser
 * resueltos con el contexto disponible.
 */
public class PlaceholderSinResolverException extends RuntimeException {

    private final String placeholder;
    private final String textoOriginal;

    public PlaceholderSinResolverException(String placeholder, String textoOriginal) {
        super("Placeholder sin resolver: {" + placeholder + "} en: " + textoOriginal);
        this.placeholder = placeholder;
        this.textoOriginal = textoOriginal;
    }

    public String getPlaceholder() {
        return placeholder;
    }

    public String getTextoOriginal() {
        return textoOriginal;
    }
}
