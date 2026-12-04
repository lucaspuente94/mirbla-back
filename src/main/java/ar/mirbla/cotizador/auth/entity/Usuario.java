package ar.mirbla.cotizador.auth.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Entidad JPA mapeada a la tabla {@code usuario}.
 * Contiene los datos de autenticación y rol de los usuarios internos del sistema.
 */
@Entity
@Table(name = "usuario")
@Getter
@Setter
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, unique = true, length = 200)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "usuario_roles", joinColumns = @JoinColumn(name = "usuario_id"))
    @Column(name = "rol", length = 20)
    @Enumerated(EnumType.STRING)
    private Set<Rol> roles = new HashSet<>();

    public boolean hasRol(Rol rol) {
        return roles != null && roles.contains(rol);
    }

    /** Reemplaza el conjunto de roles por uno solo. Útil en tests y creación de usuarios simples. */
    public void setRol(Rol rol) {
        this.roles = new HashSet<>(Set.of(rol));
    }

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "password_temporal", nullable = false)
    private boolean passwordTemporal = false;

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
