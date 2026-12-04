package ar.mirbla.cotizador.catalogo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Categoría comercial de primer nivel (sistemas, bombas, polímero, etc.).
 */
@Entity
@Table(name = "tipo_item")
@Getter
@Setter
public class TipoItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 50, unique = true)
    private String slug;

    @Column(length = 20)
    private String color;

    @Column(columnDefinition = "text")
    private String descripcion;

    /** Array de {key, label, tipo} que define los campos de los nodos de este tipo. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "schema_nodo", columnDefinition = "jsonb")
    private String schemaNodo = "[]";

    /** ID del TipoItem que se asigna a los nodos hijos (null = tipo hoja, sin hijos). */
    @Column(name = "tipo_hijo_id")
    private Integer tipoHijoId;

    @Column(nullable = false)
    private boolean activo = true;
}
