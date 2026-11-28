package ar.mirbla.cotizador.cotizacion.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Opción seleccionada para un eje de variación de un ítem.
 * Mapeada a la tabla {@code item_opcion}.
 */
@Entity
@Table(name = "item_opcion",
       uniqueConstraints = @UniqueConstraint(columnNames = {"item_id", "eje_id"}))
@Getter
@Setter
public class ItemOpcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "item_id", nullable = false)
    private Integer itemId;

    @Column(name = "eje_id", nullable = false, length = 50)
    private String ejeId;

    @Column(name = "valor_eje_id", nullable = false, length = 100)
    private String valorEjeId;
}
