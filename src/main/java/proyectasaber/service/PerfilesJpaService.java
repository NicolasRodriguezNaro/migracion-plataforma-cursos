package proyectasaber.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import proyectasaber.config.Conexion;
import proyectasaber.domain.Administrador;
import proyectasaber.domain.Autodidacta;
import proyectasaber.domain.Docente;
import proyectasaber.domain.Estudiante;
import proyectasaber.domain.Usuario;
import proyectasaber.repository.jpa.AdministradorRepository;
import proyectasaber.repository.jpa.AutodidactaRepository;
import proyectasaber.repository.jpa.DocenteRepository;
import proyectasaber.repository.jpa.EstudianteRepository;
import proyectasaber.repository.jpa.UsuarioRegistroRepository;
import proyectasaber.util.LogUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Persistencia de perfiles especializados sobre Spring Data JPA. Conserva la
 * API de AdministradorDAO, DocenteDAO, EstudianteDAO y AutodidactaDAO, con
 * variantes Connection para las transacciones JDBC de registro y perfil.
 */
@Service
public class PerfilesJpaService {

    private static final Logger LOG = Logger.getLogger(PerfilesJpaService.class.getName());

    private final AdministradorRepository administradorRepository;
    private final DocenteRepository docenteRepository;
    private final EstudianteRepository estudianteRepository;
    private final AutodidactaRepository autodidactaRepository;
    private final UsuarioRegistroRepository usuarioRegistroRepository;
    private final UsuarioJpaService usuarioJpaService;
    private final TransactionTemplate tx;

    public PerfilesJpaService(AdministradorRepository administradorRepository,
                              DocenteRepository docenteRepository,
                              EstudianteRepository estudianteRepository,
                              AutodidactaRepository autodidactaRepository,
                              UsuarioRegistroRepository usuarioRegistroRepository,
                              UsuarioJpaService usuarioJpaService,
                              PlatformTransactionManager transactionManager) {
        this.administradorRepository = administradorRepository;
        this.docenteRepository = docenteRepository;
        this.estudianteRepository = estudianteRepository;
        this.autodidactaRepository = autodidactaRepository;
        this.usuarioRegistroRepository = usuarioRegistroRepository;
        this.usuarioJpaService = usuarioJpaService;
        this.tx = new TransactionTemplate(transactionManager);
    }

    // ---------- Administrador ----------

    public Administrador buscarAdministradorPorId(int idAdministrador) {
        try {
            Administrador a = administradorRepository.findById(idAdministrador).orElse(null);
            if (a == null) return null;
            Usuario u = usuarioJpaService.buscarPorId(idAdministrador);
            if (u == null) return null;
            copiarUsuario(u, a);
            a.setIdAdministrador(idAdministrador);
            return a;
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.buscarAdministradorPorId", e);
            return null;
        }
    }

    public List<Administrador> listarAdministradores() {
        List<Administrador> lista = new ArrayList<>();
        try {
            for (Administrador a : administradorRepository.findAll()) {
                Usuario u = usuarioJpaService.buscarPorId(a.getIdAdministrador());
                if (u == null) continue;
                copiarUsuario(u, a);
                a.setIdAdministrador(u.getIdUsuario());
                lista.add(a);
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.listarAdministradores", e);
        }
        return lista;
    }

    public boolean crearAdministrador(Administrador a) {
        if (a == null) return false;
        try {
            a.setIdAdministrador(a.getIdUsuario());
            if (administradorRepository.existsById(a.getIdAdministrador())) return false;
            return administradorRepository.saveAndFlush(a) != null;
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.crearAdministrador", e);
            return false;
        }
    }

    public boolean crearAdministrador(Connection conn, Administrador a) throws SQLException {
        String sql = "INSERT INTO administrador (id_administrador, cargo_administrador) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, a.getIdUsuario());
            ps.setString(2, a.cargoAdministrador);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean actualizarAdministrador(Administrador a) {
        if (a == null) return false;
        try {
            return administradorRepository.actualizarCargo(a.getIdUsuario(), a.cargoAdministrador) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.actualizarAdministrador", e);
            return false;
        }
    }

    public boolean actualizarAdministrador(Connection conn, Administrador a)
            throws SQLException {
        String sql = "UPDATE administrador SET cargo_administrador = ? WHERE id_administrador = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.cargoAdministrador);
            ps.setInt(2, a.getIdUsuario());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean eliminarAdministrador(int idAdministrador) {
        try {
            if (!administradorRepository.existsById(idAdministrador)) return false;
            administradorRepository.deleteById(idAdministrador);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.eliminarAdministrador", e);
            return false;
        }
    }

    // ---------- Docente ----------

    public Docente buscarDocentePorId(int idDocente) {
        try {
            Docente d = docenteRepository.findById(idDocente).orElse(null);
            if (d == null) return null;
            Usuario u = usuarioJpaService.buscarPorId(idDocente);
            if (u == null) return null;
            copiarUsuario(u, d);
            d.setIdDocente(idDocente);
            return d;
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.buscarDocentePorId", e);
            return null;
        }
    }

    public List<Docente> listarDocentes() {
        List<Docente> lista = new ArrayList<>();
        try {
            for (Docente d : docenteRepository.findAll()) {
                Usuario u = usuarioJpaService.buscarPorId(d.getIdDocente());
                if (u == null) continue;
                copiarUsuario(u, d);
                d.setIdDocente(u.getIdUsuario());
                lista.add(d);
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.listarDocentes", e);
        }
        return lista;
    }

    public boolean crearDocente(Docente d) {
        if (d == null) return false;
        try {
            d.setIdDocente(d.getIdUsuario());
            if (docenteRepository.existsById(d.getIdDocente())) return false;
            if (d.cuotaAlmacenamientoBytesDocente <= 0) {
                d.cuotaAlmacenamientoBytesDocente = 2147483648L;
            }
            return docenteRepository.saveAndFlush(d) != null;
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.crearDocente", e);
            return false;
        }
    }

    public boolean crearDocente(Connection conn, Docente d) throws SQLException {
        String sql = "INSERT INTO docente (id_docente, materia_docente, institucion_docente, biografia_docente, "
                + "aprobado_docente, fecha_aprobacion_docente, cuota_almacenamiento_bytes_docente) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, d.getIdUsuario());
            ps.setString(2, d.materiaDocente);
            ps.setString(3, d.institucionDocente);
            ps.setString(4, d.biografiaDocente);
            ps.setBoolean(5, d.aprobadoDocente);
            if (d.fechaAprobacionDocente != null) {
                ps.setTimestamp(6, new Timestamp(d.fechaAprobacionDocente.getTime()));
            } else {
                ps.setTimestamp(6, null);
            }
            ps.setLong(7, d.cuotaAlmacenamientoBytesDocente > 0
                    ? d.cuotaAlmacenamientoBytesDocente : 2147483648L);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean actualizarDocente(Docente d) {
        if (d == null) return false;
        try {
            return docenteRepository.actualizarCampos(d.getIdUsuario(), d.materiaDocente,
                    d.institucionDocente, d.biografiaDocente) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.actualizarDocente", e);
            return false;
        }
    }

    public boolean actualizarDocente(Connection conn, Docente d) throws SQLException {
        String sql = "UPDATE docente SET materia_docente = ?, institucion_docente = ?, biografia_docente = ? WHERE id_docente = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, d.materiaDocente);
            ps.setString(2, d.institucionDocente);
            ps.setString(3, d.biografiaDocente);
            ps.setInt(4, d.getIdUsuario());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean eliminarDocente(int idDocente) {
        try {
            if (!docenteRepository.existsById(idDocente)) return false;
            docenteRepository.deleteById(idDocente);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.eliminarDocente", e);
            return false;
        }
    }

    public boolean actualizarBiografiaDocente(int idDocente, String biografiaDocente) {
        try {
            return docenteRepository.actualizarBiografia(idDocente, biografiaDocente) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.actualizarBiografiaDocente", e);
            return false;
        }
    }

    public boolean aprobarDocente(int idDocente) {
        try {
            tx.executeWithoutResult(status -> {
                docenteRepository.aprobar(idDocente);
                usuarioRegistroRepository.cambiarActivo(idDocente, true);
            });
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.aprobarDocente", e);
            return false;
        }
    }

    public boolean actualizarCuota(int idDocente, long cuotaBytes) {
        if (cuotaBytes < 0) return false;
        try {
            return docenteRepository.actualizarCuota(idDocente, cuotaBytes) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.actualizarCuota", e);
            return false;
        }
    }

    /** Suma de bytes de todos los recursos de los cursos del docente. */
    public long usoAlmacenamiento(int idDocente) {
        try {
            return docenteRepository.usoAlmacenamiento(idDocente);
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.usoAlmacenamiento", e);
            return 0L;
        }
    }

    // ---------- Estudiante ----------

    public Estudiante buscarEstudiantePorId(int idEstudiante) {
        try {
            Estudiante e = estudianteRepository.findById(idEstudiante).orElse(null);
            if (e == null) return null;
            Usuario u = usuarioJpaService.buscarPorId(idEstudiante);
            if (u == null) return null;
            copiarUsuario(u, e);
            e.setIdEstudiante(idEstudiante);
            return e;
        } catch (Exception ex) {
            LogUtil.error(LOG, "PerfilesJpaService.buscarEstudiantePorId", ex);
            return null;
        }
    }

    public List<Estudiante> listarEstudiantes() {
        List<Estudiante> lista = new ArrayList<>();
        try {
            for (Estudiante e : estudianteRepository.findAll()) {
                Usuario u = usuarioJpaService.buscarPorId(e.getIdEstudiante());
                if (u == null) continue;
                copiarUsuario(u, e);
                e.setIdEstudiante(u.getIdUsuario());
                lista.add(e);
            }
        } catch (Exception ex) {
            LogUtil.error(LOG, "PerfilesJpaService.listarEstudiantes", ex);
        }
        return lista;
    }

    public boolean crearEstudiante(Estudiante e) {
        if (e == null) return false;
        try {
            e.setIdEstudiante(e.getIdUsuario());
            if (estudianteRepository.existsById(e.getIdEstudiante())) return false;
            return estudianteRepository.saveAndFlush(e) != null;
        } catch (Exception ex) {
            LogUtil.error(LOG, "PerfilesJpaService.crearEstudiante", ex);
            return false;
        }
    }

    public boolean crearEstudiante(Connection conn, Estudiante e) throws SQLException {
        String sql = "INSERT INTO estudiante (id_estudiante, grado_estudiante, institucion_estudiante) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, e.getIdUsuario());
            ps.setString(2, e.gradoEstudiante);
            ps.setString(3, e.institucionEstudiante);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean actualizarEstudiante(Estudiante e) {
        if (e == null) return false;
        try {
            return estudianteRepository.actualizarCampos(e.getIdUsuario(),
                    e.gradoEstudiante, e.institucionEstudiante) > 0;
        } catch (Exception ex) {
            LogUtil.error(LOG, "PerfilesJpaService.actualizarEstudiante", ex);
            return false;
        }
    }

    public boolean actualizarEstudiante(Connection conn, Estudiante e) throws SQLException {
        String sql = "UPDATE estudiante SET grado_estudiante = ?, institucion_estudiante = ? WHERE id_estudiante = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, e.gradoEstudiante);
            ps.setString(2, e.institucionEstudiante);
            ps.setInt(3, e.getIdUsuario());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean eliminarEstudiante(int idEstudiante) {
        try {
            if (!estudianteRepository.existsById(idEstudiante)) return false;
            estudianteRepository.deleteById(idEstudiante);
            return true;
        } catch (Exception ex) {
            LogUtil.error(LOG, "PerfilesJpaService.eliminarEstudiante", ex);
            return false;
        }
    }

    // ---------- Autodidacta ----------

    public Autodidacta buscarAutodidactaPorId(int idAutodidacta) {
        try {
            Autodidacta a = autodidactaRepository.findById(idAutodidacta).orElse(null);
            if (a == null) return null;
            Usuario u = usuarioJpaService.buscarPorId(idAutodidacta);
            if (u == null) return null;
            copiarUsuario(u, a);
            a.setIdAutodidacta(idAutodidacta);
            return a;
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.buscarAutodidactaPorId", e);
            return null;
        }
    }

    public List<Autodidacta> listarAutodidactas() {
        List<Autodidacta> lista = new ArrayList<>();
        try {
            for (Autodidacta a : autodidactaRepository.findAll()) {
                Usuario u = usuarioJpaService.buscarPorId(a.getIdAutodidacta());
                if (u == null) continue;
                copiarUsuario(u, a);
                a.setIdAutodidacta(u.getIdUsuario());
                lista.add(a);
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.listarAutodidactas", e);
        }
        return lista;
    }

    public boolean crearAutodidacta(Autodidacta a) {
        if (a == null) return false;
        try {
            a.setIdAutodidacta(a.getIdUsuario());
            if (autodidactaRepository.existsById(a.getIdAutodidacta())) return false;
            return autodidactaRepository.saveAndFlush(a) != null;
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.crearAutodidacta", e);
            return false;
        }
    }

    public boolean crearAutodidacta(Connection conn, Autodidacta a) throws SQLException {
        String sql = "INSERT INTO autodidacta (id_autodidacta, cargo_autodidacta, area_interes_autodidacta) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, a.getIdUsuario());
            ps.setString(2, a.cargoAutodidacta);
            ps.setString(3, a.areaInteresAutodidacta);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean actualizarAutodidacta(Autodidacta a) {
        if (a == null) return false;
        try {
            return autodidactaRepository.actualizarCampos(a.getIdUsuario(),
                    a.cargoAutodidacta, a.areaInteresAutodidacta) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.actualizarAutodidacta", e);
            return false;
        }
    }

    public boolean eliminarAutodidacta(int idAutodidacta) {
        try {
            if (!autodidactaRepository.existsById(idAutodidacta)) return false;
            autodidactaRepository.deleteById(idAutodidacta);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "PerfilesJpaService.eliminarAutodidacta", e);
            return false;
        }
    }

    private static void copiarUsuario(Usuario origen, Usuario destino) {
        destino.setIdUsuario(origen.getIdUsuario());
        destino.nombreUsuario = origen.nombreUsuario;
        destino.emailUsuario = origen.emailUsuario;
        destino.contrasenaHashUsuario = origen.contrasenaHashUsuario;
        destino.activoUsuario = origen.activoUsuario;
        destino.rolUsuario = origen.rolUsuario;
        destino.correoVerificadoUsuario = origen.correoVerificadoUsuario;
        destino.tokenVerificacionUsuario = origen.tokenVerificacionUsuario;
        destino.fechaExpiracionVerificacionUsuario = origen.fechaExpiracionVerificacionUsuario;
    }
}
