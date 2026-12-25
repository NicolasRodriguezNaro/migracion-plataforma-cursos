package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

import java.util.Date;

@Entity
@Table(name = "evento_wompi")
public class EventoWompiEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_evento_wompi")
    private long idEvento;

    @Column(name = "clave_evento", nullable = false, length = 191)
    public String clave;

    @Column(name = "tipo_evento", length = 60)
    public String tipo;

    @Column(name = "ambiente_evento", length = 20)
    public String ambiente;

    @Column(name = "id_transaccion_evento", length = 100)
    public String idTransaccion;

    @Column(name = "referencia_evento", length = 100)
    public String referencia;

    @Column(name = "estado_transaccion_evento", length = 30)
    public String estadoTransaccion;

    @Column(name = "monto_centavos_evento")
    public Long montoCentavos;

    @Column(name = "checksum_evento", length = 128)
    public String checksum;

    @Column(name = "procesado_evento", nullable = false)
    public boolean procesado;

    @Column(name = "error_evento", length = 255)
    public String error;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_procesado_evento")
    public Date fechaProcesado;

    public long getIdEvento() { return idEvento; }
    public void setIdEvento(long idEvento) { this.idEvento = idEvento; }
}
