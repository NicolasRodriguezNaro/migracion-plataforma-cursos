package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.PlanSuscripcion;
import proyectasaber.domain.enums.Rol;
import proyectasaber.domain.enums.TipoPlan;
import proyectasaber.repository.jpa.PlanSuscripcionRepository;
import proyectasaber.util.LogUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Planes de suscripcion sobre Spring Data JPA. Conserva los nombres y la
 * semantica de PlanSuscripcionDAO para sus consumidores.
 */
@Service
public class PlanSuscripcionService {

    private static final Logger LOG = Logger.getLogger(PlanSuscripcionService.class.getName());

    private final PlanSuscripcionRepository repository;

    public PlanSuscripcionService(PlanSuscripcionRepository repository) {
        this.repository = repository;
    }

    public PlanSuscripcion buscarPorId(int idPlanSuscripcion) {
        try {
            return repository.findById(idPlanSuscripcion).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "PlanSuscripcionService.buscarPorId", e);
            return null;
        }
    }

    public List<PlanSuscripcion> listarTodos() {
        try {
            return repository.findAll();
        } catch (Exception e) {
            LogUtil.error(LOG, "PlanSuscripcionService.listarTodos", e);
            return new ArrayList<>();
        }
    }

    public List<PlanSuscripcion> listarActivos() {
        try {
            return repository.findByActivoPlanSuscripcionTrue();
        } catch (Exception e) {
            LogUtil.error(LOG, "PlanSuscripcionService.listarActivos", e);
            return new ArrayList<>();
        }
    }

    public PlanSuscripcion buscarPorRolYTipo(String rolPlanSuscripcion, String tipoPlan) {
        Rol rol = parseRol(rolPlanSuscripcion);
        TipoPlan tipo = parseTipo(tipoPlan);
        if (rol == null || tipo == null) return null;
        try {
            Optional<PlanSuscripcion> opt =
                    repository.findFirstByRolAplicablePlanSuscripcionAndTipoPlanPlanSuscripcion(rol, tipo);
            return opt.orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "PlanSuscripcionService.buscarPorRolYTipo", e);
            return null;
        }
    }

    public List<PlanSuscripcion> listarPorRol(String rolPlanSuscripcion) {
        return listarPorRol(rolPlanSuscripcion, false);
    }

    public List<PlanSuscripcion> listarActivosPorRol(String rolPlanSuscripcion) {
        return listarPorRol(rolPlanSuscripcion, true);
    }

    private List<PlanSuscripcion> listarPorRol(String rolPlanSuscripcion, boolean soloActivos) {
        Rol rol = parseRol(rolPlanSuscripcion);
        if (rol == null) return new ArrayList<>();
        try {
            List<PlanSuscripcion> lista = soloActivos
                    ? new ArrayList<>(repository.findByRolAplicablePlanSuscripcionAndActivoPlanSuscripcionTrue(rol))
                    : new ArrayList<>(repository.findByRolAplicablePlanSuscripcion(rol));
            // Mismo orden que el FIELD(tipo_plan, 'FREE','GO','PREMIUM') del DAO.
            lista.sort(Comparator.comparingInt(p -> ordenTipo(p.tipoPlanPlanSuscripcion)));
            return lista;
        } catch (Exception e) {
            LogUtil.error(LOG, "PlanSuscripcionService.listarPorRol", e);
            return new ArrayList<>();
        }
    }

    public int contarActivosPorRol(String rolPlanSuscripcion) {
        Rol rol = parseRol(rolPlanSuscripcion);
        if (rol == null) return 0;
        try {
            return (int) repository.countByRolAplicablePlanSuscripcionAndActivoPlanSuscripcionTrue(rol);
        } catch (Exception e) {
            LogUtil.error(LOG, "PlanSuscripcionService.contarActivosPorRol", e);
            return 0;
        }
    }

    public boolean crearPlanSuscripcion(PlanSuscripcion p) {
        if (p == null) return false;
        try {
            // El DAO insertaba FREE por defecto si el tipo venia nulo.
            if (p.tipoPlanPlanSuscripcion == null) p.tipoPlanPlanSuscripcion = TipoPlan.FREE;
            PlanSuscripcion guardado = repository.saveAndFlush(p);
            if (guardado != null) {
                p.setIdPlanSuscripcion(guardado.getIdPlanSuscripcion());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "PlanSuscripcionService.crearPlanSuscripcion", e);
        }
        return false;
    }

    public boolean actualizarPlanSuscripcion(PlanSuscripcion p) {
        if (p == null) return false;
        try {
            if (!repository.existsById(p.getIdPlanSuscripcion())) return false;
            int filas = repository.actualizarCampos(
                    p.getIdPlanSuscripcion(),
                    p.nombrePlanSuscripcion,
                    p.rolAplicablePlanSuscripcion,
                    p.tipoPlanPlanSuscripcion,
                    p.precioMensualPlanSuscripcion,
                    beneficiosTexto(p.beneficiosPlanSuscripcion),
                    p.activoPlanSuscripcion);
            return filas > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "PlanSuscripcionService.actualizarPlanSuscripcion", e);
            return false;
        }
    }

    private static String beneficiosTexto(List<String> beneficios) {
        if (beneficios == null) return null;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < beneficios.size(); i++) {
            sb.append(beneficios.get(i));
            if (i < beneficios.size() - 1) sb.append(", ");
        }
        return sb.toString();
    }

    public boolean eliminarPlanSuscripcion(int idPlanSuscripcion) {
        try {
            if (!repository.existsById(idPlanSuscripcion)) return false;
            repository.deleteById(idPlanSuscripcion);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "PlanSuscripcionService.eliminarPlanSuscripcion", e);
            return false;
        }
    }

    public boolean activarPlanSuscripcion(int idPlanSuscripcion) {
        return cambiarActivo(idPlanSuscripcion, true);
    }

    public boolean desactivarPlanSuscripcion(int idPlanSuscripcion) {
        return cambiarActivo(idPlanSuscripcion, false);
    }

    private boolean cambiarActivo(int idPlanSuscripcion, boolean activo) {
        try {
            PlanSuscripcion actual = repository.findById(idPlanSuscripcion).orElse(null);
            if (actual == null) return false;
            actual.activoPlanSuscripcion = activo;
            repository.save(actual);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "PlanSuscripcionService.cambiarActivo", e);
            return false;
        }
    }

    public boolean esGratuitoPlanSuscripcion(int idPlanSuscripcion) {
        PlanSuscripcion p = buscarPorId(idPlanSuscripcion);
        return p != null && p.tipoPlanPlanSuscripcion == TipoPlan.FREE;
    }

    public boolean aplicaARolPlanSuscripcion(int idPlanSuscripcion, String rolPlanSuscripcion) {
        PlanSuscripcion p = buscarPorId(idPlanSuscripcion);
        return p != null && p.rolAplicablePlanSuscripcion != null
                && p.rolAplicablePlanSuscripcion.name().equals(rolPlanSuscripcion);
    }

    private static Rol parseRol(String valor) {
        if (valor == null) return null;
        try {
            return Rol.valueOf(valor.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static TipoPlan parseTipo(String valor) {
        if (valor == null) return null;
        try {
            return TipoPlan.valueOf(valor.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static int ordenTipo(TipoPlan tipo) {
        if (tipo == null) return 99;
        switch (tipo) {
            case FREE: return 0;
            case GO: return 1;
            case PREMIUM: return 2;
            default: return 99;
        }
    }
}
