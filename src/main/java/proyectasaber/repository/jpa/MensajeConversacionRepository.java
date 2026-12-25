package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.MensajeConversacion;
import proyectasaber.domain.enums.RolMensaje;

import java.util.List;

/** Repositorio Spring Data JPA de mensaje_conversacion. */
public interface MensajeConversacionRepository extends JpaRepository<MensajeConversacion, Integer> {

    List<MensajeConversacion> findByIdSesionEvaluacionOralOrderByOrdenMensajeConversacionAsc(
            int idSesionEvaluacionOral);

    @Modifying
    @Transactional
    @Query("update MensajeConversacion m set m.ordenMensajeConversacion = :orden, "
            + "m.rolMensajeConversacion = :rol, m.textoMensajeConversacion = :texto, "
            + "m.urlAudioMensajeConversacion = :url where m.idMensajeConversacion = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("orden") int orden,
                         @Param("rol") RolMensaje rol,
                         @Param("texto") String texto,
                         @Param("url") String url);

    @Query("select coalesce(max(m.ordenMensajeConversacion), 0) from MensajeConversacion m "
            + "where m.idSesionEvaluacionOral = :idSesion")
    int ultimoOrden(@Param("idSesion") int idSesionEvaluacionOral);

    @Modifying
    @Transactional
    @Query(value = "UPDATE mensaje_conversacion SET estado_mensaje_conversacion = 'CONSOLIDADO' "
            + "WHERE id_sesion_evaluacion_oral = :idSesion "
            + "AND estado_mensaje_conversacion <> 'CONSOLIDADO'", nativeQuery = true)
    int consolidarMensajes(@Param("idSesion") int idSesionEvaluacionOral);
}
