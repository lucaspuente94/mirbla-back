package ar.mirbla.cotizador.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Empresa que contrata a Mirbla (emite la orden de compra).
 * Mapeada a la tabla {@code cliente}.
 */
@Entity
@Table(name = "cliente")
@Getter
@Setter
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "razon_social", nullable = false, length = 200)
    private String razonSocial;

    @Column(length = 20)
    private String cuit;

    @Column(length = 200)
    private String email;

    @Column(length = 50)
    private String telefono;

    @Column(length = 100)
    private String ciudad;

    @Column(columnDefinition = "text")
    private String direccion;

    @Column(nullable = false)
    private boolean activo = true;
}
