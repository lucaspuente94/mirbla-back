package ar.mirbla.cotizador.nomenclador.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Lista de sub-códigos que comparten varios códigos (ej. tipo de cañería para M1, M2 y M3). */
@Entity
@Table(name = "nomenclador_lista_sub")
@Getter
@Setter
public class NomencladorListaSub {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100)
    private String nombre;
}
