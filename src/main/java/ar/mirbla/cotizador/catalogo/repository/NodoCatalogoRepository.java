package ar.mirbla.cotizador.catalogo.repository;

import ar.mirbla.cotizador.catalogo.entity.NodoCatalogo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface NodoCatalogoRepository extends JpaRepository<NodoCatalogo, String> {

    List<NodoCatalogo> findByActivoTrue();

    List<NodoCatalogo> findByPadreIdIsNullAndActivoTrue();

    List<NodoCatalogo> findByPadreIdAndActivoTrue(String padreId);

    @Query("SELECT COUNT(n) > 0 FROM NodoCatalogo n WHERE n.padreId = :padreId AND n.activo = true")
    boolean tieneHijosActivos(String padreId);
}
