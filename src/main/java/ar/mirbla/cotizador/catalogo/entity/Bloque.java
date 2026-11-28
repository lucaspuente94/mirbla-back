package ar.mirbla.cotizador.catalogo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Unidad reutilizable de texto en el documento técnico.
 * Cada bloque tiene variantes condicionales ({@link VarianteBloque}).
 */
@Entity
@Table(name = "bloque")
@Getter
@Setter
public class Bloque {

    @Id
    @Column(length = 50)
    private String id;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(name = "tipo_bloque", nullable = false, length = 20)
    private String tipoBloque = "parrafo";

    /**
     * Si es {@code "familia"}, el contenido se genera dinámicamente
     * a partir de los datos de la familia_bomba seleccionada.
     */
    @Column(length = 30)
    private String especial;

    @Column(name = "orden_sugerido")
    private Short ordenSugerido;

    @Column(nullable = false)
    private boolean activo = true;
}
