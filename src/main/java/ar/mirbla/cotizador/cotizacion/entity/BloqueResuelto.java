package ar.mirbla.cotizador.cotizacion.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;

/**
 * Snapshot del bloque evaluado para un ítem.
 * El texto resuelto tiene todos los placeholders reemplazados.
 * Mapeada a la tabla {@code bloque_resuelto}.
 */
@Entity
@Table(name = "bloque_resuelto")
@Getter
@Setter
public class BloqueResuelto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "item_id", nullable = false)
    private Integer itemId;

    @Column(name = "bloque_id", nullable = false, length = 50)
    private String bloqueId;

    @Column(length = 300)
    private String titulo;

    @Column(nullable = false)
    private short orden;

    @Column(nullable = false)
    private boolean incluido = true;

    @Column(name = "texto_resuelto", columnDefinition = "text")
    private String textoResuelto;

    @Column(name = "detalle_puntual", length = 300)
    private String detallePuntual;

    /** JSON: {confirmar: bool, importante: bool, desvio: bool} */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String flags = "{}";

    @Column(name = "snapshot_at")
    private OffsetDateTime snapshotAt;

    @Column(name = "texto_editado", columnDefinition = "text")
    private String textoEditado;
}
