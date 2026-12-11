package ar.mirbla.cotizador.catalogo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Plantilla de ítem del catálogo. Define la estructura técnica de cada tipo de producto:
 * ejes aplicables, bloques de descripción, familias de bomba permitidas y fórmulas de texto.
 */
@Entity
@Table(name = "plantilla_sistema")
@Getter
@Setter
public class PlantillaSistema {

    @Id
    @Column(length = 30)
    private String id;

    @Column(name = "tipo_item_id", nullable = false)
    private Integer tipoItemId;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(columnDefinition = "text")
    private String descripcion;

    @Column(name = "requiere_bomba", nullable = false)
    private boolean requiereBomba = false;

    @Column(name = "svg_key", length = 50)
    private String svgKey;

    /** Fórmula con placeholders {sistemaCodigo}, {bomba}, etc. para el título del ítem. */
    @Column(name = "formula_titulo", columnDefinition = "text")
    private String formulaTitulo;

    /** Fórmula para armar el código de configuración (nomenclador). */
    @Column(name = "formula_codigo_config", columnDefinition = "text")
    private String formulaCodigoConfig;

    /** Fórmula para el párrafo introductorio del ítem. */
    @Column(name = "formula_intro", columnDefinition = "text")
    private String formulaIntro;

    /** Datos fijos del ítem: {ancho, profundidad, alto, peso, presionSuccionBar}. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "campos_adicionales", columnDefinition = "jsonb")
    private String camposAdicionales = "{}";

    @Column(name = "soporta_equipos", nullable = false)
    private boolean soportaEquipos = false;

    /** true: el ítem se configura con las posiciones del nomenclador de sistemas. */
    @Column(name = "usa_nomenclador", nullable = false)
    private boolean usaNomenclador = false;

    @Column(nullable = false)
    private boolean mandatorio = false;

    @Column(nullable = false)
    private boolean activo = true;
}
