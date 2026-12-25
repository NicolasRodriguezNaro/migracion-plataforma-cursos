package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "auditoria_evento")
public class AuditoriaEventoEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_auditoria_evento")
    private long idAuditoria;

    @Column(name = "id_usuario_actor")
    public Integer idUsuarioActor;

    @Column(name = "accion_auditoria", nullable = false, length = 80)
    public String accion;

    @Column(name = "entidad_auditoria", nullable = false, length = 80)
    public String entidad;

    @Column(name = "id_entidad_auditoria", length = 80)
    public String idEntidad;

    @Column(name = "detalle_auditoria", columnDefinition = "TEXT")
    public String detalle;

    @Column(name = "ip_auditoria", length = 45)
    public String ip;

    public long getIdAuditoria() { return idAuditoria; }
    public void setIdAuditoria(long idAuditoria) { this.idAuditoria = idAuditoria; }
}
