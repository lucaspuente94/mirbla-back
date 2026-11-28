package ar.mirbla.cotizador.catalogo.entity;

import java.io.Serializable;
import java.util.Objects;

/**
 * Clave compuesta de {@link PlantillaBloque}.
 */
public class PlantillaBloqueId implements Serializable {

    private String plantillaId;
    private String bloqueId;

    public PlantillaBloqueId() {}

    public PlantillaBloqueId(String plantillaId, String bloqueId) {
        this.plantillaId = plantillaId;
        this.bloqueId = bloqueId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlantillaBloqueId that)) return false;
        return Objects.equals(plantillaId, that.plantillaId) && Objects.equals(bloqueId, that.bloqueId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(plantillaId, bloqueId);
    }
}
