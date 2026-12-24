package proyectasaber.domain;

import java.io.Serializable;
import java.util.Date;
import proyectasaber.domain.enums.RolMensaje;

public class MensajeConversacion implements Serializable {

    private static final long serialVersionUID = 1L;

    private int idMensajeConversacion;
    public int ordenMensajeConversacion;
    public RolMensaje rolMensajeConversacion;
    public String textoMensajeConversacion;
    public String urlAudioMensajeConversacion;
    public Date timestampMensajeConversacion;
    public int idSesionEvaluacionOral;
    public String origenMensajeConversacion;
    public String estadoMensajeConversacion;
    public String claveIdempotenciaMensaje;

    public MensajeConversacion() {}

    public int getIdMensajeConversacion() { return idMensajeConversacion; }
    public void setIdMensajeConversacion(int idMensajeConversacion) { this.idMensajeConversacion = idMensajeConversacion; }
}
