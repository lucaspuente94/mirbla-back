package ar.mirbla.cotizador.nomenclador.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "nomenclador_subcodigo")
@Getter
@Setter
public class NomencladorSubcodigo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "lista_id", nullable = false)
    private Integer listaId;

    @Column(nullable = false, length = 50)
    private String codigo;

    @Column(name = "descripcion_corta", nullable = false, columnDefinition = "text")
    private String descripcionCorta;

    @Column(name = "descripcion_comercial", columnDefinition = "text")
    private String descripcionComercial;

    @Column(name = "valor_numerico")
    private Integer valorNumerico;

    @Column(nullable = false)
    private short orden = 0;

    @Column(nullable = false)
    private boolean activo = true;
}
