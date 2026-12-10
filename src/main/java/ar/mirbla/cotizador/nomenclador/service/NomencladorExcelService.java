package ar.mirbla.cotizador.nomenclador.service;

import ar.mirbla.cotizador.nomenclador.dto.CodigoRequestDto;
import ar.mirbla.cotizador.nomenclador.dto.ImportacionDto;
import ar.mirbla.cotizador.nomenclador.dto.ListaSubRequestDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto;
import ar.mirbla.cotizador.nomenclador.dto.NomencladorAdminDto.ListaSubDto;
import ar.mirbla.cotizador.nomenclador.dto.PosicionRequestDto;
import ar.mirbla.cotizador.nomenclador.entity.NomencladorCodigo;
import ar.mirbla.cotizador.nomenclador.entity.NomencladorListaSub;
import ar.mirbla.cotizador.nomenclador.entity.NomencladorPosicion;
import ar.mirbla.cotizador.nomenclador.entity.NomencladorSubcodigo;
import ar.mirbla.cotizador.nomenclador.repository.NomencladorCodigoRepository;
import ar.mirbla.cotizador.nomenclador.repository.NomencladorListaSubRepository;
import ar.mirbla.cotizador.nomenclador.repository.NomencladorPosicionRepository;
import ar.mirbla.cotizador.nomenclador.repository.NomencladorSubcodigoRepository;
import ar.mirbla.cotizador.shared.exception.ConflictException;
import jakarta.validation.Validator;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Ida y vuelta del nomenclador con Excel. El archivo tiene tres hojas (posiciones, códigos y
 * sub-códigos); importar actualiza o agrega filas sobre el borrador y nunca borra.
 */
@Service
public class NomencladorExcelService {

    private static final String HOJA_POSICIONES = "Posiciones";
    private static final String HOJA_CODIGOS = "Códigos";
    private static final String HOJA_SUBCODIGOS = "Sub-códigos";
    private static final int MAX_ERRORES_INFORMADOS = 10;

    private enum Resultado { CREADO, ACTUALIZADO, SIN_CAMBIOS }

    private interface ImportadorDeFila {
        Resultado importar(List<String> celdas, String usuario);
    }

    private final NomencladorConsultaService consultaService;
    private final NomencladorAdminService adminService;
    private final NomencladorPosicionRepository posicionRepo;
    private final NomencladorCodigoRepository codigoRepo;
    private final NomencladorListaSubRepository listaRepo;
    private final NomencladorSubcodigoRepository subcodigoRepo;
    private final Validator validator;

    public NomencladorExcelService(NomencladorConsultaService consultaService, NomencladorAdminService adminService,
                                   NomencladorPosicionRepository posicionRepo, NomencladorCodigoRepository codigoRepo,
                                   NomencladorListaSubRepository listaRepo,
                                   NomencladorSubcodigoRepository subcodigoRepo, Validator validator) {
        this.consultaService = consultaService;
        this.adminService = adminService;
        this.posicionRepo = posicionRepo;
        this.codigoRepo = codigoRepo;
        this.listaRepo = listaRepo;
        this.subcodigoRepo = subcodigoRepo;
        this.validator = validator;
    }

    @Transactional(readOnly = true)
    public byte[] exportar() {
        NomencladorAdminDto nomenclador = consultaService.vistaAdmin();
        Map<Integer, String> nombreDeLista = nomenclador.listas().stream()
                .collect(Collectors.toMap(ListaSubDto::id, ListaSubDto::nombre));

        try (Workbook libro = new XSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Sheet posiciones = hoja(libro, HOJA_POSICIONES, "Posición", "Nombre", "Selección", "Activa");
            nomenclador.posiciones().forEach(p ->
                    fila(posiciones, p.id(), p.etiqueta(), p.seleccion(), siNo(p.activo())));

            Sheet codigos = hoja(libro, HOJA_CODIGOS, "Posición", "Código", "Descripción corta",
                    "Descripción comercial", "Valor", "Lista de sub-códigos", "Activo");
            nomenclador.posiciones().forEach(p -> p.codigos().forEach(c -> fila(codigos, p.id(), c.codigo(),
                    c.descripcionCorta(), c.descripcionComercial(), c.valorNumerico(),
                    nombreDeLista.get(c.listaSubId()), siNo(c.activo()))));

            Sheet subcodigos = hoja(libro, HOJA_SUBCODIGOS, "Lista", "Sub-código", "Descripción corta",
                    "Descripción comercial", "Valor", "Activo");
            nomenclador.listas().forEach(l -> l.subcodigos().forEach(s -> fila(subcodigos, l.nombre(), s.codigo(),
                    s.descripcionCorta(), s.descripcionComercial(), s.valorNumerico(), siNo(s.activo()))));

            libro.write(salida);
            return salida.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Todo o nada: si alguna fila no se puede cargar, no se aplica ninguna. */
    @Transactional
    public ImportacionDto importar(InputStream archivo, String usuario) {
        List<Resultado> resultados = new ArrayList<>();
        List<String> errores = new ArrayList<>();
        Workbook libro = abrir(archivo);
        // Los sub-códigos van antes: un código puede apuntar a una lista que nace en este archivo.
        importarHoja(libro, HOJA_POSICIONES, this::importarPosicion, usuario, resultados, errores);
        importarHoja(libro, HOJA_SUBCODIGOS, this::importarSubcodigo, usuario, resultados, errores);
        importarHoja(libro, HOJA_CODIGOS, this::importarCodigo, usuario, resultados, errores);
        if (!errores.isEmpty()) {
            String detalle = errores.stream().limit(MAX_ERRORES_INFORMADOS).collect(Collectors.joining(" · "));
            throw new IllegalArgumentException("No se importó nada. " + errores.size() + " fila(s) con error: " + detalle);
        }
        return new ImportacionDto(contar(resultados, Resultado.CREADO), contar(resultados, Resultado.ACTUALIZADO),
                contar(resultados, Resultado.SIN_CAMBIOS));
    }

    private static Workbook abrir(InputStream archivo) {
        try {
            return WorkbookFactory.create(archivo);
        } catch (IOException | RuntimeException e) {
            throw new IllegalArgumentException("El archivo no es un Excel (.xlsx) que se pueda leer");
        }
    }

    private void importarHoja(Workbook libro, String nombre, ImportadorDeFila importador, String usuario,
                              List<Resultado> resultados, List<String> errores) {
        Sheet hoja = libro.getSheet(nombre);
        if (hoja == null) return;
        DataFormatter formato = new DataFormatter();
        int columnas = hoja.getRow(0) == null ? 0 : hoja.getRow(0).getLastCellNum();
        for (int i = 1; i <= hoja.getLastRowNum(); i++) {
            Row fila = hoja.getRow(i);
            if (fila == null) continue;
            List<String> celdas = IntStream.range(0, columnas)
                    .mapToObj(c -> formato.formatCellValue(fila.getCell(c)).trim())
                    .toList();
            if (celdas.stream().allMatch(String::isEmpty)) continue;
            try {
                resultados.add(importador.importar(celdas, usuario));
            } catch (IllegalArgumentException | NoSuchElementException | ConflictException
                     | IndexOutOfBoundsException e) {
                errores.add("%s, fila %d: %s".formatted(nombre, i + 1,
                        e instanceof IndexOutOfBoundsException ? "faltan columnas" : e.getMessage()));
            }
        }
    }

    private Resultado importarPosicion(List<String> celdas, String usuario) {
        String id = celdas.get(0);
        NomencladorPosicion actual = posicionRepo.findById(id).orElseThrow(() -> new NoSuchElementException(
                "no existe la posición " + id + " (las posiciones nuevas se crean desde la pantalla)"));
        PosicionRequestDto dto = validar(new PosicionRequestDto(celdas.get(1), celdas.get(2).toLowerCase(),
                esSi(celdas.get(3)), actual.isObligatorio()));
        if (dto.etiqueta().equals(actual.getEtiqueta()) && dto.seleccion().equals(actual.getSeleccion())
                && dto.activo() == actual.isActivo()) {
            return Resultado.SIN_CAMBIOS;
        }
        adminService.actualizarPosicion(id, dto, usuario);
        return Resultado.ACTUALIZADO;
    }

    private Resultado importarSubcodigo(List<String> celdas, String usuario) {
        Integer listaId = listaId(celdas.get(0), usuario);
        if (listaId == null) throw new IllegalArgumentException("falta el nombre de la lista");
        String codigo = celdas.get(1).toUpperCase();
        CodigoRequestDto dto = validar(new CodigoRequestDto(codigo, celdas.get(2), vacioANull(celdas.get(3)),
                entero(celdas.get(4)), null, esSi(celdas.get(5))));
        Optional<NomencladorSubcodigo> actual = subcodigoRepo.findByListaIdAndCodigoIgnoreCase(listaId, codigo);
        if (actual.isEmpty()) {
            adminService.crearSubcodigo(listaId, dto, usuario);
            return Resultado.CREADO;
        }
        NomencladorSubcodigo s = actual.get();
        if (mismosDatos(dto, s.getDescripcionCorta(), s.getDescripcionComercial(), s.getValorNumerico(), null,
                s.isActivo())) {
            return Resultado.SIN_CAMBIOS;
        }
        adminService.actualizarSubcodigo(s.getId(), dto, usuario);
        return Resultado.ACTUALIZADO;
    }

    private Resultado importarCodigo(List<String> celdas, String usuario) {
        String posicionId = celdas.get(0);
        String codigo = celdas.get(1).toUpperCase();
        CodigoRequestDto dto = validar(new CodigoRequestDto(codigo, celdas.get(2), vacioANull(celdas.get(3)),
                entero(celdas.get(4)), listaId(celdas.get(5), usuario), esSi(celdas.get(6))));
        Optional<NomencladorCodigo> actual = codigoRepo.findById(NomencladorConsultaService.idHijo(posicionId, codigo));
        if (actual.isEmpty()) {
            adminService.crearCodigo(posicionId, dto, usuario);
            return Resultado.CREADO;
        }
        NomencladorCodigo c = actual.get();
        if (mismosDatos(dto, c.getDescripcionCorta(), c.getDescripcionComercial(), c.getValorNumerico(),
                c.getListaSubId(), c.isActivo())) {
            return Resultado.SIN_CAMBIOS;
        }
        adminService.actualizarCodigo(c.getId(), dto, usuario);
        return Resultado.ACTUALIZADO;
    }

    private Integer listaId(String nombre, String usuario) {
        if (nombre.isEmpty()) return null;
        return listaRepo.findByNombreIgnoreCase(nombre)
                .map(NomencladorListaSub::getId)
                .orElseGet(() -> adminService.crearLista(validar(new ListaSubRequestDto(nombre)), usuario).id());
    }

    private static boolean mismosDatos(CodigoRequestDto dto, String corta, String comercial, Integer valor,
                                       Integer listaSubId, boolean activo) {
        return dto.descripcionCorta().equals(corta)
                && Objects.equals(dto.descripcionComercial(), vacioANull(comercial))
                && Objects.equals(dto.valorNumerico(), valor)
                && Objects.equals(dto.listaSubId(), listaSubId)
                && dto.activo() == activo;
    }

    private <T> T validar(T dto) {
        validator.validate(dto).stream().findFirst().ifPresent(v -> {
            throw new IllegalArgumentException(v.getPropertyPath() + ": " + v.getMessage());
        });
        return dto;
    }

    private static Sheet hoja(Workbook libro, String nombre, String... encabezados) {
        Sheet hoja = libro.createSheet(nombre);
        Font negrita = libro.createFont();
        negrita.setBold(true);
        CellStyle estilo = libro.createCellStyle();
        estilo.setFont(negrita);
        Row fila = hoja.createRow(0);
        for (int i = 0; i < encabezados.length; i++) {
            fila.createCell(i).setCellValue(encabezados[i]);
            fila.getCell(i).setCellStyle(estilo);
            hoja.setColumnWidth(i, (encabezados[i].startsWith("Descripción") ? 70 : 22) * 256);
        }
        hoja.createFreezePane(0, 1);
        return hoja;
    }

    private static void fila(Sheet hoja, Object... valores) {
        Row fila = hoja.createRow(hoja.getLastRowNum() + 1);
        for (int i = 0; i < valores.length; i++) {
            if (valores[i] instanceof Integer numero) fila.createCell(i).setCellValue(numero);
            else if (valores[i] != null) fila.createCell(i).setCellValue(valores[i].toString());
        }
    }

    private static int contar(List<Resultado> resultados, Resultado buscado) {
        return (int) resultados.stream().filter(buscado::equals).count();
    }

    private static String siNo(boolean valor) {
        return valor ? "Sí" : "No";
    }

    private static boolean esSi(String celda) {
        return !celda.equalsIgnoreCase("no");
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto;
    }

    private static Integer entero(String celda) {
        if (celda.isEmpty()) return null;
        try {
            return Integer.valueOf(celda);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("el valor «" + celda + "» no es un número entero");
        }
    }
}
