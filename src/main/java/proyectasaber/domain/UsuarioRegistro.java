package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import proyectasaber.domain.enums.Rol;

import java.util.Date;

/**
 * Entidad JPA de la tabla usuario. La jerarquia de dominio Usuario es
 * abstracta y se reconstruye segun el rol al leer la fila.
 */
@Entity
@Table(name = "usuario")
public class UsuarioRegistro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private int idUsuario;

    @Column(name = "nombre_usuario", nullable = false, length = 100)
    public String nombreUsuario;

    @Column(name = "email_usuario", nullable = false, length = 150)
    public String emailUsuario;

    @Column(name = "contrasena_hash_usuario", nullable = false, length = 255)
    public String contrasenaHashUsuario;

    @Column(name = "activo_usuario", nullable = false)
    public boolean activoUsuario;

    @Enumerated(EnumType.STRING)
    @Column(name = "rol_usuario", nullable = false)
    public Rol rolUsuario;

    @Column(name = "correo_verificado_usuario", nullable = false)
    public boolean correoVerificadoUsuario;

    @Column(name = "token_verificacion_usuario", length = 64)
    public String tokenVerificacionUsuario;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_expiracion_verificacion_usuario")
    public Date fechaExpiracionVerificacionUsuario;

    @Column(name = "token_recuperacion_usuario", length = 255)
    public String tokenRecuperacionUsuario;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_expiracion_recuperacion_usuario")
    public Date fechaExpiracionRecuperacionUsuario;

    @Column(name = "ticket_recuperacion_usuario", length = 64)
    public String ticketRecuperacionUsuario;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_expiracion_ticket_usuario")
    public Date fechaExpiracionTicketUsuario;

    public UsuarioRegistro() {}

    public int getIdUsuario() { return idUsuario; }
    public void setIdUsuario(int idUsuario) { this.idUsuario = idUsuario; }
}
