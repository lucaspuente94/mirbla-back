package ar.mirbla.cotizador.nomenclador.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.List;

/**
 * Regla de aplicabilidad entre posiciones: el objetivo (posición, código o sub-código)
 * aplica solo si, o no aplica si, {@code posicionId} tiene alguno de {@code codigos}.
 */
@Entity
@Table(name = "nomenclador_regla")
@Getter
@Setter
public class NomencladorRegla {

    public static final String SOLO_SI = "solo_si";
    public static final String NO_SI = "no_si";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 160)
    private String objetivo;

    @Column(nullable = false, length = 10)
    private String tipo;

    @Column(name = "posicion_id", nullable = false, length = 10)
    private String posicionId;

    /** Vacío = cualquier selección en la posición. "FL.150" apunta a un sub-código. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private List<String> codigos = new ArrayList<>();

    @Column(length = 300)
    private String nota;
}
