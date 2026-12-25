package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.MetodoPagoCreadorEntidad;

import java.util.List;

/** Repositorio Spring Data JPA de metodo_pago_creador. */
public interface MetodoPagoCreadorRepository extends JpaRepository<MetodoPagoCreadorEntidad, Integer> {

    List<MetodoPagoCreadorEntidad> findByIdUsuarioOrderByPredeterminadoDescIdMetodoDesc(int idUsuario);

    List<MetodoPagoCreadorEntidad> findByEstadoOrderByIdMetodoAsc(String estado);

    @Query("select m from MetodoPagoCreadorEntidad m where m.idUsuario = :idUsuario "
            + "and m.estado = 'VERIFICADO' order by m.predeterminado desc, m.idMetodo desc")
    List<MetodoPagoCreadorEntidad> buscarVerificadosOrdenados(@Param("idUsuario") int idUsuario);

    long countByIdUsuarioAndEstado(int idUsuario, String estado);

    @Modifying
    @Transactional
    @Query("update MetodoPagoCreadorEntidad m set m.tipo = :tipo, m.banco = :banco, "
            + "m.tipoCuenta = :tipoCuenta, m.numeroCifrado = :numero, m.titularCifrado = :titular, "
            + "m.tipoDocumento = :tipoDoc, m.documentoCifrado = :documento, m.ultimos4 = :ultimos4, "
            + "m.predeterminado = :predeterminado, m.estado = 'PENDIENTE', m.motivoRechazo = null "
            + "where m.idMetodo = :id and m.idUsuario = :idUsuario")
    int actualizarCampos(@Param("id") int id,
                         @Param("idUsuario") int idUsuario,
                         @Param("tipo") String tipo,
                         @Param("banco") String banco,
                         @Param("tipoCuenta") String tipoCuenta,
                         @Param("numero") String numero,
                         @Param("titular") String titular,
                         @Param("tipoDoc") String tipoDoc,
                         @Param("documento") String documento,
                         @Param("ultimos4") String ultimos4,
                         @Param("predeterminado") boolean predeterminado);

    @Modifying
    @Transactional
    @Query("delete from MetodoPagoCreadorEntidad m where m.idMetodo = :id and m.idUsuario = :idUsuario")
    int eliminarPorIdYUsuario(@Param("id") int id, @Param("idUsuario") int idUsuario);

    @Modifying
    @Transactional
    @Query("update MetodoPagoCreadorEntidad m set m.predeterminado = false where m.idUsuario = :idUsuario")
    int quitarPredeterminado(@Param("idUsuario") int idUsuario);

    @Modifying
    @Transactional
    @Query("update MetodoPagoCreadorEntidad m set m.predeterminado = true "
            + "where m.idMetodo = :id and m.idUsuario = :idUsuario")
    int marcarPredeterminado(@Param("id") int id, @Param("idUsuario") int idUsuario);

    @Modifying
    @Transactional
    @Query("update MetodoPagoCreadorEntidad m set m.estado = :estado, m.motivoRechazo = :motivo "
            + "where m.idMetodo = :id")
    int verificar(@Param("id") int id, @Param("estado") String estado, @Param("motivo") String motivo);
}
