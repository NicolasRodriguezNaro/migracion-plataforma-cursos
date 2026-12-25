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
@Table(name = "sesion")
public class Sesion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_sesion")
    private int idSesion;

    /** En la base se guarda el hash SHA-256 del token; nunca el token plano. */
    @Column(name = "token_sesion", nullable = false, length = 64, unique = true)
    public String tokenSesion;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_inicio_sesion")
    public Date fechaInicioSesion;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_expiracion_sesion", nullable = false)
    public Date fechaExpiracionSesion;

    @Column(name = "id_usuario", nullable = false)
    public int idUsuario;

    public Sesion() {}

    public int getIdSesion() { return idSesion; }
    public void setIdSesion(int idSesion) { this.idSesion = idSesion; }
}
