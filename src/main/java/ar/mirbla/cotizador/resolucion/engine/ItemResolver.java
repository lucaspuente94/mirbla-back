package ar.mirbla.cotizador.resolucion.engine;

import ar.mirbla.cotizador.catalogo.dto.*;
import ar.mirbla.cotizador.resolucion.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Motor de resolución de ítems. Traduce directamente la lógica de
 * {@code demo/src/domain/resolver.js}.
 *
 * <p>Recibe los datos de catálogo ya cargados (plantilla, ejes con valores,
 * bloques con variantes, familias de bomba) y produce un {@link ItemResueltoDto}
 * con todos los placeholders reemplazados.
 *
 * <p>Esta clase es un plain object — no tiene dependencias de Spring.
 * Se instancia por petición en {@link ar.mirbla.cotizador.resolucion.service.ResolucionService}.
 */
public class ItemResolver {

    private static final Logger log = LoggerFactory.getLogger(ItemResolver.class);

    private final PlantillaDto plantilla;
    private final Map<String, EjeDto> ejesPorId;
    private final Map<String, ValorEjeDto> valoresPorId;
    private final Map<String, BloqueDto> bloquesPorId;
    private final Map<String, FamiliaBombaDto> familiasPorId;
    private final PlaceholderEngine placeholderEngine;
    private final UnidadesConverter unidadesConverter;

    /**
     * @param plantilla       plantilla del ítem a resolver
     * @param ejes            todos los ejes del catálogo
     * @param bloques         todos los bloques del catálogo
     * @param familias        todas las familias de bomba del catálogo
     */
    public ItemResolver(
            PlantillaDto plantilla,
            List<EjeDto> ejes,
            List<BloqueDto> bloques,
            List<FamiliaBombaDto> familias
    ) {
        this.plantilla = plantilla;
        this.ejesPorId = ejes.stream().collect(Collectors.toMap(EjeDto::id, e -> e));
        this.valoresPorId = ejes.stream()
                .flatMap(e -> e.valores().stream())
                .collect(Collectors.toMap(ValorEjeDto::id, v -> v));
        this.bloquesPorId = bloques.stream().collect(Collectors.toMap(BloqueDto::id, b -> b));
        this.familiasPorId = familias.stream().collect(Collectors.toMap(FamiliaBombaDto::id, f -> f));
        this.placeholderEngine = new PlaceholderEngine();
        this.unidadesConverter = new UnidadesConverter();
    }

    /**
     * Resuelve un ítem con las opciones dadas.
     *
     * @param input opciones del ítem, bomba seleccionada y unidades
     * @param etiqueta etiqueta de numeración (ej. "ITEM 1")
     * @return ítem con texto completamente resuelto
     */
    public ItemResueltoDto resolver(ItemResolverInputDto input, String etiqueta) {
        if (!plantilla.id().equals(input.plantillaId())) {
            throw new IllegalArgumentException("Plantilla mismatch: esperada " + plantilla.id()
                    + ", recibida " + input.plantillaId());
        }

        Map<String, String> opciones = input.opciones() != null ? input.opciones() : Map.of();
        UnidadesDto unidades = input.unidades() != null ? input.unidades() : UnidadesDto.defaults();

        // 1. Armar contexto
        Map<String, Object> ctx = armarContexto(opciones, input.bomba(), unidades,
                input.camposAdicionales());

        // 2. Resolver código de configuración (se agrega al contexto)
        String codigo = resolverFormula(plantilla.formulaCodigoConfig(), ctx);
        ctx.put("codigo", codigo);

        // 3. Resolver título e intro
        String titulo = resolverFormula(plantilla.formulaTitulo(), ctx).trim().replaceAll("\\s+", " ");
        String intro = plantilla.formulaIntro() != null
                ? resolverFormula(plantilla.formulaIntro(), ctx) : "";

        // 4. Resolver bloques
        List<BloqueResueltoDto> bloquesResueltos = plantilla.bloques().stream()
                .map(bloqueId -> bloquesPorId.get(bloqueId))
                .filter(Objects::nonNull)
                .map(bloque -> resolverBloque(bloque, opciones, ctx, input.bomba()))
                .filter(Objects::nonNull)
                .toList();

        // 5. Resolver bomba seleccionada si existe
        BombaResueltaDto bombaResuelta = resolverBomba(input.bomba());

        return new ItemResueltoDto(etiqueta, titulo, codigo, intro, bloquesResueltos, bombaResuelta);
    }

    // ── contexto ────────────────────────────────────────────────────────────

    /**
     * Construye el contexto de resolución con todos los valores derivados.
     * Equivale a {@code contextoItem()} en resolver.js.
     */
    private Map<String, Object> armarContexto(
            Map<String, String> opciones,
            BombaSeleccionadaDto bomba,
            UnidadesDto unidades,
            Map<String, Object> camposAdicionales
    ) {
        Map<String, Object> ctx = new HashMap<>();

        // Datos fijos de la plantilla (ancho, profundidad, alto, etc.)
        if (plantilla.camposAdicionales() != null) {
            ctx.putAll(plantilla.camposAdicionales());
        }
        // Campos adicionales del ítem (sobreescriben)
        if (camposAdicionales != null) {
            ctx.putAll(camposAdicionales);
        }

        // Ejes: agregar el ValorEjeDto completo + el id local como valor directo
        for (Map.Entry<String, String> entry : opciones.entrySet()) {
            String ejeId = entry.getKey();
            String valorId = entry.getValue();
            // La clave completa es "ejeId:valorLocalId"
            String valorIdCompleto = valorId.contains(":") ? valorId : ejeId + ":" + valorId;
            ValorEjeDto valor = valoresPorId.get(valorIdCompleto);
            if (valor == null) {
                // Intentar buscar por id local directamente
                String idLocal = valorId;
                valor = valoresPorId.get(valorIdCompleto);
            }
            // Poner el valor como mapa de propiedades para acceso {eje.campo}
            if (valor != null) {
                Map<String, Object> valorMap = valorToMap(valor);
                ctx.put(ejeId, valorMap);
            } else {
                // Valor no encontrado, poner el id como string
                ctx.put(ejeId, valorId);
            }
        }

        // Datos de bomba
        FamiliaBombaDto familia = bomba != null ? familiasPorId.get(bomba.familiaId()) : null;
        TablaDesempenoDto filaDesempeno = buscarFilaDesempeno(bomba, familia);

        ctx.put("familia", familia != null ? familiaToMap(familia) : null);
        ctx.put("bomba", bomba != null ? codigoBomba(bomba) : "");

        String motorEstandar = familia != null && familia.motorEstandar() != null
                ? familia.motorEstandar()
                : "Motor trifásico estándar IP55";
        ctx.put("motorEstandar", motorEstandar);

        if (filaDesempeno != null) {
            ctx.put("caudalMax", unidadesConverter.caudalToString(filaDesempeno.caudalMaxLh(), unidades.caudal()));
            ctx.put("caudalMin", unidadesConverter.caudalToString(filaDesempeno.caudalMinLh(), unidades.caudal()));
            ctx.put("presionMax", unidadesConverter.presionToString(filaDesempeno.presionMaxBar(), unidades.presion()));
            ctx.put("golpes", filaDesempeno.golpesPorMinuto() + " gpm");
            String materialCabezal = familia != null
                    ? resolverMaterialCabezal(filaDesempeno.cabezalCodigo(), familia)
                    : filaDesempeno.cabezalCodigo();
            ctx.put("materialCabezal", materialCabezal);
        } else {
            ctx.put("caudalMax", "—");
            ctx.put("caudalMin", "—");
            ctx.put("presionMax", "—");
            ctx.put("golpes", "—");
            ctx.put("materialCabezal", "—");
        }

        // Valores derivados
        int nBombas = getIntOpciones(opciones, "cantidadBombas", 1);
        ctx.put("cantidadBombas", nBombas);

        // sistemaCodigo: buscar en la opción cantidadBombas el código
        String sistemaCodigo = getValorCodigo(opciones, "cantidadBombas", nBombas == 2 ? "SQD" : "SQS");
        ctx.put("sistemaCodigo", sistemaCodigo);

        ctx.put("cantidadBombasDescripcion", nBombas == 2 ? "dual" : "simple");
        ctx.put("cantidadBombasTexto", nBombas == 2
                ? "una bomba activa y una en stand-by"
                : "una bomba activa");
        ctx.put("cantidadValvulasSuccion", nBombas == 2 ? 5 : 4);
        ctx.put("cantidadValvulasImpulsion", nBombas == 2 ? 2 : 1);
        ctx.put("valvulasBombaTexto", nBombas == 2
                ? "Dos más instaladas antes de cada bomba para aislarlas en caso de reparación"
                : "Una última antes de la bomba para aislarla en caso de reparación");

        // litrosTanque: desde el valor del eje tanque
        int litros = getLitrosTanque(opciones);
        ctx.put("litrosTanque", litros);
        ctx.put("litrosBatea", (int) Math.round(litros * 1.2));

        // presionSuccion
        double presionSuccionBar = getDoubleFromMap(plantilla.camposAdicionales(), "presionSuccionBar", 10.0);
        ctx.put("presionSuccion", unidadesConverter.presionToString(
                BigDecimal.valueOf(presionSuccionBar), unidades.presion()));

        // presionImpulsion: desde clasePresion
        ctx.put("presionImpulsion", resolverPresionImpulsion(opciones, unidades));

        return ctx;
    }

    // ── resolución de bloques ───────────────────────────────────────────────

    private BloqueResueltoDto resolverBloque(
            BloqueDto bloque,
            Map<String, String> opciones,
            Map<String, Object> ctx,
            BombaSeleccionadaDto bomba
    ) {
        // Bloque especial "familia": contenido generado dinámicamente
        if ("familia".equals(bloque.especial())) {
            return resolverBloqueEspecialFamilia(bloque, bomba, ctx);
        }

        // Buscar primera variante cuya condición matchea
        VarianteBloqueDto variante = elegirVariante(bloque, opciones);
        if (variante == null || variante.omitir()) {
            return null; // bloque excluido
        }

        List<String> parrafos = variante.parrafos().stream()
                .map(p -> placeholderEngine.resolverPermisivo(p, ctx))
                .toList();

        List<Map<String, Object>> bullets = variante.bullets().stream()
                .map(b -> resolverBullet(b, ctx))
                .toList();

        return new BloqueResueltoDto(
                bloque.id(),
                bloque.titulo(),
                true,
                parrafos,
                bullets,
                variante.flagAConfirmar(),
                variante.flagNotaImportante(),
                variante.flagDesvio(),
                null
        );
    }

    private BloqueResueltoDto resolverBloqueEspecialFamilia(
            BloqueDto bloque,
            BombaSeleccionadaDto bomba,
            Map<String, Object> ctx
    ) {
        if (bomba == null) return null;
        FamiliaBombaDto familia = familiasPorId.get(bomba.familiaId());
        if (familia == null) return null;

        String codigo = codigoBomba(bomba);
        String nombreFamilia = familia.nombre().toUpperCase();
        String tituloBloque = nombreFamilia + (codigo != null && !codigo.isBlank()
                ? " – MODELO " + codigo : "");

        List<String> parrafos = new ArrayList<>(familia.parrafoEstandar() != null
                ? familia.parrafoEstandar() : List.of());

        // Bullets: características fijas + esquema de pintura
        List<Map<String, Object>> bullets = new ArrayList<>();
        if (familia.caracteristicasFijas() != null) {
            int n = 1;
            for (String c : familia.caracteristicasFijas()) {
                bullets.add(Map.of("n", n++, "t", c));
            }
        }

        return new BloqueResueltoDto(
                bloque.id(),
                tituloBloque,
                true,
                parrafos,
                bullets,
                false, false, false, null
        );
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    /**
     * Elige la primera variante cuya condición es subconjunto de las opciones del ítem.
     * Una variante sin condición ({}) es el default y siempre matchea.
     */
    private VarianteBloqueDto elegirVariante(BloqueDto bloque, Map<String, String> opciones) {
        if (bloque.variantes() == null || bloque.variantes().isEmpty()) return null;
        for (VarianteBloqueDto v : bloque.variantes()) {
            if (matchea(v.condicion(), opciones)) return v;
        }
        return null;
    }

    /**
     * Verifica si la condición es subconjunto de las opciones.
     * condicion = {"materialLinea": "PP"} matchea si opciones["materialLinea"] == "PP"
     * o si opciones["materialLinea"] contiene "PP" como suffix después del ":".
     */
    private boolean matchea(Map<String, String> condicion, Map<String, String> opciones) {
        if (condicion == null || condicion.isEmpty()) return true;
        for (Map.Entry<String, String> entry : condicion.entrySet()) {
            String ejeId = entry.getKey();
            String valorRequerido = entry.getValue();
            String valorActual = opciones.getOrDefault(ejeId, "");
            // El valor en opciones puede ser "localId" o "ejeId:localId"
            String localId = valorActual.contains(":") ? valorActual.substring(valorActual.indexOf(':') + 1) : valorActual;
            if (!valorRequerido.equals(valorActual) && !valorRequerido.equals(localId)) {
                return false;
            }
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> resolverBullet(Map<String, Object> bullet, Map<String, Object> ctx) {
        Map<String, Object> resolved = new HashMap<>(bullet);
        if (bullet.containsKey("t")) {
            String texto = String.valueOf(bullet.get("t"));
            resolved.put("t", placeholderEngine.resolverPermisivo(texto, ctx));
        }
        return resolved;
    }

    private String resolverFormula(String formula, Map<String, Object> ctx) {
        if (formula == null || formula.isBlank()) return "";
        return placeholderEngine.resolverPermisivo(formula, ctx);
    }

    private Map<String, Object> valorToMap(ValorEjeDto v) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", v.id());
        m.put("ejeId", v.ejeId());
        m.put("etiqueta", v.etiqueta());
        m.put("codigo", v.codigoCorto());    // {eje.codigo}
        m.put("codigoCorto", v.codigoCorto());
        m.put("titulo", v.etiqueta());        // {eje.titulo}
        m.put("corto", v.codigoCorto());      // {materialTanque.corto}
        m.put("textoComercial", v.textoComercial());
        // Extraer el local_id (parte después del ":")
        String localId = v.id().contains(":") ? v.id().substring(v.id().indexOf(':') + 1) : v.id();
        m.put("localId", localId);
        // Alias de texto comercial: {eje.texto} = {eje.textoComercial}
        m.put("texto", v.textoComercial());
        // Para tanque, agregar litros
        if (v.ejeId().equals("tanque")) {
            m.put("litros", extraerLitrosDeTanque(v.id()));
        }
        // Para clasePresion, agregar psi
        if (v.ejeId().equals("clasePresion")) {
            m.put("psi", extraerPsiDeClasePresion(localId));
        }
        return m;
    }

    private Map<String, Object> familiaToMap(FamiliaBombaDto f) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", f.id());
        m.put("nombre", f.nombre());
        m.put("svgKey", f.svgKey());
        m.put("motorEstandar", f.motorEstandar());
        m.put("norma", f.norma());
        m.put("tipoBomba", inferirTipoBomba(f));
        return m;
    }

    private String inferirTipoBomba(FamiliaBombaDto f) {
        // En la demo: FA y BE2AP son "émbolo buzo", SVM y BE5H son "diafragma"
        return switch (f.id()) {
            case "FA", "BE2AP" -> "BOMBA ÉMBOLO BUZO";
            case "SVM", "BE5H" -> "BOMBA A DIAFRAGMA";
            default -> "BOMBA DOSIFICADORA";
        };
    }

    private BombaResueltaDto resolverBomba(BombaSeleccionadaDto bomba) {
        if (bomba == null) return null;
        FamiliaBombaDto familia = familiasPorId.get(bomba.familiaId());
        if (familia == null) return null;

        TablaDesempenoDto fila = buscarFilaDesempeno(bomba, familia);
        if (fila == null) return null;

        String nombreModelo = familia.modelos().stream()
                .filter(m -> m.id().equals(bomba.modeloId()))
                .map(ModeloBombaDto::nombre)
                .findFirst()
                .orElse(bomba.modeloId());

        String cabezalDesc = fila.cabezalDescripcion() != null
                ? fila.cabezalDescripcion() : fila.cabezalCodigo();

        return new BombaResueltaDto(
                bomba.familiaId(),
                bomba.modeloId(),
                nombreModelo,
                fila.golpesPorMinuto(),
                fila.cabezalCodigo(),
                cabezalDesc,
                fila.caudalMinLh(),
                fila.caudalMaxLh(),
                fila.presionMaxBar()
        );
    }

    private TablaDesempenoDto buscarFilaDesempeno(BombaSeleccionadaDto bomba, FamiliaBombaDto familia) {
        if (bomba == null || familia == null) return null;
        return familia.modelos().stream()
                .filter(m -> m.id().equals(bomba.modeloId()))
                .flatMap(m -> m.tablaDesempeno().stream())
                .filter(t -> t.golpesPorMinuto() == bomba.golpes()
                        && t.cabezalCodigo().equals(bomba.cabezal()))
                .findFirst()
                .orElse(null);
    }

    private String codigoBomba(BombaSeleccionadaDto bomba) {
        if (bomba == null) return "";
        return bomba.modeloId() + " " + bomba.cabezal() + " " + bomba.golpes();
    }

    private String resolverMaterialCabezal(String cabezalCodigo, FamiliaBombaDto familia) {
        return switch (cabezalCodigo) {
            case "S6" -> "AISI 316";
            case "PV" -> "PVC";
            default -> cabezalCodigo;
        };
    }

    private int getIntOpciones(Map<String, String> opciones, String ejeId, int def) {
        String v = opciones.get(ejeId);
        if (v == null) return def;
        String localId = v.contains(":") ? v.substring(v.indexOf(':') + 1) : v;
        try {
            return Integer.parseInt(localId);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private String getValorCodigo(Map<String, String> opciones, String ejeId, String def) {
        String v = opciones.get(ejeId);
        if (v == null) return def;
        String idCompleto = v.contains(":") ? v : ejeId + ":" + v;
        ValorEjeDto valor = valoresPorId.get(idCompleto);
        return valor != null ? valor.codigoCorto() : def;
    }

    private int getLitrosTanque(Map<String, String> opciones) {
        String tanqueVal = opciones.get("tanque");
        if (tanqueVal == null) return 1000;
        String localId = tanqueVal.contains(":") ? tanqueVal.substring(tanqueVal.indexOf(':') + 1) : tanqueVal;
        return extraerLitrosDeTanque("tanque:" + localId);
    }

    private int extraerLitrosDeTanque(String tanqueId) {
        // "tanque:TQ1000" → 1000, "tanque:TQ2000" → 2000, "tanque:BIN1000" → 1000
        String localId = tanqueId.contains(":") ? tanqueId.substring(tanqueId.indexOf(':') + 1) : tanqueId;
        try {
            String numStr = localId.replaceAll("[^0-9]", "");
            return Integer.parseInt(numStr);
        } catch (NumberFormatException e) {
            return 1000;
        }
    }

    private int extraerPsiDeClasePresion(String localId) {
        // "1000" → 1000, "3100" → 3100, "6000" → 6000
        try {
            return Integer.parseInt(localId);
        } catch (NumberFormatException e) {
            return 1000;
        }
    }

    private String resolverPresionImpulsion(Map<String, String> opciones, UnidadesDto unidades) {
        String clasePresion = opciones.get("clasePresion");
        if (clasePresion == null) return "—";
        String localId = clasePresion.contains(":") ? clasePresion.substring(clasePresion.indexOf(':') + 1) : clasePresion;
        // Mapeo según la demo: psiATexto para la clase de presión
        return switch (localId) {
            case "1000" -> "< 1.000 PSI";
            case "3100" -> "< 3.100 PSI";
            case "6000" -> "< 6.000 PSI";
            default -> localId + " PSI";
        };
    }

    @SuppressWarnings("unchecked")
    private double getDoubleFromMap(Map<String, Object> map, String key, double def) {
        if (map == null) return def;
        Object v = map.get(key);
        if (v == null) return def;
        if (v instanceof Number n) return n.doubleValue();
        try {
            return Double.parseDouble(v.toString());
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
