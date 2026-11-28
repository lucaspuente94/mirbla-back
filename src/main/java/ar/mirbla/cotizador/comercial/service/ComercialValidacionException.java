package ar.mirbla.cotizador.comercial.service;

import java.util.List;

/**
 * Excepción lanzada cuando la validación comercial falla antes de marcar lista.
 * Incluye la lista de ítems principales que no tienen precio cargado.
 */
public class ComercialValidacionException extends RuntimeException {

    private final List<String> itemsSinPrecio;

    public ComercialValidacionException(String message, List<String> itemsSinPrecio) {
        super(message);
        this.itemsSinPrecio = itemsSinPrecio;
    }

    /**
     * Lista de {@code numero_display} de los ítems principales sin precio.
     *
     * @return lista de etiquetas de ítems sin precio
     */
    public List<String> getItemsSinPrecio() {
        return itemsSinPrecio;
    }
}
