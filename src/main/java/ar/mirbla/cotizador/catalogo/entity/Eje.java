package ar.mirbla.cotizador.catalogo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Eje de variación del catálogo. Cada eje representa una dimensión de configuración
 * (material, área, tanque, etc.). Los IDs siguen la convención camelCase.
 */
@Entity
@Table(name = "eje")
@Getter
@Setter
public class Eje {

    @Id
    @Column(length = 50)
    private String id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(columnDefinition = "text")
    private String descripcion;

    @Column(nullable = false)
    private boolean requerido = false;

    @Column(name = "posicion_nomenclador")
    private Short posicionNomenclador;

    @Column(name = "valor_default_id", length = 100)
    private String valorDefaultId;

    @Column(nullable = false)
    private boolean activo = true;
}
