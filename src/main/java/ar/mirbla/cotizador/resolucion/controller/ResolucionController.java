package ar.mirbla.cotizador.resolucion.controller;

import ar.mirbla.cotizador.resolucion.dto.ItemResolverInputDto;
import ar.mirbla.cotizador.resolucion.dto.ItemResueltoDto;
import ar.mirbla.cotizador.resolucion.dto.SugerenciaBombaInputDto;
import ar.mirbla.cotizador.resolucion.dto.SugerenciaBombaResultDto;
import ar.mirbla.cotizador.resolucion.service.ResolucionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * API de resolución de ítems. Requiere rol TECNICO o ADMIN.
 */
@RestController
@RequestMapping("/api/v1/resolucion")
@PreAuthorize("hasAnyRole('TECNICO', 'COMERCIAL', 'ADMIN')")
public class ResolucionController {

    private final ResolucionService resolucionService;

    public ResolucionController(ResolucionService resolucionService) {
        this.resolucionService = resolucionService;
    }

    /**
     * Sugiere la bomba óptima para los parámetros de proceso dados.
     *
     * @param input caudal mínimo, caudal máximo, presión y familias permitidas
     * @return sugerencia de bomba, o 204 si no hay candidata
     */
    @PostMapping("/sugerir")
    public ResponseEntity<SugerenciaBombaResultDto> sugerirBomba(@RequestBody SugerenciaBombaInputDto input) {
        SugerenciaBombaResultDto result = resolucionService.sugerirBomba(input);
        return result != null ? ResponseEntity.ok(result) : ResponseEntity.noContent().build();
    }

    /**
     * Resuelve un ítem y retorna el texto completo con placeholders reemplazados.
     *
     * @param input     opciones del ítem
     * @param etiqueta  etiqueta de numeración (parámetro opcional, ej. "ITEM 1")
     * @return ítem resuelto con bloques de texto
     */
    @PostMapping("/item")
    public ItemResueltoDto resolverItem(
            @Valid @RequestBody ItemResolverInputDto input,
            @RequestParam(required = false, defaultValue = "") String etiqueta
    ) {
        return resolucionService.resolverItem(input, etiqueta);
    }

    /**
     * Resuelve un ítem y retorna un HTML para preview.
     * Versión simplificada: retorna el texto del primer párrafo de cada bloque.
     */
    @PostMapping("/item/preview")
    public String resolverItemPreview(
            @Valid @RequestBody ItemResolverInputDto input,
            @RequestParam(required = false, defaultValue = "ITEM 1") String etiqueta
    ) {
        ItemResueltoDto resuelto = resolucionService.resolverItem(input, etiqueta);

        StringBuilder html = new StringBuilder();
        html.append("<div class=\"item-preview\">");
        html.append("<h2>").append(esc(resuelto.titulo())).append("</h2>");
        if (resuelto.intro() != null && !resuelto.intro().isBlank()) {
            html.append("<p>").append(esc(resuelto.intro())).append("</p>");
        }
        for (var bloque : resuelto.bloques()) {
            if (!bloque.incluido()) continue;
            html.append("<div class=\"bloque\">");
            html.append("<h3>").append(esc(bloque.titulo())).append("</h3>");
            for (String parrafo : bloque.parrafos()) {
                html.append("<p>").append(esc(parrafo)).append("</p>");
            }
            if (!bloque.bullets().isEmpty()) {
                html.append("<ul>");
                for (var b : bloque.bullets()) {
                    html.append("<li>").append(esc(String.valueOf(b.get("t")))).append("</li>");
                }
                html.append("</ul>");
            }
            html.append("</div>");
        }
        html.append("</div>");
        return html.toString();
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
