package ar.mirbla.cotizador.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Empresa propietaria del proceso/instalación.
 * Puede diferir del cliente que compra.
 * Mapeada a la tabla {@code cliente_final}.
 */
@Entity
@Table(name = "cliente_final")
@Getter
@Setter
public class ClienteFinal {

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
