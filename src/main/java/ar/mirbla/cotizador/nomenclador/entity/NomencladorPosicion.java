package ar.mirbla.cotizador.nomenclador.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Posición del nomenclador de sistemas (P1..P16 del BT.0001). */
@Entity
@Table(name = "nomenclador_posicion")
@Getter
@Setter
public class NomencladorPosicion {

    public static final String SELECCION_UNICA = "unica";
    public static final String SELECCION_MULTIPLE = "multiple";

    @Id
    @Column(length = 10)
    private String id;

    @Column(nullable = false)
    private short numero;

    @Column(name = "nombre_clave", nullable = false, length = 50)
    private String nombreClave;

    @Column(nullable = false, length = 200)
    private String etiqueta;

    @Column(nullable = false, length = 10)
    private String seleccion = SELECCION_UNICA;

    @Column(nullable = false)
    private short orden = 0;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(nullable = false)
    private boolean obligatorio = false;
}
