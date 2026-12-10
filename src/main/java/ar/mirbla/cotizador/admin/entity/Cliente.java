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

    @Column(length = 100)
    private String provincia;

    @Column(length = 100)
    private String pais;

    @Column(name = "condicion_iva", length = 30)
    private String condicionIva;

    @Column(name = "sitio_web", length = 200)
    private String sitioWeb;

    @Column(columnDefinition = "text")
    private String observaciones;

    @Column(nullable = false)
    private boolean activo = true;
}
