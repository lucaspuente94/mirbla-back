package ar.mirbla.cotizador.catalogo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Nodo genérico del árbol del catálogo. Reemplaza FamiliaBomba y ModeloBomba.
 * La estructura de campos está definida por TipoItem.schemaNodo.
 */
@Entity
@Table(name = "nodo_catalogo")
@Getter
@Setter
public class NodoCatalogo {

    @Id
    @Column(length = 50)
    private String id;

    @Column(name = "tipo_item_id", nullable = false)
    private Integer tipoItemId;

    /** null para nodos raíz (ex-familias); apunta al padre para nodos hijos (ex-modelos). */
    @Column(name = "padre_id", length = 50)
    private String padreId;

    @Column(nullable = false, length = 150)
    private String nombre;

    /** Mapa de valores según el schema_nodo del tipo. Claves = campo.key. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String campos;

    @Column(nullable = false)
    private boolean activo = true;
}
