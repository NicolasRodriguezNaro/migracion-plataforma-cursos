package proyectasaber.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import proyectasaber.config.Conexion;
import proyectasaber.domain.Curso;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.Docente;
import proyectasaber.domain.FirmaUrlUtil;
import proyectasaber.domain.Modulo;
import proyectasaber.domain.PdfValidator;
import proyectasaber.domain.RecursoMultimedia;
import proyectasaber.domain.Tema;
import proyectasaber.domain.enums.EstadoCursoVersion;
import proyectasaber.domain.enums.TipoRecurso;
import proyectasaber.service.RecursoMultimediaJpaService.ResultadoGuardado;
import proyectasaber.util.LogUtil;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Logica de negocio de cursos, versiones, modulos, temas y recursos
 * (portada de CursoServlet). No conoce HTTP: el controlador resuelve
 * permisos, parametros y multipart.
 */
@Service
public class CursoService {

    private static final Logger LOG = Logger.getLogger(CursoService.class.getName());

    private final CursoJpaService cursoJpaService;
    private final CursoVersionService versionService;
    private final ModuloService moduloService;
    private final TemaService temaService;
    private final RecursoMultimediaJpaService recursoJpaService;
    private final AutorizacionJpaService autorizacionJpaService;
    private final RolJpaService rolJpaService;
    private final PerfilesJpaService perfilesJpaService;
    private final AlmacenamientoService almacenamiento;

    public CursoService(AlmacenamientoService almacenamiento,
                        ModuloService moduloService,
                        TemaService temaService,
                        CursoJpaService cursoJpaService,
                        CursoVersionService versionService,
                        RecursoMultimediaJpaService recursoJpaService,
                        RolJpaService rolJpaService,
                        PerfilesJpaService perfilesJpaService,
                        AutorizacionJpaService autorizacionJpaService) {
        this.almacenamiento = almacenamiento;
        this.moduloService = moduloService;
        this.temaService = temaService;
        this.cursoJpaService = cursoJpaService;
        this.versionService = versionService;
        this.recursoJpaService = recursoJpaService;
        this.rolJpaService = rolJpaService;
        this.perfilesJpaService = perfilesJpaService;
        this.autorizacionJpaService = autorizacionJpaService;
    }

    /** Resultado de una operacion: estado HTTP + cuerpo JSON. */
    public record Resultado(int status, String json) {
    }

    // ---------- Consultas y auxiliares de autorizacion ----------

    public Curso buscarCurso(int id) {
        return cursoJpaService.buscarPorId(id);
    }

    public List<Curso> listarCursos() {
        return cursoJpaService.listarTodos();
    }

    public List<Curso> listarCursosPorDocente(int idDocente) {
        return cursoJpaService.listarPorDocente(idDocente);
    }

    public CursoVersion buscarVersion(int id) {
        return versionService.buscarPorId(id);
    }

    public List<CursoVersion> versionesDeCurso(int idCurso) {
        return versionService.buscarPorCurso(idCurso);
    }

    public CursoVersion obtenerVersionAprobadaCurso(int idCurso) {
        return versionService.obtenerVersionAprobadaCurso(idCurso);
    }

    public Integer versionDeModulo(int idModulo) {
        return autorizacionJpaService.versionDeModulo(idModulo);
    }

    public Integer versionDeTema(int idTema) {
        return autorizacionJpaService.versionDeTema(idTema);
    }

    public Integer versionDeRecurso(int idRecurso) {
        return autorizacionJpaService.versionDeRecurso(idRecurso);
    }

    public boolean existeUsuarioDocente(int idUsuario) {
        return autorizacionJpaService.existeUsuarioDocente(idUsuario);
    }

    public int parseIntSafe(String valor) {
        return almacenamiento.parseIntSafe(valor);
    }

    /** Version editable de un curso: borrador mas reciente, si no pendiente, si no aprobada. */
    public CursoVersion resolverVersionEditable(int cursoId) {
        List<CursoVersion> versiones = versionService.buscarPorCurso(cursoId);
        if (versiones.isEmpty()) return null;
        CursoVersion borrador = null, pendiente = null, aprobada = null;
        for (CursoVersion cv : versiones) {
            if (cv.estadoCursoVersion == EstadoCursoVersion.BORRADOR) {
                if (borrador == null || cv.numeroVersionCursoVersion > borrador.numeroVersionCursoVersion) borrador = cv;
            } else if (cv.estadoCursoVersion == EstadoCursoVersion.PENDIENTE) {
                if (pendiente == null || cv.numeroVersionCursoVersion > pendiente.numeroVersionCursoVersion) pendiente = cv;
            } else if (cv.estadoCursoVersion == EstadoCursoVersion.APROBADO) {
                if (aprobada == null || cv.numeroVersionCursoVersion > aprobada.numeroVersionCursoVersion) aprobada = cv;
            }
        }
        if (borrador != null) return borrador;
        if (pendiente != null) return pendiente;
        return aprobada;
    }

    // ---------- Representacion JSON ----------

    public String toJsonVersion(CursoVersion cv) {
        return "{\"id\":" + cv.getIdCursoVersion()
            + ",\"numeroVersion\":" + cv.numeroVersionCursoVersion
            + ",\"titulo\":\"" + escapeJson(cv.tituloCursoVersion) + "\""
            + ",\"descripcion\":\"" + escapeJson(cv.descripcionCursoVersion) + "\""
            + ",\"nivel\":\"" + escapeJson(cv.nivelDificultadCursoVersion) + "\""
            + ",\"estado\":\"" + (cv.estadoCursoVersion != null ? cv.estadoCursoVersion.name() : "") + "\""
            + ",\"idCurso\":" + cv.idCurso + "}";
    }

    public String toJsonCurso(Curso c, CursoVersion cv) {
        String titulo = cv != null ? escapeJson(cv.tituloCursoVersion) : "";
        String descripcion = cv != null ? escapeJson(cv.descripcionCursoVersion) : "";
        String nivel = cv != null && cv.nivelDificultadCursoVersion != null ? cv.nivelDificultadCursoVersion : "";
        String estado = cv != null && cv.estadoCursoVersion != null ? cv.estadoCursoVersion.name() : "PENDIENTE";
        int idVersion = cv != null ? cv.getIdCursoVersion() : 0;
        String fechaCreacion = c.fechaCreacionCurso != null
                ? new SimpleDateFormat("yyyy-MM-dd").format(c.fechaCreacionCurso) : "";
        BigDecimal precio = c.precioCurso != null ? c.precioCurso : BigDecimal.ZERO;
        return "{\"id\":" + c.getIdCurso() +
            ",\"titulo\":\"" + titulo +
            "\",\"descripcion\":\"" + descripcion +
            "\",\"nivel\":\"" + nivel +
            "\",\"estado\":\"" + estado +
            "\",\"idCursoVersion\":" + idVersion +
            ",\"activo\":" + c.activoCurso +
            ",\"precio\":" + precio +
            ",\"fechaCreacion\":\"" + fechaCreacion +
            "\",\"idDocente\":" + c.idDocente + "}";
    }

    // ---------- Lecturas (GET) ----------

    public String usoAlmacenamientoJson(int idDocente) {
        Docente d = perfilesJpaService.buscarDocentePorId(idDocente);
        long cuota = d != null ? d.cuotaAlmacenamientoBytesDocente : 2147483648L;
        long uso = recursoJpaService.usoPorDocente(idDocente);
        return "{\"docenteId\":" + idDocente + ",\"usoBytes\":" + uso + ",\"cuotaBytes\":" + cuota + "}";
    }

    public String cursosAsignadosJson(int uid) {
        List<Integer> idsCursos = rolJpaService.listarCursosAsignados(uid);
        StringBuilder sb = new StringBuilder("[");
        boolean primero = true;
        for (Integer idCurso : idsCursos) {
            Curso c = cursoJpaService.buscarPorId(idCurso);
            if (c == null) continue;
            CursoVersion cv = versionService.obtenerVersionAprobadaCurso(c.getIdCurso());
            if (cv == null) {
                List<CursoVersion> vs = versionService.buscarPorCurso(c.getIdCurso());
                if (!vs.isEmpty()) cv = vs.get(vs.size() - 1);
            }
            if (cv == null) continue;
            if (!primero) sb.append(",");
            sb.append(toJsonCurso(c, cv));
            primero = false;
        }
        return sb.append("]").toString();
    }

    public String versionesJson(int cursoId) {
        List<CursoVersion> lista = versionService.buscarPorCurso(cursoId);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            sb.append(toJsonVersion(lista.get(i)));
            if (i < lista.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    public String modulosJson(int idVersion) {
        List<Modulo> lista = moduloService.buscarPorCursoVersion(idVersion);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            Modulo m = lista.get(i);
            sb.append("{\"id\":").append(m.getIdModulo())
              .append(",\"titulo\":\"").append(escapeJson(m.tituloModulo)).append("\"")
              .append(",\"orden\":").append(m.ordenModulo)
              .append(",\"idCursoVersion\":").append(m.idCursoVersion).append("}");
            if (i < lista.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    public String temasJson(int moduloId) {
        List<Tema> lista = temaService.buscarPorModulo(moduloId);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            Tema t = lista.get(i);
            sb.append("{\"id\":").append(t.getIdTema())
              .append(",\"titulo\":\"").append(escapeJson(t.tituloTema)).append("\"")
              .append(",\"contenido\":\"").append(escapeJson(t.contenidoTema)).append("\"")
              .append(",\"orden\":").append(t.ordenTema)
              .append(",\"idModulo\":").append(t.idModulo).append("}");
            if (i < lista.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    public String recursosJson(int temaId, int usuarioRec) {
        List<RecursoMultimedia> lista = recursoJpaService.buscarPorTema(temaId);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            RecursoMultimedia r = lista.get(i);
            sb.append("{\"id\":").append(r.getIdRecursoMultimedia())
              .append(",\"tipo\":\"").append(r.tipoRecursoMultimedia != null ? r.tipoRecursoMultimedia.name() : "OTRO").append("\"")
              .append(",\"url\":\"").append(escapeJson(FirmaUrlUtil.urlFirmada(r.urlRecursoMultimedia, 15, usuarioRec))).append("\"")
              .append(",\"formato\":\"").append(escapeJson(r.formatoRecursoMultimedia != null ? r.formatoRecursoMultimedia : "")).append("\"")
              .append(",\"nombre\":\"").append(escapeJson(almacenamiento.nombreArchivo(r.urlRecursoMultimedia))).append("\"")
              .append(",\"duracionSegundos\":").append(r.duracionSegundosRecursoMultimedia)
              .append(",\"tamanoBytes\":").append(r.tamanoBytesRecursoMultimedia)
              .append(",\"reproducible\":").append(recursoJpaService.esReproducibleRecursoMultimedia(r.getIdRecursoMultimedia()))
              .append(",\"idTema\":").append(r.idTema).append("}");
            if (i < lista.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    /** Calcula el tamano real de los recursos heredados con tamano 0 (solo admin). */
    public int backfillTamanos() {
        int n = 0;
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT id_recurso_multimedia, url_recurso_multimedia FROM recurso_multimedia "
                     + "WHERE tamano_bytes_recurso_multimedia = 0 AND url_recurso_multimedia LIKE '/MiCurosSof/uploads/%'")) {
            List<int[]> pendientes = new ArrayList<>();
            List<Long> tamanos = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                File dir = almacenamiento.directorio();
                while (rs.next()) {
                    int id = rs.getInt(1);
                    String url = rs.getString(2);
                    String nombre = url.substring("/MiCurosSof/uploads/".length());
                    int q = nombre.indexOf('?');
                    if (q >= 0) nombre = nombre.substring(0, q);
                    if (nombre.contains("..") || nombre.contains("/") || nombre.contains("\\")) continue;
                    File f = new File(dir, nombre);
                    if (f.isFile()) {
                        pendientes.add(new int[]{id});
                        tamanos.add(f.length());
                    }
                }
            }
            for (int i = 0; i < pendientes.size(); i++) {
                try (PreparedStatement up = conn.prepareStatement(
                        "UPDATE recurso_multimedia SET tamano_bytes_recurso_multimedia = ? WHERE id_recurso_multimedia = ?")) {
                    up.setLong(1, tamanos.get(i));
                    up.setInt(2, pendientes.get(i)[0]);
                    if (up.executeUpdate() > 0) n++;
                }
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoService.backfillTamanos", e);
        }
        return n;
    }

    // ---------- Modulos ----------

    public Resultado crearModulo(int versionId, String titulo, int orden) {
        Modulo m = new Modulo();
        m.tituloModulo = titulo;
        m.ordenModulo = orden;
        m.idCursoVersion = versionId;
        boolean ok = moduloService.crearModulo(m);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Modulo creado\",\"id\":" + m.getIdModulo() + "}"
                : "{\"error\":\"No se pudo crear\"}");
    }

    public Resultado actualizarModulo(int idModulo, String titulo, int orden) {
        Modulo m = new Modulo();
        m.setIdModulo(idModulo);
        m.tituloModulo = titulo;
        m.ordenModulo = orden;
        boolean ok = moduloService.actualizarModulo(m);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Modulo actualizado\"}"
                : "{\"error\":\"No se pudo actualizar\"}");
    }

    public boolean eliminarModulo(int idModulo) {
        List<String> urls = urlsDeModulo(idModulo);
        boolean ok = moduloService.eliminarModulo(idModulo);
        if (ok) for (String u : urls) almacenamiento.borrarFisico(u);
        return ok;
    }

    private List<String> urlsDeModulo(int idModulo) {
        List<String> urls = new ArrayList<>();
        try {
            for (Tema t : temaService.buscarPorModulo(idModulo)) {
                urls.addAll(urlsDeTema(t.getIdTema()));
            }
        } catch (Exception e) { }
        return urls;
    }

    // ---------- Temas ----------

    public Resultado crearTema(int idModulo, String titulo, String contenido, int orden) {
        Tema t = new Tema();
        t.tituloTema = titulo;
        t.contenidoTema = contenido;
        t.ordenTema = orden;
        t.idModulo = idModulo;
        boolean ok = temaService.crearTema(t);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Tema creado\",\"id\":" + t.getIdTema() + "}"
                : "{\"error\":\"No se pudo crear\"}");
    }

    public Resultado actualizarTema(int idTema, String titulo, String contenido, int orden) {
        Tema t = new Tema();
        t.setIdTema(idTema);
        t.tituloTema = titulo;
        t.contenidoTema = contenido;
        t.ordenTema = orden;
        boolean ok = temaService.actualizarTema(t);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Tema actualizado\"}"
                : "{\"error\":\"No se pudo actualizar\"}");
    }

    public boolean eliminarTema(int idTema) {
        List<String> urls = urlsDeTema(idTema);
        boolean ok = temaService.eliminarTema(idTema);
        if (ok) for (String u : urls) almacenamiento.borrarFisico(u);
        return ok;
    }

    private List<String> urlsDeTema(int idTema) {
        List<String> urls = new ArrayList<>();
        try {
            for (RecursoMultimedia r : recursoJpaService.buscarPorTema(idTema)) {
                if (r.urlRecursoMultimedia != null) urls.add(r.urlRecursoMultimedia);
            }
        } catch (Exception e) { }
        return urls;
    }

    // ---------- Recursos ----------

    /**
     * Sube un recurso (URL externa HTTPS/interna o archivo PDF) con control de
     * cuota. El archivo se guarda en /uploads con nombre exclusivo.
     */
    public Resultado subirRecurso(int temaId, String tipo, String formato, int duracion,
            String url, MultipartFile archivo, int usuarioSub) {
        String urlFinal = url;
        // Solo HTTPS externo o rutas internas. HTTP queda rechazado.
        if (urlFinal != null && !urlFinal.trim().isEmpty()) {
            String u = urlFinal.trim();
            if (!almacenamiento.urlRecursoPermitida(u)) {
                return new Resultado(400,
                        "{\"error\":\"La URL del recurso debe usar HTTPS o una ruta interna\"}");
            }
            urlFinal = u;
        }

        File archivoNuevo = null;
        long tamano = 0L;
        if (archivo != null && !archivo.isEmpty()) {
            String nombreArchivo = almacenamiento.obtenerNombreArchivo(archivo);
            if (!almacenamiento.extensionPermitida(nombreArchivo)) {
                return new Resultado(200, "{\"error\":\""
                        + escapeJson(almacenamiento.mensajePdfInvalido(nombreArchivo)) + "\"}");
            }
            try {
                File dir = almacenamiento.directorio();
                archivoNuevo = almacenamiento.crearArchivoUnico(dir, nombreArchivo);
                almacenamiento.guardarPartEnArchivo(archivo, archivoNuevo);
                // Estructura real del PDF y rechazo de contenido activo.
                if (!PdfValidator.esPdfSeguro(archivoNuevo.getAbsolutePath())) {
                    almacenamiento.borrarArchivoSilencioso(archivoNuevo);
                    return new Resultado(200, "{\"error\":\""
                            + escapeJson(almacenamiento.mensajePdfNoSeguro(nombreArchivo)) + "\"}");
                }
                tamano = Files.size(archivoNuevo.toPath());
            } catch (IOException ex) {
                almacenamiento.borrarArchivoSilencioso(archivoNuevo);
                return new Resultado(500, "{\"error\":\"No se pudo guardar el archivo\"}");
            }
            urlFinal = "/MiCurosSof/uploads/" + archivoNuevo.getName();
            // Solo se permiten PDF: el tipo guardado no depende del cliente.
            tipo = "PDF";
            formato = "PDF";
        }

        if (urlFinal == null || urlFinal.isEmpty()) {
            return new Resultado(200, "{\"error\":\"Debe adjuntar un archivo o indicar una URL\"}");
        }

        RecursoMultimedia r = new RecursoMultimedia();
        try { r.tipoRecursoMultimedia = TipoRecurso.valueOf(tipo != null ? tipo : "OTRO"); } catch (Exception ex) { r.tipoRecursoMultimedia = TipoRecurso.OTRO; }
        r.urlRecursoMultimedia = urlFinal;
        r.formatoRecursoMultimedia = formato;
        r.duracionSegundosRecursoMultimedia = duracion;
        r.tamanoBytesRecursoMultimedia = tamano;
        r.idTema = temaId;

        // La consulta de cuota y la insercion se ejecutan en una transaccion
        // que bloquea la fila del docente.
        Integer docenteRec = autorizacionJpaService.docenteDeTema(temaId);
        if (docenteRec == null) {
            almacenamiento.borrarArchivoSilencioso(archivoNuevo);
            return new Resultado(500,
                    "{\"error\":\"No se pudo verificar el docente del tema. Intenta de nuevo.\"}");
        }
        long cuota = cuotaDeDocente(docenteRec);
        List<RecursoMultimedia> nuevos = new ArrayList<>();
        nuevos.add(r);
        ResultadoGuardado res = recursoJpaService.guardarConCuota(
                docenteRec, cuota, temaId, null,
                nuevos, Collections.<Integer>emptyList());
        if (res.cuotaExcedida) {
            almacenamiento.borrarArchivoSilencioso(archivoNuevo);
            return new Resultado(413, "{\"error\":\"Cuota de almacenamiento excedida ("
                    + res.uso + "/" + res.cuota + " bytes). Elimina recursos o solicita mas cuota.\"}");
        }
        if (!res.ok) {
            // No deja huerfanos en disco si la BD falla.
            almacenamiento.borrarArchivoSilencioso(archivoNuevo);
            return new Resultado(200, "{\"error\":\"No se pudo subir\"}");
        }
        return new Resultado(200, "{\"mensaje\":\"Recurso subido\",\"id\":" + r.getIdRecursoMultimedia()
                + ",\"url\":\"" + escapeJson(FirmaUrlUtil.urlFirmada(urlFinal, 15, usuarioSub)) + "\"}");
    }

    /**
     * Guarda el tema y agrega/elimina recursos en una sola transaccion con
     * bloqueo de la cuota del docente. Los archivos se validan antes de tocar
     * la base de datos y se borran si la operacion falla.
     */
    public Resultado guardarTemaCompleto(int idTema, String titulo, String contenido, int orden,
            int numArchivos, String eliminarIds, List<MultipartFile> archivos) {
        Integer docenteTema = autorizacionJpaService.docenteDeTema(idTema);
        if (docenteTema == null) {
            return new Resultado(500,
                    "{\"error\":\"No se pudo verificar el docente del tema. Intenta de nuevo.\"}");
        }

        // Valida los recursos a eliminar antes de escribir archivos. Solo se
        // aceptan recursos del tema autorizado.
        List<Integer> idsEliminar = new ArrayList<>();
        Set<Integer> vistos = new HashSet<>();
        if (eliminarIds != null && !eliminarIds.trim().isEmpty()) {
            for (String s : eliminarIds.split(",")) {
                String limpio = s.trim();
                if (limpio.isEmpty()) continue;
                int idRec;
                try {
                    idRec = Integer.parseInt(limpio);
                } catch (NumberFormatException ex) {
                    return new Resultado(400, "{\"error\":\"Identificador de recurso invalido\"}");
                }
                if (!vistos.add(idRec)) continue;
                RecursoMultimedia rr = recursoJpaService.buscarPorId(idRec);
                if (rr == null) continue;
                // Un recurso de otro tema/version/docente no se puede eliminar desde este tema.
                if (rr.idTema != idTema) {
                    return new Resultado(403, "{\"error\":\"No autorizado para eliminar ese recurso\"}");
                }
                idsEliminar.add(idRec);
            }
        }

        File dir = almacenamiento.directorio();
        List<File> archivosCreados = new ArrayList<>();
        List<RecursoMultimedia> nuevos = new ArrayList<>();
        try {
            for (int i = 0; i < numArchivos; i++) {
                MultipartFile part = (archivos != null && i < archivos.size()) ? archivos.get(i) : null;
                if (part == null || part.isEmpty()) continue;
                String nombreArchivo = almacenamiento.obtenerNombreArchivo(part);
                if (!almacenamiento.extensionPermitida(nombreArchivo)) {
                    almacenamiento.limpiarArchivos(archivosCreados);
                    return new Resultado(200, "{\"error\":\""
                            + escapeJson(almacenamiento.mensajePdfInvalido(nombreArchivo)) + "\"}");
                }
                File destino = almacenamiento.crearArchivoUnico(dir, nombreArchivo);
                archivosCreados.add(destino);
                almacenamiento.guardarPartEnArchivo(part, destino);
                if (!PdfValidator.esPdfSeguro(destino.getAbsolutePath())) {
                    almacenamiento.limpiarArchivos(archivosCreados);
                    return new Resultado(200, "{\"error\":\""
                            + escapeJson(almacenamiento.mensajePdfNoSeguro(nombreArchivo)) + "\"}");
                }
                RecursoMultimedia r = new RecursoMultimedia();
                // Solo se permiten PDF: se ignora cualquier tipo enviado por el cliente.
                r.tipoRecursoMultimedia = TipoRecurso.PDF;
                r.urlRecursoMultimedia = "/MiCurosSof/uploads/" + destino.getName();
                r.formatoRecursoMultimedia = "PDF";
                r.tamanoBytesRecursoMultimedia = Files.size(destino.toPath());
                r.idTema = idTema;
                nuevos.add(r);
            }
        } catch (IOException ex) {
            almacenamiento.limpiarArchivos(archivosCreados);
            return new Resultado(500, "{\"error\":\"No se pudo guardar el archivo\"}");
        }

        // Actualiza el tema, elimina y agrega recursos en una sola transaccion.
        Tema t = new Tema();
        t.setIdTema(idTema);
        t.tituloTema = titulo;
        t.contenidoTema = contenido;
        t.ordenTema = orden;
        long cuota = cuotaDeDocente(docenteTema);
        ResultadoGuardado res = recursoJpaService.guardarConCuota(
                docenteTema, cuota, idTema, t,
                nuevos, idsEliminar);

        if (res.cuotaExcedida) {
            almacenamiento.limpiarArchivos(archivosCreados);
            return new Resultado(413, "{\"error\":\"Cuota de almacenamiento excedida ("
                    + res.uso + "/" + res.cuota + " bytes). Elimina recursos o solicita mas cuota.\"}");
        }
        if (!res.ok) {
            almacenamiento.limpiarArchivos(archivosCreados);
            return new Resultado(200, "{\"error\":\"No se pudo guardar el tema\"}");
        }

        // Borra los archivos fisicos solo despues del commit.
        for (String url : res.urlsEliminadas) almacenamiento.borrarFisico(url);

        return new Resultado(200, "{\"mensaje\":\"Contenido guardado\",\"archivosAgregados\":"
                + res.insertados.size() + ",\"archivosRechazados\":0}");
    }

    public Resultado eliminarRecurso(int idRecurso) {
        RecursoMultimedia rr = recursoJpaService.buscarPorId(idRecurso);
        if (rr == null) {
            return new Resultado(404, "{\"error\":\"Recurso no encontrado\"}");
        }
        boolean ok = recursoJpaService.eliminarRecursoMultimedia(idRecurso, rr.idTema);
        if (ok) almacenamiento.borrarFisico(rr.urlRecursoMultimedia);
        return new Resultado(200, ok ? "{\"mensaje\":\"Eliminado\"}" : "{\"error\":\"No se pudo eliminar\"}");
    }

    private long cuotaDeDocente(int idDocente) {
        try {
            Docente d = perfilesJpaService.buscarDocentePorId(idDocente);
            if (d != null && d.cuotaAlmacenamientoBytesDocente > 0) {
                return d.cuotaAlmacenamientoBytesDocente;
            }
        } catch (Exception e) {
            System.err.println("[CursoService] No se pudo resolver la cuota del docente "
                    + idDocente + ": " + e.getClass().getSimpleName());
        }
        // Fail closed: si no se puede determinar la cuota, no se permite agregar contenido nuevo.
        return 0L;
    }

    // ---------- Versiones y cursos ----------

    public Resultado crearNuevaVersion(int cursoId) {
        CursoVersion nueva = crearNuevaVersionDesdeAprobada(cursoId);
        return new Resultado(200, nueva != null
                ? ("{\"mensaje\":\"Nueva version creada\",\"id\":" + nueva.getIdCursoVersion()
                    + ",\"numeroVersion\":" + nueva.numeroVersionCursoVersion + "}")
                : "{\"error\":\"No se pudo crear la version (el curso debe tener una version aprobada)\"}");
    }

    private CursoVersion crearNuevaVersionDesdeAprobada(int idCurso) {
        List<CursoVersion> versiones = versionService.buscarPorCurso(idCurso);
        if (versiones.isEmpty()) return null;
        CursoVersion aprobada = null;
        int maxNumero = 0;
        for (CursoVersion cv : versiones) {
            if (cv.numeroVersionCursoVersion > maxNumero) maxNumero = cv.numeroVersionCursoVersion;
            if (cv.estadoCursoVersion == EstadoCursoVersion.APROBADO
                    && (aprobada == null || cv.numeroVersionCursoVersion > aprobada.numeroVersionCursoVersion)) {
                aprobada = cv;
            }
        }
        if (aprobada == null) return null;

        CursoVersion nueva = new CursoVersion();
        nueva.numeroVersionCursoVersion = maxNumero + 1;
        nueva.tituloCursoVersion = aprobada.tituloCursoVersion;
        nueva.descripcionCursoVersion = aprobada.descripcionCursoVersion;
        nueva.nivelDificultadCursoVersion = aprobada.nivelDificultadCursoVersion;
        nueva.estadoCursoVersion = EstadoCursoVersion.BORRADOR;
        nueva.umbralAprobacionCursoVersion = aprobada.umbralAprobacionCursoVersion;
        if (!versionService.crearCursoVersion(idCurso, nueva)) return null;

        clonarContenido(aprobada.getIdCursoVersion(), nueva.getIdCursoVersion());
        return nueva;
    }

    private void clonarContenido(int idVersionOrigen, int idVersionDestino) {
        for (Modulo m : moduloService.buscarPorCursoVersion(idVersionOrigen)) {
            Modulo nuevoModulo = new Modulo();
            nuevoModulo.tituloModulo = m.tituloModulo;
            nuevoModulo.ordenModulo = m.ordenModulo;
            nuevoModulo.idCursoVersion = idVersionDestino;
            if (!moduloService.crearModulo(nuevoModulo)) continue;

            for (Tema t : temaService.buscarPorModulo(m.getIdModulo())) {
                Tema nuevoTema = new Tema();
                nuevoTema.tituloTema = t.tituloTema;
                nuevoTema.contenidoTema = t.contenidoTema;
                nuevoTema.ordenTema = t.ordenTema;
                nuevoTema.idModulo = nuevoModulo.getIdModulo();
                if (!temaService.crearTema(nuevoTema)) continue;

                for (RecursoMultimedia r : recursoJpaService.buscarPorTema(t.getIdTema())) {
                    RecursoMultimedia nr = new RecursoMultimedia();
                    nr.tipoRecursoMultimedia = r.tipoRecursoMultimedia;
                    nr.urlRecursoMultimedia = r.urlRecursoMultimedia;
                    nr.formatoRecursoMultimedia = r.formatoRecursoMultimedia;
                    nr.duracionSegundosRecursoMultimedia = r.duracionSegundosRecursoMultimedia;
                    nr.tamanoBytesRecursoMultimedia = r.tamanoBytesRecursoMultimedia;
                    nr.idTema = nuevoTema.getIdTema();
                    recursoJpaService.crearRecursoMultimedia(nr);
                }
            }
        }
    }

    public Resultado enviarRevision(int cursoVersionId) {
        CursoVersion cv = versionService.buscarPorId(cursoVersionId);
        if (cv == null) {
            return new Resultado(200, "{\"error\":\"Version no encontrada\"}");
        }
        if (cv.estadoCursoVersion != EstadoCursoVersion.BORRADOR) {
            return new Resultado(200, "{\"error\":\"Solo se pueden enviar a revision los borradores\"}");
        }
        boolean ok = versionService.enviarARevisionCursoVersion(cursoVersionId);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Curso enviado a revision de aprobacion\"}"
                : "{\"error\":\"No se pudo enviar a revision\"}");
    }

    public Resultado desactivarCurso(int id) {
        boolean ok = cursoJpaService.desactivarCurso(id);
        return new Resultado(200, ok ? "{\"mensaje\":\"Curso desactivado\"}" : "{\"error\":\"No se pudo desactivar\"}");
    }

    public Resultado activarCurso(int id) {
        Curso c = cursoJpaService.buscarPorId(id);
        if (c == null) {
            return new Resultado(200, "{\"error\":\"Curso no encontrado\"}");
        }
        // Activar exige que el curso tenga una version aprobada.
        if (!versionService.tieneVersionAprobada(id)) {
            return new Resultado(200, "{\"error\":\"El curso necesita una version aprobada para activarse\"}");
        }
        c.activoCurso = true;
        boolean ok = cursoJpaService.actualizarCurso(c);
        return new Resultado(200, ok ? "{\"mensaje\":\"Curso activado\"}" : "{\"error\":\"No se pudo activar\"}");
    }

    public Resultado actualizarCurso(int id, String titulo, String descripcion, String nivel, String precioParam) {
        // Edicion de los datos del curso (titulo, descripcion y nivel de la version editable).
        CursoVersion cv = resolverVersionEditable(id);
        if (cv == null) {
            return new Resultado(200, "{\"error\":\"El curso no tiene una version editable\"}");
        }
        if (cv.estadoCursoVersion != EstadoCursoVersion.BORRADOR) {
            return new Resultado(200, "{\"error\":\"Solo se puede editar una version en borrador\"}");
        }
        BigDecimal precio = null;
        if (precioParam != null && !precioParam.trim().isEmpty()) {
            precio = parsePrecioCurso(precioParam);
            if (precio == null) {
                return new Resultado(400, "{\"error\":\"El precio debe estar entre 0 y 1.000.000 COP\"}");
            }
        }
        Curso cursoActual = cursoJpaService.buscarPorId(id);
        if (cursoActual == null) {
            return new Resultado(200, "{\"error\":\"Curso no encontrado\"}");
        }
        if (titulo != null && !titulo.trim().isEmpty()) cv.tituloCursoVersion = titulo.trim();
        if (descripcion != null) cv.descripcionCursoVersion = descripcion;
        if (nivel != null && !nivel.trim().isEmpty()) cv.nivelDificultadCursoVersion = nivel.trim();
        if (precio != null) cursoActual.precioCurso = precio;
        boolean ok = versionService.actualizarCursoVersion(cv) && cursoJpaService.actualizarCurso(cursoActual);
        return new Resultado(200, ok ? "{\"mensaje\":\"Curso actualizado\"}" : "{\"error\":\"No se pudo actualizar el curso\"}");
    }

    public Resultado crearCurso(int idDocente, String titulo, String descripcion, String nivel, String precioParam) {
        BigDecimal precio = BigDecimal.ZERO;
        if (precioParam != null && !precioParam.trim().isEmpty()) {
            precio = parsePrecioCurso(precioParam);
            if (precio == null) {
                return new Resultado(400, "{\"error\":\"El precio debe estar entre 0 y 1.000.000 COP\"}");
            }
        }
        Curso curso = new Curso();
        curso.fechaCreacionCurso = new java.util.Date();
        curso.activoCurso = true;
        curso.precioCurso = precio;
        if (!cursoJpaService.crearCurso(idDocente, curso)) {
            return new Resultado(200, "{\"error\":\"No se pudo crear el curso\"}");
        }
        CursoVersion cv = new CursoVersion();
        cv.numeroVersionCursoVersion = 1;
        cv.tituloCursoVersion = titulo;
        cv.descripcionCursoVersion = descripcion;
        cv.nivelDificultadCursoVersion = nivel != null ? nivel : "BASICO";
        cv.estadoCursoVersion = EstadoCursoVersion.BORRADOR;
        cv.umbralAprobacionCursoVersion = 60.0f;
        if (!versionService.crearCursoVersion(curso.getIdCurso(), cv)) {
            return new Resultado(200, "{\"error\":\"No se pudo crear la version\"}");
        }
        return new Resultado(200, "{\"mensaje\":\"Curso creado\",\"id\":" + curso.getIdCurso()
                + ",\"cursoVersionId\":" + cv.getIdCursoVersion() + "}");
    }

    public Resultado eliminarCurso(int id) {
        if (cursoJpaService.tieneHistorialCurso(id)) {
            return new Resultado(409,
                    "{\"error\":\"No se puede eliminar: el curso tiene historial. Puedes desactivarlo.\"}");
        }
        boolean ok = cursoJpaService.eliminarCurso(id);
        return new Resultado(200, ok ? "{\"mensaje\":\"Eliminado\"}" : "{\"error\":\"No se pudo eliminar\"}");
    }

    /** Precio de curso en pesos: 0 a 1.000.000, maximo dos decimales. */
    private BigDecimal parsePrecioCurso(String valor) {
        if (valor == null) return null;
        try {
            BigDecimal precio = new BigDecimal(valor.trim());
            if (precio.compareTo(BigDecimal.ZERO) < 0
                    || precio.compareTo(new BigDecimal("1000000")) > 0) {
                return null;
            }
            return precio.setScale(2, RoundingMode.HALF_UP);
        } catch (Exception e) {
            return null;
        }
    }

    private String escapeJson(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }
}
