package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.Autodidacta;
import proyectasaber.domain.Curso;
import proyectasaber.domain.CursoEnRuta;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.Inscripcion;
import proyectasaber.domain.PasswordUtil;
import proyectasaber.domain.RutaAprendizaje;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Logica de negocio de la vista autodidacta (portada de AutodidactaServlet):
 * rutas de aprendizaje, cursos disponibles y perfil.
 */
@Service
public class AutodidactaService {

    private final PerfilesJpaService perfilesJpaService;
    private final RutaAprendizajeService rutaService;
    private final CursoEnRutaService cursoEnRutaService;
    private final CursoJpaService cursoJpaService;
    private final CursoVersionService versionService;
    private final UsuarioJpaService usuarioJpaService;
    private final InscripcionJpaService inscripcionJpaService;

    public AutodidactaService(RutaAprendizajeService rutaService,
                              CursoEnRutaService cursoEnRutaService,
                              CursoJpaService cursoJpaService,
                              CursoVersionService versionService,
                              InscripcionJpaService inscripcionJpaService,
                              UsuarioJpaService usuarioJpaService,
                              PerfilesJpaService perfilesJpaService) {
        this.rutaService = rutaService;
        this.cursoEnRutaService = cursoEnRutaService;
        this.cursoJpaService = cursoJpaService;
        this.versionService = versionService;
        this.inscripcionJpaService = inscripcionJpaService;
        this.usuarioJpaService = usuarioJpaService;
        this.perfilesJpaService = perfilesJpaService;
    }

    /** Resultado de una operacion: estado HTTP + cuerpo JSON. */
    public record Resultado(int status, String json) {
    }

    /** Datos editables del perfil autodidacta. */
    public record DatosPerfil(String nombre, String email, String contrasena,
            String cargo, String areaInteres) {
    }

    // ---------- Lecturas (GET) ----------

    public String rutasJson(int autodidactaId) {
        List<RutaAprendizaje> lista = rutaService.buscarPorAutodidacta(autodidactaId);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            RutaAprendizaje r = lista.get(i);
            int numCursos = cursoEnRutaService.buscarPorRutaAprendizaje(r.getIdRutaAprendizaje()).size();
            float avance = rutaService.calcularAvanceRutaAprendizaje(r.getIdRutaAprendizaje(), autodidactaId);
            sb.append("{\"id\":").append(r.getIdRutaAprendizaje())
              .append(",\"nombre\":\"").append(escapeJson(r.nombreRutaAprendizaje)).append("\"")
              .append(",\"nivel\":").append(r.nivelRutaAprendizaje)
              .append(",\"descripcion\":\"").append(escapeJson(r.descripcionRutaAprendizaje)).append("\"")
              .append(",\"numCursos\":").append(numCursos)
              .append(",\"avance\":").append(avance).append("}");
            if (i < lista.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    public RutaAprendizaje buscarRuta(int id) {
        return rutaService.buscarPorId(id);
    }

    public CursoEnRuta buscarCursoEnRuta(int id) {
        return cursoEnRutaService.buscarPorId(id);
    }

    public String rutaJson(RutaAprendizaje r) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"id\":").append(r.getIdRutaAprendizaje())
          .append(",\"nombre\":\"").append(escapeJson(r.nombreRutaAprendizaje)).append("\"")
          .append(",\"nivel\":").append(r.nivelRutaAprendizaje)
          .append(",\"descripcion\":\"").append(escapeJson(r.descripcionRutaAprendizaje)).append("\"")
          .append(",\"cursos\":[");
        Set<Integer> versionesInscritas = new HashSet<>();
        for (Inscripcion ins : inscripcionJpaService.buscarPorAprendiz(r.idAutodidacta)) {
            versionesInscritas.add(ins.idCursoVersion);
        }
        List<CursoEnRuta> cursos = cursoEnRutaService.buscarPorRutaAprendizaje(r.getIdRutaAprendizaje());
        for (int i = 0; i < cursos.size(); i++) {
            CursoEnRuta ce = cursos.get(i);
            Curso c = cursoJpaService.buscarPorId(ce.idCurso);
            CursoVersion cv = versionService.obtenerVersionAprobadaCurso(ce.idCurso);
            boolean activo = c != null && c.activoCurso;
            boolean disponible = activo && cv != null;
            boolean inscrito = false;
            for (CursoVersion cver : versionService.buscarPorCurso(ce.idCurso)) {
                if (versionesInscritas.contains(cver.getIdCursoVersion())) { inscrito = true; break; }
            }
            String titulo = cv != null ? cv.tituloCursoVersion
                    : (c != null ? "Curso #" + c.getIdCurso() : "Curso #" + ce.idCurso);
            sb.append("{\"idCursoEnRuta\":").append(ce.getIdCursoEnRuta())
              .append(",\"orden\":").append(ce.ordenCursoEnRuta)
              .append(",\"idCurso\":").append(ce.idCurso)
              .append(",\"tituloCurso\":\"").append(escapeJson(titulo)).append("\"")
              .append(",\"idCursoVersion\":").append(cv != null ? cv.getIdCursoVersion() : 0)
              .append(",\"activo\":").append(activo)
              .append(",\"disponible\":").append(disponible)
              .append(",\"inscrito\":").append(inscrito).append("}");
            if (i < cursos.size() - 1) sb.append(",");
        }
        sb.append("]}");
        return sb.toString();
    }

    public String cursosDisponiblesJson() {
        StringBuilder sb = new StringBuilder("[");
        boolean primero = true;
        for (Curso c : cursoJpaService.listarTodos()) {
            CursoVersion cv = versionService.obtenerVersionAprobadaCurso(c.getIdCurso());
            if (cv == null || !c.activoCurso) continue;
            if (!primero) sb.append(",");
            sb.append("{\"idCurso\":").append(c.getIdCurso())
              .append(",\"titulo\":\"").append(escapeJson(cv.tituloCursoVersion)).append("\"")
              .append(",\"nivel\":\"").append(escapeJson(cv.nivelDificultadCursoVersion)).append("\"}");
            primero = false;
        }
        return sb.append("]").toString();
    }

    public String perfilJson(int id) {
        Autodidacta a = perfilesJpaService.buscarAutodidactaPorId(id);
        if (a == null) {
            return "{\"error\":\"Autodidacta no encontrado\"}";
        }
        return "{\"id\":" + a.getIdAutodidacta()
            + ",\"nombre\":\"" + escapeJson(a.nombreUsuario) + "\""
            + ",\"email\":\"" + escapeJson(a.emailUsuario) + "\""
            + ",\"rol\":\"AUTODIDACTA\""
            + ",\"cargo\":\"" + escapeJson(a.cargoAutodidacta) + "\""
            + ",\"areaInteres\":\"" + escapeJson(a.areaInteresAutodidacta) + "\"}";
    }

    // ---------- Rutas (POST) ----------

    public Resultado crearRuta(String nombre, String nivelParam, String descripcion, int sesionId) {
        RutaAprendizaje r = new RutaAprendizaje();
        r.nombreRutaAprendizaje = nombre;
        r.nivelRutaAprendizaje = parseInt(nivelParam, 1);
        r.descripcionRutaAprendizaje = descripcion;
        r.idAutodidacta = sesionId; // la ruta siempre es de la sesion
        boolean ok = rutaService.crearRutaAprendizaje(r);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Ruta creada\",\"id\":" + r.getIdRutaAprendizaje() + "}"
                : "{\"error\":\"No se pudo crear la ruta\"}");
    }

    public Resultado actualizarRuta(RutaAprendizaje r, String nombre, String nivel, String descripcion) {
        if (nombre != null && !nombre.isEmpty()) r.nombreRutaAprendizaje = nombre;
        if (nivel != null && !nivel.isEmpty()) r.nivelRutaAprendizaje = parseInt(nivel, r.nivelRutaAprendizaje);
        if (descripcion != null) r.descripcionRutaAprendizaje = descripcion;
        boolean ok = rutaService.actualizarRutaAprendizaje(r);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Ruta actualizada\"}"
                : "{\"error\":\"No se pudo actualizar\"}");
    }

    public boolean eliminarRuta(int idRuta) {
        return rutaService.eliminarRutaAprendizaje(idRuta);
    }

    public boolean existeCursoEnRuta(int rutaId, int cursoId) {
        return cursoEnRutaService.existeCursoEnRuta(rutaId, cursoId);
    }

    public boolean agregarCurso(int rutaId, int cursoId, int orden) {
        return cursoEnRutaService.asignarCursoEnRuta(rutaId, cursoId, orden);
    }

    public boolean quitarCurso(int idCursoEnRuta) {
        return cursoEnRutaService.eliminarCursoEnRuta(idCursoEnRuta);
    }

    public boolean cambiarOrden(int idCursoEnRuta, int nuevoOrden) {
        return cursoEnRutaService.cambiarOrdenCursoEnRuta(idCursoEnRuta, nuevoOrden);
    }

    public boolean guardarCursosRuta(int rutaId, List<Integer> idsCursos) {
        return cursoEnRutaService.reemplazarCursosDeRuta(rutaId, idsCursos);
    }

    // ---------- Perfil ----------

    public Resultado actualizarPerfil(int id, DatosPerfil datos) {
        Autodidacta a = perfilesJpaService.buscarAutodidactaPorId(id);
        if (a == null) {
            return new Resultado(200, "{\"error\":\"Autodidacta no encontrado\"}");
        }
        if (datos.nombre() != null && !datos.nombre().isEmpty()) a.nombreUsuario = datos.nombre();
        if (datos.email() != null && !datos.email().isEmpty()) a.emailUsuario = datos.email();
        if (datos.contrasena() != null && !datos.contrasena().isEmpty()) {
            String errorPass = PasswordUtil.validar(datos.contrasena());
            if (errorPass != null) {
                return new Resultado(200, "{\"error\":\"" + escapeJson(errorPass) + "\"}");
            }
            a.contrasenaHashUsuario = PasswordUtil.hashear(datos.contrasena());
        }
        if (datos.cargo() != null) a.cargoAutodidacta = datos.cargo();
        if (datos.areaInteres() != null) a.areaInteresAutodidacta = datos.areaInteres();

        boolean okUsuario = usuarioJpaService.actualizarUsuario(a);
        boolean okAuto = perfilesJpaService.actualizarAutodidacta(a);
        return new Resultado(200, (okUsuario || okAuto)
                ? "{\"mensaje\":\"Perfil actualizado\"}"
                : "{\"error\":\"No se pudo actualizar\"}");
    }

    public static int parseInt(String valor, int defecto) {
        if (valor == null || valor.isEmpty()) return defecto;
        try { return Integer.parseInt(valor); } catch (NumberFormatException e) { return defecto; }
    }

    private String escapeJson(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }
}
