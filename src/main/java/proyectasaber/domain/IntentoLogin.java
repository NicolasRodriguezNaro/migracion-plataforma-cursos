package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

import java.util.Date;

/**
 * Contador de intentos por clave (cuenta+IP, cuenta global o IP global).
 * La logica de concurrencia se ejecuta con SQL nativo desde el repositorio.
 */
@Entity
@Table(name = "intento_login")
public class IntentoLogin {

    @Id
    @Column(name = "clave_intento_login", nullable = false, length = 64)
    private String claveIntentoLogin;

    @Column(name = "intentos_intento_login", nullable = false)
    private int intentosIntentoLogin;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "primer_intento_login", nullable = false)
    private Date primerIntentoLogin;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "ultimo_intento_login", nullable = false)
    private Date ultimoIntentoLogin;

    public IntentoLogin() {}

    public String getClaveIntentoLogin() { return claveIntentoLogin; }
    public void setClaveIntentoLogin(String claveIntentoLogin) { this.claveIntentoLogin = claveIntentoLogin; }
    public int getIntentosIntentoLogin() { return intentosIntentoLogin; }
    public void setIntentosIntentoLogin(int intentosIntentoLogin) { this.intentosIntentoLogin = intentosIntentoLogin; }
    public Date getPrimerIntentoLogin() { return primerIntentoLogin; }
    public void setPrimerIntentoLogin(Date primerIntentoLogin) { this.primerIntentoLogin = primerIntentoLogin; }
    public Date getUltimoIntentoLogin() { return ultimoIntentoLogin; }
    public void setUltimoIntentoLogin(Date ultimoIntentoLogin) { this.ultimoIntentoLogin = ultimoIntentoLogin; }
}
