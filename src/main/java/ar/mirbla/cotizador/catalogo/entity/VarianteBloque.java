package ar.mirbla.cotizador.catalogo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Versión condicional de un bloque. La condición usa el patrón
 * {@code {eje_id: "local_id"}}. La primera variante cuya condición
 * sea subconjunto de las opciones del ítem gana.
 * Una variante sin condición ({@code {}}) es el default.
 */
@Entity
@Table(name = "variante_bloque")
@Getter
@Setter
public class VarianteBloque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "bloque_id", nullable = false, length = 50)
    private String bloqueId;

    /**
     * Condición de activación: JSON {@code {"eje_id": "local_id", ...}}.
     * Mapeado como String; parseado por Jackson en el servicio.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private String condicion = "{}";

    /** Array JSON de strings: párrafos del bloque. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private String parrafos = "[]";

    /** Array JSON de {n, t, flags?}: viñetas del bloque. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private String bullets = "[]";

    @Column(nullable = false)
    private boolean omitir = false;

    @Column(name = "flag_a_confirmar", nullable = false)
    private boolean flagAConfirmar = false;

    @Column(name = "flag_nota_importante", nullable = false)
    private boolean flagNotaImportante = false;

    @Column(name = "flag_desvio", nullable = false)
    private boolean flagDesvio = false;

    @Column(nullable = false)
    private short orden = 0;
}
