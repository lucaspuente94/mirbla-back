package ar.mirbla.cotizador.catalogo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Ejes de variación que aplican a cada plantilla, con su valor default específico y orden.
 */
@Entity
@Table(name = "plantilla_eje")
@IdClass(PlantillaEjeId.class)
@Getter
@Setter
public class PlantillaEje {

    @Id
    @Column(name = "plantilla_id", length = 30)
    private String plantillaId;

    @Id
    @Column(name = "eje_id", length = 50)
    private String ejeId;

    @Column(name = "default_valor_id", length = 100)
    private String defaultValorId;

    @Column(nullable = false)
    private short orden = 0;
}
