package ar.mirbla.cotizador.catalogo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Familia de bomba dosificadora. Los campos JSONB se mapean como String;
 * la deserialización ocurre en el servicio con Jackson.
 */
@Entity
@Table(name = "familia_bomba")
@Getter
@Setter
public class FamiliaBomba {

    @Id
    @Column(length = 20)
    private String id;

    @Column(name = "tipo_item_id", nullable = false)
    private Integer tipoItemId;

    @Column(nullable = false, length = 100)
    private String nombre;

    /** Array JSON de strings: párrafos descriptivos de la familia para el PDF. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "parrafo_estandar", columnDefinition = "jsonb")
    private String parrafoEstandar;

    /** Array JSON de strings: características fijas en viñetas. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "caracteristicas_fijas", columnDefinition = "jsonb")
    private String caracteristicasFijas;

    /** Array JSON de {n, t}: viñetas del esquema de pintura. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "esquema_pintura", columnDefinition = "jsonb")
    private String esquemaPintura;

    @Column(name = "motor_estandar", columnDefinition = "text")
    private String motorEstandar;

    @Column(length = 50)
    private String norma;

    @Column(name = "svg_key", length = 50)
    private String svgKey;

    @Column(nullable = false)
    private boolean activo = true;
}
