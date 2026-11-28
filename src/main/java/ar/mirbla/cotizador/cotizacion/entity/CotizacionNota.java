package ar.mirbla.cotizador.cotizacion.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Nota de aclaración o desvío adjunta a una cotización.
 * Mapeada a la tabla {@code cotizacion_nota}.
 */
@Entity
@Table(name = "cotizacion_nota")
@Getter
@Setter
public class CotizacionNota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "cotizacion_id", nullable = false)
    private Integer cotizacionId;

    /** {@code aclaracion} o {@code desvio}. */
    @Column(length = 20)
    private String tipo;

    /** {@code biblioteca} o {@code especifica}. */
    @Column(length = 20)
    private String origen;

    @Column(name = "nota_biblioteca_id")
    private Integer notaBibliotecaId;

    @Column(nullable = false, columnDefinition = "text")
    private String texto;

    @Column(nullable = false)
    private short orden = 0;
}
