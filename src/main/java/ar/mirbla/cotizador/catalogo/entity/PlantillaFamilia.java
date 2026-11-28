package ar.mirbla.cotizador.catalogo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Relación N:N entre plantilla de sistema y familia de bomba.
 */
@Entity
@Table(name = "plantilla_familia")
@IdClass(PlantillaFamiliaId.class)
@Getter
@Setter
public class PlantillaFamilia {

    @Id
    @Column(name = "plantilla_id", length = 30)
    private String plantillaId;

    @Id
    @Column(name = "familia_id", length = 20)
    private String familiaId;
}
