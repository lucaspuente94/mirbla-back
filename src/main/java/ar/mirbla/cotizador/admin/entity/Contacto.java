package ar.mirbla.cotizador.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Persona de contacto dentro de un cliente.
 * Se adjunta a la cotización para el encabezado del PDF.
 * Mapeada a la tabla {@code contacto}.
 */
@Entity
@Table(name = "contacto")
@Getter
@Setter
public class Contacto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "cliente_id", nullable = false)
    private Integer clienteId;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(length = 200)
    private String email;

    @Column(length = 50)
    private String telefono;

    @Column(length = 100)
    private String cargo;
}
