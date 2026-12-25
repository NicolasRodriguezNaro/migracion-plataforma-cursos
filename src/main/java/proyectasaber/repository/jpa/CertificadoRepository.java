package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import proyectasaber.domain.Certificado;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data JPA de certificado.
 */
public interface CertificadoRepository extends JpaRepository<Certificado, Integer> {

    Optional<Certificado> findByCodigoVerificacionCertificado(String codigoVerificacionCertificado);

    Optional<Certificado> findFirstByIdInscripcion(int idInscripcion);

    /** Mismo join con inscripcion y orden que usaba CertificadoDAO.buscarPorAprendiz. */
    @Query(value = "SELECT c.* FROM certificado c "
            + "INNER JOIN inscripcion i ON c.id_inscripcion = i.id_inscripcion "
            + "WHERE i.id_aprendiz = ?1 ORDER BY c.fecha_emision_certificado DESC",
            nativeQuery = true)
    List<Certificado> buscarPorAprendiz(int idAprendiz);
}
