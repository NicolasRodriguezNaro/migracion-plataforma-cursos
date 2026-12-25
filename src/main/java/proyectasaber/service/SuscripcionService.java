package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.Pago;
import proyectasaber.domain.PlanSuscripcion;
import proyectasaber.domain.Suscripcion;
import proyectasaber.domain.Usuario;
import proyectasaber.domain.enums.EstadoPago;
import proyectasaber.domain.enums.EstadoSuscripcion;
import proyectasaber.domain.enums.Rol;
import proyectasaber.domain.enums.TipoPlan;

import java.util.List;

/**
 * Logica de negocio de suscripciones de usuarios (portada de SuscripcionServlet):
 * consulta de suscripciones/pagos, suscripcion de pago pendiente, plan gratuito,
 * cancelacion y renovacion.
 */
@Service
public class SuscripcionService {

    private final SuscripcionJpaService suscripcionJpaService;
    private final PagoJpaService pagoJpaService;
    private final PlanSuscripcionService planSuscripcionService;
    private final UsuarioJpaService usuarioJpaService;

    public SuscripcionService(PlanSuscripcionService planSuscripcionService,
                              UsuarioJpaService usuarioJpaService,
                              SuscripcionJpaService suscripcionJpaService,
                              PagoJpaService pagoJpaService) {
        this.planSuscripcionService = planSuscripcionService;
        this.usuarioJpaService = usuarioJpaService;
        this.suscripcionJpaService = suscripcionJpaService;
        this.pagoJpaService = pagoJpaService;
    }

    /** Resultado de una operacion: estado HTTP + cuerpo JSON. */
    public record Resultado(int status, String json) {
    }

    // ---------- Consultas ----------

    public Suscripcion buscarPorId(int id) {
        return suscripcionJpaService.buscarPorId(id);
    }

    public String toJson(Suscripcion s) {
        return "{\"id\":" + s.getIdSuscripcion() +
            ",\"estado\":\"" + (s.estadoSuscripcion != null ? s.estadoSuscripcion.name() : "") + "\"" +
            ",\"idUsuario\":" + s.idUsuarioConSuscripcion +
            ",\"idPlan\":" + s.idPlanSuscripcion +
            ",\"fechaInicio\":\"" + s.fechaInicioSuscripcion + "\"" +
            ",\"fechaFin\":\"" + (s.fechaFinSuscripcion != null ? s.fechaFinSuscripcion : "") + "\"}";
    }

    public String toJsonConPlan(Suscripcion s) {
        String base = toJson(s);
        PlanSuscripcion plan = planSuscripcionService.buscarPorId(s.idPlanSuscripcion);
        String nombre = plan != null ? plan.nombrePlanSuscripcion : "";
        String tipo = (plan != null && plan.tipoPlanPlanSuscripcion != null) ? plan.tipoPlanPlanSuscripcion.name() : "";
        return base.substring(0, base.length() - 1)
            + ",\"planNombre\":\"" + escapeJson(nombre) + "\""
            + ",\"planTipo\":\"" + escapeJson(tipo) + "\"}";
    }

    public String pagosJson(int suscripcionId) {
        List<Pago> pagos = pagoJpaService.buscarPorSuscripcion(suscripcionId);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < pagos.size(); i++) {
            Pago p = pagos.get(i);
            sb.append("{\"id\":").append(p.getIdPago())
              .append(",\"monto\":").append(p.montoPago)
              .append(",\"metodo\":\"").append(escapeJson(p.metodoPago)).append("\"")
              .append(",\"estado\":\"").append(p.estadoPago != null ? p.estadoPago.name() : "").append("\"")
              .append(",\"fecha\":\"").append(p.fechaPago).append("\"")
              .append(",\"referencia\":\"").append(escapeJson(p.referenciaWompiPago != null ? p.referenciaWompiPago : "")).append("\"}");
            if (i < pagos.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    public String suscripcionesUsuarioJson(int usuarioId) {
        List<Suscripcion> lista = suscripcionJpaService.buscarPorUsuarioConSuscripcion(usuarioId);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            sb.append(toJsonConPlan(lista.get(i)));
            if (i < lista.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    // ---------- Altas y cambios ----------

    private boolean esAdministrador(int usuarioId) {
        Usuario u = usuarioJpaService.buscarPorId(usuarioId);
        return u != null && u.rolUsuario == Rol.ADMINISTRADOR;
    }

    public Resultado suscribirOPagar(Integer sesionId, int planId) {
        if (sesionId == null || esAdministrador(sesionId)) {
            return new Resultado(200, "{\"error\":\"El administrador no puede tener suscripciones\"}");
        }
        PlanSuscripcion plan = planSuscripcionService.buscarPorId(planId);
        if (plan == null || !plan.activoPlanSuscripcion) {
            return new Resultado(200, "{\"error\":\"Plan no encontrado o inactivo\"}");
        }
        if (plan.rolAplicablePlanSuscripcion == Rol.DOCENTE) {
            return new Resultado(200, "{\"error\":\"Los docentes usan los planes de creador Free/Pro en Finanzas y Plan\"}");
        }
        if (plan.tipoPlanPlanSuscripcion == TipoPlan.FREE) {
            return new Resultado(200, "{\"error\":\"Este plan es gratuito; no requiere pago\"}");
        }
        Usuario usuarioPlan = usuarioJpaService.buscarPorId(sesionId);
        if (usuarioPlan == null || plan.rolAplicablePlanSuscripcion == null
                || usuarioPlan.rolUsuario != plan.rolAplicablePlanSuscripcion) {
            return new Resultado(200, "{\"error\":\"El plan no aplica a tu rol\"}");
        }

        // La suscripcion queda PENDIENTE y el monto SIEMPRE sale del plan,
        // nunca del cliente. Se activa cuando Wompi confirma el pago.
        Suscripcion s = new Suscripcion();
        s.fechaInicioSuscripcion = new java.util.Date();
        s.fechaFinSuscripcion = new java.util.Date(System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000);
        s.estadoSuscripcion = EstadoSuscripcion.PENDIENTE;
        s.idUsuarioConSuscripcion = sesionId;
        s.idPlanSuscripcion = planId;
        if (!suscripcionJpaService.crearSuscripcion(s)) {
            return new Resultado(200, "{\"error\":\"No se pudo crear la suscripcion\"}");
        }

        Pago p = new Pago();
        p.montoPago = plan.precioMensualPlanSuscripcion;
        p.metodoPago = "WOMPI";
        p.fechaPago = new java.util.Date();
        p.estadoPago = EstadoPago.PENDIENTE;
        p.idSuscripcion = s.getIdSuscripcion();
        boolean pagoOk = pagoJpaService.crearPago(p);

        if (pagoOk) {
            return new Resultado(200, "{\"mensaje\":\"Suscripcion creada y pago registrado\""
                    + ",\"suscripcionId\":" + s.getIdSuscripcion()
                    + ",\"pagoId\":" + p.getIdPago()
                    + ",\"estado\":\"PENDIENTE\"}");
        }
        return new Resultado(200, "{\"error\":\"No se pudo registrar el pago\"}");
    }

    public Resultado crearFree(Integer sesionId, int planId) {
        if (sesionId == null || esAdministrador(sesionId)) {
            return new Resultado(200, "{\"error\":\"El administrador no puede tener suscripciones\"}");
        }
        PlanSuscripcion plan = planSuscripcionService.buscarPorId(planId);
        if (plan == null) {
            return new Resultado(200, "{\"error\":\"Plan no encontrado\"}");
        }
        // Solo se puede activar por esta via el plan gratuito que aplica al rol.
        if (plan.tipoPlanPlanSuscripcion != TipoPlan.FREE) {
            return new Resultado(200, "{\"error\":\"El plan solicitado no es gratuito\"}");
        }
        if (plan.rolAplicablePlanSuscripcion == Rol.DOCENTE) {
            return new Resultado(200, "{\"error\":\"Los docentes usan los planes de creador Free/Pro en Finanzas y Plan\"}");
        }
        Usuario u = usuarioJpaService.buscarPorId(sesionId);
        if (u == null || plan.rolAplicablePlanSuscripcion == null
                || u.rolUsuario != plan.rolAplicablePlanSuscripcion) {
            return new Resultado(200, "{\"error\":\"El plan no aplica a tu rol\"}");
        }
        // Idempotente: si ya tiene este plan activo, se devuelve la misma suscripcion.
        suscripcionJpaService.vencerExpiradas(sesionId, planId);
        Suscripcion activa = suscripcionJpaService.buscarActivaPorUsuarioYPlan(sesionId, planId);
        if (activa != null) {
            return new Resultado(200, "{\"mensaje\":\"Suscripcion free ya activa\",\"id\":" + activa.getIdSuscripcion() + "}");
        }

        Suscripcion s = new Suscripcion();
        s.fechaInicioSuscripcion = new java.util.Date();
        s.estadoSuscripcion = EstadoSuscripcion.ACTIVA;
        s.idUsuarioConSuscripcion = sesionId;
        s.idPlanSuscripcion = planId;
        boolean ok = suscripcionJpaService.crearSuscripcionGratuitaSuscripcion(s);
        if (!ok) {
            Suscripcion concurrente = suscripcionJpaService.buscarActivaPorUsuarioYPlan(sesionId, planId);
            if (concurrente != null) {
                return new Resultado(409, "{\"mensaje\":\"Suscripcion free ya activa\",\"id\":"
                        + concurrente.getIdSuscripcion() + "}");
            }
        }
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Suscripcion free creada\",\"id\":" + s.getIdSuscripcion() + "}"
                : "{\"error\":\"No se pudo crear\"}");
    }

    public Resultado cancelar(int id) {
        boolean ok = suscripcionJpaService.cancelarSuscripcion(id, "Cancelada por usuario");
        return new Resultado(200, ok ? "{\"mensaje\":\"Cancelada\"}" : "{\"error\":\"No se pudo cancelar\"}");
    }

    public Resultado renovar(int id) {
        boolean ok = suscripcionJpaService.renovarSuscripcion(id, 0);
        return new Resultado(200, ok ? "{\"mensaje\":\"Renovada\"}" : "{\"error\":\"No se pudo renovar\"}");
    }

    private String escapeJson(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }
}
