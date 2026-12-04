package ar.mirbla.cotizador.nomenclador.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Código de una posición. El id ({@code P1.SQS}) es el que guardan los ítems cotizados. */
@Entity
@Table(name = "nomenclador_codigo")
@Getter
@Setter
public class NomencladorCodigo {

    @Id
    @Column(length = 100)
    private String id;

    @Column(name = "posicion_id", nullable = false, length = 10)
    private String posicionId;

    @Column(nullable = false, length = 50)
    private String codigo;

    @Column(name = "descripcion_corta", nullable = false, columnDefinition = "text")
    private String descripcionCorta;

    @Column(name = "descripcion_comercial", columnDefinition = "text")
    private String descripcionComercial;

    @Column(name = "valor_numerico")
    private Integer valorNumerico;

    @Column(name = "lista_sub_id")
    private Integer listaSubId;

    @Column(nullable = false)
    private short orden = 0;

    @Column(nullable = false)
    private boolean activo = true;
}
