package ar.mirbla.cotizador.auth.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Blocklist de JWTs por {@code jti}. Los tokens cuyo {@code jti} aparece aquí
 * son inválidos independientemente de su fecha de expiración.
 */
@Entity
@Table(name = "refresh_token_revocado")
@Getter
@Setter
public class RefreshTokenRevocado {

    @Id
    @Column(columnDefinition = "uuid")
    private UUID jti;

    @Column(name = "usuario_id", nullable = false)
    private Integer usuarioId;

    @Column(name = "revocado_at", nullable = false)
    private OffsetDateTime revocadoAt;

    @PrePersist
    protected void onCreate() {
        if (revocadoAt == null) {
            revocadoAt = OffsetDateTime.now();
        }
    }
}
