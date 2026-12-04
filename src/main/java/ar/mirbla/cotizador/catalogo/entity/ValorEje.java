package ar.mirbla.cotizador.catalogo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.Map;

/**
 * Valor posible de un eje de variación.
 * El ID sigue el patrón {@code eje_id:local_id} (ej. {@code cantidadBombas:1}).
 */
@Entity
@Table(name = "valor_eje")
@Getter
@Setter
public class ValorEje {

    @Id
    @Column(length = 100)
    private String id;

    @Column(name = "eje_id", nullable = false, length = 50)
    private String ejeId;

    @Column(nullable = false, length = 200)
    private String etiqueta;

    @Column(name = "codigo_corto", length = 20)
    private String codigoCorto;

    @Column(name = "texto_comercial", columnDefinition = "text")
    private String textoComercial;

    @Column(name = "texto_draft", nullable = false)
    private boolean textoDraft = false;

    @Column(name = "sub_codigo", length = 50)
    private String subCodigo;

    @Column(nullable = false)
    private short orden = 0;

    /** Condición de visibilidad: {"ejeId": "valorEjeId"}. Vacío = siempre visible. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private Map<String, String> condicion = new java.util.HashMap<>();

    @Column(nullable = false)
    private boolean activo = true;
}
