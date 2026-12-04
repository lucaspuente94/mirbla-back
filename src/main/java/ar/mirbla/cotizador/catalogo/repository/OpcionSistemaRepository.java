package ar.mirbla.cotizador.catalogo.repository;

import ar.mirbla.cotizador.catalogo.entity.OpcionSistema;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OpcionSistemaRepository extends JpaRepository<OpcionSistema, String> {

    List<OpcionSistema> findByActivoTrueOrderByPosicionAscNivelAscOrdenAsc();

    List<OpcionSistema> findByPadreIdAndActivoTrue(String padreId);

    List<OpcionSistema> findByActivoTrue();
}
