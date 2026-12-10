package ar.mirbla.cotizador.comercial.entity;

import ar.mirbla.cotizador.cotizacion.entity.Item;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Precio unitario de un ítem dentro de la oferta comercial.
 * Restricción UNIQUE sobre {@code (oferta_comercial_id, item_id)}.
 * Mapeada a la tabla {@code precio_item}.
 */
@Entity
@Table(name = "precio_item",
       uniqueConstraints = @UniqueConstraint(columnNames = {"oferta_comercial_id", "item_id"}))
@Getter
@Setter
public class PrecioItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "oferta_comercial_id", nullable = false)
    private OfertaComercial ofertaComercial;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Column(name = "precio_unitario", precision = 14, scale = 2)
    private BigDecimal precioUnitario;

    @Column(name = "incluido_en_total", nullable = false)
    private boolean incluidoEnTotal = true;

    @Column(name = "bonificacion_pct", precision = 5, scale = 2)
    private BigDecimal bonificacionPct;
}
