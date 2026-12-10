package ar.mirbla.cotizador.nomenclador.service;

import ar.mirbla.cotizador.catalogo.dto.OpcionSistemaDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto.CodigoDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto.ListaSubDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto.PosicionDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto.SubcodigoDto;
import ar.mirbla.cotizador.nomenclador.dto.ReglaDto;
import ar.mirbla.cotizador.nomenclador.dto.VistaPreviaDto;
import ar.mirbla.cotizador.nomenclador.dto.VistaPreviaDto.SeccionDto;
import ar.mirbla.cotizador.nomenclador.entity.NomencladorCodigo;
import ar.mirbla.cotizador.nomenclador.entity.NomencladorPosicion;
import ar.mirbla.cotizador.nomenclador.entity.NomencladorSubcodigo;
import ar.mirbla.cotizador.nomenclador.repository.NomencladorCodigoRepository;
import ar.mirbla.cotizador.nomenclador.repository.NomencladorListaSubRepository;
import ar.mirbla.cotizador.nomenclador.repository.NomencladorPosicionRepository;
import ar.mirbla.cotizador.nomenclador.repository.NomencladorReglaRepository;
import ar.mirbla.cotizador.nomenclador.repository.NomencladorSubcodigoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class NomencladorConsultaService {

    private final NomencladorPosicionRepository posicionRepo;
    private final NomencladorCodigoRepository codigoRepo;
    private final NomencladorListaSubRepository listaRepo;
    private final NomencladorSubcodigoRepository subcodigoRepo;
    private final NomencladorReglaRepository reglaRepo;

    public NomencladorConsultaService(
            NomencladorPosicionRepository posicionRepo,
            NomencladorCodigoRepository codigoRepo,
            NomencladorListaSubRepository listaRepo,
            NomencladorSubcodigoRepository subcodigoRepo,
            NomencladorReglaRepository reglaRepo
    ) {
        this.posicionRepo = posicionRepo;
        this.codigoRepo = codigoRepo;
        this.listaRepo = listaRepo;
        this.subcodigoRepo = subcodigoRepo;
        this.reglaRepo = reglaRepo;
    }

    /** Árbol de opciones activas del borrador; cada código recibe los sub-códigos de su lista compartida. */
    public List<OpcionSistemaDto> arbolBorrador() {
        Map<String, List<NomencladorCodigo>> codigosPorPosicion = codigoRepo.findAllByOrderByOrden().stream()
                .filter(NomencladorCodigo::isActivo)
                .collect(Collectors.groupingBy(NomencladorCodigo::getPosicionId));
        Map<Integer, List<NomencladorSubcodigo>> subsPorLista = subcodigoRepo.findAllByOrderByOrden().stream()
                .filter(NomencladorSubcodigo::isActivo)
                .collect(Collectors.groupingBy(NomencladorSubcodigo::getListaId));

        return posicionRepo.findAllByOrderByOrden().stream()
                .filter(NomencladorPosicion::isActivo)
                .map(p -> nodoPosicion(p, codigosPorPosicion.getOrDefault(p.getId(), List.of()), subsPorLista))
                .toList();
    }

    public List<ReglaDto> reglas() {
        return reglaRepo.findAll().stream()
                .map(r -> new ReglaDto(r.getId(), r.getObjetivo(), r.getTipo(),
                        r.getPosicionId(), r.getCodigos(), r.getNota()))
                .toList();
    }

    public VistaPreviaDto vistaPrevia(Map<String, String> opciones) {
        SeleccionNomenclador seleccion = new SeleccionNomenclador(arbolBorrador());
        List<SeccionDto> secciones = seleccion.posiciones().stream()
                .map(p -> new SeccionDto(p.id(), p.etiqueta().toUpperCase(), seleccion.textos(p, opciones)))
                .filter(s -> !s.parrafos().isEmpty())
                .toList();
        return new VistaPreviaDto(seleccion.codigo(opciones, ""), secciones);
    }

    public NomencladorAdminDto vistaAdmin() {
        Map<String, List<NomencladorCodigo>> codigosPorPosicion = codigoRepo.findAllByOrderByOrden().stream()
                .collect(Collectors.groupingBy(NomencladorCodigo::getPosicionId));
        Map<Integer, List<NomencladorSubcodigo>> subsPorLista = subcodigoRepo.findAllByOrderByOrden().stream()
                .collect(Collectors.groupingBy(NomencladorSubcodigo::getListaId));

        List<PosicionDto> posiciones = posicionRepo.findAllByOrderByOrden().stream()
                .map(p -> new PosicionDto(p.getId(), p.getNumero(), p.getNombreClave(), p.getEtiqueta(),
                        p.getSeleccion(), p.isActivo(), p.isObligatorio(),
                        codigosPorPosicion.getOrDefault(p.getId(), List.of()).stream()
                                .map(NomencladorConsultaService::toCodigoDto).toList()))
                .toList();
        List<ListaSubDto> listas = listaRepo.findAll().stream()
                .map(l -> new ListaSubDto(l.getId(), l.getNombre(),
                        subsPorLista.getOrDefault(l.getId(), List.of()).stream()
                                .map(NomencladorConsultaService::toSubcodigoDto).toList()))
                .toList();
        return new NomencladorAdminDto(posiciones, listas, reglas());
    }

    /** Id jerárquico que guardan los ítems: {@code P1.SOS_X1}, {@code P3.M1.TS6}. */
    public static String idHijo(String padreId, String codigo) {
        return padreId + "." + codigo.trim().replace(' ', '_');
    }

    static CodigoDto toCodigoDto(NomencladorCodigo c) {
        return new CodigoDto(c.getId(), c.getCodigo(), c.getDescripcionCorta(), c.getDescripcionComercial(),
                c.getValorNumerico(), c.getListaSubId(), c.getOrden(), c.isActivo());
    }

    static SubcodigoDto toSubcodigoDto(NomencladorSubcodigo s) {
        return new SubcodigoDto(s.getId(), s.getCodigo(), s.getDescripcionCorta(), s.getDescripcionComercial(),
                s.getValorNumerico(), s.getOrden(), s.isActivo());
    }

    private OpcionSistemaDto nodoPosicion(
            NomencladorPosicion p,
            List<NomencladorCodigo> codigos,
            Map<Integer, List<NomencladorSubcodigo>> subsPorLista
    ) {
        List<OpcionSistemaDto> hijos = codigos.stream()
                .map(c -> nodoCodigo(p, c, subsPorLista.getOrDefault(c.getListaSubId(), List.of())))
                .toList();
        return new OpcionSistemaDto(p.getId(), null, p.getNumero(), (short) 1, p.getNombreClave(),
                String.valueOf(p.getNumero()), p.getEtiqueta(), null, null, p.getOrden(), p.getSeleccion(), p.isObligatorio(), hijos);
    }

    private OpcionSistemaDto nodoCodigo(NomencladorPosicion p, NomencladorCodigo c, List<NomencladorSubcodigo> subs) {
        List<OpcionSistemaDto> hijos = subs.stream()
                .map(s -> new OpcionSistemaDto(idHijo(c.getId(), s.getCodigo()), c.getId(), p.getNumero(), (short) 3,
                        null, s.getCodigo(), s.getDescripcionCorta(), s.getDescripcionComercial(),
                        s.getValorNumerico(), s.getOrden(), null, false, List.<OpcionSistemaDto>of()))
                .toList();
        return new OpcionSistemaDto(c.getId(), p.getId(), p.getNumero(), (short) 2, null, c.getCodigo(),
                c.getDescripcionCorta(), c.getDescripcionComercial(), c.getValorNumerico(), c.getOrden(), null, false, hijos);
    }
}
