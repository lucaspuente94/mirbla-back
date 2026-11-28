package ar.mirbla.cotizador.catalogo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Bloques que componen cada plantilla, con su posición y si están activos por defecto.
 */
@Entity
@Table(name = "plantilla_bloque")
@IdClass(PlantillaBloqueId.class)
@Getter
@Setter
public class PlantillaBloque {

    @Id
    @Column(name = "plantilla_id", length = 30)
    private String plantillaId;

    @Id
    @Column(name = "bloque_id", length = 50)
    private String bloqueId;

    @Column(nullable = false)
    private short orden;

    @Column(name = "incluido_default", nullable = false)
    private boolean incluidoDefault = true;
}
