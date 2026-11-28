package ar.mirbla.cotizador.cotizacion.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;

/**
 * Registro inmutable de eventos sobre una cotización.
 * Tabla append-only: nunca se actualiza ni elimina.
 * Mapeada a la tabla {@code auditoria}.
 */
@Entity
@Table(name = "auditoria")
@Getter
@Setter
public class Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "cotizacion_id", nullable = false)
    private Integer cotizacionId;

    @Column(name = "usuario_id")
    private Integer usuarioId;

    @Column(nullable = false, length = 100)
    private String evento;

    @Column(name = "estado_anterior", length = 40)
    private String estadoAnterior;

    @Column(name = "estado_nuevo", length = 40)
    private String estadoNuevo;

    /** Datos adicionales del evento en JSON. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String detalle;

    @Column(name = "creado_at", nullable = false, updatable = false)
    private OffsetDateTime creadoAt;

    @PrePersist
    protected void onCreate() {
        creadoAt = OffsetDateTime.now();
    }
}
