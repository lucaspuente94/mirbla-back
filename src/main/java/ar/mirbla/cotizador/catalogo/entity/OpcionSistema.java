package ar.mirbla.cotizador.catalogo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Nodo del árbol de opciones del nomenclador (posición → código → sub-código).
 * Reemplaza la combinación eje+valor_eje para el catálogo nomenclador.
 */
@Entity
@Table(name = "opcion_sistema")
@Getter
@Setter
public class OpcionSistema {

    /** ID jerárquico: "P1" / "P1.SQS" / "P3.M2.TS6" */
    @Id
    @Column(length = 100)
    private String id;

    /** Padre en el árbol; NULL para los 16 nodos raíz (posición). */
    @Column(name = "padre_id", length = 100)
    private String padreId;

    /** Número de posición 1-16. */
    @Column(nullable = false)
    private short posicion;

    /** 1 = raíz/posición, 2 = código, 3 = sub-código. */
    @Column(nullable = false)
    private short nivel;

    /**
     * Solo en nivel=1; nombre del eje equivalente para el contexto del resolver.
     * Permite que las fórmulas de la plantilla sigan usando {cantidadBombas.codigo}, etc.
     */
    @Column(name = "nombre_clave", length = 50)
    private String nombreClave;

    /** Código corto: "SQS", "M1", "TS6", "FL", "50", etc. */
    @Column(nullable = false, length = 50)
    private String codigo;

    /** Etiqueta visible en el configurador. */
    @Column(nullable = false, length = 300)
    private String etiqueta;

    /** Texto completo para el PDF. NULL para nodos intermedios que solo agrupan. */
    @Column(name = "texto_pdf", columnDefinition = "text")
    private String textoPdf;

    /**
     * Para nodos con significado numérico: nBombas en P1 (SQS=1, SQD=2),
     * litros en P8 (TQ1000→1000), sub-código FL en P5 (50/150/250/500).
     */
    @Column(name = "valor_numerico")
    private Integer valorNumerico;

    @Column(nullable = false)
    private short orden = 0;

    @Column(nullable = false)
    private boolean activo = true;
}
