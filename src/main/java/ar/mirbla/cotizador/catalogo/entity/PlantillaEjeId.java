package ar.mirbla.cotizador.catalogo.entity;

import java.io.Serializable;
import java.util.Objects;

/**
 * Clave compuesta de {@link PlantillaEje}.
 */
public class PlantillaEjeId implements Serializable {

    private String plantillaId;
    private String ejeId;

    public PlantillaEjeId() {}

    public PlantillaEjeId(String plantillaId, String ejeId) {
        this.plantillaId = plantillaId;
        this.ejeId = ejeId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlantillaEjeId that)) return false;
        return Objects.equals(plantillaId, that.plantillaId) && Objects.equals(ejeId, that.ejeId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(plantillaId, ejeId);
    }
}
