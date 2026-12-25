package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.IntentoLogin;

import java.util.List;

/**
 * Repositorio Spring Data JPA de intento_login. Las operaciones sensibles al
 * reloj y a la concurrencia usan SQL nativo equivalente al DAO original
 * (NOW(), TIMESTAMPDIFF, ON DUPLICATE KEY UPDATE, INSERT IGNORE, FOR UPDATE).
 */
public interface IntentoLoginRepository extends JpaRepository<IntentoLogin, String> {

    @Query(value = "SELECT intentos_intento_login, "
            + "TIMESTAMPDIFF(SECOND, ultimo_intento_login, NOW()) "
            + "FROM intento_login WHERE clave_intento_login = :clave",
            nativeQuery = true)
    List<Object[]> estado(@Param("clave") String clave);

    @Query(value = "SELECT intentos_intento_login, "
            + "TIMESTAMPDIFF(SECOND, ultimo_intento_login, NOW()) "
            + "FROM intento_login WHERE clave_intento_login = :clave FOR UPDATE",
            nativeQuery = true)
    List<Object[]> estadoBloqueado(@Param("clave") String clave);

    @Modifying
    @Transactional
    @Query(value = "INSERT INTO intento_login "
            + "(clave_intento_login, intentos_intento_login, primer_intento_login, ultimo_intento_login) "
            + "VALUES (:clave, 1, NOW(), NOW()) "
            + "ON DUPLICATE KEY UPDATE "
            + "intentos_intento_login = IF(TIMESTAMPDIFF(SECOND, ultimo_intento_login, NOW()) > :ventanaSeg, "
            + "  1, intentos_intento_login + 1), "
            + "primer_intento_login = IF(TIMESTAMPDIFF(SECOND, ultimo_intento_login, NOW()) > :ventanaSeg, "
            + "  NOW(), primer_intento_login), "
            + "ultimo_intento_login = NOW()",
            nativeQuery = true)
    int registrarFallo(@Param("clave") String clave, @Param("ventanaSeg") long ventanaSeg);

    @Modifying
    @Transactional
    @Query(value = "INSERT IGNORE INTO intento_login "
            + "(clave_intento_login, intentos_intento_login, primer_intento_login, ultimo_intento_login) "
            + "VALUES (:clave, 0, NOW(), NOW())", nativeQuery = true)
    int insertarSiFalta(@Param("clave") String clave);

    @Modifying
    @Transactional
    @Query(value = "UPDATE intento_login SET "
            + "intentos_intento_login = IF(TIMESTAMPDIFF(SECOND, ultimo_intento_login, NOW()) > :ventanaSeg, "
            + "  1, intentos_intento_login + 1), "
            + "primer_intento_login = IF(TIMESTAMPDIFF(SECOND, ultimo_intento_login, NOW()) > :ventanaSeg, "
            + "  NOW(), primer_intento_login), "
            + "ultimo_intento_login = NOW() "
            + "WHERE clave_intento_login = :clave", nativeQuery = true)
    int registrarIntento(@Param("clave") String clave, @Param("ventanaSeg") long ventanaSeg);

    @Modifying
    @Transactional
    @Query(value = "DELETE FROM intento_login WHERE clave_intento_login = :clave",
            nativeQuery = true)
    int eliminarPorClave(@Param("clave") String clave);

    @Modifying
    @Transactional
    @Query(value = "DELETE FROM intento_login "
            + "WHERE TIMESTAMPDIFF(SECOND, ultimo_intento_login, NOW()) > :antiguedadSeg",
            nativeQuery = true)
    int eliminarAntiguos(@Param("antiguedadSeg") long antiguedadSeg);
}
