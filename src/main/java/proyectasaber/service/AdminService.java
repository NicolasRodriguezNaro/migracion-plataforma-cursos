package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.config.ConfiguracionBD;
import proyectasaber.config.Conexion;
import proyectasaber.domain.Administrador;
import proyectasaber.domain.ConfiguracionSistema;
import proyectasaber.domain.Curso;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.Docente;
import proyectasaber.domain.PasswordUtil;
import proyectasaber.domain.PlanSuscripcion;
import proyectasaber.domain.ReporteDesempeno;
import proyectasaber.domain.Suscripcion;
import proyectasaber.domain.Usuario;
import proyectasaber.domain.enums.EstadoCursoVersion;
import proyectasaber.domain.enums.Rol;
import proyectasaber.domain.enums.TipoPlan;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

/**
 * Logica de negocio del panel de administracion (portada de AdminServlet):
 * resumen global, revision de cursos, reportes, planes, suscripciones,
 * configuracion del sistema y de pagos, docentes y cuotas.
 */
@Service
public class AdminService {

    private static final BigDecimal PRECIO_MAX_PLAN = new BigDecimal("1000000");

    private final CursoJpaService cursoJpaService;
    private final CursoVersionService versionService;
    private final ReporteDesempenoService reporteDesempenoService;
    private final SuscripcionJpaService suscripcionJpaService;
    private final PlanSuscripcionService planSuscripcionService;
    private final ConfiguracionSistemaService configuracionSistemaService;
    private final ConfiguracionPagosWompiService configuracionPagosWompiService;
    private final UsuarioJpaService usuarioJpaService;
    private final ResumenGlobalJpaService resumenGlobalService;
    private final PerfilesJpaService perfilesJpaService;
    private final RecursoMultimediaJpaService recursoJpaService;

    public AdminService(ReporteDesempenoService reporteDesempenoService,
                        ConfiguracionSistemaService configuracionSistemaService,
                        PlanSuscripcionService planSuscripcionService,
                        ConfiguracionPagosWompiService configuracionPagosWompiService,
                        CursoJpaService cursoJpaService,
                        CursoVersionService versionService,
                        RecursoMultimediaJpaService recursoJpaService,
                        UsuarioJpaService usuarioJpaService,
                        PerfilesJpaService perfilesJpaService,
                        ResumenGlobalJpaService resumenGlobalService,
                        SuscripcionJpaService suscripcionJpaService) {
        this.reporteDesempenoService = reporteDesempenoService;
        this.configuracionSistemaService = configuracionSistemaService;
        this.planSuscripcionService = planSuscripcionService;
        this.configuracionPagosWompiService = configuracionPagosWompiService;
        this.cursoJpaService = cursoJpaService;
        this.versionService = versionService;
        this.recursoJpaService = recursoJpaService;
        this.usuarioJpaService = usuarioJpaService;
        this.perfilesJpaService = perfilesJpaService;
        this.resumenGlobalService = resumenGlobalService;
        this.suscripcionJpaService = suscripcionJpaService;
    }

    /** Resultado de una operacion: estado HTTP + cuerpo JSON. */
    public record Resultado(int status, String json) {
    }

    /** Datos editables del perfil administrador. */
    public record DatosPerfil(String nombre, String email, String contrasena, String cargo) {
    }

    // ---------- Lecturas (GET) ----------

    public String resumenGlobalJson() {
        // Indicadores globales del sistema para el administrador.
        ResumenGlobalJpaService.Resumen r = resumenGlobalService.obtener();
        return "{\"usuarios\":" + r.usuarios
                + ",\"cursosActivos\":" + r.cursosActivos
                + ",\"inscripciones\":" + r.inscripciones
                + ",\"certificados\":" + r.certificados + "}";
    }

    public String cursosPendientesJson() {
        StringBuilder sb = new StringBuilder("[");
        boolean primero = true;
        for (Curso c : cursoJpaService.listarTodos()) {
            for (CursoVersion cv : versionService.buscarPorCurso(c.getIdCurso())) {
                if (cv.estadoCursoVersion == EstadoCursoVersion.PENDIENTE) {
                    if (!primero) sb.append(",");
                    Usuario docente = usuarioJpaService.buscarPorId(c.idDocente);
                    String nombreDocente = docente != null ? docente.nombreUsuario : "";
                    sb.append("{\"id\":").append(cv.getIdCursoVersion())
                      .append(",\"titulo\":\"").append(escapeJson(cv.tituloCursoVersion)).append("\"")
                      .append(",\"estado\":\"").append(cv.estadoCursoVersion.name()).append("\"")
                      .append(",\"activoCurso\":").append(c.activoCurso)
                      .append(",\"idCurso\":").append(cv.idCurso)
                      .append(",\"idDocente\":").append(c.idDocente)
                      .append(",\"precio\":").append(c.precioCurso != null ? c.precioCurso : BigDecimal.ZERO)
                      .append(",\"docenteNombre\":\"").append(escapeJson(nombreDocente)).append("\"}");
                    primero = false;
                }
            }
        }
        return sb.append("]").toString();
    }

    public String reportesJson() {
        StringBuilder sb = new StringBuilder("[");
        boolean primero = true;
        for (ReporteDesempeno r : listarTodosReportes()) {
            CursoVersion cv = versionService.buscarPorId(r.idCursoVersion);
            if (!primero) sb.append(",");
            sb.append("{\"id\":").append(r.getIdReporteDesempeno())
              .append(",\"periodo\":\"").append(escapeJson(r.periodoReporteDesempeno)).append("\"")
              .append(",\"promedio\":").append(r.promedioNotasReporteDesempeno)
              .append(",\"totalInscripciones\":").append(r.totalInscripcionesReporteDesempeno)
              .append(",\"fecha\":\"").append(r.fechaGeneracionReporteDesempeno != null ? r.fechaGeneracionReporteDesempeno : "").append("\"")
              .append(",\"idCursoVersion\":").append(r.idCursoVersion)
              .append(",\"tituloCurso\":\"").append(cv != null ? escapeJson(cv.tituloCursoVersion) : "").append("\"}");
            primero = false;
        }
        return sb.append("]").toString();
    }

    public String resumenReporteJson(int id) {
        String resumen = reporteDesempenoService.obtenerResumen(id);
        return "{\"resumen\":\"" + escapeJson(resumen) + "\"}";
    }

    public String suscripcionesJson(Integer usuarioId) {
        List<Suscripcion> lista = usuarioId != null
                ? suscripcionJpaService.buscarPorUsuarioConSuscripcion(usuarioId)
                : suscripcionJpaService.listarTodas();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            Suscripcion s = lista.get(i);
            Usuario u = usuarioJpaService.buscarPorId(s.idUsuarioConSuscripcion);
            PlanSuscripcion plan = planSuscripcionService.buscarPorId(s.idPlanSuscripcion);
            sb.append("{\"id\":").append(s.getIdSuscripcion())
              .append(",\"estado\":\"").append(s.estadoSuscripcion != null ? s.estadoSuscripcion.name() : "").append("\"")
              .append(",\"idUsuario\":").append(s.idUsuarioConSuscripcion)
              .append(",\"nombreUsuario\":\"").append(u != null ? escapeJson(u.nombreUsuario) : "").append("\"")
              .append(",\"emailUsuario\":\"").append(u != null ? escapeJson(u.emailUsuario) : "").append("\"")
              .append(",\"idPlan\":").append(s.idPlanSuscripcion)
              .append(",\"nombrePlan\":\"").append(plan != null ? escapeJson(plan.nombrePlanSuscripcion) : "").append("\"")
              .append(",\"fechaInicio\":\"").append(s.fechaInicioSuscripcion).append("\"")
              .append(",\"fechaFin\":\"").append(s.fechaFinSuscripcion != null ? s.fechaFinSuscripcion : "").append("\"}");
            if (i < lista.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    public String planesJson() {
        List<PlanSuscripcion> lista = planSuscripcionService.listarTodos();
        StringBuilder sb = new StringBuilder("[");
        boolean primero = true;
        for (PlanSuscripcion p : lista) {
            // Los planes legacy de DOCENTE fueron reemplazados por plan_creador
            // (Free/Pro) y no se exponen en /api/admin.
            if (p.rolAplicablePlanSuscripcion == Rol.DOCENTE) continue;
            if (!primero) sb.append(",");
            sb.append(toJsonPlan(p));
            primero = false;
        }
        return sb.append("]").toString();
    }

    public String planesPorRolJson(String rolPlan) {
        if ("DOCENTE".equalsIgnoreCase(rolPlan)) {
            return "[]";
        }
        List<PlanSuscripcion> lista = planSuscripcionService.listarActivosPorRol(rolPlan);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            sb.append(toJsonPlan(lista.get(i)));
            if (i < lista.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    public String configuracionSistemaJson() {
        ConfiguracionSistema c = configuracionSistemaService.buscar();
        if (c == null) {
            return "{\"error\":\"No hay configuracion\"}";
        }
        boolean keyConfigurada = c.apiKeyIAConfiguracionSistema != null
                && !c.apiKeyIAConfiguracionSistema.trim().isEmpty();
        return "{\"id\":" + c.getIdConfiguracionSistema()
            + ",\"proveedorIA\":\"" + escapeJson(c.proveedorIAConfiguracionSistema) + "\""
            + ",\"modeloIA\":\"" + escapeJson(c.modeloIAConfiguracionSistema) + "\""
            + ",\"apiKeyIA\":\"" + (keyConfigurada ? "********" : "") + "\""
            + ",\"apiKeyIAConfigurada\":" + keyConfigurada
            + ",\"umbralPorDefecto\":" + c.umbralAprobacionPorDefectoConfiguracionSistema
            + ",\"duracionMaximaOral\":" + c.duracionMaximaEvaluacionOralConfiguracionSistema
            + ",\"valida\":" + configuracionSistemaService.validarConfiguracionSistema(c.getIdConfiguracionSistema()) + "}";
    }

    public String configuracionPagosJson() {
        ServicioPagosWompi cfg = configuracionPagosWompiService.buscar();
        if (cfg == null) {
            return "{\"configurada\":false,\"activo\":false}";
        }
        String entorno = ServicioPagosWompi.entornoParaPublicKey(cfg.publicKey);
        String baseDerivada = ServicioPagosWompi.urlBaseParaPublicKey(cfg.publicKey);
        if (!baseDerivada.isEmpty()) cfg.urlBaseServicioPagosWompi = baseDerivada;
        return "{\"configurada\":" + cfg.estaConfigurado()
            + ",\"id\":" + cfg.getIdServicioPagosWompi()
            + ",\"publicKey\":\"" + escapeJson(cfg.publicKey) + "\""
            + ",\"privateKeyConfigurada\":" + (cfg.privateKey != null && !cfg.privateKey.isEmpty())
            + ",\"integritySecretConfigurada\":" + (cfg.integritySecret != null && !cfg.integritySecret.isEmpty())
            + ",\"eventsSecretConfigurada\":" + (cfg.eventsSecret != null && !cfg.eventsSecret.isEmpty())
            + ",\"activo\":" + cfg.activo
            + ",\"entorno\":\"" + escapeJson(entorno) + "\""
            + ",\"urlBase\":\"" + escapeJson(ServicioPagosWompi.urlBaseParaPublicKey(cfg.publicKey)) + "\"}";
    }

    public String perfilAdministradorJson(int id) {
        Administrador a = perfilesJpaService.buscarAdministradorPorId(id);
        if (a == null) {
            return "{\"error\":\"Administrador no encontrado\"}";
        }
        return "{\"id\":" + a.getIdAdministrador()
            + ",\"nombre\":\"" + escapeJson(a.nombreUsuario) + "\""
            + ",\"email\":\"" + escapeJson(a.emailUsuario) + "\""
            + ",\"rol\":\"ADMINISTRADOR\""
            + ",\"cargo\":\"" + escapeJson(a.cargoAdministrador) + "\"}";
    }

    public String todosJson() {
        List<CursoVersion> todas = versionService.listarTodas();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < todas.size(); i++) {
            CursoVersion cv = todas.get(i);
            sb.append("{\"id\":").append(cv.getIdCursoVersion())
              .append(",\"titulo\":\"").append(escapeJson(cv.tituloCursoVersion)).append("\"")
              .append(",\"estado\":\"").append(cv.estadoCursoVersion != null ? cv.estadoCursoVersion.name() : "").append("\"")
              .append(",\"nivel\":\"").append(cv.nivelDificultadCursoVersion != null ? cv.nivelDificultadCursoVersion : "").append("\"")
              .append(",\"idCurso\":").append(cv.idCurso).append("}");
            if (i < todas.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    public String secretosPendientesJson() {
        int n = SecretosMigracion.contarPendientes();
        return "{\"pendientes\":" + n + "}";
    }

    public String migrarSecretosJson() throws Exception {
        SecretosMigracion.Resultado r = SecretosMigracion.migrar();
        return "{\"mensaje\":\"Migracion completada\",\"ia\":" + r.ia
                + ",\"wompiPrivada\":" + r.wompiPrivada + ",\"wompiIntegridad\":" + r.wompiIntegridad
                + ",\"wompiEventos\":" + r.wompiEventos + ",\"total\":" + r.total() + "}";
    }

    // ---------- Revision de cursos ----------

    public Resultado aprobarCurso(int cursoVersionId) {
        CursoVersion cv = versionService.buscarPorId(cursoVersionId);
        if (cv == null) {
            return new Resultado(200, "{\"error\":\"Version no encontrada\"}");
        }
        boolean ok = versionService.aprobarCursoVersion(cursoVersionId);
        // Al aprobar una version, el curso se publica (se activa) para que sea visible.
        if (ok && cv.idCurso > 0) {
            cursoJpaService.activarCurso(cv.idCurso);
        }
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Curso aprobado y publicado\"}"
                : "{\"error\":\"No se pudo aprobar\"}");
    }

    public Resultado rechazarCurso(int cursoVersionId) {
        CursoVersion cv = versionService.buscarPorId(cursoVersionId);
        if (cv == null) {
            return new Resultado(200, "{\"error\":\"Version no encontrada\"}");
        }
        boolean ok = versionService.marcarBorradorCursoVersion(cursoVersionId);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Curso devuelto a borrador\"}"
                : "{\"error\":\"No se pudo rechazar\"}");
    }

    // ---------- Reportes ----------

    public Resultado generarReporte(int cursoVersionId, String periodo) {
        ReporteDesempeno reporte = reporteDesempenoService.generarYGuardar(cursoVersionId);
        if (reporte != null && periodo != null && !periodo.trim().isEmpty()) {
            reporte.periodoReporteDesempeno = periodo;
            reporteDesempenoService.actualizar(reporte);
        }
        return new Resultado(200, reporte != null
                ? "{\"mensaje\":\"Reporte generado\",\"id\":" + reporte.getIdReporteDesempeno() + "}"
                : "{\"error\":\"No se pudo generar\"}");
    }

    public Resultado eliminarReporte(int id) {
        boolean ok = reporteDesempenoService.eliminar(id);
        return new Resultado(200, ok ? "{\"mensaje\":\"Reporte eliminado\"}" : "{\"error\":\"No se pudo eliminar\"}");
    }

    // ---------- Suscripciones ----------

    public Resultado cancelarSuscripcion(int id) {
        boolean ok = suscripcionJpaService.cancelarSuscripcion(id, "Cancelada por administrador");
        return new Resultado(200, ok ? "{\"mensaje\":\"Suscripcion cancelada\"}" : "{\"error\":\"No se pudo cancelar\"}");
    }

    // ---------- Planes ----------

    public Resultado crearPlan(String nombre, String precioParam, String rolAplicable,
            String tipoPlan, String beneficios) {
        PlanSuscripcion p = new PlanSuscripcion();
        p.nombrePlanSuscripcion = nombre;
        BigDecimal precio = parsePrecio(precioParam);
        if (precio == null || precio.compareTo(BigDecimal.ZERO) < 0
                || precio.compareTo(PRECIO_MAX_PLAN) > 0) {
            return new Resultado(200, "{\"error\":\"El precio debe estar entre 0 y 1.000.000\"}");
        }
        p.precioMensualPlanSuscripcion = precio;
        p.activoPlanSuscripcion = true;
        p.rolAplicablePlanSuscripcion = parseRol(rolAplicable);
        p.tipoPlanPlanSuscripcion = parseTipoPlan(tipoPlan);
        if (p.rolAplicablePlanSuscripcion == null || p.tipoPlanPlanSuscripcion == null) {
            return new Resultado(200, "{\"error\":\"Rol y tipo son requeridos\"}");
        }
        if (p.rolAplicablePlanSuscripcion == Rol.DOCENTE) {
            return new Resultado(200, "{\"error\":\"Los planes de docentes se administran en Liquidaciones (planes de creadores Free/Pro)\"}");
        }
        if (planSuscripcionService.buscarPorRolYTipo(p.rolAplicablePlanSuscripcion.name(), p.tipoPlanPlanSuscripcion.name()) != null) {
            return new Resultado(200, "{\"error\":\"Ya existe un plan de ese tipo para ese rol\"}");
        }
        p.beneficiosPlanSuscripcion = parseBeneficios(beneficios);
        boolean ok = planSuscripcionService.crearPlanSuscripcion(p);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Plan creado\",\"id\":" + p.getIdPlanSuscripcion() + "}"
                : "{\"error\":\"No se pudo crear\"}");
    }

    public Resultado actualizarPlan(int id, String nombre, String precio, String beneficios) {
        PlanSuscripcion p = planSuscripcionService.buscarPorId(id);
        if (p == null) {
            return new Resultado(200, "{\"error\":\"Plan no encontrado\"}");
        }
        if (p.rolAplicablePlanSuscripcion == Rol.DOCENTE) {
            return new Resultado(200, "{\"error\":\"Los planes legacy de docentes no se pueden modificar; use planes de creadores\"}");
        }
        // El plan Free solo permite editar beneficios (precio 0, rol y tipo fijos).
        boolean esFree = p.tipoPlanPlanSuscripcion == TipoPlan.FREE;
        if (beneficios != null) p.beneficiosPlanSuscripcion = parseBeneficios(beneficios);
        if (!esFree) {
            if (nombre != null && !nombre.trim().isEmpty()) p.nombrePlanSuscripcion = nombre.trim();
            if (precio != null && !precio.trim().isEmpty()) {
                BigDecimal precioVal = parsePrecio(precio);
                if (precioVal == null || precioVal.compareTo(BigDecimal.ZERO) < 0
                        || precioVal.compareTo(PRECIO_MAX_PLAN) > 0) {
                    return new Resultado(200, "{\"error\":\"El precio debe estar entre 0 y 1.000.000\"}");
                }
                p.precioMensualPlanSuscripcion = precioVal;
            }
        }
        boolean ok = planSuscripcionService.actualizarPlanSuscripcion(p);
        return new Resultado(200, ok ? "{\"mensaje\":\"Plan actualizado\"}" : "{\"error\":\"No se pudo actualizar\"}");
    }

    public Resultado activarPlan(int idPlanActivar) {
        PlanSuscripcion planActivar = planSuscripcionService.buscarPorId(idPlanActivar);
        if (planActivar == null) {
            return new Resultado(200, "{\"error\":\"Plan no encontrado\"}");
        }
        if (planActivar.rolAplicablePlanSuscripcion == Rol.DOCENTE) {
            return new Resultado(200, "{\"error\":\"Los planes legacy de docentes no se pueden activar\"}");
        }
        boolean ok = planSuscripcionService.activarPlanSuscripcion(idPlanActivar);
        return new Resultado(200, ok ? "{\"mensaje\":\"Plan activado\"}" : "{\"error\":\"No se pudo activar\"}");
    }

    public Resultado desactivarPlan(int id) {
        PlanSuscripcion p = planSuscripcionService.buscarPorId(id);
        if (p == null) {
            return new Resultado(200, "{\"error\":\"Plan no encontrado\"}");
        }
        if (p.rolAplicablePlanSuscripcion == Rol.DOCENTE) {
            return new Resultado(200, "{\"error\":\"Los planes legacy de docentes no se pueden modificar\"}");
        }
        if (p.tipoPlanPlanSuscripcion == TipoPlan.FREE) {
            return new Resultado(200, "{\"error\":\"El plan Free no se puede desactivar\"}");
        }
        String rolPlan = p.rolAplicablePlanSuscripcion != null ? p.rolAplicablePlanSuscripcion.name() : "";
        if (p.activoPlanSuscripcion && planSuscripcionService.contarActivosPorRol(rolPlan) <= 1) {
            return new Resultado(200, "{\"error\":\"El rol debe tener al menos un plan activo\"}");
        }
        boolean ok = planSuscripcionService.desactivarPlanSuscripcion(p.getIdPlanSuscripcion());
        return new Resultado(200, ok ? "{\"mensaje\":\"Plan desactivado\"}" : "{\"error\":\"No se pudo desactivar\"}");
    }

    public Resultado eliminarPlan(int id) {
        PlanSuscripcion p = planSuscripcionService.buscarPorId(id);
        if (p == null) {
            return new Resultado(200, "{\"error\":\"Plan no encontrado\"}");
        }
        if (p.rolAplicablePlanSuscripcion == Rol.DOCENTE) {
            return new Resultado(200, "{\"error\":\"Los planes legacy de docentes no se pueden eliminar\"}");
        }
        if (p.tipoPlanPlanSuscripcion == TipoPlan.FREE) {
            return new Resultado(200, "{\"error\":\"El plan Free no se puede eliminar\"}");
        }
        String rolPlan = p.rolAplicablePlanSuscripcion != null ? p.rolAplicablePlanSuscripcion.name() : "";
        if (p.activoPlanSuscripcion && planSuscripcionService.contarActivosPorRol(rolPlan) <= 1) {
            return new Resultado(200, "{\"error\":\"El rol debe tener al menos un plan activo\"}");
        }
        if (suscripcionJpaService.contarPorPlan(p.getIdPlanSuscripcion()) > 0) {
            return new Resultado(409,
                    "{\"error\":\"No se puede eliminar: el plan tiene suscripciones asociadas\"}");
        }
        boolean ok = planSuscripcionService.eliminarPlanSuscripcion(p.getIdPlanSuscripcion());
        return new Resultado(200, ok ? "{\"mensaje\":\"Plan eliminado\"}" : "{\"error\":\"No se pudo eliminar\"}");
    }

    // ---------- Configuracion ----------

    public Resultado actualizarConfiguracionSistema(String proveedorIA, String modeloIA, String apiKeyIA,
            String umbralPorDefecto, String duracionMaximaOral) {
        ConfiguracionSistema c = configuracionSistemaService.buscar();
        if (c == null) {
            c = new ConfiguracionSistema();
        }
        if (proveedorIA != null && !proveedorIA.isEmpty()) c.proveedorIAConfiguracionSistema = proveedorIA;
        if (modeloIA != null && !modeloIA.isEmpty()) c.modeloIAConfiguracionSistema = modeloIA;
        if (apiKeyIA != null && !apiKeyIA.trim().isEmpty() && !"********".equals(apiKeyIA.trim())) {
            c.apiKeyIAConfiguracionSistema = apiKeyIA.trim();
        }
        if (umbralPorDefecto != null && !umbralPorDefecto.isEmpty()) {
            c.umbralAprobacionPorDefectoConfiguracionSistema = parseFloat(umbralPorDefecto);
        }
        if (duracionMaximaOral != null && !duracionMaximaOral.isEmpty()) {
            c.duracionMaximaEvaluacionOralConfiguracionSistema = parseInt(duracionMaximaOral);
        }

        boolean ok;
        if (c.getIdConfiguracionSistema() > 0) {
            ok = configuracionSistemaService.actualizarConfiguracionSistema(c);
        } else {
            ok = configuracionSistemaService.crearConfiguracionSistema(c);
        }
        return new Resultado(200, ok ? "{\"mensaje\":\"Configuracion actualizada\"}" : "{\"error\":\"No se pudo actualizar\"}");
    }

    public Resultado actualizarConfiguracionPagos(String publicKey, String privateKey,
            String integrity, String events) {
        ServicioPagosWompi cfg = configuracionPagosWompiService.buscar();
        if (cfg == null) cfg = ServicioPagosWompi.vacio();
        cfg.proveedorServicioPagosWompi = "WOMPI";

        if (publicKey != null && !publicKey.trim().isEmpty() && !"********".equals(publicKey.trim())) {
            cfg.publicKey = publicKey.trim();
        }
        if (privateKey != null && !privateKey.trim().isEmpty() && !"********".equals(privateKey.trim())) {
            cfg.privateKey = privateKey.trim();
        }
        if (integrity != null && !integrity.trim().isEmpty() && !"********".equals(integrity.trim())) {
            cfg.integritySecret = integrity.trim();
        }
        if (events != null && !events.trim().isEmpty() && !"********".equals(events.trim())) {
            cfg.eventsSecret = events.trim();
        }

        String entorno = ServicioPagosWompi.entornoParaPublicKey(cfg.publicKey);
        if ("DESCONOCIDO".equals(entorno)) {
            return new Resultado(200, "{\"error\":\"La public key debe empezar por pub_test_ o pub_prod_\"}");
        }
        if (!clavesDelMismoEntorno(cfg, entorno)) {
            return new Resultado(200, "{\"error\":\"Las claves de Wompi no pertenecen al mismo entorno\"}");
        }
        if (cfg.privateKey == null || cfg.privateKey.trim().isEmpty()) {
            return new Resultado(200, "{\"error\":\"La private key es obligatoria\"}");
        }
        if (cfg.integritySecret == null || cfg.integritySecret.trim().isEmpty()) {
            return new Resultado(200, "{\"error\":\"El integrity secret es obligatorio para firmar los pagos\"}");
        }

        cfg.urlBaseServicioPagosWompi = ServicioPagosWompi.urlBaseParaPublicKey(cfg.publicKey);
        cfg.activo = true;
        boolean ok = configuracionPagosWompiService.guardar(cfg);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Configuracion de Wompi guardada\",\"entorno\":\"" + entorno + "\"}"
                : "{\"error\":\"No se pudo guardar la configuracion de Wompi\"}");
    }

    // ---------- Perfil administrador ----------

    public Resultado actualizarPerfilAdministrador(int id, Integer idSesionActual,
            DatosPerfil datos, String baseUrl) throws Exception {
        Administrador a = perfilesJpaService.buscarAdministradorPorId(id);
        if (a == null) {
            return new Resultado(200, "{\"error\":\"Administrador no encontrado\"}");
        }
        String emailOriginal = a.emailUsuario;
        if (datos.nombre() != null && !datos.nombre().isEmpty()) a.nombreUsuario = datos.nombre();
        if (datos.email() != null) a.emailUsuario = datos.email();
        boolean contrasenaCambiada = false;
        if (datos.contrasena() != null && !datos.contrasena().isEmpty()) {
            String errorPass = PasswordUtil.validar(datos.contrasena());
            if (errorPass != null) {
                return new Resultado(200, "{\"error\":\"" + escapeJson(errorPass) + "\"}");
            }
            a.contrasenaHashUsuario = PasswordUtil.hashear(datos.contrasena());
            contrasenaCambiada = true;
        }
        if (datos.cargo() != null) a.cargoAdministrador = datos.cargo();

        int sesionConservar = idSesionActual != null ? idSesionActual : 0;

        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                PerfilService.Resultado res = PerfilService.actualizar(
                        conn, a, emailOriginal, contrasenaCambiada, sesionConservar, baseUrl, true,
                        usuarioJpaService, perfilesJpaService);
                if (!res.ok()) {
                    conn.rollback();
                    return new Resultado(200, "{\"error\":\"" + escapeJson(res.error) + "\"}");
                }
                conn.commit();
                if (res.emailCambio && ConfiguracionBD.requiereVerificacionCorreo("ADMINISTRADOR")) {
                    CorreoService.ResultadoEnvio envio = CorreoService.enviarVerificacionCuenta(
                            res.emailNuevo, a.nombreUsuario, res.enlaceVerificacion);
                    return new Resultado(200, envio.ok
                            ? "{\"mensaje\":\"Perfil actualizado. Verifica tu nuevo correo.\"}"
                            : "{\"mensaje\":\"Perfil actualizado, pero no se pudo enviar el correo de verificacion. Solicita un reenvio.\"}");
                }
                return new Resultado(200, "{\"mensaje\":\"Perfil actualizado\"}");
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    // ---------- Docentes y cuotas ----------

    public String docentesPendientesJson() {
        StringBuilder sb = new StringBuilder("[");
        boolean primero = true;
        for (Docente d : perfilesJpaService.listarDocentes()) {
            if (d.aprobadoDocente) continue;
            Usuario u = usuarioJpaService.buscarPorId(d.getIdDocente());
            if (!primero) sb.append(",");
            sb.append("{\"id\":").append(d.getIdDocente())
              .append(",\"nombre\":\"").append(escapeJson(u != null ? u.nombreUsuario : "")).append("\"")
              .append(",\"email\":\"").append(escapeJson(u != null ? u.emailUsuario : "")).append("\"")
              .append(",\"correoVerificado\":").append(u != null && u.correoVerificadoUsuario)
              .append(",\"activo\":").append(u != null && u.activoUsuario)
              .append(",\"materia\":\"").append(escapeJson(d.materiaDocente != null ? d.materiaDocente : "")).append("\"")
              .append(",\"institucion\":\"").append(escapeJson(d.institucionDocente != null ? d.institucionDocente : "")).append("\"}");
            primero = false;
        }
        return sb.append("]").toString();
    }

    public Resultado aprobarDocente(int idDoc) {
        boolean ok = perfilesJpaService.aprobarDocente(idDoc);
        return new Resultado(200, ok ? "{\"mensaje\":\"Docente aprobado\"}" : "{\"error\":\"No se pudo aprobar\"}");
    }

    public String usoAlmacenamientoJson(int docenteId) {
        Docente d = perfilesJpaService.buscarDocentePorId(docenteId);
        long cuota = d != null ? d.cuotaAlmacenamientoBytesDocente : 2147483648L;
        long uso = recursoJpaService.usoPorDocente(docenteId);
        return "{\"docenteId\":" + docenteId + ",\"usoBytes\":" + uso + ",\"cuotaBytes\":" + cuota + "}";
    }

    public Resultado actualizarCuota(int docenteId, String cuotaMB) {
        long mb = Long.parseLong(cuotaMB);
        if (mb < 0 || mb > 102400) {
            return new Resultado(200, "{\"error\":\"La cuota debe estar entre 0 y 102400 MB\"}");
        }
        boolean ok = perfilesJpaService.actualizarCuota(docenteId, mb * 1024L * 1024L);
        return new Resultado(200, ok ? "{\"mensaje\":\"Cuota actualizada\"}" : "{\"error\":\"No se pudo actualizar\"}");
    }

    // ---------- Auxiliares ----------

    private List<ReporteDesempeno> listarTodosReportes() {
        List<ReporteDesempeno> lista = new ArrayList<>();
        for (CursoVersion cv : versionService.listarAprobadas()) {
            lista.addAll(reporteDesempenoService.buscarPorCursoVersion(cv.getIdCursoVersion()));
        }
        return lista;
    }

    private String toJsonPlan(PlanSuscripcion p) {
        StringBuilder beneficios = new StringBuilder("[");
        for (int i = 0; i < p.beneficiosPlanSuscripcion.size(); i++) {
            beneficios.append("\"").append(escapeJson(p.beneficiosPlanSuscripcion.get(i))).append("\"");
            if (i < p.beneficiosPlanSuscripcion.size() - 1) beneficios.append(",");
        }
        beneficios.append("]");
        return "{\"id\":" + p.getIdPlanSuscripcion()
            + ",\"nombre\":\"" + escapeJson(p.nombrePlanSuscripcion) + "\""
            + ",\"rolAplicable\":\"" + (p.rolAplicablePlanSuscripcion != null ? p.rolAplicablePlanSuscripcion.name() : "") + "\""
            + ",\"tipo\":\"" + (p.tipoPlanPlanSuscripcion != null ? p.tipoPlanPlanSuscripcion.name() : "") + "\""
            + ",\"precio\":" + (p.precioMensualPlanSuscripcion != null ? p.precioMensualPlanSuscripcion : BigDecimal.ZERO)
            + ",\"beneficios\":\"" + escapeJson(String.join(", ", p.beneficiosPlanSuscripcion)) + "\""
            + ",\"activo\":" + p.activoPlanSuscripcion + "}";
    }

    private Rol parseRol(String valor) {
        if (valor == null || valor.isEmpty()) return null;
        try { return Rol.valueOf(valor); } catch (Exception e) { return null; }
    }

    private TipoPlan parseTipoPlan(String valor) {
        if (valor == null || valor.isEmpty()) return TipoPlan.FREE;
        try { return TipoPlan.valueOf(valor); } catch (Exception e) { return TipoPlan.FREE; }
    }

    private List<String> parseBeneficios(String valor) {
        List<String> lista = new ArrayList<>();
        if (valor != null && !valor.trim().isEmpty()) {
            for (String b : valor.split(",")) {
                if (!b.trim().isEmpty()) lista.add(b.trim());
            }
        }
        return lista;
    }

    private BigDecimal parsePrecio(String valor) {
        try {
            return new BigDecimal(valor.trim()).setScale(2, RoundingMode.HALF_UP);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean clavesDelMismoEntorno(ServicioPagosWompi cfg, String entorno) {
        String prefijoPrivada = "PRODUCCION".equals(entorno) ? "prv_prod_" : "prv_test_";
        String prefijoIntegridad = "PRODUCCION".equals(entorno) ? "prod_integrity_" : "test_integrity_";
        String prefijoEventos = "PRODUCCION".equals(entorno) ? "prod_events_" : "test_events_";
        if (cfg.privateKey != null && !cfg.privateKey.isEmpty() && !cfg.privateKey.startsWith(prefijoPrivada)) {
            return false;
        }
        if (cfg.integritySecret != null && !cfg.integritySecret.isEmpty()
                && !cfg.integritySecret.startsWith(prefijoIntegridad)) {
            return false;
        }
        return cfg.eventsSecret == null || cfg.eventsSecret.isEmpty()
                || cfg.eventsSecret.startsWith(prefijoEventos);
    }

    private float parseFloat(String valor) {
        try { return Float.parseFloat(valor); } catch (Exception e) { return 0f; }
    }

    private int parseInt(String valor) {
        try { return Integer.parseInt(valor); } catch (Exception e) { return 0; }
    }

    private String escapeJson(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }
}
