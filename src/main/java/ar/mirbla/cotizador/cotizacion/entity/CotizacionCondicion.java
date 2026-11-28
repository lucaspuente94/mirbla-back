package ar.mirbla.cotizador.cotizacion.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Condición de operación de una cotización (caudal, presión, temperatura, etc.).
 * Mapeada a la tabla {@code cotizacion_condicion}.
 */
@Entity
@Table(name = "cotizacion_condicion")
@Getter
@Setter
public class CotizacionCondicion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "cotizacion_id", nullable = false)
    private Integer cotizacionId;

    @Column(name = "parametro_id", nullable = false)
    private Integer parametroId;

    @Column(name = "valor_numerico", precision = 12, scale = 4)
    private BigDecimal valorNumerico;

    @Column(length = 300)
    private String observacion;

    @Column(nullable = false)
    private short orden = 0;
}
