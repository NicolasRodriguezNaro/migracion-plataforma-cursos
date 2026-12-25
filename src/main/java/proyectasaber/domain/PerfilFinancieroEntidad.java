package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "perfil_financiero_creador")
public class PerfilFinancieroEntidad {

    @Id
    @Column(name = "id_usuario_creador")
    private int idUsuario;

    @Column(name = "codigo_directo_creador", nullable = false, length = 32)
    public String codigoDirecto;

    @Column(name = "fecha_ancla_creador")
    public LocalDate fechaAncla;

    @Column(name = "ultimo_corte_creador")
    public LocalDate ultimoCorte;

    @Column(name = "proximo_corte_creador")
    public LocalDate proximoCorte;

    @Column(name = "dias_reserva_creador", nullable = false)
    public int diasReserva = 7;

    @Column(name = "minimo_pago_creador", nullable = false, precision = 12, scale = 2)
    public BigDecimal minimoPago = new BigDecimal("50000.00");

    @Column(name = "pago_automatico_creador", nullable = false)
    public boolean pagoAutomatico;

    public int getIdUsuario() { return idUsuario; }
    public void setIdUsuario(int idUsuario) { this.idUsuario = idUsuario; }
}
