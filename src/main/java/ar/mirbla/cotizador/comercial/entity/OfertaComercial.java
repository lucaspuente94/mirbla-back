package ar.mirbla.cotizador.comercial.entity;

import ar.mirbla.cotizador.cotizacion.entity.Cotizacion;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Sección comercial de una cotización: condiciones, moneda, IVA, plazos.
 * Relación 1:1 con {@link Cotizacion} (UNIQUE en {@code cotizacion_id}).
 * Mapeada a la tabla {@code oferta_comercial}.
 */
@Entity
@Table(name = "oferta_comercial")
@Getter
@Setter
public class OfertaComercial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cotizacion_id", nullable = false, unique = true)
    private Cotizacion cotizacion;

    // La columna en BD es char(3) (bpchar en PostgreSQL).
    // @JdbcTypeCode(Types.CHAR) alinea el tipo JDBC con bpchar que reporta PostgreSQL,
    // evitando el error de validación de Hibernate en ddl-auto=validate.
    @Column(nullable = false, length = 3)
    @org.hibernate.annotations.JdbcTypeCode(java.sql.Types.CHAR)
    private String moneda = "USD";

    @Column(name = "iva_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal ivaPct = new BigDecimal("21");

    @Column(name = "forma_pago", columnDefinition = "text")
    private String formaPago;

    @Column(name = "plazo_entrega_dias")
    private Integer plazoEntregaDias;

    @Column(name = "lugar_entrega", length = 200)
    private String lugarEntrega;

    @Column(name = "validez_dias")
    private Integer validezDias;

    @Column(name = "condiciones_generales", columnDefinition = "text")
    private String condicionesGenerales;

    @Column(name = "leyenda_oc", columnDefinition = "text")
    private String leyendaOc;

    @Column(name = "nota_comercial", columnDefinition = "text")
    private String notaComercial;

    @Column(name = "bonificacion_general_pct", precision = 5, scale = 2)
    private BigDecimal bonificacionGeneralPct;

    @Column(name = "creado_at", nullable = false, updatable = false)
    private OffsetDateTime creadoAt;

    @Column(name = "actualizado_at", nullable = false)
    private OffsetDateTime actualizadoAt;

    @PrePersist
    protected void onCreate() {
        creadoAt = OffsetDateTime.now();
        actualizadoAt = OffsetDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        actualizadoAt = OffsetDateTime.now();
    }
}
