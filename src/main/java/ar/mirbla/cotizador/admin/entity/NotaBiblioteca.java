package ar.mirbla.cotizador.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Texto reutilizable para cláusulas de aclaración o desvío técnico.
 * Mapeada a la tabla {@code nota_biblioteca}.
 */
@Entity
@Table(name = "nota_biblioteca")
@Getter
@Setter
public class NotaBiblioteca {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(nullable = false, columnDefinition = "text")
    private String texto;

    /** {@code aclaracion} o {@code desvio}; puede ser null. */
    @Column(length = 20)
    private String tipo;

    @Column(nullable = false)
    private boolean activo = true;
}
