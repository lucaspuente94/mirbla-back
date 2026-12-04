package ar.mirbla.cotizador.catalogo.entity;

import java.io.Serializable;
import java.util.Objects;

public class PlantillaNodoId implements Serializable {

    private String plantillaId;
    private String nodoId;

    public PlantillaNodoId() {}

    public PlantillaNodoId(String plantillaId, String nodoId) {
        this.plantillaId = plantillaId;
        this.nodoId = nodoId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlantillaNodoId that)) return false;
        return Objects.equals(plantillaId, that.plantillaId) && Objects.equals(nodoId, that.nodoId);
    }

    @Override
    public int hashCode() { return Objects.hash(plantillaId, nodoId); }
}
