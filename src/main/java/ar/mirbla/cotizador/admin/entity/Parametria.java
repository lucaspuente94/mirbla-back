package ar.mirbla.cotizador.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * Configuración clave-valor del sistema.
 * Mapeada a la tabla {@code parametria}.
 */
@Entity
@Table(name = "parametria")
@Getter
@Setter
public class Parametria {

    @Id
    @Column(length = 100)
    private String clave;

    @Column(nullable = false, columnDefinition = "text")
    private String valor;

    @Column(length = 255)
    private String descripcion;

    @Column(name = "actualizado_at", nullable = false)
    private OffsetDateTime actualizadoAt;

    @Column(name = "actualizado_por")
    private Integer actualizadoPor;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        actualizadoAt = OffsetDateTime.now();
    }
}
