package ar.mirbla.cotizador.comercial.dto;

import java.math.BigDecimal;

/** Último precio al que se ofertó la misma configuración de un ítem, como referencia para Comercial. */
public interface PrecioSugerido {
    Integer getItemId();
    BigDecimal getPrecio();
    String getMoneda();
    String getCliente();
    String getFecha();
    String getReferencia();
}
