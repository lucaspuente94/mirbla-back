package ar.mirbla.cotizador.cotizacion.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Línea del documento de cotización; corresponde a un producto o servicio del catálogo.
 * Mapeada a la tabla {@code item}.
 */
@Entity
@Table(name = "item")
@Getter
@Setter
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "cotizacion_id", nullable = false)
    private Integer cotizacionId;

    @Column(nullable = false)
    private short orden;

    @Column(name = "numero_display", length = 20)
    private String numeroDisplay;

    /** {@code principal}, {@code alternativa_de}, {@code opcional}, etc. */
    @Column(nullable = false, length = 20)
    private String relacion = "principal";

    @Column(name = "item_padre_id")
    private Integer itemPadreId;

    @Column(name = "plantilla_id", length = 30)
    private String plantillaId;

    @Column(nullable = false)
    private short cantidad = 1;

    @Column(length = 100)
    private String tag;

    @Column(name = "detalle_puntual", length = 300)
    private String detallePuntual;

    @Column(name = "codigo_configuracion_generado", length = 200)
    private String codigoConfiguracionGenerado;

    @Column(name = "bomba_familia_id", length = 20)
    private String bombaFamiliaId;

    @Column(name = "bomba_modelo_id", length = 30)
    private String bombaModeloId;

    @Column(name = "bomba_golpes")
    private Integer bombaGolpes;

    @Column(name = "bomba_cabezal_codigo", length = 5)
    private String bombaCabezalCodigo;

    @Column(name = "creado_at", nullable = false, updatable = false)
    private OffsetDateTime creadoAt;

    @OneToMany(mappedBy = "itemId", cascade = CascadeType.ALL, orphanRemoval = true,
               fetch = FetchType.LAZY)
    @OrderBy("ejeId")
    private List<ItemOpcion> opciones = new ArrayList<>();

    @OneToMany(mappedBy = "itemId", cascade = CascadeType.ALL, orphanRemoval = true,
               fetch = FetchType.LAZY)
    @OrderBy("orden")
    private List<BloqueResuelto> bloquesResueltos = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        creadoAt = OffsetDateTime.now();
    }
}
