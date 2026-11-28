package ar.mirbla.cotizador.catalogo.entity;

import java.io.Serializable;
import java.util.Objects;

/**
 * Clave compuesta de {@link PlantillaFamilia}.
 */
public class PlantillaFamiliaId implements Serializable {

    private String plantillaId;
    private String familiaId;

    public PlantillaFamiliaId() {}

    public PlantillaFamiliaId(String plantillaId, String familiaId) {
        this.plantillaId = plantillaId;
        this.familiaId = familiaId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlantillaFamiliaId that)) return false;
        return Objects.equals(plantillaId, that.plantillaId) && Objects.equals(familiaId, that.familiaId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(plantillaId, familiaId);
    }
}
