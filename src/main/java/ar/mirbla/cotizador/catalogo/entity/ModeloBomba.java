package ar.mirbla.cotizador.catalogo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Modelo específico dentro de una familia de bomba.
 */
@Entity
@Table(name = "modelo_bomba")
@Getter
@Setter
public class ModeloBomba {

    @Id
    @Column(length = 30)
    private String id;

    @Column(name = "familia_id", nullable = false, length = 20)
    private String familiaId;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(name = "alta_presion", nullable = false)
    private boolean altaPresion = false;

    /** {ancho, profundidad, alto} en mm como JSON. */
    @Column(name = "dimensiones_mm", columnDefinition = "jsonb")
    private String dimensionesMm;

    @Column(name = "peso_kg", precision = 8, scale = 2)
    private BigDecimal pesoKg;

    @Column(name = "potencia_motor_kw", precision = 6, scale = 2)
    private BigDecimal potenciaMotorKw;

    @Column(nullable = false)
    private boolean activo = true;
}
