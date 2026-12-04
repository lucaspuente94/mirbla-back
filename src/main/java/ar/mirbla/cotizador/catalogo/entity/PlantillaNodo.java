package ar.mirbla.cotizador.catalogo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Asociación plantilla ↔ nodo raíz permitido. Reemplaza PlantillaFamilia. */
@Entity
@Table(name = "plantilla_nodo")
@Getter
@Setter
@IdClass(PlantillaNodoId.class)
public class PlantillaNodo {

    @Id
    @Column(name = "plantilla_id", length = 30)
    private String plantillaId;

    @Id
    @Column(name = "nodo_id", length = 50)
    private String nodoId;
}
