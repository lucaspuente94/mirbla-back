package ar.mirbla.cotizador.cotizacion.entity;

import ar.mirbla.cotizador.auth.entity.Usuario;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Documento central del flujo de ventas.
 * Recorre el workflow: borrador_tecnico → pendiente_precio → en_proceso_comercial
 * → en_revision → lista_para_generar → generada.
 */
@Entity
@Table(name = "cotizacion")
@Getter
@Setter
public class Cotizacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "referencia_interna", length = 50)
    private String referenciaInterna;

    @Column(name = "pr_numero", length = 50)
    private String prNumero;

    @Column(nullable = false)
    private short revision = 1;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(length = 100)
    private String ciudad;

    /** Estado del workflow; validado por CHECK en BD. */
    @Column(nullable = false, length = 40)
    private String estado = "borrador_tecnico";

    @Column(name = "tipo_propuesta", nullable = false, length = 20)
    private String tipoPropuesta = "firme";

    @Column(nullable = false, length = 30)
    private String alcance = "solo_tecnica";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "creado_por", nullable = false)
    private Usuario creadoPor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asignado_a")
    private Usuario asignadoA;

    /** FK a cliente; mapeado como Integer para evitar dependencia circular con la entidad admin. */
    @Column(name = "cliente_id")
    private Integer clienteId;

    @Column(name = "cliente_final_id")
    private Integer clienteFinalId;

    @Column(name = "contacto_id")
    private Integer contactoId;

    @Column(length = 150)
    private String contacto;

    @Column(length = 200)
    private String proyecto;

    @Column(name = "intro_generada", columnDefinition = "text")
    private String introGenerada;

    @Column(name = "texto_puente_generado", columnDefinition = "text")
    private String textoPuenteGenerado;

    @Column(name = "garantia_incluida", nullable = false)
    private boolean garantiaIncluida = true;

    @Column(name = "garantia_manual", nullable = false)
    private boolean garantiaManual = false;

    @Column(name = "unidad_presion", nullable = false, length = 10)
    private String unidadPresion = "bar";

    @Column(name = "unidad_caudal", nullable = false, length = 10)
    private String unidadCaudal = "lh";

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<Map<String, Object>> condiciones = new ArrayList<>();

    @Column(name = "intro_editada", columnDefinition = "text")
    private String introEditada;

    @Column(name = "texto_puente_editado", columnDefinition = "text")
    private String textoPuenteEditado;

    @Column(name = "motivo_devolucion", columnDefinition = "text")
    private String motivoDevolucion;

    @Column(name = "pdf_tecnico_generado")
    private String pdfTecnicoGenerado;

    @Column(name = "pdf_comercial_generado")
    private String pdfComercialGenerado;

    @Column(name = "snapshot_generado_at")
    private OffsetDateTime snapshotGeneradoAt;

    @Column(name = "creado_at", nullable = false, updatable = false)
    private OffsetDateTime creadoAt;

    @Column(name = "actualizado_at", nullable = false)
    private OffsetDateTime actualizadoAt;

    @PrePersist
    protected void onCreate() {
        creadoAt = OffsetDateTime.now();
        actualizadoAt = OffsetDateTime.now();
        if (fecha == null) {
            fecha = LocalDate.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        actualizadoAt = OffsetDateTime.now();
    }
}
