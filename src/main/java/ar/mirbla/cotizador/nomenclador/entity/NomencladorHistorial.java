package ar.mirbla.cotizador.nomenclador.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;

/** Registro append-only de cada cambio hecho al nomenclador. */
@Entity
@Table(name = "nomenclador_historial")
@Getter
@Setter
public class NomencladorHistorial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String entidad;

    @Column(name = "entidad_id", nullable = false, length = 160)
    private String entidadId;

    @Column(nullable = false, length = 20)
    private String accion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String antes;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String despues;

    @Column(nullable = false, length = 200)
    private String usuario;

    @Column(nullable = false, updatable = false)
    private OffsetDateTime fecha;

    @PrePersist
    protected void onCreate() {
        fecha = OffsetDateTime.now();
    }
}
