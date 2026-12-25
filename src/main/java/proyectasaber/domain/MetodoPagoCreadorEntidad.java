package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "metodo_pago_creador")
public class MetodoPagoCreadorEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_metodo_pago_creador")
    private int idMetodo;

    @Column(name = "id_usuario_creador", nullable = false)
    public int idUsuario;

    @Column(name = "tipo_metodo_creador", nullable = false, length = 20)
    public String tipo;

    @Column(name = "banco_metodo_creador", length = 100)
    public String banco;

    @Column(name = "tipo_cuenta_metodo_creador", length = 10)
    public String tipoCuenta;

    @Column(name = "numero_cuenta_cifrado", columnDefinition = "TEXT")
    public String numeroCifrado;

    @Column(name = "titular_cifrado", nullable = false, columnDefinition = "TEXT")
    public String titularCifrado;

    @Column(name = "tipo_documento_titular", length = 10)
    public String tipoDocumento;

    @Column(name = "documento_titular_cifrado", columnDefinition = "TEXT")
    public String documentoCifrado;

    @Column(name = "ultimos4_metodo_creador", length = 4)
    public String ultimos4;

    @Column(name = "estado_metodo_creador", nullable = false, length = 15)
    public String estado = "PENDIENTE";

    @Column(name = "predeterminado_metodo_creador", nullable = false)
    public boolean predeterminado;

    @Column(name = "motivo_rechazo_metodo", length = 255)
    public String motivoRechazo;

    public int getIdMetodo() { return idMetodo; }
    public void setIdMetodo(int idMetodo) { this.idMetodo = idMetodo; }
}
