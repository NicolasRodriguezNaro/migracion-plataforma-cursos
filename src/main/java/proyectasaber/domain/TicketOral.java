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

/**
 * Ticket de un solo uso para autenticar el WebSocket de la evaluacion oral.
 * Solo se persiste el hash del token; el token plano vive en el navegador.
 */
@Entity
@Table(name = "ticket_oral")
public class TicketOral {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ticket")
    private int idTicket;

    @Column(name = "hash_ticket", nullable = false, length = 64, unique = true)
    public String hashTicket;

    @Column(name = "id_sesion_evaluacion_oral", nullable = false)
    public int idSesionEvaluacionOral;

    @Column(name = "id_usuario", nullable = false)
    public int idUsuario;

    @Column(name = "rol_ticket", nullable = false, length = 20)
    public String rolTicket;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_expiracion_ticket", nullable = false)
    public Date fechaExpiracionTicket;

    @Column(name = "usado_ticket", nullable = false)
    public boolean usoTicket;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_uso_ticket")
    public Date fechaUsoTicket;

    public TicketOral() {}

    public int getIdTicket() { return idTicket; }
    public void setIdTicket(int idTicket) { this.idTicket = idTicket; }
}
