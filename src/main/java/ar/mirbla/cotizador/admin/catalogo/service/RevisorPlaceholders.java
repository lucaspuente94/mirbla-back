package ar.mirbla.cotizador.admin.catalogo.service;

import ar.mirbla.cotizador.catalogo.entity.Eje;
import ar.mirbla.cotizador.catalogo.entity.PlantillaSistema;
import ar.mirbla.cotizador.catalogo.repository.EjeRepository;
import ar.mirbla.cotizador.catalogo.repository.PlantillaSistemaRepository;
import ar.mirbla.cotizador.nomenclador.entity.NomencladorPosicion;
import ar.mirbla.cotizador.nomenclador.repository.NomencladorPosicionRepository;
import ar.mirbla.cotizador.resolucion.engine.ItemResolver;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Detecta en un texto los {@code {placeholders}} que ningún dato del catálogo puede completar.
 * Un placeholder mal escrito no rompe nada: sale impreso tal cual en la oferta, y por eso conviene avisarlo al cargarlo.
 */
@Component
public class RevisorPlaceholders {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([\\w.]+)}");

    private final EjeRepository ejeRepo;
    private final PlantillaSistemaRepository plantillaRepo;
    private final NomencladorPosicionRepository posicionRepo;
    private final ObjectMapper objectMapper;

    public RevisorPlaceholders(EjeRepository ejeRepo, PlantillaSistemaRepository plantillaRepo,
                               NomencladorPosicionRepository posicionRepo, ObjectMapper objectMapper) {
        this.ejeRepo = ejeRepo;
        this.plantillaRepo = plantillaRepo;
        this.posicionRepo = posicionRepo;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<String> desconocidos(List<String> textos) {
        Set<String> conocidos = conocidos();
        Set<String> desconocidos = new LinkedHashSet<>();
        for (String texto : textos) {
            Matcher m = PLACEHOLDER.matcher(texto == null ? "" : texto);
            while (m.find()) {
                if (!conocidos.contains(m.group(1).split("\\.")[0])) {
                    desconocidos.add("{" + m.group(1) + "}");
                }
            }
        }
        return List.copyOf(desconocidos);
    }

    private Set<String> conocidos() {
        Set<String> claves = new HashSet<>(ItemResolver.CLAVES_DEL_MOTOR);
        ejeRepo.findAll().stream().map(Eje::getId).forEach(claves::add);
        posicionRepo.findAll().stream().map(NomencladorPosicion::getNombreClave).forEach(claves::add);
        plantillaRepo.findAll().stream().map(PlantillaSistema::getCamposAdicionales).forEach(json -> agregarCampos(claves, json));
        return claves;
    }

    private void agregarCampos(Set<String> claves, String camposAdicionales) {
        if (camposAdicionales == null || camposAdicionales.isBlank()) return;
        try {
            JsonNode raiz = objectMapper.readTree(camposAdicionales);
            raiz.fieldNames().forEachRemaining(claves::add);
            raiz.path("campos").forEach(campo -> claves.add(campo.path("id").asText()));
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("campos_adicionales ilegible en una plantilla", e);
        }
    }
}
