package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import proyectasaber.domain.enums.RolMensaje;

import java.io.Serializable;
import java.util.Date;

@Entity
@Table(name = "mensaje_conversacion")
public class MensajeConversacion implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_mensaje_conversacion")
    private int idMensajeConversacion;

    @Column(name = "orden_mensaje_conversacion", nullable = false)
    public int ordenMensajeConversacion;

    @Enumerated(EnumType.STRING)
    @Column(name = "rol_mensaje_conversacion", nullable = false)
    public RolMensaje rolMensajeConversacion;

    @Column(name = "texto_mensaje_conversacion", columnDefinition = "TEXT")
    public String textoMensajeConversacion;

    @Column(name = "url_audio_mensaje_conversacion", length = 500)
    public String urlAudioMensajeConversacion;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "timestamp_mensaje_conversacion")
    public Date timestampMensajeConversacion;

    @Column(name = "id_sesion_evaluacion_oral", nullable = false)
    public int idSesionEvaluacionOral;

    @Column(name = "origen_mensaje_conversacion", nullable = false, length = 30)
    public String origenMensajeConversacion;

    @Column(name = "estado_mensaje_conversacion", nullable = false, length = 20)
    public String estadoMensajeConversacion;

    @Column(name = "clave_idempotencia_mensaje", length = 64)
    public String claveIdempotenciaMensaje;

    public MensajeConversacion() {}

    @PrePersist
    void valoresPorDefecto() {
        if (rolMensajeConversacion == null) rolMensajeConversacion = RolMensaje.USUARIO;
        if (timestampMensajeConversacion == null) timestampMensajeConversacion = new Date();
        if (origenMensajeConversacion == null) origenMensajeConversacion = "LIVE_PROXY";
        if (estadoMensajeConversacion == null) estadoMensajeConversacion = "BORRADOR";
    }

    public int getIdMensajeConversacion() { return idMensajeConversacion; }
    public void setIdMensajeConversacion(int idMensajeConversacion) { this.idMensajeConversacion = idMensajeConversacion; }
}
