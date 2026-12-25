package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

import java.math.BigDecimal;
import java.util.Date;

@Entity
@Table(name = "regla_comision")
public class ReglaComisionEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_regla_comision")
    private int idRegla;

    @Column(name = "id_plan_creador", nullable = false)
    public int idPlan;

    @Column(name = "origen_venta_regla", nullable = false, length = 20)
    public String origen;

    @Column(name = "porcentaje_comision", nullable = false, precision = 5, scale = 2)
    public BigDecimal porcentaje = BigDecimal.ZERO;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "vigente_desde_regla", nullable = false)
    public Date vigenteDesde;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "vigente_hasta_regla")
    public Date vigenteHasta;

    @Column(name = "activo_regla", nullable = false)
    public boolean activo = true;

    public int getIdRegla() { return idRegla; }
    public void setIdRegla(int idRegla) { this.idRegla = idRegla; }
}
