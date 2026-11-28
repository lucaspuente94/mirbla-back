package ar.mirbla.cotizador.catalogo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Fila de desempeño de un modelo de bomba: una combinación (modelo, golpes/min, cabezal).
 * Unidades canónicas: l/h y bar.
 */
@Entity
@Table(name = "tabla_desempeno")
@Getter
@Setter
public class TablaDesempeno {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "modelo_id", nullable = false, length = 30)
    private String modeloId;

    @Column(name = "golpes_por_minuto", nullable = false)
    private Integer golpesPorMinuto;

    @Column(name = "cabezal_codigo", nullable = false, length = 5)
    private String cabezalCodigo;

    @Column(name = "cabezal_descripcion", length = 100)
    private String cabezalDescripcion;

    @Column(name = "caudal_min_lh", nullable = false, precision = 10, scale = 3)
    private BigDecimal caudalMinLh;

    @Column(name = "caudal_max_lh", nullable = false, precision = 10, scale = 3)
    private BigDecimal caudalMaxLh;

    @Column(name = "presion_max_bar", nullable = false, precision = 8, scale = 2)
    private BigDecimal presionMaxBar;
}
